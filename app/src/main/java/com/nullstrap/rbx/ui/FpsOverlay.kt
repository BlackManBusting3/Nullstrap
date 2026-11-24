package com.nullstrap.rbx.ui

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.TextView
import com.nullstrap.rbx.App
import com.nullstrap.rbx.R
import com.nullstrap.rbx.enums.OverlayPosition

object FpsOverlay {

    private const val MARGIN_DP = 16

    private val mainHandler = Handler(Looper.getMainLooper())

    private var currentView: TextView? = null
    private var currentParams: WindowManager.LayoutParams? = null
    private var currentGravity: Int? = null

    fun show(
        context: Context,
        text: String,
        position: String
    ) {
        val appContext = context.applicationContext

        mainHandler.post {
            showOnMain(appContext, text, position)
        }
    }

    fun dismiss() {
        mainHandler.post {
            dismissOnMain()
        }
    }

    private fun showOnMain(
        context: Context,
        text: String,
        position: String
    ) {
        if (!Settings.canDrawOverlays(context)) {
            dismissOnMain()
            return
        }

        val windowManager = getWindowManager(context) ?: return
        val gravity = gravityFor(position)
        val margin = dpToPx(context, MARGIN_DP)

        val existingView = currentView
        val existingParams = currentParams

        if (existingView != null && existingParams != null) {
            existingView.text = text

            if (currentGravity != gravity) {
                existingParams.gravity = gravity
                existingParams.x = margin
                existingParams.y = margin
                currentGravity = gravity

                try {
                    windowManager.updateViewLayout(existingView, existingParams)
                } catch (e: Exception) {
                    App.logger.writeLine(
                        "FpsOverlay::show",
                        "Failed to move overlay: ${e.message}"
                    )
                }
            }

            return
        }

        val view = LayoutInflater.from(context).inflate(
            R.layout.fps_overlay,
            null
        ) as? TextView ?: return

        view.text = text

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            this.gravity = gravity
            x = margin
            y = margin
        }

        try {
            windowManager.addView(view, params)
        } catch (e: Exception) {
            App.logger.writeLine(
                "FpsOverlay::show",
                "Failed to add overlay view: ${e.message}"
            )
            return
        }

        currentView = view
        currentParams = params
        currentGravity = gravity
    }

    private fun dismissOnMain() {
        val view = currentView ?: return
        val windowManager = getWindowManager(view.context) ?: return

        currentView = null
        currentParams = null
        currentGravity = null

        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
        }
    }

    private fun gravityFor(position: String): Int {
        val normalized = when (position) {
            "top_left", OverlayPosition.TopLeft.name -> OverlayPosition.TopLeft
            "top_right", OverlayPosition.TopRight.name -> OverlayPosition.TopRight
            "bottom_left", OverlayPosition.BottomLeft.name -> OverlayPosition.BottomLeft
            "bottom_right", OverlayPosition.BottomRight.name -> OverlayPosition.BottomRight
            else -> OverlayPosition.BottomRight
        }

        return when (normalized) {
            OverlayPosition.TopLeft -> Gravity.TOP or Gravity.START
            OverlayPosition.TopRight -> Gravity.TOP or Gravity.END
            OverlayPosition.BottomLeft -> Gravity.BOTTOM or Gravity.START
            OverlayPosition.BottomRight -> Gravity.BOTTOM or Gravity.END
        }
    }

    private fun getWindowManager(context: Context): WindowManager? {
        return context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    }

    private fun dpToPx(
        context: Context,
        dp: Int
    ): Int {
        return (dp * context.resources.displayMetrics.density).toInt()
    }
}
