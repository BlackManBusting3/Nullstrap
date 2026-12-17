package com.chevstrap.rbx

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.chevstrap.rbx.models.entities.ActivityData
import com.chevstrap.rbx.utility.GamesHistoryStore
import com.chevstrap.rbx.utility.HTTPFetcher
import com.chevstrap.rbx.utility.RoValraApi
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

/** Landscape transition shown only for games opened from Recent activity. */
class RecentGameLoadingActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var progressAnimator: ValueAnimator? = null
    private var resolved = false
    private var serverId = ""
    private var lookupFailed = false
    private var earliestLaunch = 0L
    private var finished = false
    private var placeId = 0L
    private lateinit var location: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
        placeId = intent.getLongExtra(EXTRA_PLACE, 0L)
        if (placeId <= 0) { finish(); return }
        val job = intent.getStringExtra(EXTRA_JOB).orEmpty()
        val region = App.config.data.preferredRegion.trim()
        val universeId = intent.getLongExtra(EXTRA_UNIVERSE, 0L)
        val fallbackUrl = intent.getStringExtra(EXTRA_IMAGE).orEmpty()
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val center = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val art = FrameLayout(this)
        val outline = View(this).apply {
            rotation = -15f
            background = GradientDrawable().apply { setColor(Color.TRANSPARENT); setStroke(dp(1), 0xFF88828F.toInt()) }
        }
        art.addView(outline, FrameLayout.LayoutParams(dp(148), dp(148), Gravity.CENTER))
        val image = ImageView(this).apply {
            rotation = 12f
            setImageResource(R.mipmap.ic_launcher)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply { setColor(0xFF21112B.toInt()); setStroke(dp(3), 0xFF56328C.toInt()) }
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }
        art.addView(image, FrameLayout.LayoutParams(dp(148), dp(148), Gravity.CENTER))
        center.addView(art, LinearLayout.LayoutParams(dp(190), dp(190)))
        center.addView(label(intent.getStringExtra(EXTRA_NAME).orEmpty().ifBlank { "Place $placeId" }, 24f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; maxLines = 2
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        center.addView(label(intent.getStringExtra(EXTRA_CREATOR).orEmpty(), 14f, 0xFF9B98A0.toInt()).apply { gravity = Gravity.CENTER; maxLines = 1 },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        root.addView(center, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER).apply { leftMargin = dp(110); rightMargin = dp(110) })
        root.addView(label(getString(R.string.recent_joining_server), 12f, 0xFFE8D9F5.toInt()).apply { gravity = Gravity.CENTER },
            FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(30) })
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = GradientDrawable().apply { setColor(0xEE161519.toInt()); cornerRadius = dp(10).toFloat(); setStroke(dp(1), 0xFF35313B.toInt()) }
        }
        card.addView(label("NullStrap", 11f, 0xFF8E8994.toInt()))
        card.addView(label(getString(R.string.recent_server_location), 14f, Color.WHITE, true))
        location = label(getString(R.string.recent_location_after_join), 12f, 0xFFB0A9B5.toInt())
        card.addView(location)
        root.addView(card, FrameLayout.LayoutParams(dp(220), -2, Gravity.BOTTOM or Gravity.END).apply { rightMargin = dp(18); bottomMargin = dp(18) })
        val track = FrameLayout(this).apply { setBackgroundColor(0xFF241432.toInt()) }
        val fill = View(this).apply { setBackgroundColor(0xFF8B39D5.toInt()) }
        track.addView(fill, FrameLayout.LayoutParams(0, -1, Gravity.START))
        root.addView(track, FrameLayout.LayoutParams(-1, dp(5), Gravity.BOTTOM))
        setContentView(root)

        val duration = Random.nextLong(1500L, 6001L)
        earliestLaunch = SystemClock.elapsedRealtime() + duration
        track.post {
            progressAnimator = ValueAnimator.ofInt(0, track.width).apply {
                this.duration = duration
                addUpdateListener { animator -> fill.layoutParams = fill.layoutParams.apply { width = animator.animatedValue as Int } }
                start()
            }
        }
        loadIcon(image, universeId, fallbackUrl)
        if (job.isNotBlank()) {
            serverId = job
            resolved = true
        } else if (region.isBlank() || region.equals("auto", true)) {
            resolved = true
        } else {
            location.text = getString(R.string.recent_searching_region, region)
            Thread {
                val servers = RoValraApi.fetchRegionalServers(placeId, region)
                val selected = servers?.randomOrNull()
                handler.post {
                    if (isFinishing || isDestroyed || finished) return@post
                    resolved = true
                    lookupFailed = selected == null
                    if (selected != null) {
                        serverId = selected.id
                        location.text = selected.location.ifBlank { region }
                    }
                    maybeLaunch()
                }
            }.start()
        }
        handler.postDelayed({ maybeLaunch() }, duration)
        handler.postDelayed({ if (!finished) { lookupFailed = true; resolved = true; maybeLaunch() } }, 6000L)
    }

    private fun maybeLaunch() {
        if (finished || !resolved || SystemClock.elapsedRealtime() < earliestLaunch) return
        finished = true
        if (lookupFailed) {
            Toast.makeText(this, R.string.region_lookup_failed, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        try {
            ActivityData("").apply { placeId = this@RecentGameLoadingActivity.placeId; jobId = serverId }.rejoinServer(this)
        } catch (e: Exception) {
            App.logger.writeException("RecentGameLoadingActivity::launch", e)
            Toast.makeText(this, R.string.region_launch_failed, Toast.LENGTH_LONG).show()
        }
        finish()
    }

    private fun loadIcon(view: ImageView, universeId: Long, fallback: String) {
        Thread {
            val iconUrl = if (universeId > 0) runCatching {
                (HTTPFetcher.getJson("https://thumbnails.roblox.com/v1/games/icons?universeIds=$universeId&size=150x150&format=Png&isCircular=false") as? JSONObject)
                    ?.optJSONArray("data")?.optJSONObject(0)?.optString("imageUrl")
            }.getOrNull() else null
            val url = iconUrl?.takeIf { it.startsWith("https://") } ?: fallback.takeIf { it.startsWith("https://") }
            val bitmap = url?.let { runCatching {
                val connection = URL(it).openConnection() as HttpURLConnection
                connection.connectTimeout = 3000; connection.readTimeout = 3000
                try { connection.inputStream.use { input -> BitmapFactory.decodeStream(input) } } finally { connection.disconnect() }
            }.getOrNull() }
            if (bitmap != null) handler.post { if (!isFinishing && !isDestroyed) view.setImageBitmap(bitmap) }
        }.start()
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(color)
        typeface = Typeface.create(if (bold) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
    override fun onDestroy() { handler.removeCallbacksAndMessages(null); progressAnimator?.cancel(); super.onDestroy() }

    companion object {
        private const val EXTRA_PLACE = "place"
        private const val EXTRA_JOB = "job"
        private const val EXTRA_UNIVERSE = "universe"
        private const val EXTRA_NAME = "name"
        private const val EXTRA_CREATOR = "creator"
        private const val EXTRA_IMAGE = "image"
        fun start(context: Context, entry: GamesHistoryStore.Entry) {
            context.startActivity(Intent(context, RecentGameLoadingActivity::class.java).apply {
                putExtra(EXTRA_PLACE, entry.placeId); putExtra(EXTRA_JOB, entry.jobId)
                putExtra(EXTRA_UNIVERSE, entry.universeId); putExtra(EXTRA_NAME, entry.name)
                putExtra(EXTRA_CREATOR, entry.creator); putExtra(EXTRA_IMAGE, entry.thumbnailUrl)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }
}
