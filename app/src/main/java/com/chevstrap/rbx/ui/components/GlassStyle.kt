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
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                palette.colors
            ).apply {
                cornerRadius = radius
                setStroke(strokeWidth, palette.stroke)
            }

        val highlight =
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(palette.highlight, Color.TRANSPARENT)
            ).apply {
                cornerRadius = radius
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

        drawable.setOrientation(
            GradientDrawable.Orientation.TOP_BOTTOM
        )

        drawable.setColors(palette.colors)
        drawable.cornerRadius = radiusDp * density
        drawable.setStroke(strokeWidth, palette.stroke)

        return drawable
    }

    @JvmStatic
    fun strokeColor(isDark: Boolean): Int {
        return if (isDark) {
            "#59FFFFFF".toColorInt()
        } else {
            "#80FFFFFF".toColorInt()
        }
    }

    @JvmStatic
    fun highlightColor(isDark: Boolean): Int {
        return if (isDark) {
            "#26FFFFFF".toColorInt()
        } else {
            "#66FFFFFF".toColorInt()
        }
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
            GlassStyleVariant.PANEL -> 22f
            GlassStyleVariant.BUTTON -> 30f
            GlassStyleVariant.TEXTBOX -> 20f
            GlassStyleVariant.DROPDOWN -> 30f
            GlassStyleVariant.ACCENT -> 30f
            GlassStyleVariant.NEUTRAL -> 30f
            GlassStyleVariant.MENU_ACTIVE -> 14f
            GlassStyleVariant.MENU_INACTIVE -> 10f
        }
    }

    private fun palette(
        variant: GlassStyleVariant
    ): GlassPalette {
        val isDark =
            App.config.data.appThemeInApp == "dark"

        return when (variant) {
            GlassStyleVariant.PANEL -> {
                if (isDark) {
                    GlassPalette(
                        colors = intArrayOf(
                            "#401A1A22".toColorInt(),
                            "#33111118".toColorInt(),
                            "#266A1FB0".toColorInt()
                        ),
                        stroke = "#40FFFFFF".toColorInt(),
                        highlight = "#1FFFFFFF".toColorInt()
                    )
                } else {
                    GlassPalette(
                        colors = intArrayOf(
                            "#CCFFFFFF".toColorInt(),
                            "#99F3ECFF".toColorInt(),
                            "#66E8DDF5".toColorInt()
                        ),
                        stroke = "#66FFFFFF".toColorInt(),
                        highlight = "#4DFFFFFF".toColorInt()
                    )
                }
            }

            GlassStyleVariant.BUTTON -> {
                if (isDark) {
                    GlassPalette(
                        colors = intArrayOf(
                            "#4D202028".toColorInt(),
                            "#3A15151C".toColorInt(),
                            "#2A6A1FB0".toColorInt()
                        ),
                        stroke = "#59FFFFFF".toColorInt(),
                        highlight = "#26FFFFFF".toColorInt()
                    )
                } else {
                    GlassPalette(
                        colors = intArrayOf(
                            "#E6FFFFFF".toColorInt(),
                            "#B3EFE7FF".toColorInt(),
                            "#80E8DDF5".toColorInt()
                        ),
                        stroke = "#80FFFFFF".toColorInt(),
                        highlight = "#66FFFFFF".toColorInt()
                    )
                }
            }

            GlassStyleVariant.TEXTBOX -> {
                if (isDark) {
                    GlassPalette(
                        colors = intArrayOf(
                            "#331A1A22".toColorInt(),
                            "#26111118".toColorInt(),
                            "#1F6A1FB0".toColorInt()
                        ),
                        stroke = "#40FFFFFF".toColorInt(),
                        highlight = "#1FFFFFFF".toColorInt()
                    )
                } else {
                    GlassPalette(
                        colors = intArrayOf(
                            "#B3FFFFFF".toColorInt(),
                            "#80F7F1FF".toColorInt(),
                            "#66E8DDF5".toColorInt()
                        ),
                        stroke = "#66FFFFFF".toColorInt(),
                        highlight = "#4DFFFFFF".toColorInt()
                    )
                }
            }

            GlassStyleVariant.DROPDOWN -> {
                if (isDark) {
                    GlassPalette(
                        colors = intArrayOf(
                            "#3D262626".toColorInt(),
                            "#2A1F1F26".toColorInt(),
                            "#206A1FB0".toColorInt()
                        ),
                        stroke = "#4DFFFFFF".toColorInt(),
                        highlight = "#26FFFFFF".toColorInt()
                    )
                } else {
                    GlassPalette(
                        colors = intArrayOf(
                            "#CCFFFFFF".toColorInt(),
                            "#99F7F1FF".toColorInt(),
                            "#66DADADA".toColorInt()
                        ),
                        stroke = "#66FFFFFF".toColorInt(),
                        highlight = "#4DFFFFFF".toColorInt()
                    )
                }
            }

            GlassStyleVariant.ACCENT -> {
                if (isDark) {
                    GlassPalette(
                        colors = intArrayOf(
                            "#D96A1FB0".toColorInt(),
                            "#B2550FA0".toColorInt(),
                            "#99330D70".toColorInt()
                        ),
                        stroke = "#80FFFFFF".toColorInt(),
                        highlight = "#3DFFFFFF".toColorInt()
                    )
                } else {
                    GlassPalette(
                        colors = intArrayOf(
                            "#E6B55CFF".toColorInt(),
                            "#B3A259FF".toColorInt(),
                            "#806A1FB0".toColorInt()
                        ),
                        stroke = "#99FFFFFF".toColorInt(),
                        highlight = "#66FFFFFF".toColorInt()
                    )
                }
            }

            GlassStyleVariant.NEUTRAL -> {
                if (isDark) {
                    GlassPalette(
                        colors = intArrayOf(
                            "#D91A1A1F".toColorInt(),
                            "#B3141418".toColorInt(),
                            "#990D0D10".toColorInt()
                        ),
                        stroke = "#59FFFFFF".toColorInt(),
                        highlight = "#26FFFFFF".toColorInt()
                    )
                } else {
                    GlassPalette(
                        colors = intArrayOf(
                            "#CC1A1A1F".toColorInt(),
                            "#B3141418".toColorInt(),
                            "#990D0D10".toColorInt()
                        ),
                        stroke = "#59FFFFFF".toColorInt(),
                        highlight = "#26FFFFFF".toColorInt()
                    )
                }
            }

            GlassStyleVariant.MENU_ACTIVE -> {
                if (isDark) {
                    GlassPalette(
                        colors = intArrayOf(
                            "#B3661FB0".toColorInt(),
                            "#804D1690".toColorInt(),
                            "#66330D70".toColorInt()
                        ),
                        stroke = "#59FFFFFF".toColorInt(),
                        highlight = "#26FFFFFF".toColorInt()
                    )
                } else {
                    GlassPalette(
                        colors = intArrayOf(
                            "#CCE8DDF5".toColorInt(),
                            "#99D8C7F0".toColorInt(),
                            "#66B55CFF".toColorInt()
                        ),
                        stroke = "#80FFFFFF".toColorInt(),
                        highlight = "#66FFFFFF".toColorInt()
                    )
                }
            }

            GlassStyleVariant.MENU_INACTIVE -> {
                if (isDark) {
                    GlassPalette(
                        colors = intArrayOf(
                            "#1AFFFFFF".toColorInt(),
                            "#14FFFFFF".toColorInt(),
                            "#0DFFFFFF".toColorInt()
                        ),
                        stroke = "#26FFFFFF".toColorInt(),
                        highlight = "#14FFFFFF".toColorInt()
                    )
                } else {
                    GlassPalette(
                        colors = intArrayOf(
                            "#33FFFFFF".toColorInt(),
                            "#26FFFFFF".toColorInt(),
                            "#1AFFFFFF".toColorInt()
                        ),
                        stroke = "#59FFFFFF".toColorInt(),
                        highlight = "#4DFFFFFF".toColorInt()
                    )
                }
            }
        }
    }

    private data class GlassPalette(
        val colors: IntArray,
        val stroke: Int,
        val highlight: Int
    )
}
