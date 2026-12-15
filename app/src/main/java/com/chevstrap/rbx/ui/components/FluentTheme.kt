package com.chevstrap.rbx.ui.components

import com.chevstrap.rbx.App

object FluentTheme {

    val isMidnight: Boolean get() = App.config.data.appThemeInApp == "midnight"

    val isDark: Boolean get() = App.config.data.appThemeInApp != "light"
    val compactGuiEnabled: Boolean get() = App.config.data.compactGuiEnabled
    val liquidGlassEnabled: Boolean get() = App.config.data.liquidGlassEnabled

    fun density(compact: Float, legacy: Float): Float = if (compactGuiEnabled) compact else legacy

    private fun pick(midnight: String, dark: String, light: String): String {
        return when {
            isMidnight -> midnight
            isDark -> dark
            else -> light
        }
    }

    val BG get() = pick("#050408", "#09090B", "#F3F3F3")
    // Glass mode keeps panels readable but translucent enough for the tinted
    // backdrop to show through. GlassStyle layers sheen, rim and shade on top;
    // no backdrop blur is performed.
    val LAYER get() = if (liquidGlassEnabled) pick("#A80E0D14", "#A8141417", "#C2F7F7FA") else pick("#100F17", "#18181B", "#F9F9F9")
    val LAYER_STROKE get() = if (liquidGlassEnabled) pick("#33FFFFFF", "#2EFFFFFF", "#1F000000") else pick("#211E2A", "#27272A", "#E5E5E5")
    val SURFACE get() = if (liquidGlassEnabled) pick("#8A14121B", "#8A18181B", "#A6FFFFFF") else pick("#111017", "#18181B", "#FFFFFF")
    val SURFACE_2 get() = if (liquidGlassEnabled) pick("#9E1C1A26", "#9E27272A", "#B4FBFBFB") else pick("#1B1923", "#27272A", "#FBFBFB")
    val SURFACE_3 get() = if (liquidGlassEnabled) pick("#B0272533", "#B03F3F46", "#C0F0F0F0") else pick("#292632", "#3F3F46", "#F0F0F0")
    val SUBTLE_FILL get() = if (liquidGlassEnabled) pick("#14FFFFFF", "#14FFFFFF", "#0F000000") else pick("#171620", "#27272A", "#EAEAEA")
    val BORDER get() = if (liquidGlassEnabled) pick("#24FFFFFF", "#24FFFFFF", "#1A000000") else pick("#262430", "#27272A", "#E5E5E5")
    val BORDER_STRONG get() = if (liquidGlassEnabled) pick("#3DFFFFFF", "#3DFFFFFF", "#29000000") else pick("#383444", "#3F3F46", "#D1D1D1")
    val TEXT get() = pick("#F7F4FF", "#FAFAFA", "#1A1A1A")
    val MUTED get() = pick("#AAA6B8", "#A1A1AA", "#5D5D5D")
    val SUBTLE get() = pick("#767181", "#71717A", "#8A8A8A")
    val ACCENT get() = pick("#A78BFA", "#3B82F6", "#005FB8")
    val ACCENT_PRESSED get() = pick("#8B5CF6", "#2563EB", "#1A6FC0")
    val ON_ACCENT get() = pick("#FFFFFF", "#FFFFFF", "#FFFFFF")
    val ACCENT_FILL get() = pick("#1AA78BFA", "#1A3B82F6", "#1A005FB8")
    val INFO get() = pick("#A78BFA", "#60A5FA", "#005FB8")
    val INFO_FILL get() = pick("#1AA78BFA", "#1A3B82F6", "#1A005FB8")
    val INFO_STROKE get() = pick("#33A78BFA", "#333B82F6", "#33005FB8")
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
