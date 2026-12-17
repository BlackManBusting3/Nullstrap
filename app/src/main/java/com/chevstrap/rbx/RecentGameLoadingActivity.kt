package com.chevstrap.rbx

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.chevstrap.rbx.models.entities.ActivityData
import com.chevstrap.rbx.utility.GamesHistoryStore
import com.chevstrap.rbx.utility.RoValraApi

/** Resolves an optional region, then launches Roblox without an artificial delay. */
class RecentGameLoadingActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var completed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val place = intent.getLongExtra(EXTRA_PLACE, 0L)
        if (place <= 0) { finish(); return }
        val job = intent.getStringExtra(EXTRA_JOB).orEmpty()
        val region = App.config.data.preferredRegion.trim()
        if (job.isNotBlank() || region.isBlank() || region.equals("auto", true)) {
            launch(place, job, "")
            return
        }
        handler.postDelayed({ failLookup() }, 6000L)
        Thread {
            val selected = RoValraApi.fetchRegionalServers(place, region)?.randomOrNull()
            handler.post {
                if (completed || isFinishing || isDestroyed) return@post
                if (selected == null) failLookup() else launch(place, selected.id, selected.location.ifBlank { region })
            }
        }.start()
    }

    private fun failLookup() {
        if (completed) return
        completed = true
        Toast.makeText(this, R.string.region_lookup_failed, Toast.LENGTH_LONG).show()
        finish()
    }

    private fun launch(place: Long, job: String, location: String) {
        if (completed) return
        completed = true
        val overlayAvailable = Settings.canDrawOverlays(this) && RecentGameOverlayService.hasUsageAccess(this)
        if (overlayAvailable) {
            try {
                ContextCompat.startForegroundService(this, Intent(this, RecentGameOverlayService::class.java).apply {
                    putExtra(EXTRA_NAME, intent.getStringExtra(EXTRA_NAME))
                    putExtra(EXTRA_CREATOR, intent.getStringExtra(EXTRA_CREATOR))
                    putExtra(EXTRA_IMAGE, intent.getStringExtra(EXTRA_IMAGE))
                    putExtra(EXTRA_UNIVERSE, intent.getLongExtra(EXTRA_UNIVERSE, 0L))
                    putExtra(EXTRA_PLACE, place)
                    putExtra("location", location)
                    putExtra("package", com.chevstrap.rbx.appDirectories.RobloxClientData().executablePackage)
                    putExtra("launch_time", System.currentTimeMillis())
                })
            } catch (e: Exception) {
                App.logger.writeException("RecentGameLoadingActivity::overlay", e)
            }
        } else {
            Toast.makeText(this, "Enable display over other apps and Usage access to show the loading overlay.", Toast.LENGTH_LONG).show()
        }
        try {
            ActivityData("").apply { placeId = place; jobId = job }.rejoinServer(this)
        } catch (e: Exception) {
            stopService(Intent(this, RecentGameOverlayService::class.java))
            App.logger.writeException("RecentGameLoadingActivity::launch", e)
            Toast.makeText(this, R.string.region_launch_failed, Toast.LENGTH_LONG).show()
        }
        finish()
    }

    override fun onDestroy() { handler.removeCallbacksAndMessages(null); super.onDestroy() }

    companion object {
        const val EXTRA_PLACE = "place"
        const val EXTRA_JOB = "job"
        const val EXTRA_NAME = "name"
        const val EXTRA_CREATOR = "creator"
        const val EXTRA_IMAGE = "image"
        const val EXTRA_UNIVERSE = "universe"
        fun start(context: Context, entry: GamesHistoryStore.Entry) {
            context.startActivity(Intent(context, RecentGameLoadingActivity::class.java).apply {
                putExtra(EXTRA_PLACE, entry.placeId); putExtra(EXTRA_JOB, entry.jobId)
                putExtra(EXTRA_NAME, entry.name); putExtra(EXTRA_CREATOR, entry.creator); putExtra(EXTRA_IMAGE, entry.thumbnailUrl)
                putExtra(EXTRA_UNIVERSE, entry.universeId)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }
}
