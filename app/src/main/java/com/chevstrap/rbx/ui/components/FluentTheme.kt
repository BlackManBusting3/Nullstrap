package com.chevstrap.rbx.ui.components

import com.chevstrap.rbx.App

object FluentTheme {

    val isDark: Boolean get() = App.config.data.appThemeInApp != "light"

    private fun pick(dark: String, light: String): String = if (isDark) dark else light

    val BG get() = pick("#202020", "#F3F3F3")
    val LAYER get() = pick("#272727", "#F9F9F9")
    val LAYER_STROKE get() = pick("#1C1C1C", "#E5E5E5")
    val SURFACE get() = pick("#2B2B2B", "#FFFFFF")
    val SURFACE_2 get() = pick("#323232", "#FBFBFB")
    val SURFACE_3 get() = pick("#3A3A3A", "#F0F0F0")
    val SUBTLE_FILL get() = pick("#2D2D2D", "#EAEAEA")
    val BORDER get() = pick("#1D1D1D", "#E5E5E5")
    val BORDER_STRONG get() = pick("#3D3D3D", "#D1D1D1")
    val TEXT get() = pick("#FFFFFF", "#1A1A1A")
    val MUTED get() = pick("#C8C8C8", "#5D5D5D")
    val SUBTLE get() = pick("#9D9D9D", "#8A8A8A")
    val ACCENT get() = pick("#60CDFF", "#005FB8")
    val ACCENT_PRESSED get() = pick("#42A5D8", "#1A6FC0")
    val ON_ACCENT get() = pick("#000000", "#FFFFFF")
    val SUCCESS get() = pick("#6CCB5F", "#0F7B0F")
    val WARNING get() = pick("#FCE100", "#9D5D00")
    val DANGER get() = pick("#FF99A4", "#C42B1C")
    val DANGER_FILL get() = pick("#442726", "#FDE7E9")

    const val CONTROL_RADIUS = 4f
    const val OVERLAY_RADIUS = 8f
}