package com.chevstrap.rbx.utility.playtime

import com.chevstrap.rbx.App
import com.chevstrap.rbx.integrations.ExperienceSessionBus
import com.chevstrap.rbx.models.entities.ActivityData
import java.util.concurrent.ConcurrentHashMap
import android.os.Handler
import android.os.Looper

/**
 * Turns watcher session events into persisted playtime rows. Sessions are keyed by place+job so a
 * reserved server merge (which reuses a session) does not produce duplicates.
 */
object PlaytimeRecorder : ExperienceSessionBus.Listener {

    private data class ActiveSession(
        val key: String,
        val placeId: Long,
        val universeId: Long,
        val name: String,
        val creator: String,
        val startedAt: Long,
        val data: ActivityData
    )

    private val active = ConcurrentHashMap<String, ActiveSession>()
    private val handler = Handler(Looper.getMainLooper())
    private val checkpoint = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            active.values.forEach { persist(it, now) }
            if (active.isNotEmpty()) handler.postDelayed(this, 60_000L)
        }
    }
    @Volatile
    private var installed = false

    fun install() {
        if (installed) return
        installed = true
        ExperienceSessionBus.addListener(this)
    }

    private fun keyOf(data: ActivityData): String =
        "${data.placeId}:${data.jobId.orEmpty()}"

    override fun onSessionStarted(data: ActivityData) {
        if (!App.config.data.playtimeTrackingEnabled) return
        if (data.placeId == 0L) return
        val details = data.universeDetails?.data
        active[keyOf(data)] = ActiveSession(
            key = keyOf(data),
            placeId = data.placeId,
            universeId = data.universeId,
            name = details?.name.orEmpty(),
            creator = details?.creator?.name.orEmpty(),
            startedAt = data.timeJoined?.time ?: System.currentTimeMillis(),
            data = data
        )
        handler.removeCallbacks(checkpoint)
        handler.postDelayed(checkpoint, 60_000L)
    }

    override fun onSessionEnded(data: ActivityData, reason: ExperienceSessionBus.EndReason) {
        val key = keyOf(data)
        val session = active.remove(key) ?: return
        val end = data.timeLeft?.time ?: System.currentTimeMillis()
        val endedAt = maxOf(end, session.startedAt)
        if (endedAt - session.startedAt < MIN_SESSION_MILLIS) return

        persist(session, endedAt)
        if (active.isEmpty()) handler.removeCallbacks(checkpoint)
    }

    private fun persist(session: ActiveSession, endedAt: Long) {
        if (endedAt - session.startedAt < MIN_SESSION_MILLIS) return
        val data = session.data
        val details = data.universeDetails?.data
        PlaytimeStore.record(
            PlaySession(
                placeId = session.placeId,
                universeId = data.universeId.takeIf { it != 0L } ?: session.universeId,
                name = details?.name?.takeIf { it.isNotBlank() } ?: session.name,
                creator = details?.creator?.name?.takeIf { it.isNotBlank() } ?: session.creator,
                startedAt = session.startedAt,
                endedAt = endedAt
            )
        )
    }

    private const val MIN_SESSION_MILLIS = 10_000L
}
