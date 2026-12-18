package com.chevstrap.rbx.utility

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import chevstrap.gateway.DiscordWsImplementation
import chevstrap.gateway.DiscordWsManager
import chevstrap.preference.PrefsManager
import com.chevstrap.rbx.App
import com.chevstrap.rbx.CustomWatcher
import com.chevstrap.rbx.integrations.RpcStatus
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

object DiscordAccount {

    data class User(val username: String, val discriminator: String, val avatarUrl: String) {
        val displayName: String get() = if (discriminator.isEmpty() || discriminator == "0") username else "$username#$discriminator"
    }

    private const val USER_URL = "https://discord.com/api/users/@me"

    private val executor = Executors.newSingleThreadExecutor()
    private val tokenExecutor = Executors.newSingleThreadExecutor()
    private val httpClient = OkHttpClient()
    private val main = Handler(Looper.getMainLooper())
    private val listeners = mutableSetOf<() -> Unit>()
    private var avatarCache: Pair<String, Bitmap>? = null
    @Volatile private var fetching = false

    val isSignedIn: Boolean get() = PrefsManager.hasDiscordSession()

    val isSessionExpired: Boolean get() {
        if (!isSignedIn) return false
        if (!PrefsManager.isOAuth2Mode()) return false
        val expiresAt = PrefsManager.getOAuthTokenExpiresAt()
        return expiresAt > 0L && System.currentTimeMillis() >= expiresAt
    }

    fun current(): User? {
        if (!isSignedIn) return null
        val parts = App.userData.split("#", limit = 3)
        val username = parts.getOrNull(0).orEmpty().trim()
        if (username.isEmpty()) return null
        return User(username, parts.getOrNull(1).orEmpty().trim(), parts.getOrNull(2).orEmpty().trim())
    }

    fun addListener(listener: () -> Unit) = synchronized(listeners) { listeners.add(listener) }

    fun removeListener(listener: () -> Unit) = synchronized(listeners) { listeners.remove(listener) }

    private fun notifyListeners() {
        val snapshot = synchronized(listeners) { listeners.toList() }
        main.post { snapshot.forEach { it() } }
    }

    fun setToken(token: String) {
        if (token.isNotEmpty() && PrefsManager.isOAuth2Mode()) {
            CustomWatcher.stopRpc()
            PrefsManager.setDiscordAuthMode(PrefsManager.AUTH_MODE_WEBVIEW)
        }
        PrefsManager.setToken(token)
        App.userData = ""
        avatarCache = null
        RpcStatus.invalidate()
        if (token.isNotEmpty()) {
            RpcStatus.setErrorMessage(null)
        }
        notifyListeners()
    }

    fun onTokenRefreshed() {
        RpcStatus.invalidate()
        notifyListeners()
    }

    fun resetCachedState() {
        App.userData = ""
        avatarCache = null
        RpcStatus.invalidate()
        notifyListeners()
    }

    fun applyOAuthProfile(profile: JSONObject): User {
        val id = profile.optString("id").orEmpty()
        val username = profile.optString("username").orEmpty()
        val avatar = profile.optString("avatar").orEmpty().let {
            if (it.isBlank() || it == "null") "" else it
        }
        val avatarUrl = if (avatar.isNotBlank()) {
            "https://cdn.discordapp.com/avatars/$id/$avatar.png"
        } else {
            "https://cdn.discordapp.com/embed/avatars/${
                runCatching { (id.toLong() shr 22).rem(6).toInt() }.getOrDefault(0)
            }.png"
        }
        val discriminator = profile.optString("discriminator").orEmpty()
            .let { if (it.isBlank() || it == "0") "" else it }

        App.userData = "$username#$discriminator#$avatarUrl"
        avatarCache = null
        RpcStatus.invalidate()
        notifyListeners()
        return User(username, discriminator, avatarUrl)
    }

    fun logout() {
        CustomWatcher.stopRpc()
        PrefsManager.clearDiscordSession()
        App.userData = ""
        avatarCache = null
        RpcStatus.resetSessionState()
        notifyListeners()
    }

    fun ensureLoaded(onDone: ((User?) -> Unit)? = null) {
        DiscordOAuth.resetSessionIfClientChanged()
        if (!isSignedIn) {
            main.post { onDone?.invoke(null) }
            return
        }
        val refreshNeeded = DiscordOAuth.needsRefresh()
        if (!refreshNeeded) {
            current()?.let { user ->
                main.post { onDone?.invoke(user) }
                return
            }
        }
        if (fetching) {
            if (onDone != null) {
                lateinit var once: () -> Unit
                once = { removeListener(once); onDone(current()) }
                addListener(once)
            }
            return
        }
        fetching = true
        tokenExecutor.execute {
            val token = try {
                DiscordOAuth.ensureValidDiscordTokenSync()
            } catch (e: Exception) {
                App.logger.writeException("DiscordAccount::ensureLoaded", e)
                ""
            }
            if (token.isBlank()) {
                fetching = false
                main.post { onDone?.invoke(null) }
                notifyListeners()
                return@execute
            }

            val cached = current()
            if (cached != null) {
                fetching = false
                main.post { onDone?.invoke(cached) }
                notifyListeners()
                return@execute
            }

            if (PrefsManager.isOAuth2Mode()) {
                loadOAuthProfile(token, onDone)
            } else {
                loadGatewayProfile(token, onDone)
            }
        }
    }

    private data class ProfileFetchResult(
        val profile: JSONObject? = null,
        val errorBody: String? = null,
        val httpCode: Int? = null
    )

    private fun loadOAuthProfile(
        token: String,
        onDone: ((User?) -> Unit)?
    ) {
        val result = fetchOAuthProfile(token)
        fetching = false
        val profile = result.profile
        if (profile == null) {
            val raw = result.errorBody.orEmpty()
            App.logger.writeLine(
                "DiscordAccount::ensureLoaded",
                "OAuth2 profile request failed (${result.httpCode ?: "network"}): $raw"
            )
            RpcStatus.setErrorMessage(DiscordErrors.friendly(raw, result.httpCode))
            main.post { onDone?.invoke(null) }
            notifyListeners()
            return
        }

        RpcStatus.clearErrorIfContains("Could not load your Discord profile")
        RpcStatus.clearErrorIfContains("Could not reach Discord")
        RpcStatus.clearErrorIfContains("Could not connect to Discord")
        RpcStatus.clearErrorIfContains("Timed out")
        val user = applyOAuthProfile(profile)
        App.logger.writeLine(
            "DiscordAccount::ensureLoaded",
            "Loaded OAuth2 profile for ${user.username}"
        )
        main.post { onDone?.invoke(user) }
        notifyListeners()
    }

    private fun fetchOAuthProfile(
        token: String,
        allowRefreshRetry: Boolean = true
    ): ProfileFetchResult {
        val request = Request.Builder()
            .url(USER_URL)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .get()
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                val code = response.code
                val body = response.body.string()
                if (!response.isSuccessful) {
                    App.logger.writeLine(
                        "DiscordAccount::fetchOAuthProfile",
                        "GET $USER_URL failed ($code): ${body.take(1000)}"
                    )
                    if (
                        code == 401 &&
                        allowRefreshRetry &&
                        PrefsManager.getOAuthRefreshToken().isNotBlank()
                    ) {
                        val refreshed = try {
                            DiscordOAuth.ensureValidDiscordTokenSync(forceRefresh = true)
                        } catch (e: Exception) {
                            App.logger.writeException("DiscordAccount::fetchOAuthProfile", e)
                            ""
                        }
                        if (refreshed.isNotBlank()) {
                            App.logger.writeLine(
                                "DiscordAccount::fetchOAuthProfile",
                                "Retrying profile request with refreshed OAuth2 token"
                            )
                            return fetchOAuthProfile(refreshed, allowRefreshRetry = false)
                        }
                    }
                    ProfileFetchResult(null, body.ifBlank { "HTTP $code" }, code)
                } else {
                    App.logger.writeLine(
                        "DiscordAccount::fetchOAuthProfile",
                        "GET $USER_URL succeeded ($code): ${body.take(1000)}"
                    )
                    val json = runCatching { JSONObject(body) }.getOrNull()
                    when {
                        json == null -> ProfileFetchResult(
                            null,
                            "Invalid Discord profile response: ${body.take(500)}",
                            code
                        )
                        json.optString("id").isBlank() ||
                                json.optString("username").isBlank() -> ProfileFetchResult(
                            null,
                            "Incomplete Discord profile response: ${body.take(1000)}",
                            code
                        )
                        else -> ProfileFetchResult(json, null, code)
                    }
                }
            }
        } catch (e: Exception) {
            App.logger.writeException("DiscordAccount::fetchOAuthProfile", e)
            ProfileFetchResult(null, e.message ?: "Could not reach Discord.", null)
        }
    }

    private fun loadGatewayProfile(
        token: String,
        onDone: ((User?) -> Unit)?
    ) {
        val manager = DiscordWsManager()
        val finished = AtomicBoolean(false)
        fun finish(info: JSONObject?, errorMessage: String? = null, code: Int? = null) {
            if (!finished.compareAndSet(false, true)) return
            runCatching { manager.stopRPC() }
            fetching = false
            if (info == null && errorMessage != null) {
                RpcStatus.setErrorMessage(DiscordErrors.friendly(errorMessage, code))
            }
            val id = info?.optString("id").orEmpty()
            val username = info?.optString("username").orEmpty()
            if (id.isBlank() || username.isBlank()) {
                if (info == null && errorMessage == null) {
                    RpcStatus.setErrorMessage("Could not load your Discord profile.")
                }
                App.logger.writeLine("DiscordAccount::ensureLoaded", "Failed to fetch Discord user info")
                main.post { onDone?.invoke(null) }
                notifyListeners()
                return
            }
            val avatar = info?.optString("avatar").orEmpty()
            val avatarUrl = if (avatar.isNotBlank() && avatar != "null") {
                "https://cdn.discordapp.com/avatars/$id/$avatar.png"
            } else {
                "https://cdn.discordapp.com/embed/avatars/${
                    runCatching { (id.toLong() shr 22).rem(6).toInt() }.getOrDefault(0)
                }.png"
            }
            val disc = info?.optString("discriminator").orEmpty()
                .let { if (it.isBlank() || it == "0") "" else it }
            App.userData = "$username#$disc#$avatarUrl"
            avatarCache = null
            App.logger.writeLine("DiscordAccount::ensureLoaded", "Signed in as $username")
            RpcStatus.clearErrorIfContains("Could not reach Discord")
            RpcStatus.clearErrorIfContains("Could not connect to Discord")
            RpcStatus.clearErrorIfContains("Timed out")
            main.post { onDone?.invoke(current()) }
            notifyListeners()
        }

        manager.setListener(object : DiscordWsImplementation.DiscordWsListener {
            override fun onReady(user: JSONObject?) {
            }

            override fun onPresenceUpdate() {
            }

            override fun onError(message: String, throwable: Throwable?) {
                finish(null, message.ifBlank { throwable?.message.orEmpty() })
            }

            override fun onConnectionEstablished() {
            }

            override fun onConnectionFailed() {
                finish(null, "Could not connect to Discord.")
            }

            override fun onClose(reason: String, code: Int) {
                val message = when {
                    reason.isNotBlank() && reason != "Connection to gateway closed" -> reason
                    code == 4004 -> "Discord authentication failed"
                    else -> "Discord gateway closed (code $code)"
                }
                finish(null, message, code)
            }
        })
        manager.setSession(token, App.config.data.discordSetOnlineStatus)
        main.postDelayed({
            finish(null, "Timed out while loading your Discord profile.")
        }, 12_000L)
        manager.getUserInfo { info ->
            finish(info)
        }
    }

    fun loadAvatar(url: String, size: Int = 128, onLoaded: (Bitmap?) -> Unit) {
        avatarCache?.takeIf { it.first == url }?.let { cached ->
            onLoaded(cached.second)
            return
        }
        executor.execute {
            val bitmap = try {
                val connection = (URL("$url?size=$size").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    instanceFollowRedirects = true
                }
                connection.inputStream.use { BitmapFactory.decodeStream(it) }
            } catch (e: Exception) {
                App.logger.writeException("DiscordAccount::loadAvatar", e)
                null
            }
            if (bitmap != null) avatarCache = url to bitmap
            main.post { onLoaded(bitmap) }
        }
    }
}