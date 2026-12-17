package com.chevstrap.rbx.utility

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.models.entities.ActivityData

object RegionMatchmaking {
    /** Applies the preference only to public joins, never to explicit server rejoins. */
    fun joinPublic(context: Context, placeId: Long, onComplete: () -> Unit = {}) {
        val app = context.applicationContext
        val region = App.config.data.preferredRegion.trim()
        if (region.isEmpty() || region.equals("auto", ignoreCase = true)) {
            launch(app, placeId, "")
            onComplete()
            return
        }
        Toast.makeText(app, app.getString(R.string.region_finding, region), Toast.LENGTH_SHORT).show()
        Thread {
            val servers = RoValraApi.fetchServersInRegion(placeId, region)
            Handler(Looper.getMainLooper()).post {
                when {
                    servers == null -> Toast.makeText(app, R.string.region_lookup_failed, Toast.LENGTH_LONG).show()
                    servers.isEmpty() -> Toast.makeText(app, app.getString(R.string.region_no_servers, region), Toast.LENGTH_LONG).show()
                    else -> launch(app, placeId, servers.random())
                }
                onComplete()
            }
        }.start()
    }

    private fun launch(context: Context, placeId: Long, jobId: String) {
        try {
            ActivityData("").apply { this.placeId = placeId; this.jobId = jobId }.rejoinServer(context)
        } catch (e: Exception) {
            App.logger.writeException("RegionMatchmaking::launch", e)
            Toast.makeText(context, R.string.region_launch_failed, Toast.LENGTH_LONG).show()
        }
    }
}
