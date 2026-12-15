package com.chevstrap.rbx.ui.components

import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.View.OnLayoutChangeListener
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import com.chevstrap.rbx.R

object ComponentAppearance {
    @JvmStatic
    fun applyCompactDensity(root: View) {
        if (!FluentTheme.compactGuiEnabled) return

        val density = root.resources.displayMetrics.density
        fun dp(value: Float) = (value * density + 0.5f).toInt()

        fun visit(view: View) {
            when (view.id) {
                R.id.linear_hey -> {
                    val params = view.layoutParams as? ViewGroup.MarginLayoutParams
                    params?.let {
                        it.topMargin = dp(2f)
                        it.bottomMargin = dp(2f)
                        view.layoutParams = it
                    }
                    val accordion = view.findViewById<View>(R.id.linear_hes) != null
                    if (view is LinearLayout && !accordion) {
                        view.setPadding(dp(12f), dp(4f), dp(12f), dp(4f))
                    }
                }
                R.id.linear_hes -> if (view is LinearLayout) {
                    view.setPadding(dp(12f), dp(5f), dp(12f), dp(5f))
                }
                R.id.linear_info -> if (view is LinearLayout) {
                    view.setPadding(dp(1f), dp(1f), dp(1f), dp(1f))
                    (view.layoutParams as? LinearLayout.LayoutParams)?.let {
                        it.marginEnd = dp(6f)
                        view.layoutParams = it
                    }
                }
                R.id.textview_name_option -> if (view is TextView) {
                    view.textSize = 11f
                    view.includeFontPadding = false
                    view.layoutParams = view.layoutParams.apply { width = dp(130f) }
                }
                R.id.textview_is_desc -> if (view is TextView) {
                    view.textSize = 10f
                    view.includeFontPadding = false
                    view.layoutParams = view.layoutParams.apply { width = dp(130f) }
                }
                R.id.spinnercustom -> if (view is Spinner) {
                    (view.layoutParams as? ViewGroup.LayoutParams)?.let {
                        it.height = dp(32f)
                        view.layoutParams = it
                    }
                }
                R.id.linear_edittext13 -> if (view is LinearLayout) {
                    (view.layoutParams as? LinearLayout.LayoutParams)?.let {
                        it.height = dp(32f)
                        view.layoutParams = it
                    }
                }
                R.id.edittext -> if (view is TextView) view.textSize = 11f
                R.id.imageview_button -> if (view is ImageView) {
                    (view.layoutParams as? ViewGroup.LayoutParams)?.let {
                        it.width = dp(28f)
                        it.height = dp(28f)
                        view.layoutParams = it
                    }
                }
                R.id.linear_container_expander -> if (view is LinearLayout) {
                    view.setPadding(view.paddingLeft, view.paddingTop, view.paddingRight, dp(6f))
                }
                R.id.linear_expander -> if (view is LinearLayout) {
                    (view.layoutParams as? LinearLayout.LayoutParams)?.let {
                        it.marginStart = dp(12f)
                        it.marginEnd = dp(12f)
                        view.layoutParams = it
                    }
                }
                R.id.button -> if (view is LinearLayout) {
                    view.setPadding(view.paddingLeft, dp(5f), view.paddingRight, dp(5f))
                }
                R.id.textview -> if (view is TextView) view.textSize = 11f
            }

            if (view is ViewGroup) {
                for (index in 0 until view.childCount) visit(view.getChildAt(index))
            }
        }

        visit(root)
    }

    @JvmStatic
    fun styleButton(button: LinearLayout) {
        GlassStyle.apply(
            button,
            GlassStyleVariant.BUTTON
        )
    }

    @JvmStatic
    fun styleTextbox(textbox: LinearLayout) {
        GlassStyle.apply(
            textbox,
            GlassStyleVariant.TEXTBOX
        )
    }

    @JvmStatic
    fun styleDropdown(spinner: Spinner) {
        spinner.addOnLayoutChangeListener(object : OnLayoutChangeListener {
            override fun onLayoutChange(
                v: View?,
                left: Int,
                top: Int,
                right: Int,
                bottom: Int,
                oldLeft: Int,
                oldTop: Int,
                oldRight: Int,
                oldBottom: Int
            ) {
                spinner.removeOnLayoutChangeListener(this)
                spinner.background = buildSpinnerBackground(spinner)
            }
        })
    }

    private fun buildSpinnerBackground(spinner: Spinner): Drawable {
        val gradient =
            GlassStyle.create(
                spinner,
                GlassStyleVariant.DROPDOWN
            )

        val arrow = ContextCompat.getDrawable(
            spinner.context,
            R.drawable.arrow_down
        )

        if (arrow != null) {
            val arrowColor = FluentTheme.MUTED.toColorInt()

            arrow.setTint(arrowColor)

            return buildLayerDrawable(
                spinner,
                gradient,
                arrow
            )
        }

        return gradient
    }

    private fun buildLayerDrawable(
        spinner: Spinner,
        background: Drawable?,
        arrow: Drawable
    ): LayerDrawable {
        val iconSizeDp = 24
        val density = spinner.resources.displayMetrics.density
        val iconPx = (iconSizeDp * density).toInt()
        val rightPaddingPx = (16 * density).toInt()

        val layers = arrayOf(background, arrow)
        val layerDrawable = LayerDrawable(layers)

        layerDrawable.setLayerInset(0, 0, 0, 0, 0)
        layerDrawable.setLayerGravity(1, Gravity.END or Gravity.CENTER_VERTICAL)
        layerDrawable.setLayerWidth(1, iconPx)
        layerDrawable.setLayerHeight(1, iconPx)
        layerDrawable.setLayerInsetEnd(1, rightPaddingPx)

        return layerDrawable
    }

    @JvmStatic
    fun updateDropdownAppearance(
        spinner: Spinner,
        enabled: Boolean
    ) {
        spinner.isEnabled = enabled
        spinner.alpha = if (enabled) 1.0f else 0.4f
    }

    @JvmStatic
    fun updateToggleAppearance(
        toggleSwitch: ImageView,
        state: Boolean,
        enabled: Boolean
    ) {
        if (!FluentTheme.isDark) {
            toggleSwitch.setImageResource(R.drawable.nothing_real)
            toggleSwitch.setBackgroundResource(
                if (state)
                    R.drawable.toggle_on_light
                else
                    R.drawable.toggle_off_light
            )
        } else {
            val density = toggleSwitch.resources.displayMetrics.density
            val dp = { value: Float -> (value * density + 0.5f).toInt() }
            val track = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999f).toFloat()
                setColor((if (state) FluentTheme.ACCENT else FluentTheme.SWITCH_TRACK_OFF).toColorInt())
                setStroke(dp(1f).coerceAtLeast(1), (if (state) FluentTheme.ACCENT else FluentTheme.BORDER_STRONG).toColorInt())
            }
            val thumb = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor((if (state) FluentTheme.ON_ACCENT else FluentTheme.SWITCH_THUMB_OFF).toColorInt())
            }
            val toggle = LayerDrawable(arrayOf<Drawable>(track, thumb)).apply {
                setLayerSize(0, dp(40f), dp(22f))
                setLayerGravity(0, Gravity.CENTER)
                setLayerSize(1, dp(14f), dp(14f))
                setLayerGravity(1, (if (state) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL)
                setLayerInsetStart(1, dp(4f))
                setLayerInsetEnd(1, dp(4f))
            }
            toggleSwitch.background = null
            toggleSwitch.setImageDrawable(toggle)
            toggleSwitch.scaleType = ImageView.ScaleType.CENTER
        }

        toggleSwitch.tag = state
        toggleSwitch.alpha = if (enabled) 1.0f else 0.4f
    }
}
