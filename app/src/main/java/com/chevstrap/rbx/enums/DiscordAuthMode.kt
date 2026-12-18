package com.chevstrap.rbx.enums

import android.content.Context
import androidx.annotation.StringRes
import chevstrap.preference.PrefsManager
import com.chevstrap.rbx.R
import com.chevstrap.rbx.extensions.ResourceManagerEx

enum class DiscordAuthMode(
    @JvmField val key: String,
    @StringRes val labelRes: Int
) {
    WEBVIEW(
        PrefsManager.AUTH_MODE_WEBVIEW,
        R.string.enum_discord_auth_mode_webview
    ),
    SDK(
        PrefsManager.AUTH_MODE_SDK,
        R.string.enum_discord_auth_mode_oauth2
    );

    fun label(context: Context?): String =
        if (this == SDK) "Discord SDK" else ResourceManagerEx.getStringOrEmpty(context, labelRes).ifBlank { name }

    companion object {
        fun fromKey(key: String?): DiscordAuthMode =
            entries.firstOrNull { it.key == key } ?: WEBVIEW

        fun normalizeKey(key: String?): String =
            if (key == SDK.key) SDK.key else WEBVIEW.key
    }
}
