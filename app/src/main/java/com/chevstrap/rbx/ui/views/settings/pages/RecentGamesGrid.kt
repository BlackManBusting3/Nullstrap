package com.chevstrap.rbx.ui.views.settings.pages

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.text.format.DateUtils
import android.util.LruCache
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.graphics.toColorInt
import com.chevstrap.rbx.App
import com.chevstrap.rbx.CustomWatcher
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.utility.GameShortcuts
import com.chevstrap.rbx.utility.GamesHistoryStore
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** Shared game tiles for the launcher and the full history screen. */
object RecentGamesGrid {
    private val loader = Executors.newFixedThreadPool(3)
    private val main = Handler(Looper.getMainLooper())
    private val cache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun create(context: Context, entries: List<GamesHistoryStore.Entry>, dense: Boolean): View {
        val density = context.resources.displayMetrics.density
        fun px(dp: Float) = (dp * density + 0.5f).toInt()
        val availableDp = context.resources.configuration.screenWidthDp.coerceAtLeast(240) - 48
        val columns = (availableDp / if (dense) 90 else 115).coerceIn(if (dense) 3 else 2, if (dense) 6 else 4)
        val activeKey = runCatching {
            CustomWatcher.getInstance().activityWatcher?.let { watcher ->
                if (watcher.isInExperience) watcher.data?.let(GamesHistoryStore::keyOf) else null
            }
        }.getOrNull()

        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            entries.chunked(columns).forEach { line ->
                val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                line.forEach { entry ->
                    row.addView(tile(context, entry, entry.key == activeKey, dense),
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                            setMargins(px(4f), px(6f), px(4f), px(6f))
                        })
                }
                repeat(columns - line.size) {
                    row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f).apply {
                        setMargins(px(4f), 0, px(4f), 0)
                    })
                }
                addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
        }
    }

    private fun tile(context: Context, entry: GamesHistoryStore.Entry, active: Boolean, dense: Boolean): View {
        fun px(dp: Float) = LauncherSampleUi.px(context, dp)
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            isFocusable = true
            contentDescription = "${entry.name.ifBlank { "Place ${entry.placeId}" }}, ${sessionText(entry, active)}, ${lastPlayed(entry)}. Tap to rejoin; hold to pin."
            setOnClickListener {
                try { entry.rejoin(context) } catch (e: Exception) {
                    App.logger.writeException("RecentGamesGrid::rejoin", e)
                    Toast.makeText(context, "Could not rejoin game", Toast.LENGTH_SHORT).show()
                }
            }
            setOnLongClickListener {
                val pinned = GameShortcuts.pin(context, entry)
                Toast.makeText(context, if (pinned) "Shortcut requested" else "Could not pin shortcut", Toast.LENGTH_SHORT).show()
                true
            }
            val image = SquareImage(context).apply {
                setImageResource(R.drawable.lucide_gamepad_2)
                imageTintList = ColorStateList.valueOf(FluentTheme.SUBTLE.toColorInt())
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                background = LauncherSampleUi.rounded(context, FluentTheme.SURFACE_2, FluentTheme.CARD_RADIUS, FluentTheme.BORDER)
                clipToOutline = true
            }
            addView(image, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            loadThumbnail(entry.thumbnailUrl, image)
            addView(LauncherSampleUi.label(context, entry.name.ifBlank { "Place ${entry.placeId}" }, if (dense) 12f else 13f, FluentTheme.TEXT, true).apply {
                maxLines = 2
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(6f) })
            addView(LauncherSampleUi.label(context, sessionText(entry, active), if (dense) 10f else 11f, FluentTheme.MUTED).apply { maxLines = 2 },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(3f) })
            addView(LauncherSampleUi.label(context, lastPlayed(entry), if (dense) 10f else 11f, FluentTheme.SUBTLE).apply { maxLines = 2 },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(2f) })
        }
    }

    private fun sessionText(entry: GamesHistoryStore.Entry, active: Boolean): String {
        if (entry.timeJoined <= 0) return "Playtime unavailable"
        val end = if (active) System.currentTimeMillis() else entry.timeLeft
        if (end < entry.timeJoined) return "Playtime unavailable"
        val minutes = (end - entry.timeJoined) / 60_000L
        return if (minutes < 1) "<1 min${if (active) " · playing" else " last session"}"
        else "$minutes min${if (active) " · playing" else " last session"}"
    }

    private fun lastPlayed(entry: GamesHistoryStore.Entry): String {
        if (entry.timeJoined <= 0) return "Last played unknown"
        val ago = DateUtils.getRelativeTimeSpanString(entry.timeJoined, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
        return "Played $ago"
    }

    private fun loadThumbnail(url: String, target: ImageView) {
        if (url.isBlank()) return
        target.tag = url
        cache.get(url)?.let { target.setImageBitmap(it); target.imageTintList = null; target.scaleType = ImageView.ScaleType.CENTER_CROP; return }
        loader.execute {
            val bitmap = try {
                (URL(url).openConnection() as HttpURLConnection).run {
                    connectTimeout = 5000
                    readTimeout = 5000
                    try { inputStream.use { BitmapFactory.decodeStream(it) } } finally { disconnect() }
                }
            } catch (_: Exception) { null } ?: return@execute
            cache.put(url, bitmap)
            main.post {
                if (target.tag == url) {
                    target.imageTintList = null
                    target.scaleType = ImageView.ScaleType.CENTER_CROP
                    target.setImageBitmap(bitmap)
                }
            }
        }
    }

    private class SquareImage(context: Context) : androidx.appcompat.widget.AppCompatImageView(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            setMeasuredDimension(measuredWidth, measuredWidth)
        }
    }
}
