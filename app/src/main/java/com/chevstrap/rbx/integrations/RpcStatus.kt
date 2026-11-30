package com.chevstrap.rbx.integrations

import android.os.Handler
import android.os.Looper
import chevstrap.gateway.DiscordWsManager
import chevstrap.preference.PrefsManager
import com.chevstrap.rbx.App
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

object RpcStatus {

    enum class State { DISABLED, SIGNED_OUT, IDLE, CHECKING, CONNECTING, CONNECTED, FAILED }

    @Volatile
    var live: State? = null
        private set

    @Volatile
    var probed: State? = null
        private set

    private const val PROBE_CACHE_MS = 5 * 60_000L

    @Volatile
    private var probedAt = 0L

    private val listeners = CopyOnWriteArrayList<() -> Unit>()
    private val main = Handler(Looper.getMainLooper())
    private val probing = AtomicBoolean(false)

    fun invalidate() {
        probed = null
        probedAt = 0L
    }

    fun addListener(listener: () -> Unit) { listeners += listener }

    fun removeListener(listener: () -> Unit) { listeners -= listener }

    fun setLive(state: State?) {
        live = state
        notifyListeners()
    }

    fun current(): State {
        if (!App.config.data.showGameActivity) return State.DISABLED
        if (PrefsManager.getToken().isEmpty()) return State.SIGNED_OUT
        live?.let { if (it != State.IDLE) return it }
        return probed ?: State.IDLE
    }

    fun probe(force: Boolean = false) {
        if (!App.config.data.showGameActivity || PrefsManager.getToken().isEmpty()) {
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