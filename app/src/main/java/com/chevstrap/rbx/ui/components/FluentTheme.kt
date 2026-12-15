package com.chevstrap.rbx.ui.components

import com.chevstrap.rbx.App

object FluentTheme {

    val isMidnight: Boolean get() = App.config.data.appThemeInApp == "midnight"

    val isDark: Boolean get() = App.config.data.appThemeInApp != "light"
    val compactGuiEnabled: Boolean get() = App.config.data.compactGuiEnabled

    fun density(compact: Float, legacy: Float): Float = if (compactGuiEnabled) compact else legacy

    private fun pick(midnight: String, dark: String, light: String): String {
        return when {
            isMidnight -> midnight
            isDark -> dark
            else -> light
        }
    }

    val BG get() = pick("#09090B", "#09090B", "#F3F3F3")
    val LAYER get() = pick("#18181B", "#18181B", "#F9F9F9")
    val LAYER_STROKE get() = pick("#27272A", "#27272A", "#E5E5E5")
    val SURFACE get() = pick("#18181B", "#18181B", "#FFFFFF")
    val SURFACE_2 get() = pick("#27272A", "#27272A", "#FBFBFB")
    val SURFACE_3 get() = pick("#3F3F46", "#3F3F46", "#F0F0F0")
    val SUBTLE_FILL get() = pick("#27272A", "#27272A", "#EAEAEA")
    val BORDER get() = pick("#27272A", "#27272A", "#E5E5E5")
    val BORDER_STRONG get() = pick("#3F3F46", "#3F3F46", "#D1D1D1")
    val TEXT get() = pick("#FAFAFA", "#FAFAFA", "#1A1A1A")
    val MUTED get() = pick("#A1A1AA", "#A1A1AA", "#5D5D5D")
    val SUBTLE get() = pick("#71717A", "#71717A", "#8A8A8A")
    val ACCENT get() = pick("#3B82F6", "#3B82F6", "#005FB8")
    val ACCENT_PRESSED get() = pick("#2563EB", "#2563EB", "#1A6FC0")
    val ON_ACCENT get() = pick("#FFFFFF", "#FFFFFF", "#FFFFFF")
    val ACCENT_FILL get() = pick("#1A3B82F6", "#1A3B82F6", "#1A005FB8")
    val INFO get() = pick("#60A5FA", "#60A5FA", "#005FB8")
    val INFO_FILL get() = pick("#1A3B82F6", "#1A3B82F6", "#1A005FB8")
    val INFO_STROKE get() = pick("#333B82F6", "#333B82F6", "#33005FB8")
    val SUCCESS get() = pick("#34D399", "#34D399", "#0F7B0F")
    val SUCCESS_FILL get() = pick("#1A10B981", "#1A10B981", "#1A0F7B0F")
    val SUCCESS_STROKE get() = pick("#3310B981", "#3310B981", "#330F7B0F")
    val WARNING get() = pick("#FBBF24", "#FBBF24", "#9D5D00")
    val DANGER get() = pick("#F87171", "#F87171", "#C42B1C")
    val DANGER_FILL get() = pick("#2A1414", "#2A1414", "#FDE7E9")
    val SWITCH_TRACK_OFF get() = pick("#27272A", "#27272A", "#00000000")
    val SWITCH_THUMB_OFF get() = pick("#A1A1AA", "#A1A1AA", "#5D5D5D")

    const val CONTROL_RADIUS = 8f
    const val CARD_RADIUS = 12f
    const val BUTTON_RADIUS = 10f
    const val HERO_RADIUS = 16f
    const val OVERLAY_RADIUS = 12f
}
