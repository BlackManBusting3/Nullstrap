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

        if (!FluentTheme.liquidGlassEnabled) {
            val transparent = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(Color.TRANSPARENT)
            }
            return LayerDrawable(
                arrayOf<Drawable>(base, transparent)
            ).apply {
                setLayerInset(1, strokeWidth, strokeWidth, strokeWidth, strokeWidth)
            }
        }

        val glossColors = glassGloss(variant, FluentTheme.isDark)
            ?: return base

        val gloss = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            glossColors
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
        }

        return LayerDrawable(
            arrayOf<Drawable>(base, gloss)
        ).apply {
            setLayerInset(1, strokeWidth, strokeWidth, strokeWidth, strokeWidth)
        }
    }

    private fun glassGloss(variant: GlassStyleVariant, isDark: Boolean): IntArray? {
        return when (variant) {
            GlassStyleVariant.PANEL -> if (isDark) {
                intArrayOf("#24FFFFFF".toColorInt(), "#08FFFFFF".toColorInt(), Color.TRANSPARENT)
            } else {
                intArrayOf("#5AFFFFFF".toColorInt(), "#16FFFFFF".toColorInt(), Color.TRANSPARENT)
            }
            GlassStyleVariant.ACCENT, GlassStyleVariant.MENU_ACTIVE -> intArrayOf(
                "#33FFFFFF".toColorInt(),
                "#12FFFFFF".toColorInt(),
                Color.TRANSPARENT
            )
            GlassStyleVariant.BUTTON,
            GlassStyleVariant.TEXTBOX,
            GlassStyleVariant.DROPDOWN,
            GlassStyleVariant.NEUTRAL,
            GlassStyleVariant.MENU_INACTIVE -> if (isDark) {
                intArrayOf("#24FFFFFF".toColorInt(), "#0AFFFFFF".toColorInt(), Color.TRANSPARENT)
            } else {
                intArrayOf("#7AFFFFFF".toColorInt(), "#1FFFFFFF".toColorInt(), Color.TRANSPARENT)
            }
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
        if (!FluentTheme.liquidGlassEnabled) return Color.TRANSPARENT
        return (if (isDark) "#24FFFFFF" else "#7AFFFFFF").toColorInt()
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
