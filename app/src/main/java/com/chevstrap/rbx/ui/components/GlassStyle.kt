package com.chevstrap.rbx.ui.components

import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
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

        val highlight = if (FluentTheme.liquidGlassEnabled) {
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf("#18FFFFFF".toColorInt(), "#04FFFFFF".toColorInt(), Color.TRANSPARENT)
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
            }
        } else {
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(Color.TRANSPARENT)
            }
        }

        return LayerDrawable(
            arrayOf<Drawable>(base, highlight)
        ).apply {
            setLayerInset(
                1,
                strokeWidth,
                strokeWidth,
                strokeWidth,
                strokeWidth
            )
        }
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
        return Color.TRANSPARENT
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

    private data class SolidPalette(
        val color: Int,
        val stroke: Int
    )
}
