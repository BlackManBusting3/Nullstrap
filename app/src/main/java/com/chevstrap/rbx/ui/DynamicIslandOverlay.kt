package com.chevstrap.rbx.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.integrations.DynamicIslandInfo

object DynamicIslandOverlay {

    private const val TOP_MARGIN_DP = 24
    private const val ART_SIZE_PX = 128

    private val mainHandler = Handler(Looper.getMainLooper())

    private var currentView: View? = null

    fun show(
        context: Context,
        info: DynamicIslandInfo
    ) {
        val app = context.applicationContext

        mainHandler.post {
            showOnMain(app, info)
        }
    }

    fun dismiss() {
        mainHandler.post {
            dismissOnMain()
        }
    }

    private fun showOnMain(
        context: Context,
        info: DynamicIslandInfo
    ) {
        if (!Settings.canDrawOverlays(context)) {
            dismissOnMain()
            return
        }

        val windowManager = getWindowManager(context) ?: return
        val existingView = currentView

        if (existingView != null) {
            updateViews(existingView, info)
            return
        }

        val view =
            LayoutInflater.from(context).inflate(
                R.layout.dynamic_island_overlay,
                null
            ) ?: return

        updateViews(view, info)

        val params =
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dpToPx(context, TOP_MARGIN_DP)
            }

        try {
            windowManager.addView(view, params)
            currentView = view
        } catch (e: Exception) {
            App.logger.writeLine(
                "DynamicIslandOverlay::show",
                "Failed to add overlay: ${e.message}"
            )
        }
    }

    private fun updateViews(
        view: View,
        info: DynamicIslandInfo
    ) {
        view.findViewById<TextView>(
            R.id.dynamic_island_title
        ).text = info.title

        view.findViewById<TextView>(
            R.id.dynamic_island_time
        ).text = info.time

        view.findViewById<TextView>(
            R.id.dynamic_island_artist
        ).text = info.artist

        view.findViewById<TextView>(
            R.id.dynamic_island_app
        ).text = info.app

        val artwork =
            view.findViewById<ImageView>(
                R.id.dynamic_island_art
            )

        val bitmap = info.artwork
        if (bitmap != null) {
            artwork.setImageBitmap(
                scaleBitmap(bitmap)
            )
        } else {
            artwork.setImageResource(
                R.drawable.ic_launcher_foreground
            )
        }
    }

    private fun dismissOnMain() {
        val view = currentView ?: return
        val windowManager =
            getWindowManager(view.context) ?: return

        currentView = null

        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
        }
    }

    private fun getWindowManager(
        context: Context
    ): WindowManager? =
        context.getSystemService(
            Context.WINDOW_SERVICE
        ) as? WindowManager

    private fun scaleBitmap(bitmap: Bitmap): Bitmap {
        val ratio =
            minOf(
                ART_SIZE_PX.toFloat() / bitmap.width,
                ART_SIZE_PX.toFloat() / bitmap.height,
                1f
            )

        if (ratio >= 1f) return bitmap

        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio)
                .toInt()
                .coerceAtLeast(1),
            (bitmap.height * ratio)
                .toInt()
                .coerceAtLeast(1),
            true
        )
    }

    private fun dpToPx(
        context: Context,
        dp: Int
    ): Int =
        (dp * context.resources.displayMetrics.density).toInt()
}
