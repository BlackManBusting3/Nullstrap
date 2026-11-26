package com.chevstrap.rbx.ui.components

import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import androidx.core.graphics.toColorInt
import com.chevstrap.rbx.App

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

        val highlight =
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(Color.TRANSPARENT)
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
        return if (isDark) {
            "#2A3341".toColorInt()
        } else {
            "#D5DDE7".toColorInt()
        }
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
        return when (variant) {
            GlassStyleVariant.PANEL -> 18f
            GlassStyleVariant.BUTTON -> 14f
            GlassStyleVariant.TEXTBOX -> 14f
            GlassStyleVariant.DROPDOWN -> 14f
            GlassStyleVariant.ACCENT -> 14f
            GlassStyleVariant.NEUTRAL -> 14f
            GlassStyleVariant.MENU_ACTIVE -> 14f
            GlassStyleVariant.MENU_INACTIVE -> 14f
        }
    }

    private fun palette(
        variant: GlassStyleVariant
    ): SolidPalette {
        val isDark = App.config.data.appThemeInApp != "light"

        return if (isDark) {
            when (variant) {
                GlassStyleVariant.PANEL -> SolidPalette(
                    color = "#171C25".toColorInt(),
                    stroke = "#2A3341".toColorInt()
                )

                GlassStyleVariant.BUTTON -> SolidPalette(
                    color = "#171C25".toColorInt(),
                    stroke = "#2A3341".toColorInt()
                )

                GlassStyleVariant.TEXTBOX -> SolidPalette(
                    color = "#1D2430".toColorInt(),
                    stroke = "#2A3341".toColorInt()
                )

                GlassStyleVariant.DROPDOWN -> SolidPalette(
                    color = "#1D2430".toColorInt(),
                    stroke = "#2A3341".toColorInt()
                )

                GlassStyleVariant.ACCENT -> SolidPalette(
                    color = "#A78BFA".toColorInt(),
                    stroke = "#C4B5FD".toColorInt()
                )

                GlassStyleVariant.NEUTRAL -> SolidPalette(
                    color = "#1D2430".toColorInt(),
                    stroke = "#2A3341".toColorInt()
                )

                GlassStyleVariant.MENU_ACTIVE -> SolidPalette(
                    color = "#241C3A".toColorInt(),
                    stroke = "#A78BFA".toColorInt()
                )

                GlassStyleVariant.MENU_INACTIVE -> SolidPalette(
                    color = "#171C25".toColorInt(),
                    stroke = "#2A3341".toColorInt()
                )
            }
        } else {
            when (variant) {
                GlassStyleVariant.PANEL -> SolidPalette(
                    color = "#F5F7FB".toColorInt(),
                    stroke = "#D5DDE7".toColorInt()
                )

                GlassStyleVariant.BUTTON -> SolidPalette(
                    color = "#FFFFFF".toColorInt(),
                    stroke = "#D5DDE7".toColorInt()
                )

                GlassStyleVariant.TEXTBOX -> SolidPalette(
                    color = "#FFFFFF".toColorInt(),
                    stroke = "#D5DDE7".toColorInt()
                )

                GlassStyleVariant.DROPDOWN -> SolidPalette(
                    color = "#FFFFFF".toColorInt(),
                    stroke = "#D5DDE7".toColorInt()
                )

                GlassStyleVariant.ACCENT -> SolidPalette(
                    color = "#8B5CF6".toColorInt(),
                    stroke = "#A78BFA".toColorInt()
                )

                GlassStyleVariant.NEUTRAL -> SolidPalette(
                    color = "#ECEFF5".toColorInt(),
                    stroke = "#D5DDE7".toColorInt()
                )

                GlassStyleVariant.MENU_ACTIVE -> SolidPalette(
                    color = "#EDE9FE".toColorInt(),
                    stroke = "#8B5CF6".toColorInt()
                )

                GlassStyleVariant.MENU_INACTIVE -> SolidPalette(
                    color = "#FFFFFF".toColorInt(),
                    stroke = "#D5DDE7".toColorInt()
                )
            }
        }
    }

    private data class SolidPalette(
        val color: Int,
        val stroke: Int
    )
}
