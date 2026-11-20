package com.chevstrap.rbx.integrations

import chevstrap.gateway.DiscordWsImplementation
import chevstrap.gateway.DiscordWsManager
import chevstrap.preference.PrefsManager
import com.chevstrap.rbx.App
import com.chevstrap.rbx.enums.ServerType
import com.chevstrap.rbx.models.apis.roblox.ThumbnailRequest
import com.chevstrap.rbx.models.chevstrapRPC.Activity
import com.chevstrap.rbx.models.chevstrapRPC.Assets
import com.chevstrap.rbx.models.chevstrapRPC.Metadata
import com.chevstrap.rbx.models.chevstrapRPC.Timestamps
import com.chevstrap.rbx.models.entities.ActivityData
import com.chevstrap.rbx.models.entities.ExternalAssetFetcher
import com.chevstrap.rbx.models.entities.UserDetails
import com.chevstrap.rbx.utility.Thumbnails
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class RobloxDiscordRPC(private val activityWatcher: ActivityWatcher) {

    private data class BasePresence(
        val session: ActivityData,
        val details: String,
        val creatorLabel: String,
        val creatorVerified: Boolean,
        val largeImage: String?,
        val largeText: String?,
        val smallImage: String?,
        val smallText: String?
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val externalAssetFetcher = ExternalAssetFetcher()
    private val assetImageCache = ConcurrentHashMap<Long, String>()
    private val mediaProxyCache = ConcurrentHashMap<String, String>()
    private val assetFetchesInFlight = ConcurrentHashMap.newKeySet<Long>()
    private val jsonFormatter = Json { encodeDefaults = true; ignoreUnknownKeys = true; coerceInputValues = true }

    private var gateway: DiscordWsManager? = DiscordWsManager()
    private var baseJob: Job? = null

    @Volatile private var isDisposed = false
    @Volatile private var isVisible = true

    private var base: BasePresence? = null
    private var overrides = BloxstrapPresenceOverrides()
    private var overridesSession: ActivityData? = null

    init {
        gateway?.setSession(PrefsManager.getToken(), PrefsManager.getStatus())
        gateway?.setListener(object : DiscordWsImplementation.DiscordWsListener {
            override fun onReady(user: JSONObject?) = App.logger.writeLine("RobloxDiscordRPC::onReady", "Received ready from user ${user?.optString("username")}")
            override fun onPresenceUpdate() {}
            override fun onError(message: String, throwable: Throwable?) {
                App.logger.writeLine("RobloxDiscordRPC::onError", "An RPC error occurred - $message")
                (throwable as? Exception)?.let { App.logger.writeException("RobloxDiscordRPC::onError", it) }
            }
            override fun onConnectionEstablished() {}
            override fun onConnectionFailed() {}
            override fun onClose(reason: String, code: Int) = App.logger.writeLine("RobloxDiscordRPC::onClose", "Gateway closed: $reason ($code)")
        })
    }

    fun isVisibleState(): Boolean = isVisible

    fun setVisibility(visible: Boolean) {
        if (isDisposed) return
        isVisible = visible
        render()
    }

    fun onSessionChanged() {
        if (isDisposed || !App.config.data.showGameActivity) return

        baseJob?.cancel()
        val session = activityWatcher.getActivityData()?.takeIf { activityWatcher.isInExperienceState() }

        synchronized(this) {
            base = null
            if (overridesSession !== session) resetOverrides(session)
        }

        if (session == null) {
            render()
            return
        }

        baseJob = scope.launch {
            try {
                val built = buildBase(session)
                synchronized(this@RobloxDiscordRPC) {
                    if (activityWatcher.getActivityData() !== session) return@launch
                    base = built
                }
                App.logger.writeLine("RobloxDiscordRPC::onSessionChanged", "Base presence ready for placeId=${session.placeId}")
                requestMissingAssets()
                render()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                App.logger.writeException("RobloxDiscordRPC::onSessionChanged", e)
            }
        }
    }

    fun onRpcMessage(raw: String) {
        if (isDisposed) return
        val tag = "RobloxDiscordRPC::onRpcMessage"

        val message = runCatching { JSONObject(raw) }.getOrElse {
            App.logger.writeLine(tag, "Failed to parse message! (JSON deserialization threw an exception)")
            return
        }
        val command = message.optString("command")
        App.logger.writeLine(tag, "Received RPC command: '$command'")

        val session = activityWatcher.getActivityData() ?: return
        when (command) {
            "SetRichPresence" -> {
                if (!App.config.data.discordAllowCustomPresence) {
                    App.logger.writeLine(tag, "Custom presence is disabled in settings, ignoring")
                    return
                }
                val data = message.optJSONObject("data") ?: return
                synchronized(this) {
                    if (overridesSession !== session) resetOverrides(session)
                    overrides = overrides.merge(data, allowSmallImage = !App.config.data.showRobloxAccount)
                }
                requestMissingAssets()
            }
            "SetLaunchData" -> {
                val data = message.optString("data")
                if (data.length > MAX_LAUNCH_DATA_LENGTH) {
                    App.logger.writeLine(tag, "Data cannot be longer than $MAX_LAUNCH_DATA_LENGTH characters")
                    return
                }
                session.rpcLaunchData = data
            }
            else -> return
        }
        render()
    }

    private fun resetOverrides(session: ActivityData?) {
        overrides = BloxstrapPresenceOverrides()
        overridesSession = session
    }

    private fun requestMissingAssets() {
        val current = synchronized(this) { overrides }
        listOfNotNull(current.smallImage?.assetId, current.largeImage?.assetId)
            .filter { !assetImageCache.containsKey(it) && assetFetchesInFlight.add(it) }
            .forEach { assetId ->
                scope.launch {
                    try {
                        val url = Thumbnails.getThumbnailUrl(ThumbnailRequest(targetId = assetId, type = "Asset", size = "512x512", isCircular = false))
                        url?.let { mediaProxy(it) }?.let { assetImageCache[assetId] = it }
                        render()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        App.logger.writeException("RobloxDiscordRPC::requestMissingAssets", e)
                    } finally {
                        assetFetchesInFlight.remove(assetId)
                    }
                }
            }
    }

    private suspend fun buildBase(session: ActivityData): BasePresence {
        val details = session.universeDetails?.data
        val gameName = details?.name.orEmpty().ifBlank { "Playing Roblox" }
        val creatorName = details?.creator?.name?.takeIf { it.isNotBlank() } ?: "N/A"
        val verified = details?.creator?.hasVerifiedBadge == true
        val creatorLabel = "By $creatorName${if (verified) " ☑️" else ""}"

        val icon = Thumbnails.getThumbnailUrl(ThumbnailRequest(targetId = session.universeId, type = "GameIcon", size = "512x512", isCircular = false))?.let { mediaProxy(it) }

        var smallImage: String? = null
        var smallText: String? = null
        if (App.config.data.showRobloxAccount) {
            runCatching { UserDetails.fetch(session.userId) }.getOrNull()?.let { user ->
                val displayName = user.data?.displayName
                val userName = user.data?.name
                smallImage = user.thumbnail?.imageUrl?.let { mediaProxy(it) }
                smallText = if (displayName.isNullOrBlank() || displayName == userName) "Playing on @$userName" else "Playing on $displayName @$userName"
            }
        }

        return BasePresence(session, gameName, creatorLabel, verified, icon, details?.name, smallImage, smallText)
    }

    private suspend fun mediaProxy(url: String): String? {
        mediaProxyCache[url]?.let { return it }
        val result = externalAssetFetcher.fetchMPOfUrl(APPLICATION_ID, url)?.takeIf { it.isNotBlank() } ?: return null
        if (mediaProxyCache.size >= MAX_MEDIA_PROXY_CACHE_SIZE) mediaProxyCache.clear()
        mediaProxyCache[url] = result
        return result
    }

    private fun render() {
        if (isDisposed) return
        val presence = synchronized(this) { base?.let { composeActivity(it) } }

        if (presence == null || !isVisible) {
            gateway?.clearRPC()
            return
        }

        val encoded = jsonFormatter.encodeToString(Activity.serializer(), presence)
        App.logger.writeLine("RobloxDiscordRPC::render", "Sending Rich Presence: $encoded")
        gateway?.setRPC(encoded)
    }

    private fun composeActivity(base: BasePresence): Activity {
        val session = base.session
        val customAllowed = App.config.data.discordAllowCustomPresence && (!App.config.data.discordVerifiedCustomPresenceOnly || base.creatorVerified)
        val custom = if (customAllowed && overridesSession === session) overrides else BloxstrapPresenceOverrides()

        val start = when (val override = custom.timeStart) {
            null -> session.timeJoined?.time ?: System.currentTimeMillis()
            TimeOverride.Cleared -> null
            is TimeOverride.At -> override.unixMillis
        }
        val end = (custom.timeEnd as? TimeOverride.At)?.unixMillis

        val (buttons, urls) = buttonsFor(session)
        val baseState = if (isHiddenReserved(session)) "In a Reserved server" else base.creatorLabel

        return Activity(
            name = "Roblox",
            type = 0,
            applicationId = APPLICATION_ID,
            details = custom.details ?: base.details,
            state = custom.state ?: baseState,
            timestamps = if (start == null && end == null) null else Timestamps(start, end),
            assets = Assets(
                largeImage = resolveImage(custom.largeImage, base.largeImage),
                largeText = custom.largeImage?.hoverText ?: base.largeText,
                smallImage = resolveImage(custom.smallImage, base.smallImage),
                smallText = custom.smallImage?.hoverText ?: base.smallText
            ),
            buttons = buttons.ifEmpty { null },
            metadata = if (urls.isEmpty()) null else Metadata(urls)
        )
    }

    private fun resolveImage(override: ImageOverride?, original: String?): String? = when {
        override == null -> original
        override.cleared -> null
        else -> override.assetId?.let { assetImageCache[it] } ?: original
    }

    private fun isHiddenReserved(session: ActivityData): Boolean = session.serverType == ServerType.RESERVED && session.rpcLaunchData.isNullOrEmpty()

    private fun buttonsFor(session: ActivityData): Pair<List<String>, List<String>> {
        if (!App.config.data.allowActivityJoining) return emptyList<String>() to emptyList()

        val labels = mutableListOf<String>()
        val urls = mutableListOf<String>()
        if (!isHiddenReserved(session)) {
            labels += "Join Server"
            urls += session.getInviteDeeplink("")
        }
        labels += "See game page"
        urls += "https://www.roblox.com/games/${session.rootPlaceId.takeIf { it != 0L } ?: session.placeId}"
        return labels to urls
    }

    fun dispose() {
        if (isDisposed) return
        isDisposed = true
        isVisible = false

        baseJob?.cancel()
        synchronized(this) {
            base = null
            resetOverrides(null)
        }
        assetImageCache.clear()
        mediaProxyCache.clear()

        gateway?.stopRPC()
        gateway = null
        scope.cancel()
    }

    companion object {
        const val APPLICATION_ID = "1530730297967120534"
        private const val MAX_LAUNCH_DATA_LENGTH = 200
        private const val MAX_MEDIA_PROXY_CACHE_SIZE = 100
    }
}