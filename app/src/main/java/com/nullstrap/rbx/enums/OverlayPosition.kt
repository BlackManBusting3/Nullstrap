package com.nullstrap.rbx.enums

import com.nullstrap.rbx.App
import com.nullstrap.rbx.R
import com.nullstrap.rbx.extensions.ResourceManagerEx

enum class OverlayPosition(@JvmField val displayName: String) {
    TopLeft(
        ResourceManagerEx.getStringOrEmpty(
            App.appContext!!,
            R.string.enums_presets_integrations_overlay_position_top_left
        )
    ),
    TopRight(
        ResourceManagerEx.getStringOrEmpty(
            App.appContext!!,
            R.string.enums_presets_integrations_overlay_position_top_right
        )
    ),
    BottomLeft(
        ResourceManagerEx.getStringOrEmpty(
            App.appContext!!,
            R.string.enums_presets_integrations_overlay_position_bottom_left
        )
    ),
    BottomRight(
        ResourceManagerEx.getStringOrEmpty(
            App.appContext!!,
            R.string.enums_presets_integrations_overlay_position_bottom_right
        )
    );
}
