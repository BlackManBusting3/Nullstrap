package com.chevstrap.rbx.ui.components

import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.toColorInt

enum class GlassStyleVariant {
    PANEL,
    BUTTON,
    TEXTBOX,
    DROPDOWN,
    ACCENT,
    NEUTRAL,
    MENU_ACTIVE,
    MENU_INACTIVE
}

/**
 * Builds the surfaces used across the launcher.
 *
 * In liquid glass mode a surface is composed of several calm layers: a
 * translucent fill, an ambient tint, a soft top-left light source, a top edge
 * sheen, a subtle bottom shade and an inner rim highlight. This fakes the
 * lighting of frosted glass with plain drawables, so it works on every
 * supported API level. No backdrop blur is performed.
 */
object GlassStyle {

    @JvmStatic
    fun apply(
        view: View,
        variant: GlassStyleVariant,
        radiusDp: Float = defaultRadiusDp(variant)
    ) {
        view.background = create(view, variant, radiusDp)
    }

    @JvmStatic
    fun create(
        view: View,
        variant: GlassStyleVariant,
        radiusDp: Float = defaultRadiusDp(variant)
    ): Drawable {
        val palette = palette(variant)
        val density = view.resources.displayMetrics.density
        val radius = radiusDp * density
        val strokeWidth = (density + 0.5f).toInt().coerceAtLeast(1)

        val base =
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(palette.color)
                setStroke(strokeWidth, palette.stroke)
            }

        if (!FluentTheme.liquidGlassEnabled) return base

        val glass = glassSpec(variant, FluentTheme.isDark)
        val layers = ArrayList<Drawable>(7)

        // Frosted fill with its hairline outer edge.
        layers.add(base)

        // Ambient tint: light gathers at the top, a whisper of shade settles
        // at the bottom so the pane reads as a physical sheet.
        layers.add(
            roundedGradient(
                GradientDrawable.Orientation.TOP_BOTTOM,
                radius,
                intArrayOf(
                    glass.topTint,
                    fade(glass.topTint, 0.35f),
                    Color.TRANSPARENT,
                    glass.bottomTint
                )
            )
        )

        // Soft light source near the top-left corner, like a window reflection.
        layers.add(
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setGradientType(GradientDrawable.RADIAL_GRADIENT)
                setGradientRadius(140f * density)
                setGradientCenter(0.18f, 0f)
                setColors(
                    intArrayOf(
                        glass.specular,
                        fade(glass.specular, 0.35f),
                        Color.TRANSPARENT
                    )
                )
            }
        )

        // Bright top edge that dissolves before the middle of the surface.
        layers.add(
            roundedGradient(
                GradientDrawable.Orientation.TOP_BOTTOM,
                radius,
                intArrayOf(
                    glass.sheen,
                    fade(glass.sheen, 0.42f),
                    fade(glass.sheen, 0.08f),
                    Color.TRANSPARENT
                )
            )
        )

        // Gentle depth at the bottom edge.
        layers.add(
            roundedGradient(
                GradientDrawable.Orientation.BOTTOM_TOP,
                radius,
                intArrayOf(
                    glass.shade,
                    fade(glass.shade, 0.4f),
                    Color.TRANSPARENT,
                    Color.TRANSPARENT
                )
            )
        )

        // Accent variants keep a faint colour bloom at the base.
        glass.accentGlow?.let { glow ->
            layers.add(
                roundedGradient(
                    GradientDrawable.Orientation.BOTTOM_TOP,
                    radius,
                    intArrayOf(glow, fade(glow, 0.25f), Color.TRANSPARENT)
                )
            )
        }

        // Inner rim: a thin, brighter edge inset from the outer stroke. This is
        // what makes the pane look like a polished sheet rather than a card.
        val rimInset = strokeWidth.coerceAtLeast(1)
        layers.add(
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = (radius - rimInset).coerceAtLeast(0f)
                setColor(Color.TRANSPARENT)
                setStroke(rimInset, glass.rim)
            }
        )

        return LayerDrawable(layers.toTypedArray()).apply {
            setLayerInset(layers.lastIndex, rimInset, rimInset, rimInset, rimInset)
        }
    }

    private fun roundedGradient(
        orientation: GradientDrawable.Orientation,
        radius: Float,
        colors: IntArray
    ): GradientDrawable {
        return GradientDrawable(orientation, colors).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
        }
    }

    private fun glassSpec(variant: GlassStyleVariant, isDark: Boolean): GlassSpec {
        val accent = isAccentVariant(variant)
        return GlassSpec(
            topTint = when {
                accent -> argb(0x33, 255, 255, 255)
                isDark -> argb(0x1A, 255, 255, 255)
                else -> argb(0x52, 255, 255, 255)
            },
            bottomTint = if (isDark) argb(0x0F, 0, 0, 0) else argb(0x0A, 0, 0, 0),
            specular = if (isDark) argb(0x12, 255, 255, 255) else argb(0x2E, 255, 255, 255),
            sheen = when {
                accent -> argb(0x3D, 255, 255, 255)
                isDark -> argb(0x2E, 255, 255, 255)
                else -> argb(0x66, 255, 255, 255)
            },
            shade = if (isDark) argb(0x38, 0, 0, 0) else argb(0x14, 0, 0, 0),
            rim = when {
                accent -> argb(0x59, 255, 255, 255)
                isDark -> argb(0x3A, 255, 255, 255)
                else -> argb(0x66, 255, 255, 255)
            },
            accentGlow = if (accent) {
                fade(FluentTheme.ACCENT.toColorInt(), if (isDark) 0.22f else 0.18f)
            } else {
                null
            }
        )
    }

    private fun isAccentVariant(variant: GlassStyleVariant): Boolean {
        return variant == GlassStyleVariant.ACCENT || variant == GlassStyleVariant.MENU_ACTIVE
    }

    private fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int {
        return Color.argb(alpha, red, green, blue)
    }

    private fun fade(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return ColorUtils.setAlphaComponent(color, alpha)
    }

    @JvmStatic
    fun configure(
        drawable: GradientDrawable,
        view: View,
        variant: GlassStyleVariant,
        radiusDp: Float = defaultRadiusDp(variant)
    ): GradientDrawable {
        val palette = palette(variant)
        val density = view.resources.displayMetrics.density
        val strokeWidth = (density + 0.5f).toInt().coerceAtLeast(1)

        drawable.shape = GradientDrawable.RECTANGLE
        drawable.cornerRadius = radiusDp * density
        drawable.setColor(palette.color)
        drawable.setStroke(strokeWidth, palette.stroke)

        return drawable
    }

    @JvmStatic
    fun strokeColor(isDark: Boolean): Int {
        return (if (isDark) FluentTheme.BORDER_STRONG else "#D1D1D1").toColorInt()
    }

    @JvmStatic
    fun highlightColor(isDark: Boolean): Int {
        if (!FluentTheme.liquidGlassEnabled) return Color.TRANSPARENT
        return (if (isDark) "#2EFFFFFF" else "#66FFFFFF").toColorInt()
    }

    @JvmStatic
    fun pxFromDp(
        view: View,
        valueDp: Float
    ): Int {
        return (valueDp * view.resources.displayMetrics.density + 0.5f)
            .toInt()
    }

    private fun defaultRadiusDp(
        variant: GlassStyleVariant
    ): Float {
        return if (variant == GlassStyleVariant.PANEL) FluentTheme.OVERLAY_RADIUS else FluentTheme.CONTROL_RADIUS
    }

    private fun palette(variant: GlassStyleVariant): SolidPalette {
        return when (variant) {
            GlassStyleVariant.PANEL -> SolidPalette(FluentTheme.LAYER.toColorInt(), FluentTheme.LAYER_STROKE.toColorInt())
            GlassStyleVariant.BUTTON -> SolidPalette(FluentTheme.SURFACE.toColorInt(), FluentTheme.BORDER.toColorInt())
            GlassStyleVariant.TEXTBOX -> SolidPalette(FluentTheme.SURFACE_2.toColorInt(), FluentTheme.BORDER_STRONG.toColorInt())
            GlassStyleVariant.DROPDOWN -> SolidPalette(FluentTheme.SURFACE_2.toColorInt(), FluentTheme.BORDER_STRONG.toColorInt())
            GlassStyleVariant.ACCENT -> SolidPalette(FluentTheme.ACCENT.toColorInt(), FluentTheme.ACCENT.toColorInt())
            GlassStyleVariant.NEUTRAL -> SolidPalette(FluentTheme.SURFACE_2.toColorInt(), FluentTheme.BORDER_STRONG.toColorInt())
            GlassStyleVariant.MENU_ACTIVE -> SolidPalette(FluentTheme.ACCENT_FILL.toColorInt(), FluentTheme.ACCENT.toColorInt())
            GlassStyleVariant.MENU_INACTIVE -> SolidPalette(FluentTheme.SURFACE.toColorInt(), FluentTheme.BORDER.toColorInt())
        }
    }

    private data class GlassSpec(
        val topTint: Int,
        val bottomTint: Int,
        val specular: Int,
        val sheen: Int,
        val shade: Int,
        val rim: Int,
        val accentGlow: Int?
    )

    private data class SolidPalette(
        val color: Int,
        val stroke: Int
    )
}
