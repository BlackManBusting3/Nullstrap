package com.chevstrap.rbx.ui.components

import android.content.res.Configuration
import kotlin.math.roundToInt

object ResponsiveLayout {
    const val WIDE_SCREEN_WIDTH_DP = 600

    private const val COMPACT_LANDSCAPE_WIDTH_DP = 900
    private const val MIN_SIDEBAR_WIDTH_DP = 150
    private const val MAX_SMALL_SIDEBAR_WIDTH_DP = 200
    private const val MAX_COMPACT_SIDEBAR_WIDTH_DP = 280
    private const val LARGE_SIDEBAR_WIDTH_DP = 340

    fun isSmallMode(configuration: Configuration): Boolean {
        return configuration.screenWidthDp < WIDE_SCREEN_WIDTH_DP
    }

    fun isCompactLandscape(configuration: Configuration): Boolean {
        return configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
                configuration.screenWidthDp < COMPACT_LANDSCAPE_WIDTH_DP
    }

    fun showMenuLabels(configuration: Configuration): Boolean {
        return configuration.screenWidthDp >= 420
    }

    fun sidebarWidthDp(configuration: Configuration): Int {
        val width = configuration.screenWidthDp.coerceAtLeast(320)

        return when {
            width < 420 -> {
                (width * 0.48f).roundToInt()
                    .coerceIn(MIN_SIDEBAR_WIDTH_DP, MAX_SMALL_SIDEBAR_WIDTH_DP)
            }

            width < WIDE_SCREEN_WIDTH_DP -> {
                MAX_SMALL_SIDEBAR_WIDTH_DP
            }

            width < COMPACT_LANDSCAPE_WIDTH_DP -> {
                (width * 0.34f).roundToInt()
                    .coerceIn(210, MAX_COMPACT_SIDEBAR_WIDTH_DP)
            }

            else -> {
                LARGE_SIDEBAR_WIDTH_DP
            }
        }
    }

    fun mainLogoWidthDp(configuration: Configuration): Int {
        return when {
            isCompactLandscape(configuration) -> 140
            configuration.screenWidthDp >= COMPACT_LANDSCAPE_WIDTH_DP -> 200
            else -> 170
        }
    }

    fun mainLogoMarginDp(configuration: Configuration): Int {
        return if (isCompactLandscape(configuration)) {
            16
        } else {
            30
        }
    }

    fun mainPaddingDp(configuration: Configuration): Int {
        return if (configuration.screenWidthDp < 420) {
            8
        } else {
            10
        }
    }
}
