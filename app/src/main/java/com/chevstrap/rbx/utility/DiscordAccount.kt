package com.chevstrap.rbx.utility

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import chevstrap.gateway.DiscordWsManager
import chevstrap.preference.PrefsManager
import com.chevstrap.rbx.App
import com.chevstrap.rbx.integrations.RpcStatus
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object DiscordAccount {

    data class User(val username: String, val discriminator: String, val avatarUrl: String) {
        val displayName: String get() = if (discriminator.isEmpty() || discriminator == "0") username else "$username#$discriminator"
    }

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val listeners = mutableSetOf<() -> Unit>()
    private var avatarCache: Pair<String, Bitmap>? = null
    @Volatile private var fetching = false

    val isSignedIn: Boolean get() = PrefsManager.getToken().isNotEmpty()

    val isSessionExpired: Boolean get() {
        if (!isSignedIn) return false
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
        PrefsManager.setToken(token)
        if (token.isEmpty()) {
            PrefsManager.setOAuthRefreshToken("")
            PrefsManager.setOAuthTokenExpiresAt(0L)
        }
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
        PrefsManager.clearOAuthSession()
        App.userData = ""
        avatarCache = null
        RpcStatus.invalidate()
        notifyListeners()
    }

    fun ensureLoaded(onDone: ((User?) -> Unit)? = null) {
        if (!isSignedIn) {
            main.post { onDone?.invoke(null) }
            return
        }
        current()?.let { user ->
            main.post { onDone?.invoke(user) }
            return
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
        val manager = DiscordWsManager()
        manager.setSession(PrefsManager.getToken(), App.config.data.discordSetOnlineStatus)
        manager.getUserInfo { info ->
            fetching = false
            val id = info?.optString("id").orEmpty()
            val username = info?.optString("username").orEmpty()
            if (id.isBlank() || username.isBlank()) {
                App.logger.writeLine("DiscordAccount::ensureLoaded", "Failed to fetch Discord user info")
                main.post { onDone?.invoke(null) }
                notifyListeners()
                return@getUserInfo
            }
            val avatar = info?.optString("avatar").orEmpty()
            val avatarUrl = if (avatar.isNotBlank() && avatar != "null") "https://cdn.discordapp.com/avatars/$id/$avatar.png" else "https://cdn.discordapp.com/embed/avatars/${runCatching { (id.toLong() shr 22).rem(6).toInt() }.getOrDefault(0)}.png"
            val disc = info?.optString("discriminator").orEmpty().let { if (it.isBlank() || it == "0") "" else it }
            App.userData = "$username#$disc#$avatarUrl"
            App.logger.writeLine("DiscordAccount::ensureLoaded", "Signed in as $username")
            main.post { onDone?.invoke(current()) }
            notifyListeners()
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