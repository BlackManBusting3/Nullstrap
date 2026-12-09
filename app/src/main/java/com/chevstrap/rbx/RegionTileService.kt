package com.chevstrap.rbx

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import com.chevstrap.rbx.utility.GamesHistoryStore

/**
 * Quick Settings tile that joina the most recent experience (region-hop / rejoin shortcut).
 */
@RequiresApi(Build.VERSION_CODES.N)
class RegionTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val region = App.config.data.preferredRegion
        tile.label = if (region.isBlank() || region == "auto") "Rejoin" else "Hop: $region"
        tile.state = Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        try {
            val last = GamesHistoryStore.read(1).firstOrNull() ?: return
            val intent = Intent(this, GameShortcutActivity::class.java).apply {
                action = GameShortcutActivity.ACTION_LAUNCH_GAME
                putExtra(GameShortcutActivity.EXTRA_PLACE_ID, last.placeId)
                putExtra(GameShortcutActivity.EXTRA_JOB_ID, last.jobId)
                putExtra(GameShortcutActivity.EXTRA_GAME_NAME, last.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(
                    android.app.PendingIntent.getActivity(
                        this,
                        0,
                        intent,
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        } catch (e: Exception) {
            App.logger.writeException("RegionTileService::onClick", e)
        }
    }
}
