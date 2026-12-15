package com.chevstrap.rbx.ui.components

import com.chevstrap.rbx.App

object FluentTheme {

    val isMidnight: Boolean get() = App.config.data.appThemeInApp == "midnight"

    val isDark: Boolean get() = App.config.data.appThemeInApp != "light"

    private fun pick(midnight: String, dark: String, light: String): String {
        return when {
            isMidnight -> midnight
            isDark -> dark
            else -> light
        }
    }

    val BG get() = pick("#080808", "#202020", "#F3F3F3")
    val LAYER get() = pick("#101010", "#272727", "#F9F9F9")
    val LAYER_STROKE get() = pick("#050505", "#1C1C1C", "#E5E5E5")
    val SURFACE get() = pick("#151515", "#2B2B2B", "#FFFFFF")
    val SURFACE_2 get() = pick("#1B1B1B", "#323232", "#FBFBFB")
    val SURFACE_3 get() = pick("#222222", "#3A3A3A", "#F0F0F0")
    val SUBTLE_FILL get() = pick("#181818", "#2D2D2D", "#EAEAEA")
    val BORDER get() = pick("#0B0B0B", "#1D1D1D", "#E5E5E5")
    val BORDER_STRONG get() = pick("#2A2A2A", "#3D3D3D", "#D1D1D1")
    val TEXT get() = pick("#F5F5F5", "#FFFFFF", "#1A1A1A")
    val MUTED get() = pick("#BDBDBD", "#C8C8C8", "#5D5D5D")
    val SUBTLE get() = pick("#8A8A8A", "#9D9D9D", "#8A8A8A")
    val ACCENT get() = pick("#7DD3FC", "#60CDFF", "#005FB8")
    val ACCENT_PRESSED get() = pick("#4AA8CC", "#42A5D8", "#1A6FC0")
    val ON_ACCENT get() = pick("#000000", "#000000", "#FFFFFF")
    val SUCCESS get() = pick("#75D96A", "#6CCB5F", "#0F7B0F")
    val WARNING get() = pick("#FFD84D", "#FCE100", "#9D5D00")
    val DANGER get() = pick("#FF9AA6", "#FF99A4", "#C42B1C")
    val DANGER_FILL get() = pick("#2A1414", "#442726", "#FDE7E9")

    const val CONTROL_RADIUS = 4f
    const val OVERLAY_RADIUS = 8f
}
