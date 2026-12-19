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
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

object DiscordAccount {

    data class User(val username: String, val discriminator: String, val avatarUrl: String) {
        val displayName: String get() = if (discriminator.isEmpty() || discriminator == "0") username else "$username#$discriminator"
    }

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val listeners = mutableSetOf<() -> Unit>()
    private var avatarCache: Pair<String, Bitmap>? = null
    @Volatile private var fetching = false
    @Volatile private var profileRetryAfter = 0L
    @Volatile var profileFromCache = false
        private set
    val profileLoadFailed: Boolean
        get() = current() == null && System.currentTimeMillis() < profileRetryAfter

    private const val PROFILE_RETRY_DELAY_MS = 60_000L

    val isSignedIn: Boolean get() = PrefsManager.hasDiscordSession()

    fun current(): User? {
        if (!isSignedIn) return null
        if (PrefsManager.isSdkMode()) return User("Discord app", "", "")
        if (App.userData.isBlank()) restoreProfileCache()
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
        if (PrefsManager.getToken() != token) PrefsManager.clearDiscordProfileCache()
        PrefsManager.setToken(token)
        profileRetryAfter = 0L
        profileFromCache = false
        App.userData = ""
        avatarCache = null
        RpcStatus.invalidate()
        if (token.isNotEmpty()) {
            RpcStatus.setErrorMessage(null)
        }
        notifyListeners()
    }

    fun resetCachedState() {
        profileRetryAfter = 0L
        profileFromCache = false
        App.userData = ""
        avatarCache = null
        RpcStatus.invalidate()
        notifyListeners()
    }

    fun applyGatewayProfile(profile: JSONObject) {
        if (PrefsManager.isSdkMode() || !isSignedIn) return
        if (profile.optString("id").isBlank() || profile.optString("username").isBlank()) return
        applyProfile(profile)
    }

    private fun applyProfile(profile: JSONObject): User {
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
        profileFromCache = false
        saveProfileCache(User(username, discriminator, avatarUrl))
        profileRetryAfter = 0L
        avatarCache = null
        RpcStatus.invalidate()
        notifyListeners()
        return User(username, discriminator, avatarUrl)
    }

    private fun tokenFingerprint(token: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(token.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 255) }

    private fun saveProfileCache(user: User) {
        val token = PrefsManager.getToken()
        if (token.isBlank() || user.username.isBlank() || PrefsManager.isSdkMode()) return
        runCatching {
            val json = JSONObject()
                .put("token_fingerprint", tokenFingerprint(token))
                .put("username", user.username)
                .put("discriminator", user.discriminator)
                .put("avatar_url", user.avatarUrl)
            PrefsManager.setDiscordProfileCache(json.toString())
        }.onFailure { App.logger.writeException("DiscordAccount::saveProfileCache", it as? Exception ?: Exception(it)) }
    }

    private fun restoreProfileCache() {
        val token = PrefsManager.getToken()
        if (token.isBlank()) return
        runCatching {
            val raw = PrefsManager.getDiscordProfileCache()
            if (raw.isBlank()) return
            val json = JSONObject(raw)
            if (json.optString("token_fingerprint") != tokenFingerprint(token)) return
            val username = json.optString("username").trim()
            if (username.isBlank()) return
            val discriminator = json.optString("discriminator")
            val avatarUrl = json.optString("avatar_url")
            App.userData = "$username#$discriminator#$avatarUrl"
            profileFromCache = true
            App.logger.writeLine("DiscordAccount::restoreProfileCache", "Restored saved Discord profile")
        }.onFailure { App.logger.writeException("DiscordAccount::restoreProfileCache", it as? Exception ?: Exception(it)) }
    }

    fun logout() {
        CustomWatcher.stopRpc()
        PrefsManager.clearDiscordSession()
        if (PrefsManager.isSdkMode()) {
            PrefsManager.setDiscordAuthMode(PrefsManager.AUTH_MODE_WEBVIEW)
        }
        App.userData = ""
        profileFromCache = false
        profileRetryAfter = 0L
        avatarCache = null
        RpcStatus.resetSessionState()
        notifyListeners()
    }

    fun ensureLoaded(onDone: ((User?) -> Unit)? = null, force: Boolean = false) {
        if (PrefsManager.isSdkMode()) {
            main.post { onDone?.invoke(current()) }
            return
        }
        if (!isSignedIn) {
            main.post { onDone?.invoke(null) }
            return
        }
        if (force && profileRetryAfter != 0L) {
            profileRetryAfter = 0L
            notifyListeners()
        }
        if (!force && profileLoadFailed) {
            main.post { onDone?.invoke(null) }
            return
        }
        if (!force) {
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
        val token = PrefsManager.getToken()
        if (token.isBlank()) {
            fetching = false
            profileRetryAfter = System.currentTimeMillis() + PROFILE_RETRY_DELAY_MS
            main.post { onDone?.invoke(null) }
            notifyListeners()
            return
        }
        loadGatewayProfile(token, onDone)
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
            if (PrefsManager.isSdkMode() || PrefsManager.getToken() != token) {
                main.post { onDone?.invoke(current()) }
                notifyListeners()
                return
            }
            if (info == null && errorMessage != null) {
                App.logger.writeLine("DiscordAccount::gateway", "Profile fetch failed: $errorMessage (code=${code ?: "none"})")
                if (code == 4004) RpcStatus.setErrorMessage(DiscordErrors.friendly(errorMessage, code))
            }
            val id = info?.optString("id").orEmpty()
            val username = info?.optString("username").orEmpty()
            if (id.isBlank() || username.isBlank()) {
                profileRetryAfter = System.currentTimeMillis() + PROFILE_RETRY_DELAY_MS
                if (info == null && errorMessage == null) {
                    RpcStatus.setErrorMessage("Could not load your Discord profile.")
                }
                App.logger.writeLine("DiscordAccount::ensureLoaded", "Failed to fetch Discord user info")
                main.post { onDone?.invoke(null) }
                notifyListeners()
                return
            }
            val user = applyProfile(info)
            profileRetryAfter = 0L
            App.logger.writeLine("DiscordAccount::ensureLoaded", "Signed in as ${user.username}")
            RpcStatus.clearErrorIfContains("Could not reach Discord")
            RpcStatus.clearErrorIfContains("Could not connect to Discord")
            RpcStatus.clearErrorIfContains("Timed out")
            main.post { onDone?.invoke(user) }
            notifyListeners()
        }

        manager.setListener(object : DiscordWsImplementation.DiscordWsListener {
            override fun onDiagnostic(message: String) {
                App.logger.writeLine("DiscordAccount::gateway", message)
            }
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
        }, 30_000L)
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
