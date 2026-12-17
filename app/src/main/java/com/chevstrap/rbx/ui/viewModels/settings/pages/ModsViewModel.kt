package com.chevstrap.rbx.ui.viewModels.settings.pages

import android.provider.Settings
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.SettingsActivity
import com.chevstrap.rbx.WatcherService
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.integrations.DynamicIslandMonitor
import com.chevstrap.rbx.ui.DynamicIslandOverlay
import com.chevstrap.rbx.ui.Frontend

/** Controls the independent Dynamic Island overlay. */
class ModsViewModel {
    var dynamicIslandEnabled: Boolean
        get() {
            val context = App.appContext ?: return false
            return Settings.canDrawOverlays(context) && notificationAccessGranted(context) && App.config.data.dynamicIslandEnabled
        }
        set(value) {
            if (!value) {
                App.config.data.dynamicIslandEnabled = false
                DynamicIslandMonitor.stop()
                DynamicIslandOverlay.dismiss()
                return
            }
            val context = App.appContext ?: return
            if (!Settings.canDrawOverlays(context)) {
                (App.savedFragmentActivity as? SettingsActivity)?.requestOverlayPermission()
                showMessage(R.string.dialog_feature_requires_overlay_permission)
                return
            }
            if (!notificationAccessGranted(context)) {
                (App.savedFragmentActivity as? SettingsActivity)?.requestNotificationListenerAccess()
                showMessage(R.string.dialog_feature_requires_notification_access)
                return
            }
            App.config.data.dynamicIslandEnabled = true
            WatcherService.start(context)
            DynamicIslandMonitor.start(context)
        }

    var dynamicIslandPosition: String
        get() = App.config.data.dynamicIslandPosition.takeIf { it in positions } ?: "top_center"
        set(value) { App.config.data.dynamicIslandPosition = value.takeIf { it in positions } ?: "top_center" }
    var dynamicIslandScale: String
        get() = normalize(App.config.data.dynamicIslandScale, 50, 200, 100).toString()
        set(value) { App.config.data.dynamicIslandScale = normalize(value, 50, 200, 100) }
    var dynamicIslandOpacity: String
        get() = normalize(App.config.data.dynamicIslandOpacity, 10, 100, 90).toString()
        set(value) { App.config.data.dynamicIslandOpacity = normalize(value, 10, 100, 90) }
    var dynamicIslandCornerRadius: String
        get() = normalize(App.config.data.dynamicIslandCornerRadius, 0, 48, 24).toString()
        set(value) { App.config.data.dynamicIslandCornerRadius = normalize(value, 0, 48, 24) }
    var dynamicIslandOffsetDp: String
        get() = normalize(App.config.data.dynamicIslandOffsetDp, 0, 200, 24).toString()
        set(value) { App.config.data.dynamicIslandOffsetDp = normalize(value, 0, 200, 24) }

    private fun notificationAccessGranted(context: android.content.Context): Boolean =
        (Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: "")
            .split(':').any { it.substringBefore("/") == context.packageName }
    private fun showMessage(id: Int) = Frontend.showMessageBox(App.savedFragmentActivity, ResourceManagerEx.getStringOrEmpty(App.appContext, id))
    private fun normalize(value: Int, min: Int, max: Int, default: Int) = value.takeIf { it in min..max } ?: default
    private fun normalize(value: String, min: Int, max: Int, default: Int) = value.filter { it.isDigit() }.take(3).toIntOrNull()?.coerceIn(min, max) ?: default
    private val positions = setOf("top_center", "top_left", "top_right", "bottom_left", "bottom_center", "bottom_right")
}
