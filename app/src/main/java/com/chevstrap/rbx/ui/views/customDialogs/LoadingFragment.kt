package com.chevstrap.rbx.ui.views.customDialogs

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.toColorInt
import androidx.fragment.app.DialogFragment
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.components.FluentTheme
import kotlin.math.max

class LoadingFragment : DialogFragment() {

    interface MessageLoadingListener {
        fun onCancelClicked()
    }

    private var listener: MessageLoadingListener? = null

    private var textviewTaskCurrently: TextView? = null
    private var textviewLoadingStatus: TextView? = null
    private var progressTrack: FrameLayout? = null
    private var progressFill: View? = null

    fun setMessageboxListener(listener: MessageLoadingListener) {
        this.listener = listener
    }

    fun setMessageText(text: String?) {
        textviewTaskCurrently?.text = text.orEmpty()
    }

    fun setMessageStatus(text: String?) {
        val value = text.orEmpty()
        textviewLoadingStatus?.text = value
        val ratio = value.filter { it.isDigit() || it == '.' }.toFloatOrNull()?.div(100f)?.coerceIn(0f, 1f)
        val track = progressTrack ?: return
        val fill = progressFill ?: return
        track.post {
            val width = track.width
            if (width <= 0) return@post
            val minWidth = (12 * resources.displayMetrics.density).toInt()
            val target = if (ratio == null) minWidth else max(minWidth, (width * ratio).toInt())
            val lp = fill.layoutParams
            lp.width = target
            fill.layoutParams = lp
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.let { d ->
            d.setCancelable(false)
            d.setCanceledOnTouchOutside(false)
            d.window?.let { window ->
                window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
                window.setDimAmount(if (FluentTheme.isDark) 0.72f else 0.35f)
                val screenWidth = resources.displayMetrics.widthPixels
                val margin = (screenWidth * 0.08f).toInt()
                val maxWidth = (resources.displayMetrics.density * 420f).toInt()
                val finalWidth = minOf(screenWidth - margin * 2, maxWidth)
                val params = window.attributes
                params.gravity = Gravity.CENTER
                params.width = finalWidth
                params.height = WindowManager.LayoutParams.WRAP_CONTENT
                window.attributes = params
                window.setLayout(finalWidth, WindowManager.LayoutParams.WRAP_CONTENT)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.loading_fragment, container, false)

        val card = view.findViewById<LinearLayout>(R.id.loading_card)
        val eyebrow = view.findViewById<TextView>(R.id.textview_eyebrow)
        val title = view.findViewById<TextView>(R.id.textview_title)
        val statusLabel = view.findViewById<TextView>(R.id.textview_status_label)
        val icon = view.findViewById<ImageView>(R.id.imageview_icon)
        val iconWrap = view.findViewById<FrameLayout>(R.id.icon_wrap)
        val cancel = view.findViewById<ImageView>(R.id.imageview_cancel)
        textviewTaskCurrently = view.findViewById(R.id.textview_taskcurrently)
        textviewLoadingStatus = view.findViewById(R.id.textview_loadingstatus)
        progressTrack = view.findViewById(R.id.progress_track)
        progressFill = view.findViewById(R.id.progress_fill)

        val compact = FluentTheme.compactGuiEnabled
        val surface = FluentTheme.SURFACE
        val surface2 = FluentTheme.SURFACE_2
        val border = FluentTheme.BORDER_STRONG
        val text = FluentTheme.TEXT
        val muted = FluentTheme.MUTED
        val subtle = FluentTheme.SUBTLE
        val accent = FluentTheme.ACCENT
        val accentFill = FluentTheme.ACCENT_FILL
        val radius = dp(if (compact) 14f else 18f).toFloat()

        card.background = GradientDrawable().apply {
            cornerRadius = radius
            setColor(surface.toColorInt())
            setStroke(dp(1f).coerceAtLeast(1), border.toColorInt())
        }
        val pad = dp(if (compact) 18f else 22f)
        card.setPadding(pad, pad, pad, pad)

        iconWrap.background = GradientDrawable().apply {
            cornerRadius = dp(12f).toFloat()
            setColor(accentFill.toColorInt())
            setStroke(dp(1f).coerceAtLeast(1), border.toColorInt())
        }
        icon.setColorFilter(accent.toColorInt())

        cancel.background = GradientDrawable().apply {
            cornerRadius = dp(10f).toFloat()
            setColor(surface2.toColorInt())
            setStroke(dp(1f).coerceAtLeast(1), border.toColorInt())
        }
        cancel.setColorFilter(muted.toColorInt())

        eyebrow.setTextColor(accent.toColorInt())
        title.setTextColor(text.toColorInt())
        title.text = "Launching Roblox"
        title.textSize = if (compact) 17f else 20f
        textviewTaskCurrently?.setTextColor(muted.toColorInt())
        textviewTaskCurrently?.textSize = if (compact) 12f else 13f
        statusLabel.setTextColor(subtle.toColorInt())
        textviewLoadingStatus?.setTextColor(accent.toColorInt())

        progressTrack?.background = GradientDrawable().apply {
            cornerRadius = dp(999f).toFloat()
            setColor(surface2.toColorInt())
        }
        progressFill?.background = GradientDrawable().apply {
            cornerRadius = dp(999f).toFloat()
            setColor(accent.toColorInt())
        }

        cancel.setOnClickListener {
            listener?.onCancelClicked()
            dismissAllowingStateLoss()
        }

        return view
    }

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        textviewTaskCurrently = null
        textviewLoadingStatus = null
        progressTrack = null
        progressFill = null
        super.onDestroyView()
    }
}
