package com.chevstrap.rbx.enums

import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.extensions.ResourceManagerEx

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
