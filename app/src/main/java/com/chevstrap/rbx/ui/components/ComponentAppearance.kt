package com.chevstrap.rbx.ui.components

import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.TextUtils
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
    private const val STACK_WIDTH_DP = 300f
    private const val LARGE_FONT_SCALE = 1.3f

    @JvmStatic
    fun applyCompactLayout(root: View) {
        if (!FluentTheme.compactGuiEnabled) return

        val density = root.resources.displayMetrics.density
        fun dp(value: Float) = (value * density + 0.5f).toInt()

        fun compactRowBackground(): LayerDrawable {
            val surface = GradientDrawable().apply {
                setColor(FluentTheme.SURFACE.toColorInt())
            }
            val divider = GradientDrawable().apply {
                setColor(FluentTheme.BORDER.toColorInt())
            }
            return LayerDrawable(arrayOf(surface, divider)).apply {
                setLayerGravity(1, Gravity.BOTTOM)
                setLayerWidth(1, ViewGroup.LayoutParams.MATCH_PARENT)
                setLayerHeight(1, dp(1f))
            }
        }

        // A row only stacks its control below the labels when there is genuinely
        // no horizontal room left, so normal phones keep the compact single-line
        // layout while very narrow screens and large font scales stay usable.
        fun shouldStack(
            widthDp: Float,
            fontScale: Float,
            currentlyStacked: Boolean = false
        ): Boolean {
            if (widthDp <= 0f) return false
            // Slight hysteresis stops a row from flapping between layouts if
            // its own measured width sits right on the breakpoint.
            val breakpoint = if (currentlyStacked) STACK_WIDTH_DP + 24f else STACK_WIDTH_DP
            if (widthDp < breakpoint) return true
            return fontScale >= LARGE_FONT_SCALE && widthDp < 520f
        }

        fun applyRowLayout(row: LinearLayout, stack: Boolean) {
            // Only dropdowns and textboxes need the full width when space gets
            // tight; toggles and arrows stay next to their label.
            val hasStackableControl =
                row.findViewById<View>(R.id.linear_of_dropdown) != null ||
                    row.findViewById<View>(R.id.linear_of_textbox) != null
            val stackRow = stack && hasStackableControl

            // A horizontal row cannot wrap, so stacking is a real orientation
            // change rather than a width tweak.
            row.orientation = if (stackRow) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            row.gravity = Gravity.START or Gravity.CENTER_VERTICAL

            val info = row.findViewById<LinearLayout>(R.id.linear_info)
            val infoParams = info?.layoutParams as? LinearLayout.LayoutParams
            if (info != null && infoParams != null) {
                infoParams.width = if (stackRow) ViewGroup.LayoutParams.MATCH_PARENT else 0
                infoParams.weight = if (stackRow) 0f else 1.1f
                infoParams.marginEnd = if (stackRow) 0 else dp(10f)
                info.layoutParams = infoParams
            }

            val controlIds = intArrayOf(
                R.id.linear_of_dropdown,
                R.id.linear_of_textbox,
                R.id.linear_of_toggle,
                R.id.linear_of_button,
                R.id.linear_of_accordion
            )
            for (id in controlIds) {
                val control = row.findViewById<LinearLayout>(id) ?: continue
                val params = control.layoutParams as? LinearLayout.LayoutParams ?: continue
                val canStack = id == R.id.linear_of_dropdown || id == R.id.linear_of_textbox
                val stacked = stack && canStack

                params.topMargin = if (stacked) dp(6f) else 0
                params.marginStart = 0
                params.marginEnd = 0
                params.weight = 0f

                when {
                    stacked -> {
                        params.width = ViewGroup.LayoutParams.MATCH_PARENT
                        control.minimumHeight = dp(44f)
                    }
                    canStack -> {
                        params.width = 0
                        params.weight = 0.9f
                        control.minimumHeight = 0
                    }
                    else -> {
                        // Arrow / toggle containers only need their natural size;
                        // the label column takes every remaining pixel.
                        params.width = ViewGroup.LayoutParams.WRAP_CONTENT
                        control.minimumWidth = dp(48f)
                        control.minimumHeight = dp(48f)
                    }
                }

                control.gravity = Gravity.END or Gravity.CENTER_VERTICAL
                control.setPaddingRelative(
                    control.paddingStart,
                    control.paddingTop,
                    dp(2f),
                    control.paddingBottom
                )
                control.layoutParams = params
            }
        }

        fun visit(view: View) {
            when (view.id) {
                R.id.linear_hey -> {
                    val params = view.layoutParams as? ViewGroup.MarginLayoutParams
                    params?.let {
                        it.topMargin = 0
                        it.bottomMargin = 0
                        view.layoutParams = it
                    }
                    val header = view.findViewById<LinearLayout>(R.id.linear_hes)
                    if (view is LinearLayout) {
                        view.background = compactRowBackground()
                        view.setPadding(0, 0, 0, 0)
                        if (header != null) {
                            view.orientation = LinearLayout.VERTICAL
                            view.minimumHeight = 0
                            applyRowLayout(header, shouldStack(root.resources.configuration.screenWidthDp - 44f, root.resources.configuration.fontScale))
                        } else {
                            view.orientation = LinearLayout.HORIZONTAL
                            view.minimumHeight = dp(52f)
                            applyRowLayout(view, shouldStack(root.resources.configuration.screenWidthDp - 44f, root.resources.configuration.fontScale))
                        }
                    }
                }
                R.id.linear_hes -> if (view is LinearLayout) {
                    view.setPadding(dp(12f), dp(7f), dp(12f), dp(7f))
                    view.minimumHeight = dp(52f)
                }
                R.id.linear_info -> if (view is LinearLayout) {
                    view.setPadding(0, 0, 0, 0)
                }
                R.id.textview_name_option -> if (view is TextView) {
                    view.textSize = 12f
                    view.includeFontPadding = false
                    view.maxLines = 2
                    view.ellipsize = TextUtils.TruncateAt.END
                    view.layoutParams = view.layoutParams.apply { width = ViewGroup.LayoutParams.MATCH_PARENT }
                }
                R.id.textview_is_desc -> if (view is TextView) {
                    view.textSize = 11f
                    view.includeFontPadding = false
                    view.maxLines = 3
                    view.ellipsize = TextUtils.TruncateAt.END
                    view.layoutParams = view.layoutParams.apply { width = ViewGroup.LayoutParams.MATCH_PARENT }
                }
                R.id.spinnercustom -> if (view is Spinner) {
                    (view.layoutParams as? ViewGroup.LayoutParams)?.let {
                        it.width = ViewGroup.LayoutParams.MATCH_PARENT
                        it.height = dp(42f)
                        view.layoutParams = it
                    }
                }
                R.id.linear_edittext13 -> if (view is LinearLayout) {
                    (view.layoutParams as? LinearLayout.LayoutParams)?.let {
                        it.width = ViewGroup.LayoutParams.MATCH_PARENT
                        it.height = dp(42f)
                        view.layoutParams = it
                    }
                }
                R.id.edittext -> if (view is TextView) {
                    view.textSize = 12f
                    view.maxLines = 1
                    view.ellipsize = TextUtils.TruncateAt.END
                }
                R.id.linear_container_expander -> if (view is LinearLayout) {
                    view.setBackgroundColor(FluentTheme.SURFACE_2.toColorInt())
                    view.setPadding(view.paddingLeft, view.paddingTop, view.paddingRight, dp(6f))
                }
                R.id.linear_expander -> if (view is LinearLayout) {
                    (view.layoutParams as? LinearLayout.LayoutParams)?.let {
                        it.marginStart = dp(12f)
                        it.marginEnd = dp(12f)
                        view.layoutParams = it
                    }
                }
            }

            if (view is ViewGroup) {
                for (index in 0 until view.childCount) visit(view.getChildAt(index))
            }
        }

        visit(root)

        // Keep responding to later width changes (split screen, freeform,
        // foldables, rotation). Only re-layout when the breakpoint actually
        // changes, so the resulting layout pass cannot start a loop.
        if (root is LinearLayout && root.id == R.id.linear_hey) {
            var lastStack = shouldStack(
                root.resources.configuration.screenWidthDp - 44f,
                root.resources.configuration.fontScale
            )
            root.addOnLayoutChangeListener(object : OnLayoutChangeListener {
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
                    if (root.width <= 0) return
                    val stack = shouldStack(
                        root.width / density,
                        root.resources.configuration.fontScale,
                        lastStack
                    )
                    if (stack == lastStack) return
                    lastStack = stack
                    val header = root.findViewById<LinearLayout>(R.id.linear_hes)
                    val target = header ?: root
                    // Re-layout after the current layout pass finishes, so a
                    // resize never triggers requestLayout() during layout.
                    root.post { applyRowLayout(target, stack) }
                }
            })
        }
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
