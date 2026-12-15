package com.chevstrap.rbx

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.chevstrap.rbx.models.entities.ActivityData
import com.chevstrap.rbx.utility.FlagTweaks

/**
 * Entry point for pinned home-screen game shortcuts. Starts the watcher (so RPC/FFlags context is
 * active) and then opens the requested experience through the normal Roblox deeplink.
 */
class GameShortcutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val placeId = intent?.getLongExtra(EXTRA_PLACE_ID, 0L) ?: 0L
            val jobId = intent?.getStringExtra(EXTRA_JOB_ID).orEmpty()

            if (placeId != 0L) {
                if (CustomWatcher.isWatchingEnabled()) {
                    WatcherService.start(applicationContext)
                }
                reapplyFastFlags()
                val data = ActivityData("")
                data.placeId = placeId
                data.jobId = jobId
                data.rejoinServer(this)
            }
        } catch (e: Exception) {
            App.logger.writeException("GameShortcutActivity::onCreate", e)
        } finally {
            finish()
        }
    }

    /**
     * Best-effort: rewrite the active FFlag file before launching so a pinned shortcut uses the
     * same flags as a normal launch. Runs off the main thread and silently skips when no
     * Root/Shizuku privilege is available.
     */
    private fun reapplyFastFlags() {
        val tweaks = FlagTweaks.currentTweaks()
        val customFlags = App.config.data.flagTweakFlags
        if (tweaks.selectedCount == 0 && customFlags.isEmpty()) return

        Thread {
            try {
                if (FlagTweaks.refreshMode() == FlagTweaks.Mode.NONE) return@Thread
                val result = FlagTweaks.apply(tweaks, customFlags)
                if (!result.success) {
                    App.logger.writeLine(
                        "GameShortcutActivity",
                        "Could not reapply FastFlags: ${result.output}"
                    )
                }
            } catch (e: Exception) {
                App.logger.writeException("GameShortcutActivity::reapplyFastFlags", e)
            }
        }.start()
    }

    companion object {
        const val ACTION_LAUNCH_GAME = "com.chevstrap.rbx.action.LAUNCH_GAME"
        const val EXTRA_PLACE_ID = "place_id"
        const val EXTRA_JOB_ID = "job_id"
        const val EXTRA_GAME_NAME = "game_name"
    }
}
