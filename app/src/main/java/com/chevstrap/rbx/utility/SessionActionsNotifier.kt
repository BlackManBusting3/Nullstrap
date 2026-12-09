package com.chevstrap.rbx.utility

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.chevstrap.rbx.App
import com.chevstrap.rbx.NotificationReceiver
import com.chevstrap.rbx.R
import com.chevstrap.rbx.integrations.ExperienceSessionBus
import com.chevstrap.rbx.models.entities.ActivityData

/**
 * Persistent in-game notification exposing rejoin / region-hop quick actions.
 */
object SessionActionsNotifier : ExperienceSessionBus.Listener {

    private const val CHANNEL_ID = "chevstrap_session_actions"
    private const val CHANNEL_NAME = "In-game quick actions"
    private const val NOTIFICATION_ID = 1020

    @Volatile
    private var installed = false

    fun install() {
        if (installed) return
        installed = true
        ExperienceSessionBus.addListener(this)
    }

    override fun onSessionStarted(data: ActivityData) {
        val context = App.appContext ?: return
        show(context, data)
    }

    override fun onSessionEnded(data: ActivityData, reason: ExperienceSessionBus.EndReason) {
        val context = App.appContext ?: return
        cancel(context)
    }

    private fun show(context: Context, data: ActivityData) {
        try {
            ensureChannel(context)
            val region = App.config.data.preferredRegion
            val regionText = if (region.isBlank() || region == "auto") "Automatic region" else region

            val contentIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, com.chevstrap.rbx.SettingsActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val rejoin = action(context, NotificationReceiver.ACTION_REJOIN_LAST, 1, "Rejoin")
            val hop = action(context, NotificationReceiver.ACTION_REGION_HOP, 2, "Region hop")

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_chevstrap)
                .setContentTitle(data.universeDetails?.data?.name ?: "In experience")
                .setContentText("Quick actions • $regionText")
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .addAction(0, "Rejoin", rejoin)
                .addAction(0, "Region hop", hop)
                .build()

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            App.logger.writeException("SessionActionsNotifier::show", e)
        }
    }

    private fun action(context: Context, action: String, requestCode: Int, label: String): PendingIntent {
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            this.action = action
            putExtra("label", label)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun cancel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(NOTIFICATION_ID)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW)
        )
    }
}
