package com.chevstrap.rbx.ui

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R

object ServerInfoOverlay {

    private const val DISPLAY_DURATION_MS = 10_000L
    private const val ANIMATION_DURATION_MS = 250L
    private const val HORIZONTAL_MARGIN_DP = 20
    private const val OVERLAY_WIDTH_DP = 320

    private val mainHandler = Handler(Looper.getMainLooper())

    private var currentView: View? = null
    private var dismissRunnable: Runnable? = null

    fun show(
        context: Context,
        title: String,
        body: String
    ) {
        val appContext = context.applicationContext

        mainHandler.post {
            showOnMain(appContext, title, body)
        }
    }

    fun dismiss() {
        mainHandler.post {
            dismissOnMain(immediate = false)
        }
    }

    private fun showOnMain(
        context: Context,
        title: String,
        body: String
    ) {
        dismissOnMain(immediate = true)

        if (!Settings.canDrawOverlays(context)) {
            App.logger.writeLine(
                "ServerInfoOverlay::show",
                "Overlay permission is not granted, falling back to a toast."
            )
            Toast.makeText(
                context,
                "$title\n$body",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val windowManager = getWindowManager(context) ?: return

        val view = LayoutInflater.from(context).inflate(
            R.layout.server_info_overlay,
            null
        )
        view.findViewById<TextView>(R.id.server_info_title).text = title
        view.findViewById<TextView>(R.id.server_info_body).text = body
        view.findViewById<ImageButton>(R.id.server_info_close).setOnClickListener {
            closeOnMain()
        }

        val margin = dpToPx(context, HORIZONTAL_MARGIN_DP)
        val params = WindowManager.LayoutParams(
            dpToPx(context, OVERLAY_WIDTH_DP),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            x = margin
            y = margin
        }

        try {
            windowManager.addView(view, params)
        } catch (e: Exception) {
            App.logger.writeLine(
                "ServerInfoOverlay::show",
                "Failed to add overlay view: ${e.message}"
            )
            return
        }

        currentView = view

        val dismiss = Runnable {
            dismissOnMain(immediate = false)
        }
        dismissRunnable = dismiss

        mainHandler.postDelayed(
            dismiss,
            DISPLAY_DURATION_MS
        )

        view.post {
            val width = if (view.width > 0) {
                view.width
            } else {
                dpToPx(context, OVERLAY_WIDTH_DP)
            }
            val slideDistance = (width + margin).toFloat()

            view.translationX = slideDistance
            view.alpha = 0f
            view.animate()
                .translationX(0f)
                .alpha(1f)
                .setDuration(ANIMATION_DURATION_MS)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

        App.logger.writeLine(
            "ServerInfoOverlay::show",
            "Server info overlay displayed."
        )
    }

    private fun closeOnMain() {
        dismissOnMain(immediate = false)
    }

    private fun dismissOnMain(immediate: Boolean) {
        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = null

        val view = currentView ?: return
        currentView = null

        val windowManager = getWindowManager(view.context) ?: return

        if (immediate) {
            removeView(windowManager, view)
            return
        }

        val width = if (view.width > 0) {
            view.width
        } else {
            dpToPx(view.context, OVERLAY_WIDTH_DP)
        }
        val slideDistance = (width + dpToPx(view.context, HORIZONTAL_MARGIN_DP)).toFloat()

        view.animate()
            .translationX(slideDistance)
            .alpha(0f)
            .setDuration(ANIMATION_DURATION_MS)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                removeView(windowManager, view)
            }
            .start()
    }

    private fun removeView(
        windowManager: WindowManager,
        view: View
    ) {
        try {
            windowManager.removeView(view)
            App.logger.writeLine(
                "ServerInfoOverlay::dismiss",
                "Server info overlay dismissed."
            )
        } catch (_: IllegalArgumentException) {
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
