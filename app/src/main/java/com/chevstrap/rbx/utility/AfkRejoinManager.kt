package com.chevstrap.rbx.utility

import com.chevstrap.rbx.App
import com.chevstrap.rbx.integrations.ExperienceSessionBus
import com.chevstrap.rbx.models.entities.ActivityData

/**
 * Watches for idle disconnects and asks [AfkRejoinService] to relaunch the most recent experience.
 * Cooldown and retry limits live in the service; this object only decides when a rejoin is wanted.
 */
object AfkRejoinManager : ExperienceSessionBus.Listener {

    private data class LastExperience(
        val placeId: Long,
        val jobId: String,
        val universeId: Long,
        val name: String,
        val disconnectedAt: Long
    )

    @Volatile
    private var lastExperience: LastExperience? = null
    @Volatile
    private var installed = false

    fun install() {
        if (installed) return
        installed = true
        ExperienceSessionBus.addListener(this)
    }

    override fun onSessionStarted(data: ActivityData) {
        AfkRejoinService.stop(App.appContext)
    }

    override fun onSessionEnded(data: ActivityData, reason: ExperienceSessionBus.EndReason) {
        if (!App.config.data.afkAutoRejoinEnabled) return
        // Only react to mid-session disconnects; a normal Roblox close is intentional.
        if (reason != ExperienceSessionBus.EndReason.DISCONNECT) return
        if (data.placeId == 0L) return

        val previous = lastExperience
        val entry = LastExperience(
            placeId = data.placeId,
            jobId = data.jobId.orEmpty(),
            universeId = data.universeId,
            name = data.universeDetails?.data?.name.orEmpty(),
            disconnectedAt = System.currentTimeMillis()
        )
        lastExperience = entry

        val active = AfkRejoinService.isRunning()
        if (active) {
            // Service already owns retry scheduling; restart it with the newest server details.
            AfkRejoinService.stop(App.appContext)
        }

        if (previous != null && previous.placeId == entry.placeId && previous.jobId == entry.jobId) {
            // Same target repeatedly; let the service enforce its cooldown/retry budget.
        }

        AfkRejoinService.start(
            context = App.appContext,
            placeId = entry.placeId,
            jobId = entry.jobId,
            name = entry.name
        )
    }
}
