package com.nullstrap.rbx.enums

import com.nullstrap.rbx.App
import com.nullstrap.rbx.R
import com.nullstrap.rbx.extensions.ResourceManagerEx

enum class ThemeRecreated(@JvmField val displayName: String) {
    Dark(
        ResourceManagerEx.getStringOrEmpty(
            App.appContext!!,
            R.string.enums_presets_settings_app_theme_in_app_dark
        )
    ),
    Light(
        ResourceManagerEx.getStringOrEmpty(
            App.appContext!!,
            R.string.enums_presets_settings_app_theme_in_app_light
        )
    );

}