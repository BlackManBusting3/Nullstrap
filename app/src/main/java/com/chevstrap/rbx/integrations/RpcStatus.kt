package com.chevstrap.rbx.integrations

import android.os.Handler
import android.os.Looper
import chevstrap.gateway.DiscordWsImplementation
import chevstrap.gateway.DiscordWsManager
import chevstrap.preference.PrefsManager
import com.chevstrap.rbx.App
import com.chevstrap.rbx.utility.DiscordErrors
import com.chevstrap.rbx.utility.DiscordOAuth
import org.json.JSONObject
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

object RpcStatus {

    enum class State { DISABLED, SIGNED_OUT, IDLE, CHECKING, CONNECTING, CONNECTED, FAILED }

    @Volatile
    var live: State? = null
        private set

    @Volatile
    var probed: State? = null
        private set

    @Volatile
    var lastError: String? = null
        private set

    val scopeWarning: String?
        get() = if (
            PrefsManager.hasDiscordSession() &&
            PrefsManager.isOAuth2Mode()
        ) {
            DiscordErrors.rpcScopeWarning(PrefsManager.getOAuthScopes())
        } else {
            null
        }

    val displayError: String?
        get() = listOfNotNull(
            scopeWarning,
            lastError?.takeIf { it.isNotBlank() }
        ).distinct().takeIf { it.isNotEmpty() }?.joinToString("\n\n")

    private const val PROBE_CACHE_MS = 5 * 60_000L

    @Volatile
    private var probedAt = 0L

    private val listeners = CopyOnWriteArrayList<() -> Unit>()
    private val main = Handler(Looper.getMainLooper())
    private val probing = AtomicBoolean(false)
    private val resolverExecutor = Executors.newSingleThreadExecutor()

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
        val normalized = message?.trim()?.takeIf { it.isNotEmpty() }
        if (lastError == normalized) return
        lastError = normalized
        notifyListeners()
    }

    fun reportFailure(rawMessage: String?, httpCode: Int? = null) {
        lastError = DiscordErrors.friendly(rawMessage, httpCode)
        live = State.FAILED
        notifyListeners()
    }

    fun clearErrorIfContains(fragment: String) {
        val current = lastError ?: return
        if (current.contains(fragment, ignoreCase = true)) {
            setErrorMessage(null)
        }
    }

    fun addListener(listener: () -> Unit) { listeners += listener }

    fun removeListener(listener: () -> Unit) { listeners -= listener }

    fun setLive(state: State?) {
        live = state
        if (state == State.CONNECTED) {
            lastError = null
        }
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
        val fresh = probed == State.CONNECTED && System.currentTimeMillis() - probedAt < PROBE_CACHE_MS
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
            }
            runCatching { manager.stopRPC() }
            notifyListeners()
        }

        manager.setListener(object : DiscordWsImplementation.DiscordWsListener {
            override fun onReady(user: JSONObject?) {
            }

            override fun onPresenceUpdate() {
            }

            override fun onError(message: String, throwable: Throwable?) {
                if (finished.get()) return
                RpcStatus.setErrorMessage(
                    DiscordErrors.friendly(
                        message.ifBlank { throwable?.message.orEmpty() }
                    )
                )
                finish(State.FAILED)
            }

            override fun onConnectionEstablished() {
            }

            override fun onConnectionFailed() {
                if (finished.get()) return
                if (RpcStatus.lastError == null) {
                    RpcStatus.setErrorMessage(
                        "Could not connect to Discord. Check your connection and try again."
                    )
                }
                finish(State.FAILED)
            }

            override fun onClose(reason: String, code: Int) {
                if (finished.get()) return
                val message = when {
                    reason.isNotBlank() &&
                            reason != "Connection to gateway closed" &&
                            reason != "Discord requested reconnect" -> reason
                    code == 4004 -> "Discord authentication failed (gateway close 4004)"
                    else -> "Discord gateway closed (code $code)"
                }
                RpcStatus.setErrorMessage(DiscordErrors.friendly(message, code))
                finish(State.FAILED)
            }
        })

        main.postDelayed({
            if (!finished.get()) {
                if (RpcStatus.lastError == null) {
                    RpcStatus.setErrorMessage(
                        "Discord did not respond. Check your connection and try again."
                    )
                }
                finish(State.FAILED)
            }
        }, 12_000L)

        resolverExecutor.execute {
            val token = try {
                DiscordOAuth.ensureValidDiscordTokenSync()
            } catch (e: Exception) {
                App.logger.writeException("RpcStatus::probe", e)
                RpcStatus.setErrorMessage(
                    DiscordErrors.friendly(e.message ?: "Could not refresh Discord session.")
                )
                ""
            }
            if (finished.get()) return@execute
            if (token.isBlank()) {
                finish(State.FAILED)
                return@execute
            }
            manager.setSession(token, App.config.data.discordSetOnlineStatus)
            manager.getUserInfo { user ->
                finish(if (user != null) State.CONNECTED else State.FAILED)
            }
        }
    }

    private fun notifyListeners() {
        main.post { listeners.forEach { runCatching { it() } } }
    }
}
