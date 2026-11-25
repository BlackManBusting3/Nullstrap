package com.chevstrap.rbx.integrations

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.chevstrap.rbx.App
import com.chevstrap.rbx.ui.DynamicIslandOverlay

data class DynamicIslandInfo(
    val title: String,
    val artist: String,
    val time: String,
    val app: String,
    val artwork: Bitmap?
)

object DynamicIslandMonitor {

    private const val ENABLED_NOTIFICATION_LISTENERS =
        "enabled_notification_listeners"

    private val mainHandler = Handler(Looper.getMainLooper())

    private var appContext: Context? = null
    private var mediaSessionManager: MediaSessionManager? = null
    private var listenerComponent: ComponentName? = null
    private var sessionsListener:
            MediaSessionManager.OnActiveSessionsChangedListener? = null

    private var running = false
    private var currentInfo: DynamicIslandInfo? = null

    private val tickRunnable = Runnable {
        if (running) {
            refreshInternal()
            mainHandler.removeCallbacks(tickRunnable)
            mainHandler.postDelayed(tickRunnable, 1_000L)
        }
    }

    fun start(context: Context) {
        val app = context.applicationContext
        appContext = app

        if (
            !App.config.data.dynamicIslandEnabled ||
            !Settings.canDrawOverlays(app) ||
            !notificationAccessGranted(app)
        ) {
            stop()
            return
        }

        if (running) {
            refreshInternal()
            return
        }

        val manager =
            app.getSystemService(Context.MEDIA_SESSION_SERVICE)
                as? MediaSessionManager
                ?: return

        val component =
            ComponentName(
                app,
                DynamicIslandNotificationListener::class.java
            )

        mediaSessionManager = manager
        listenerComponent = component

        val listener =
            object : MediaSessionManager.OnActiveSessionsChangedListener {
                override fun onActiveSessionsChanged(
                    controllers: MutableList<MediaController>?
                ) {
                    refreshInternal()
                }
            }

        try {
            manager.addOnActiveSessionsChangedListener(
                listener,
                component
            )
            sessionsListener = listener
        } catch (e: Exception) {
            App.logger.writeLine(
                "DynamicIslandMonitor::start",
                "Could not listen to media sessions: ${e.message}"
            )
        }

        running = true
        refreshInternal()
        mainHandler.postDelayed(tickRunnable, 1_000L)
    }

    fun stop() {
        running = false
        mainHandler.removeCallbacks(tickRunnable)

        val manager = mediaSessionManager
        val listener = sessionsListener

        if (manager != null && listener != null) {
            try {
                manager.removeOnActiveSessionsChangedListener(listener)
            } catch (_: Exception) {
            }
        }

        sessionsListener = null
        currentInfo = null
        DynamicIslandOverlay.dismiss()
    }

    fun refresh(context: Context? = null) {
        if (context != null) {
            appContext = context.applicationContext
        }

        val app = appContext ?: return

        if (!running) {
            start(app)
            return
        }

        refreshInternal()
    }

    private fun refreshInternal() {
        val context = appContext ?: return
        val manager = mediaSessionManager
        val component = listenerComponent

        if (
            !running ||
            !App.config.data.dynamicIslandEnabled ||
            !Settings.canDrawOverlays(context) ||
            !notificationAccessGranted(context) ||
            manager == null ||
            component == null
        ) {
            stop()
            return
        }

        val sessions =
            try {
                manager.getActiveSessions(component)
            } catch (e: Exception) {
                App.logger.writeLine(
                    "DynamicIslandMonitor::refresh",
                    "Could not read media sessions: ${e.message}"
                )
                emptyList()
            }

        val session =
            sessions.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING &&
                        it.metadata != null
            } ?: sessions.firstOrNull {
                it.metadata != null
            }

        if (session == null) {
            currentInfo = null
            DynamicIslandOverlay.dismiss()
            return
        }

        val metadata = session.metadata ?: run {
            DynamicIslandOverlay.dismiss()
            return
        }

        val state = session.playbackState
        val now = System.currentTimeMillis()
        val lastUpdate = state?.lastUpdateTime ?: 0L
        val speed = state?.playbackSpeed ?: 1f
        val playing = state?.state == PlaybackState.STATE_PLAYING

        val elapsed =
            (state?.position ?: 0L) +
                    if (
                        playing &&
                        lastUpdate > 0L
                    ) {
                        ((now - lastUpdate) * speed)
                            .toLong()
                            .coerceAtLeast(0L)
                    } else {
                        0L
                    }

        val duration =
            metadata.getLong(MediaMetadata.METADATA_KEY_DURATION)

        val time =
            if (duration > 0L) {
                "${formatTime(elapsed)} / ${formatTime(duration)}"
            } else {
                formatTime(elapsed)
            }

        val artwork =
            try {
                metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: metadata.getBitmap(
                        MediaMetadata.METADATA_KEY_ALBUM_ART
                    )
            } catch (_: Exception) {
                null
            }

        val info =
            DynamicIslandInfo(
                metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: "Unknown title",
                metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: "Unknown artist",
                time,
                applicationLabel(context, session.packageName),
                artwork
            )

        currentInfo = info
        DynamicIslandOverlay.show(context, info)
    }

    private fun applicationLabel(
        context: Context,
        packageName: String
    ): String =
        try {
            val info =
                context.packageManager.getApplicationInfo(
                    packageName,
                    0
                )

            context.packageManager
                .getApplicationLabel(info)
                .toString()
        } catch (_: Exception) {
            packageName
        }

    private fun formatTime(milliseconds: Long): String {
        val totalSeconds =
            (milliseconds / 1_000L)
                .coerceAtLeast(0L)

        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L

        return if (hours > 0L) {
            "$hours:${minutes.toString().padStart(2, '0')}:" +
                    seconds.toString().padStart(2, '0')
        } else {
            "$minutes:" + seconds.toString().padStart(2, '0')
        }
    }

    private fun notificationAccessGranted(context: Context): Boolean {
        val listeners =
            Settings.Secure.getString(
                context.contentResolver,
                ENABLED_NOTIFICATION_LISTENERS
            ) ?: return false

        return listeners
            .split(':')
            .any {
                it.substringBefore("/") == context.packageName
            }
    }
}
