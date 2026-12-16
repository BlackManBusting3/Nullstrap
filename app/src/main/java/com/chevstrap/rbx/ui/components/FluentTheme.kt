package com.chevstrap.rbx.ui.components

import com.chevstrap.rbx.App

object FluentTheme {

    val isMidnight: Boolean get() = App.config.data.appThemeInApp == "midnight"

    val isDark: Boolean get() = App.config.data.appThemeInApp != "light"
    val compactGuiEnabled: Boolean get() = App.config.data.compactGuiEnabled
    val liquidGlassEnabled: Boolean get() = App.config.data.liquidGlassEnabled

    fun density(compact: Float, regular: Float): Float = if (compactGuiEnabled) compact else regular

    private fun pick(dark: String, midnight: String, light: String): String {
        val darkValue = if (compactGuiEnabled) compactDark(dark) else dark
        val midnightValue = if (compactGuiEnabled) compactDark(midnight) else midnight
        val lightValue = if (compactGuiEnabled) compactLight(light) else light
        return when {
            isMidnight -> midnightValue
            isDark -> darkValue
            else -> lightValue
        }
    }

    private fun compactDark(value: String): String = when (value.uppercase()) {
        "#1A1A1A", "#111111", "#202020", "#2A1D32", "#1E1425" -> "#09090B"
        "#222222", "#1C1C1C", "#3A2847", "#251A2D" -> "#18181B"
        "#2C2C2C", "#2A2A2A", "#4A325A", "#2E2038" -> "#27272A"
        "#333333", "#3F3F3F", "#5A3D6E", "#3A2947" -> "#3F3F46"
        "#454545", "#5C4568", "#4A3558" -> "#52525B"
        "#DAB2FF", "#A78BFA" -> "#A78BFA"
        "#E6CAFF", "#C4B5FD" -> "#C4B5FD"
        "#2C2138", "#291C35", "#211726", "#1A121F" -> "#27272A"
        "#FFFFFF", "#FAFAFA" -> "#FAFAFA"
        "#C8C8C8", "#D4D4D4", "#A1A1AA" -> "#A1A1AA"
        "#9A9A9A", "#8A8A8A", "#71717A" -> "#71717A"
        "#121212" -> "#18181B"
        "#1E1E1E" -> "#27272A"
        "#3A3A3A" -> "#3F3F46"
        "#5A5A5A" -> "#52525B"
        else -> value
    }

    private fun compactLight(value: String): String = when (value.uppercase()) {
        "#F3F3F3", "#FFFFFF" -> "#FAFAFA"
        "#FAFAFA" -> "#FFFFFF"
        "#F3F4F6", "#F0F0F0" -> "#F4F4F5"
        "#E5E5E5", "#D1D5DB" -> "#E4E4E7"
        "#CFCFCF", "#9CA3AF" -> "#D4D4D8"
        "#8A8A8A", "#6B7280" -> "#71717A"
        "#5D5D5D", "#4B5563" -> "#52525B"
        "#1A1A1A", "#111827" -> "#18181B"
        "#6D28D9" -> "#7C3AED"
        "#7C3AED" -> "#9333EA"
        "#EEE8FF" -> "#FAF5FF"
        else -> value
    }

    val BG get() = pick("#09090B", "#09090B", "#FAFAFA")
    val LAYER get() = pick("#18181B", "#18181B", "#FFFFFF")
    val LAYER_STROKE get() = pick("#3F3F46", "#3F3F46", "#D4D4D8")
    val SURFACE get() = pick("#18181B", "#18181B", "#FFFFFF")
    val SURFACE_2 get() = pick("#27272A", "#27272A", "#F4F4F5")
    val SURFACE_3 get() = pick("#27272A", "#27272A", "#F4F4F5")
    val BORDER get() = pick("#27272A", "#27272A", "#E4E4E7")
    val BORDER_STRONG get() = pick("#3F3F46", "#3F3F46", "#D4D4D8")
    val TEXT get() = pick("#FAFAFA", "#FAFAFA", "#18181B")
    val MUTED get() = pick("#A1A1AA", "#A1A1AA", "#71717A")
    val SUBTLE get() = pick("#71717A", "#71717A", "#A1A1AA")
    val ACCENT get() = pick("#A78BFA", "#A78BFA", "#7C3AED")
    val ACCENT_PRESSED get() = pick("#8B5CF6", "#8B5CF6", "#6D28D9")
    val ACCENT_FILL get() = pick("#2E1065", "#2E1065", "#F3E8FF")
    val ON_ACCENT get() = pick("#FFFFFF", "#FFFFFF", "#FFFFFF")
    val INFO get() = pick("#A78BFA", "#A78BFA", "#7C3AED")
    val INFO_FILL get() = pick("#2E1065", "#2E1065", "#F3E8FF")
    val INFO_STROKE get() = pick("#6D28D9", "#6D28D9", "#D8B4FE")
    val SUCCESS get() = pick("#34D399", "#34D399", "#059669")
    val SUCCESS_FILL get() = pick("#052E1C", "#052E1C", "#ECFDF5")
    val SUCCESS_STROKE get() = pick("#065F46", "#065F46", "#A7F3D0")
    val SUBTLE_FILL get() = pick("#27272A", "#27272A", "#F4F4F5")
    val WARNING get() = pick("#FBBF24", "#FBBF24", "#D97706")
    val DANGER get() = pick("#F87171", "#F87171", "#DC2626")
    val DANGER_FILL get() = pick("#2A1414", "#2A1414", "#FEF2F2")
    val SWITCH_TRACK_OFF get() = pick("#3F3F46", "#3F3F46", "#D4D4D8")
    val SWITCH_THUMB_OFF get() = pick("#A1A1AA", "#A1A1AA", "#71717A")

    const val CONTROL_RADIUS = 8f
    const val CARD_RADIUS = 12f
    const val BUTTON_RADIUS = 10f
    const val HERO_RADIUS = 16f
    const val OVERLAY_RADIUS = 12f
}
