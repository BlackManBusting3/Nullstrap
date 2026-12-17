package com.chevstrap.rbx

import android.app.NotificationChannel
import android.app.NotificationManager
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
import com.chevstrap.rbx.integrations.DynamicIslandMonitor
import com.chevstrap.rbx.integrations.FpsMonitor

class WatcherService : Service() {

    @Volatile
    private var fgStarted = false

    private val handler = Handler(Looper.getMainLooper())
    private val watcherCheckRunning = java.util.concurrent.atomic.AtomicBoolean(false)

    private val watchdog = object : Runnable {
        override fun run() {
            checkWatcher()
            handler.postDelayed(this, WATCHDOG_INTERVAL_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startFg()
        FpsMonitor.start()
        DynamicIslandMonitor.start(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startFg()
        FpsMonitor.start()
        DynamicIslandMonitor.start(this)
        handler.removeCallbacks(watchdog)
        handler.postDelayed(watchdog, if (intent == null) 0L else WATCHDOG_INTERVAL_MS)
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(watchdog)
        FpsMonitor.stop()
        DynamicIslandMonitor.stop()
        fgStarted = false
        CustomWatcher.stopRpc()
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        DynamicIslandMonitor.stop()
        CustomWatcher.stopRpc()
        super.onTaskRemoved(rootIntent)
    }

    private fun checkWatcher() {
        try {
            if (!CustomWatcher.isWatchingEnabled()) {
                App.logger.writeLine(TAG, "Watching is disabled in settings, stopping service")
                FpsMonitor.stop()
                stopSelf()
                return
            }

            if (!watcherCheckRunning.compareAndSet(false, true)) return
            Thread {
                try {
                    CustomWatcher.getInstance().ensureRunning()
                } catch (e: Exception) {
                    App.logger.writeException(TAG, e)
                } finally {
                    watcherCheckRunning.set(false)
                }
            }.start()
        } catch (e: Exception) {
            App.logger.writeException(TAG, e)
        }
    }

    private fun startFg() {
        if (fgStarted) return
        try {
            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                notificationManager.createNotificationChannel(NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW))
            }

            val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_chevstrap)
                .setContentTitle(getString(R.string.notification_watcher_title))
                .setContentText(getString(R.string.notification_watcher_running))
                .setOngoing(true)
                .setAutoCancel(false)
                .build()

            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0

            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)

            fgStarted = true
            App.logger.writeLine(TAG, "Watcher foreground service started")
        } catch (e: Exception) {
            App.logger.writeLine(TAG, "Failed to start watcher foreground service")
            App.logger.writeException(TAG, e)
        }
    }

    companion object {
        private const val TAG = "WatcherService"
        private const val NOTIFICATION_ID = 1000
        private const val CHANNEL_ID = "chevstrap_watcher"
        private const val CHANNEL_NAME = "Activity Watcher"
        private const val WATCHDOG_INTERVAL_MS = 5_000L

        @JvmStatic
        fun start(context: Context?) {
            if (context == null) return
            try {
                ContextCompat.startForegroundService(context, Intent(context, WatcherService::class.java))
            } catch (e: Exception) {
                App.logger.writeLine(TAG, "Failed to request watcher service start")
                App.logger.writeException(TAG, e)
            }
        }

        @JvmStatic
        fun stop(context: Context?) {
            if (context == null) return
            try {
                context.stopService(Intent(context, WatcherService::class.java))
                App.logger.writeLine(TAG, "Watcher foreground service stopped")
            } catch (e: Exception) {
                App.logger.writeException(TAG, e)
            }
        }
    }
}
