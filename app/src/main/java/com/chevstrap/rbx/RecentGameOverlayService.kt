package com.chevstrap.rbx

import android.animation.ValueAnimator
import android.app.AppOpsManager
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

/** Short-lived overlay: visibility is driven by foreground usage events. */
class RecentGameOverlayService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private var workerThread: HandlerThread? = null
    private var overlay: View? = null
    private var animator: ValueAnimator? = null
    @Volatile private var generation = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        try {
            val notifications = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notifications.createNotificationChannel(NotificationChannel(CHANNEL, "Game loading", NotificationManager.IMPORTANCE_LOW))
            val notification = NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_chevstrap)
                .setContentTitle("Launching Roblox")
                .setContentText("Showing the game loading overlay")
                .setOngoing(true).build()
            ServiceCompat.startForeground(this, 1002, notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0)
        } catch (e: Exception) {
            App.logger.writeException("RecentGameOverlayService::start", e)
            stopSelf()
            return
        }
        workerThread = HandlerThread("recent-game-focus").apply { start() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val target = intent?.getStringExtra("package").orEmpty()
        if (target.isBlank() || workerThread == null || !Settings.canDrawOverlays(this) || !hasUsageAccess(this)) { stopSelf(startId); return START_NOT_STICKY }
        val run = ++generation
        removeOverlay()
        val startedAt = intent?.getLongExtra("launch_time", System.currentTimeMillis()) ?: System.currentTimeMillis()
        val deadline = SystemClock.elapsedRealtime() + 20_000L
        val worker = Handler(workerThread!!.looper)
        worker.post(object : Runnable {
            private var displayed = false
            override fun run() {
                if (generation != run) return
                val interactive = (getSystemService(POWER_SERVICE) as PowerManager).isInteractive &&
                    !(getSystemService(KEYGUARD_SERVICE) as KeyguardManager).isKeyguardLocked
                val focused = interactive && foregroundPackage(startedAt - 1000L) == target
                if (focused && !displayed) {
                    displayed = true
                    main.post { if (generation == run) showOverlay(intent!!, run, startId) }
                } else if (displayed && !focused) {
                    main.post { if (generation == run) stopSelf(startId) }
                    return
                }
                if (SystemClock.elapsedRealtime() >= deadline) {
                    main.post { if (generation == run) stopSelf(startId) }
                } else worker.postDelayed(this, 300L)
            }
        })
        return START_NOT_STICKY
    }

    private fun foregroundPackage(since: Long): String? {
        return try {
            val manager = getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager
            val events = manager.queryEvents(since, System.currentTimeMillis() + 1)
            val event = UsageEvents.Event()
            var current: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> current = event.packageName
                    UsageEvents.Event.ACTIVITY_PAUSED -> if (current == event.packageName) current = null
                }
            }
            current
        } catch (_: Exception) { null }
    }

    private fun showOverlay(intent: Intent, run: Int, startId: Int) {
        if (!Settings.canDrawOverlays(this)) { stopSelf(startId); return }
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val center = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val art = FrameLayout(this)
        art.addView(View(this).apply {
            rotation = -15f
            background = GradientDrawable().apply { setColor(Color.TRANSPARENT); setStroke(dp(1), 0xFF88828F.toInt()) }
        }, FrameLayout.LayoutParams(dp(148), dp(148), Gravity.CENTER))
        val image = ImageView(this).apply {
            rotation = 12f; setImageResource(R.mipmap.ic_launcher); scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply { setColor(0xFF21112B.toInt()); setStroke(dp(3), 0xFF56328C.toInt()) }
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }
        art.addView(image, FrameLayout.LayoutParams(dp(148), dp(148), Gravity.CENTER))
        center.addView(art, LinearLayout.LayoutParams(dp(190), dp(190)))
        val name = intent.getStringExtra(RecentGameLoadingActivity.EXTRA_NAME).orEmpty().ifBlank { "Place ${intent.getLongExtra(RecentGameLoadingActivity.EXTRA_PLACE, 0L)}" }
        center.addView(label(name, 24f, Color.WHITE, true).apply { gravity = Gravity.CENTER; maxLines = 2 }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        center.addView(label(intent.getStringExtra(RecentGameLoadingActivity.EXTRA_CREATOR).orEmpty(), 14f, 0xFF9B98A0.toInt()).apply { gravity = Gravity.CENTER; maxLines = 1 })
        root.addView(center, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER).apply { leftMargin = dp(50); rightMargin = dp(50) })
        root.addView(label(getString(R.string.recent_joining_server), 12f, 0xFFE8D9F5.toInt()).apply { gravity = Gravity.CENTER }, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(30) })
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(8), dp(14), dp(8))
            background = GradientDrawable().apply { setColor(0xEE161519.toInt()); cornerRadius = dp(10).toFloat(); setStroke(dp(1), 0xFF35313B.toInt()) }
        }
        card.addView(label("NullStrap", 11f, 0xFF8E8994.toInt()))
        card.addView(label(getString(R.string.recent_server_location), 14f, Color.WHITE, true))
        card.addView(label(intent.getStringExtra("location").orEmpty().ifBlank { getString(R.string.recent_location_after_join) }, 12f, 0xFFB0A9B5.toInt()))
        root.addView(card, FrameLayout.LayoutParams(dp(220), -2, Gravity.BOTTOM or Gravity.END).apply { rightMargin = dp(18); bottomMargin = dp(18) })
        val progress = View(this).apply { setBackgroundColor(0xFF8B39D5.toInt()); pivotX = 0f; scaleX = 0f }
        root.addView(progress, FrameLayout.LayoutParams(-1, dp(5), Gravity.BOTTOM))
        val params = WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT)
        try { (getSystemService(WINDOW_SERVICE) as WindowManager).addView(root, params); overlay = root }
        catch (e: Exception) { App.logger.writeException("RecentGameOverlayService::show", e); stopSelf(startId); return }
        val duration = Random.nextLong(1500L, 6001L)
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            this.duration = duration
            addUpdateListener { progress.scaleX = it.animatedValue as Float }
            start()
        }
        main.postDelayed({ if (generation == run) stopSelf(startId) }, duration)
        val savedUrl = intent.getStringExtra(RecentGameLoadingActivity.EXTRA_IMAGE).orEmpty()
        val universe = intent.getLongExtra(RecentGameLoadingActivity.EXTRA_UNIVERSE, 0L)
        if (savedUrl.isNotBlank() || universe > 0) Thread {
            val bitmap = runCatching {
                val url = savedUrl.ifBlank {
                    val response = com.chevstrap.rbx.utility.HTTPFetcher.getJson("https://thumbnails.roblox.com/v1/games/icons?universeIds=$universe&size=150x150&format=Png&isCircular=false") as? org.json.JSONObject
                    response?.optJSONArray("data")?.optJSONObject(0)?.optString("imageUrl").orEmpty()
                }
                if (!url.startsWith("https://")) return@runCatching null
                val connection = URL(url).openConnection() as HttpURLConnection
                connection.connectTimeout = 3000; connection.readTimeout = 3000
                try {
                    val bytes = connection.inputStream.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            if (output.size() + count > 8 * 1024 * 1024) throw java.io.IOException("Image too large")
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= 384 && bounds.outHeight / (sample * 2) >= 384) sample *= 2
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                } finally { connection.disconnect() }
            }.getOrNull()
            if (bitmap != null) main.post { if (generation == run && overlay === root) image.setImageBitmap(bitmap) }
        }.start()
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(color)
        typeface = Typeface.create(if (bold) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
    private fun removeOverlay() {
        animator?.cancel(); animator = null
        overlay?.let { runCatching { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } }
        overlay = null
    }
    override fun onDestroy() {
        generation++
        main.removeCallbacksAndMessages(null)
        workerThread?.quitSafely(); workerThread = null
        removeOverlay()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "recent_game_loading"
        fun hasUsageAccess(context: Context): Boolean {
            val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            @Suppress("DEPRECATION")
            return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
        }
    }
}
