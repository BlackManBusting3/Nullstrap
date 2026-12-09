package com.chevstrap.rbx.utility

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.chevstrap.rbx.GameShortcutActivity
import com.chevstrap.rbx.R
import com.chevstrap.rbx.utility.GamesHistoryStore.Entry

object GameShortcuts {

    private const val MAX_DYNAMIC = 4

    fun pin(context: Context, entry: Entry): Boolean {
        val shortcut = build(context, entry)
        return try {
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        } catch (e: Exception) {
            false
        }
    }

    fun pinPlace(context: Context, placeId: Long, name: String): Boolean {
        if (placeId <= 0L) return false
        val shortcut = build(context, placeId, "", name.ifBlank { "Place $placeId" })
        return try {
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        } catch (e: Exception) {
            false
        }
    }

    /** Refreshes the dynamic shortcut list with the most recent games. */
    fun syncDynamic(context: Context) {
        try {
            val shortcuts = GamesHistoryStore.recentGames(MAX_DYNAMIC).map { build(context, it) }
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        } catch (e: Exception) {
            com.chevstrap.rbx.App.logger.writeException("GameShortcuts::syncDynamic", e)
        }
    }

    private fun build(context: Context, entry: Entry): ShortcutInfoCompat =
        build(context, entry.placeId, entry.jobId, entry.name.ifBlank { "Place ${entry.placeId}" })

    private fun build(context: Context, placeId: Long, jobId: String, label: String): ShortcutInfoCompat {
        val intent = Intent(context, GameShortcutActivity::class.java).apply {
            action = GameShortcutActivity.ACTION_LAUNCH_GAME
            putExtra(GameShortcutActivity.EXTRA_PLACE_ID, placeId)
            putExtra(GameShortcutActivity.EXTRA_JOB_ID, jobId)
            putExtra(GameShortcutActivity.EXTRA_GAME_NAME, label)
        }
        return ShortcutInfoCompat.Builder(context, "game_${placeId}_${jobId.take(12)}")
            .setShortLabel(label.take(40))
            .setLongLabel(label)
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_stat_chevstrap))
            .setIntent(intent)
            .build()
    }
}
