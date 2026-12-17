package com.chevstrap.rbx.utility

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.chevstrap.rbx.GameShortcutActivity
import com.chevstrap.rbx.R
import com.chevstrap.rbx.utility.GamesHistoryStore.Entry
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import java.net.HttpURLConnection
import java.net.URL

object GameShortcuts {

    private const val MAX_DYNAMIC = 4

    fun pinAsync(context: Context, entry: Entry, callback: (Boolean) -> Unit) {
        val app = context.applicationContext
        Thread {
            val result = try { ShortcutManagerCompat.requestPinShortcut(app, build(app, entry), null) } catch (_: Exception) { false }
            Handler(Looper.getMainLooper()).post { callback(result) }
        }.start()
    }

    fun pinPlaceAsync(context: Context, placeId: Long, name: String, callback: (Boolean) -> Unit) {
        if (placeId <= 0L) { callback(false); return }
        val app = context.applicationContext
        Thread {
            val result = try {
                val entry = GamesHistoryStore.read().firstOrNull { it.placeId == placeId }
                val icon = iconFor(placeId, entry?.universeId ?: 0L, entry?.thumbnailUrl.orEmpty()) ?: IconCompat.createWithResource(app, R.drawable.ic_stat_chevstrap)
                val shortcut = build(app, placeId, "", name.ifBlank { "Place $placeId" }, icon)
                ShortcutManagerCompat.requestPinShortcut(app, shortcut, null)
            } catch (_: Exception) { false }
            Handler(Looper.getMainLooper()).post { callback(result) }
        }.start()
    }

    /** Refreshes the dynamic shortcut list with the most recent games. */
    fun syncDynamic(context: Context) {
        val app = context.applicationContext
        Thread {
            try {
                val shortcuts = GamesHistoryStore.recentGames(MAX_DYNAMIC).map { build(app, it) }
                ShortcutManagerCompat.setDynamicShortcuts(app, shortcuts)
            } catch (e: Exception) {
                com.chevstrap.rbx.App.logger.writeException("GameShortcuts::syncDynamic", e)
            }
        }.start()
    }

    private fun build(context: Context, entry: Entry): ShortcutInfoCompat =
        build(context, entry.placeId, entry.jobId, entry.name.ifBlank { "Place ${entry.placeId}" }, iconFor(entry) ?: IconCompat.createWithResource(context, R.drawable.ic_stat_chevstrap))

    private fun iconFor(entry: Entry): IconCompat? {
        return iconFor(entry.placeId, entry.universeId, entry.thumbnailUrl)
    }

    private fun iconFor(placeId: Long, knownUniverse: Long, thumbnailUrl: String): IconCompat? {
        val imageUrl = runCatching {
            val universe = knownUniverse.takeIf { it > 0 } ?: (HTTPFetcher.getJson("https://apis.roblox.com/universes/v1/places/$placeId/universe") as? org.json.JSONObject)?.optLong("universeId") ?: 0L
            if (universe <= 0) return@runCatching null
            val response = HTTPFetcher.getJson("https://thumbnails.roblox.com/v1/games/icons?universeIds=$universe&size=150x150&format=Png&isCircular=false") as? org.json.JSONObject
            response?.optJSONArray("data")?.optJSONObject(0)?.optString("imageUrl")
        }.getOrNull()?.takeIf { it.startsWith("https://") } ?: thumbnailUrl.takeIf { it.startsWith("https://") }
        if (imageUrl.isNullOrBlank() || !imageUrl.startsWith("https://")) return null
        return try {
            val connection = URL(imageUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            try {
                val bytes = connection.inputStream.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        if (output.size() + count > 2_000_000) return null
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 256 || bounds.outHeight / sample > 256) sample *= 2
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })?.let { IconCompat.createWithBitmap(it) }
            } finally { connection.disconnect() }
        } catch (_: Exception) { null }
    }

    private fun build(context: Context, placeId: Long, jobId: String, label: String, icon: IconCompat = IconCompat.createWithResource(context, R.drawable.ic_stat_chevstrap)): ShortcutInfoCompat {
        val intent = Intent(context, GameShortcutActivity::class.java).apply {
            action = GameShortcutActivity.ACTION_LAUNCH_GAME
            putExtra(GameShortcutActivity.EXTRA_PLACE_ID, placeId)
            putExtra(GameShortcutActivity.EXTRA_JOB_ID, jobId)
            putExtra(GameShortcutActivity.EXTRA_GAME_NAME, label)
        }
        return ShortcutInfoCompat.Builder(context, "game_${placeId}_${jobId.take(12)}")
            .setShortLabel(label.take(40))
            .setLongLabel(label)
            .setIcon(icon)
            .setIntent(intent)
            .build()
    }
}
