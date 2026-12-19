package com.chevstrap.rbx.integrations

import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import chevstrap.gateway.DiscordWsManager
import chevstrap.preference.PrefsManager
import com.chevstrap.rbx.App
import com.chevstrap.rbx.utility.DiscordErrors
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

object RpcStatus {
    enum class State { DISABLED, SIGNED_OUT, IDLE, CHECKING, CONNECTING, CONNECTED, FAILED }

    @Volatile var live: State? = null
        private set
    @Volatile var probed: State? = null
        private set
    @Volatile var lastError: String? = null
        private set

    private const val PROBE_CACHE_MS = 5 * 60_000L
    private const val SDK_REQUIRED_MESSAGE =
        "Install and sign in to the Discord app to use Rich Presence."

    @Volatile private var probedAt = 0L
    private val listeners = CopyOnWriteArrayList<() -> Unit>()
    private val main = Handler(Looper.getMainLooper())
    private val probing = AtomicBoolean(false)

    val displayError: String? get() = lastError

    fun invalidate() {
        probed = null
        probedAt = 0L
    }

    fun resetSessionState() {
        live = null
        probed = null
        probedAt = 0L
        lastError = null
        notifyListeners()
    }

    fun setErrorMessage(message: String?) {
        lastError = message?.trim()?.takeIf { it.isNotEmpty() }
        notifyListeners()
    }

    fun reportFailure(rawMessage: String?, httpCode: Int? = null) {
        lastError = DiscordErrors.friendly(rawMessage, httpCode)
        live = State.FAILED
        notifyListeners()
    }

    fun clearErrorIfContains(fragment: String) {
        if (lastError?.contains(fragment, ignoreCase = true) == true) setErrorMessage(null)
    }

    fun addListener(listener: () -> Unit) { listeners += listener }

    fun removeListener(listener: () -> Unit) { listeners -= listener }

    fun setLive(state: State?) {
        live = state
        if (state == State.CONNECTED) lastError = null
        notifyListeners()
    }

    fun current(): State {
        if (!App.config.data.showGameActivity) return State.DISABLED
        if (!PrefsManager.hasDiscordSession()) return State.SIGNED_OUT
        live?.let { if (it != State.IDLE) return it }
        return probed ?: State.IDLE
    }

    fun probe(force: Boolean = false) {
        if (!App.config.data.showGameActivity || !PrefsManager.hasDiscordSession()) {
            notifyListeners()
            return
        }
        if (PrefsManager.isSdkMode()) {
            val installed = try {
                App.appContext?.packageManager?.getPackageInfo("com.discord", 0) != null
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
            probed = if (installed) State.IDLE else State.FAILED
            if (!installed) {
                lastError = SDK_REQUIRED_MESSAGE
            } else if (lastError == SDK_REQUIRED_MESSAGE) {
                lastError = null
            }
            notifyListeners()
            return
        }
        val fresh = probed == State.CONNECTED &&
            System.currentTimeMillis() - probedAt < PROBE_CACHE_MS
        if (live == State.CONNECTED || (fresh && !force)) {
            notifyListeners()
            return
        }
        if (!probing.compareAndSet(false, true)) return

        probed = State.CHECKING
        notifyListeners()

        val manager = DiscordWsManager()
        val finished = AtomicBoolean(false)

        fun finish(state: State) {
            if (!finished.compareAndSet(false, true)) return
            probed = state
            probedAt = System.currentTimeMillis()
            probing.set(false)
            if (state == State.CONNECTED) {
                lastError = null
            } else if (lastError == null) {
                lastError = "Could not connect to Discord."
            }
            runCatching { manager.stopRPC() }
            notifyListeners()
        }

        manager.setSession(PrefsManager.getToken(), App.config.data.discordSetOnlineStatus)
        manager.getUserInfo { user -> finish(if (user != null) State.CONNECTED else State.FAILED) }
        main.postDelayed({ finish(State.FAILED) }, 12_000L)
    }

    private fun notifyListeners() {
        main.post { listeners.forEach { runCatching { it() } } }
    }
}
