package com.chevstrap.rbx.ui.components

import com.chevstrap.rbx.App
import com.chevstrap.rbx.R

object FluentTheme {

    val isMidnight: Boolean get() = App.config.data.appThemeInApp == "midnight"

    val isBlossom: Boolean get() = App.config.data.appThemeInApp.startsWith("blossom-")
    val blossomBackground: Int get() = when (App.config.data.appThemeInApp) {
        "blossom-light" -> R.drawable.background_blossom_light
        "blossom-dark" -> R.drawable.background_blossom_dark
        "blossom-gradient" -> R.drawable.background_blossom_gradient
        else -> 0
    }
    val isDark: Boolean get() = App.config.data.appThemeInApp !in setOf("light", "blossom-light", "blossom-gradient")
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

    private fun legacy(midnight: String, dark: String, light: String) = when {
        isMidnight -> midnight
        isDark -> dark
        else -> light
    }
    private fun theme(compact: String, midnight: String, dark: String, light: String) =
        if (compactGuiEnabled) compact else legacy(midnight, dark, light)
    private val glassSurface get() = if (compactGuiEnabled) {
        if (isDark) "#D91C1C1C" else "#E6FFFFFF"
    } else if (isDark) "#80303030" else "#99FFFFFF"
    private val glassRaised get() = if (compactGuiEnabled) {
        if (isDark) "#E6383838" else "#F2FFFFFF"
    } else if (isDark) "#99505050" else "#B3FFFFFF"
    private val glassBorder get() = if (isDark) "#55FFFFFF" else "#55FFFFFF"

    private fun blossom(dark: String, light: String) = if (isDark) dark else light
    val BG get() = if (isBlossom) blossom("#21111D", "#FFF5F8") else theme(pick("#09090B", "#09090B", "#FAFAFA"), "#050408", "#09090B", "#F3F3F3")
    val LAYER get() = if (liquidGlassEnabled) glassSurface else if (isBlossom) blossom("#35202F", "#FFF7FA") else theme(pick("#18181B", "#18181B", "#FFFFFF"), "#100F17", "#18181B", "#F9F9F9")
    val LAYER_STROKE get() = if (liquidGlassEnabled) glassBorder else if (isBlossom) blossom("#684256", "#EAC8D5") else theme(pick("#3F3F46", "#3F3F46", "#D4D4D8"), "#211E2A", "#27272A", "#E5E5E5")
    val SURFACE get() = if (liquidGlassEnabled) glassSurface else if (isBlossom) blossom("#3A2432", "#FFFBFC") else theme(pick("#18181B", "#18181B", "#FFFFFF"), "#111017", "#18181B", "#FFFFFF")
    val SURFACE_2 get() = if (liquidGlassEnabled) glassRaised else if (isBlossom) blossom("#4B2D3F", "#FCEBF1") else theme(pick("#27272A", "#27272A", "#F4F4F5"), "#1B1923", "#27272A", "#FBFBFB")
    val SURFACE_3 get() = if (liquidGlassEnabled) glassRaised else if (isBlossom) blossom("#604052", "#F7DCE7") else theme(pick("#27272A", "#27272A", "#F4F4F5"), "#292632", "#3F3F46", "#F0F0F0")
    val BORDER get() = if (liquidGlassEnabled) glassBorder else if (isBlossom) blossom("#634252", "#F0D3DF") else theme(pick("#27272A", "#27272A", "#E4E4E7"), "#262430", "#27272A", "#E5E5E5")
    val BORDER_STRONG get() = if (liquidGlassEnabled) glassBorder else if (isBlossom) blossom("#86586F", "#DFAFC2") else theme(pick("#3F3F46", "#3F3F46", "#D4D4D8"), "#383444", "#3F3F46", "#D1D1D1")
    val TEXT get() = if (isBlossom) blossom("#FFF2F7", "#431B2F") else theme(pick("#FAFAFA", "#FAFAFA", "#18181B"), "#F7F4FF", "#FAFAFA", "#1A1A1A")
    val MUTED get() = if (isBlossom) blossom("#D7BBC9", "#785365") else theme(pick("#A1A1AA", "#A1A1AA", "#71717A"), "#AAA6B8", "#A1A1AA", "#5D5D5D")
    val SUBTLE get() = if (isBlossom) blossom("#C9A7B8", "#80596B") else theme(pick("#71717A", "#71717A", "#A1A1AA"), "#767181", "#71717A", "#8A8A8A")
    val ACCENT get() = if (isBlossom) blossom("#F9A8C7", "#A51D56") else theme(pick("#A78BFA", "#A78BFA", "#7C3AED"), "#A78BFA", "#3B82F6", "#005FB8")
    val ACCENT_PRESSED get() = if (isBlossom) blossom("#F472A7", "#871441") else theme(pick("#8B5CF6", "#8B5CF6", "#6D28D9"), "#8B5CF6", "#2563EB", "#1A6FC0")
    val ACCENT_FILL get() = if (liquidGlassEnabled) glassSurface else if (isBlossom) blossom("#603248", "#F9DCE8") else theme(pick("#2E1065", "#2E1065", "#F3E8FF"), "#1AA78BFA", "#1A3B82F6", "#1A005FB8")
    val ON_ACCENT get() = if (isBlossom && isDark) "#321020" else "#FFFFFF"
    val INFO get() = if (isBlossom) ACCENT else theme(pick("#A78BFA", "#A78BFA", "#7C3AED"), "#A78BFA", "#60A5FA", "#005FB8")
    val INFO_FILL get() = if (isBlossom) ACCENT_FILL else theme(pick("#2E1065", "#2E1065", "#F3E8FF"), "#1AA78BFA", "#1A3B82F6", "#1A005FB8")
    val INFO_STROKE get() = if (isBlossom) BORDER_STRONG else theme(pick("#6D28D9", "#6D28D9", "#D8B4FE"), "#33A78BFA", "#333B82F6", "#33005FB8")
    val SUCCESS get() = theme(pick("#34D399", "#34D399", "#059669"), "#34D399", "#34D399", "#0F7B0F")
    val SUCCESS_FILL get() = theme(pick("#052E1C", "#052E1C", "#ECFDF5"), "#1A10B981", "#1A10B981", "#1A0F7B0F")
    val SUCCESS_STROKE get() = theme(pick("#065F46", "#065F46", "#A7F3D0"), "#3310B981", "#3310B981", "#330F7B0F")
    val SUBTLE_FILL get() = if (liquidGlassEnabled) glassSurface else if (isBlossom) SURFACE_2 else theme(pick("#27272A", "#27272A", "#F4F4F5"), "#171620", "#27272A", "#EAEAEA")
    val WARNING get() = theme(pick("#FBBF24", "#FBBF24", "#D97706"), "#FBBF24", "#FBBF24", "#9D5D00")
    val DANGER get() = theme(pick("#F87171", "#F87171", "#DC2626"), "#F87171", "#F87171", "#C42B1C")
    val DANGER_FILL get() = theme(pick("#2A1414", "#2A1414", "#FEF2F2"), "#2A1414", "#2A1414", "#FDE7E9")
    val SWITCH_TRACK_OFF get() = if (isBlossom) blossom("#684456", "#E8C5D3") else theme(pick("#3F3F46", "#3F3F46", "#D4D4D8"), "#27272A", "#27272A", "#00000000")
    val SWITCH_THUMB_OFF get() = if (isBlossom) blossom("#E6C4D4", "#80596B") else theme(pick("#A1A1AA", "#A1A1AA", "#71717A"), "#A1A1AA", "#A1A1AA", "#5D5D5D")

    const val CONTROL_RADIUS = 8f
    const val CARD_RADIUS = 12f
    const val BUTTON_RADIUS = 10f
    const val HERO_RADIUS = 16f
    const val OVERLAY_RADIUS = 12f
}
