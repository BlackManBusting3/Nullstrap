package com.chevstrap.rbx.utility

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.chevstrap.rbx.App
import com.chevstrap.rbx.NotificationReceiver
import com.chevstrap.rbx.R
import com.chevstrap.rbx.integrations.ExperienceSessionBus
import com.chevstrap.rbx.models.entities.ActivityData

/**
 * Foreground service that relaunches the last experience after an idle disconnect. The schedule is
 * bounded by a configurable cooldown and retry count so a crash-looping game cannot spin forever.
 */
class AfkRejoinService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var placeId: Long = 0L
    private var jobId: String = ""
    private var attempt = 0
    private var running = false

    private val sessionListener = object : ExperienceSessionBus.Listener {
        override fun onSessionStarted(data: ActivityData) {
            stopSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ExperienceSessionBus.addListener(sessionListener)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val incomingPlace = intent?.getLongExtra(EXTRA_PLACE_ID, 0L) ?: 0L
        if (incomingPlace != 0L) {
            placeId = incomingPlace
            jobId = intent?.getStringExtra(EXTRA_JOB_ID).orEmpty()
            attempt = 0
        }

        if (placeId == 0L) {
            stopSelf()
            return START_NOT_STICKY
        }

        running = true
        startForegroundNotification()
        scheduleAttempt()
        return START_STICKY
    }

    private fun scheduleAttempt() {
        handler.removeCallbacksAndMessages(null)
        val maxRetries = App.config.data.afkAutoRejoinMaxRetries.coerceIn(1, 10)
        if (attempt >= maxRetries) {
            App.logger.writeLine(TAG, "AFK auto-rejoin gave up after $attempt attempt(s)")
            notify("Auto-rejoin stopped", "Retry limit reached. Tap Stop to dismiss.")
            stopSelf()
            return
        }

        val cooldownSeconds = App.config.data.afkAutoRejoinCooldownSeconds.coerceIn(5, 600)
        notify(
            "Waiting to auto-rejoin",
            "Attempt ${attempt + 1} of $maxRetries in ${cooldownSeconds}s. ${regionLabel()}"
        )

        handler.postDelayed({
            if (!running) return@postDelayed
            if (!App.config.data.afkAutoRejoinEnabled) {
                stopSelf()
                return@postDelayed
            }
            performRejoin()
        }, cooldownSeconds * 1000L)
    }

    private fun performRejoin() {
        attempt++
        try {
            val data = ActivityData("")
            data.placeId = placeId
            data.jobId = jobId
            App.logger.writeLine(
                TAG,
                "AFK auto-rejoin attempt $attempt for place=$placeId job=$jobId region=${regionLabel()}"
            )
            data.rejoinServer(this)
            // If the session never starts, schedule the next bounded attempt.
            handler.postDelayed({ scheduleAttempt() }, RETRY_SETTLE_MS)
        } catch (e: Exception) {
            App.logger.writeException(TAG, e)
            scheduleAttempt()
        }
    }

    private fun regionLabel(): String {
        val region = App.config.data.preferredRegion
        return if (region.isBlank() || region == "auto") "Automatic region" else "Preferred region: $region"
    }

    private fun startForegroundNotification() {
        ensureChannel()
        val notification = buildNotification("AFK auto-rejoin", "Waiting to relaunch the last experience.")
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun notify(title: String, body: String) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(title, body))
    }

    private fun buildNotification(title: String, body: String): android.app.Notification {
        val settingsIntent = Intent(this, com.chevstrap.rbx.SettingsActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            settingsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, NotificationReceiver::class.java).apply {
            action = NotificationReceiver.ACTION_STOP_AFK_REJOIN
        }
        val stopPending = PendingIntent.getBroadcast(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_chevstrap)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW)
        )
    }

    override fun onDestroy() {
        running = false
        runningState = false
        handler.removeCallbacksAndMessages(null)
        ExperienceSessionBus.removeListener(sessionListener)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AfkRejoinService"
        private const val NOTIFICATION_ID = 1010
        private const val CHANNEL_ID = "chevstrap_afk_rejoin"
        private const val CHANNEL_NAME = "AFK auto-rejoin"
        private const val ACTION_STOP = "com.chevstrap.rbx.action.AFK_REJOIN_STOP"
        private const val EXTRA_PLACE_ID = "place_id"
        private const val EXTRA_JOB_ID = "job_id"
        private const val RETRY_SETTLE_MS = 20_000L

        @Volatile
        private var runningState = false

        fun isRunning(): Boolean = runningState

        @JvmStatic
        fun start(context: Context?, placeId: Long, jobId: String, name: String) {
            if (context == null || placeId == 0L) return
            val intent = Intent(context, AfkRejoinService::class.java).apply {
                putExtra(EXTRA_PLACE_ID, placeId)
                putExtra(EXTRA_JOB_ID, jobId)
                putExtra(EXTRA_NAME, name)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
                runningState = true
            } catch (e: Exception) {
                App.logger.writeException("AfkRejoinService::start", e)
            }
        }

        @JvmStatic
        fun stop(context: Context?) {
            if (context == null) return
            runningState = false
            try {
                context.stopService(Intent(context, AfkRejoinService::class.java))
            } catch (e: Exception) {
                App.logger.writeException("AfkRejoinService::stop", e)
            }
        }

        private const val EXTRA_NAME = "game_name"
    }
}
