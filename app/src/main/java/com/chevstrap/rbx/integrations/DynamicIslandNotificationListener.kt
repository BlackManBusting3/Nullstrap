package com.chevstrap.rbx.integrations

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class DynamicIslandNotificationListener :
    NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        DynamicIslandMonitor.refresh(applicationContext)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        DynamicIslandMonitor.refresh(applicationContext)
    }

    override fun onNotificationPosted(
        sbn: StatusBarNotification?
    ) {
        super.onNotificationPosted(sbn)
        DynamicIslandMonitor.refresh(applicationContext)
    }

    override fun onNotificationRemoved(
        sbn: StatusBarNotification?
    ) {
        super.onNotificationRemoved(sbn)
        DynamicIslandMonitor.refresh(applicationContext)
    }
}
