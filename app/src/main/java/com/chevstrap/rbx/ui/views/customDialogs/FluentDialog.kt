package com.chevstrap.rbx.ui.views.customDialogs

import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.fragment.app.FragmentActivity
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.ui.views.settings.pages.LauncherSampleUi

object FluentDialog {

    data class Item(
        val title: String,
        val subtitle: String? = null,
        val icon: Int? = null,
        val selected: Boolean = false,
        val onClick: (() -> Unit)? = null
    )

    fun activity(context: Context): FragmentActivity? {
        var current: Context? = context
        while (current != null) {
            if (current is FragmentActivity) return current
            current = (current as? ContextWrapper)?.baseContext
        }
        return null
    }

    fun showList(
        activity: FragmentActivity,
        title: String,
        items: List<Item>,
        closeText: String,
        icon: Int? = null,
        subtitle: String? = null
    ): Dialog {
        val ctx = activity
        val body = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
        }
        val dialogRef = arrayOfNulls<Dialog>(1)

        items.forEachIndexed { index, item ->
            val action = item.onClick
            val row = listRow(ctx, item) {
                dialogRef[0]?.dismiss()
                action?.invoke()
            }
            body.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )

            if (index < items.lastIndex) {
                body.addView(
                    View(ctx).apply {
                        setBackgroundColor(FluentTheme.BORDER_STRONG.toColorInt())
                        alpha = 0.5f
                    },
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LauncherSampleUi.px(ctx, 1f)
                    )
                )
            }
        }

        val dialog = showContent(
            activity = ctx,
            title = title,
            subtitle = subtitle,
            icon = icon,
            body = body,
            primaryText = closeText
        )
        dialogRef[0] = dialog
        return dialog
    }

    fun showInput(
        activity: FragmentActivity,
        title: String,
        hint: String,
        positiveText: String,
        secondaryText: String? = null,
        initial: String = "",
        inputType: Int = InputType.TYPE_CLASS_TEXT,
        subtitle: String? = null,
        icon: Int? = null,
        validate: (String) -> String? = { null },
        onSubmit: (String) -> Unit
    ): Dialog {
        val ctx = activity
        val body = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                LauncherSampleUi.px(ctx, 24f),
                0,
                LauncherSampleUi.px(ctx, 24f),
                LauncherSampleUi.px(ctx, 20f)
            )
        }
        val input = inputField(ctx, hint, initial, inputType)
        val error = TextView(ctx).apply {
            textSize = 12f
            setTextColor(FluentTheme.DANGER.toColorInt())
            visibility = View.GONE
            setPadding(
                LauncherSampleUi.px(ctx, 2f),
                LauncherSampleUi.px(ctx, 6f),
                0,
                0
            )
        }

        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (error.visibility == View.VISIBLE) {
                    error.visibility = View.GONE
                    input.background = fieldBackground(ctx, input.hasFocus())
                }
            }
        })

        body.addView(
            input,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        body.addView(
            error,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        return showContent(
            activity = ctx,
            title = title,
            subtitle = subtitle,
            icon = icon,
            body = body,
            primaryText = positiveText,
            secondaryText = secondaryText,
            showKeyboard = true,
            onShown = { input.requestFocus() },
            onPrimary = {
                val value = input.text.toString()
                val message = validate(value)
                if (message != null) {
                    input.background = LauncherSampleUi.rounded(
                        ctx,
                        FluentTheme.SURFACE_2,
                        FluentTheme.CONTROL_RADIUS,
                        FluentTheme.DANGER
                    )
                    error.text = message
                    error.visibility = View.VISIBLE
                    false
                } else {
                    onSubmit(value)
                    true
                }
            }
        )
    }

    fun showText(
        activity: FragmentActivity,
        title: String,
        text: String,
        primaryText: String
    ): Dialog {
        val ctx = activity
        val body = TextView(ctx).apply {
            this.text = text
            typeface = Typeface.MONOSPACE
            textSize = 12f
            setTextColor(FluentTheme.TEXT.toColorInt())
            setTextIsSelectable(true)
            setPadding(
                LauncherSampleUi.px(ctx, 24f),
                0,
                LauncherSampleUi.px(ctx, 24f),
                LauncherSampleUi.px(ctx, 20f)
            )
        }

        return showContent(
            activity = ctx,
            title = title,
            body = body,
            primaryText = primaryText
        )
    }

    fun inputField(
        context: Context,
        hint: String,
        initial: String = "",
        inputType: Int = InputType.TYPE_CLASS_TEXT
    ): EditText {
        return EditText(context).apply {
            this.inputType = inputType
            this.hint = hint
            setText(initial)
            textSize = 14f
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(FluentTheme.TEXT.toColorInt())
            setHintTextColor(FluentTheme.SUBTLE.toColorInt())
            background = fieldBackground(context, false)
            setPadding(
                LauncherSampleUi.px(context, 12f),
                LauncherSampleUi.px(context, 10f),
                LauncherSampleUi.px(context, 12f),
                LauncherSampleUi.px(context, 10f)
            )
            minHeight = LauncherSampleUi.px(context, 44f)
            setSingleLine()
            setOnFocusChangeListener { _, focused ->
                background = fieldBackground(context, focused)
            }
        }
    }

    fun showContent(
        activity: FragmentActivity,
        title: String,
        body: View,
        primaryText: String,
        subtitle: String? = null,
        icon: Int? = null,
        secondaryText: String? = null,
        showKeyboard: Boolean = false,
        onShown: (() -> Unit)? = null,
        onPrimary: () -> Boolean = { true },
        onSecondary: (() -> Unit)? = null
    ): Dialog {
        val ctx = activity
        val dialog = Dialog(ctx)
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = LauncherSampleUi.rounded(
                ctx,
                FluentTheme.SURFACE,
                FluentTheme.OVERLAY_RADIUS,
                FluentTheme.BORDER_STRONG
            )
        }

        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                LauncherSampleUi.px(ctx, 24f),
                LauncherSampleUi.px(ctx, 24f),
                LauncherSampleUi.px(ctx, 24f),
                LauncherSampleUi.px(ctx, 16f)
            )
        }

        val titleRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (icon != null) {
            titleRow.addView(
                ImageView(ctx).apply {
                    setImageResource(icon)
                    imageTintList = ColorStateList.valueOf(FluentTheme.ACCENT.toColorInt())
                    scaleType = ImageView.ScaleType.FIT_CENTER
                },
                LinearLayout.LayoutParams(
                    LauncherSampleUi.px(ctx, 24f),
                    LauncherSampleUi.px(ctx, 24f)
                ).apply { marginEnd = LauncherSampleUi.px(ctx, 12f) }
            )
        }
        titleRow.addView(
            TextView(ctx).apply {
                text = title
                textSize = 20f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(FluentTheme.TEXT.toColorInt())
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        header.addView(titleRow)

        if (!subtitle.isNullOrBlank()) {
            header.addView(
                TextView(ctx).apply {
                    text = subtitle
                    textSize = 14f
                    setTextColor(FluentTheme.MUTED.toColorInt())
                    setLineSpacing(LauncherSampleUi.px(ctx, 2f).toFloat(), 1f)
                },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = LauncherSampleUi.px(ctx, 8f) }
            )
        }
        card.addView(
            header,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val screenHeight = activity.resources.displayMetrics.heightPixels
        val bodyHeight = (screenHeight - LauncherSampleUi.px(activity, 220f))
            .coerceIn(
                LauncherSampleUi.px(activity, 140f),
                LauncherSampleUi.px(activity, 380f)
            )
        val scroll = MaxHeightScrollView(ctx, bodyHeight).apply {
            isFillViewport = false
            addView(
                body,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        card.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val radius = LauncherSampleUi.px(ctx, FluentTheme.OVERLAY_RADIUS).toFloat()
        val footer = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            setPadding(
                LauncherSampleUi.px(ctx, 24f),
                LauncherSampleUi.px(ctx, 16f),
                LauncherSampleUi.px(ctx, 24f),
                LauncherSampleUi.px(ctx, 16f)
            )
            background = GradientDrawable().apply {
                setColor(FluentTheme.BG.toColorInt())
                cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, radius, radius, radius, radius)
            }
        }

        val hasSecondary = !secondaryText.isNullOrBlank()
        val primary = LauncherSampleUi.accentButton(ctx, primaryText) {}
        primary.layoutParams = if (hasSecondary) {
            LinearLayout.LayoutParams(0, LauncherSampleUi.px(ctx, 40f), 1f)
        } else {
            LinearLayout.LayoutParams(
                LauncherSampleUi.px(ctx, 130f),
                LauncherSampleUi.px(ctx, 40f)
            )
        }
        primary.setOnClickListener {
            if (onPrimary()) dialog.dismiss()
        }
        footer.addView(primary)

        if (hasSecondary) {
            val secondary = LauncherSampleUi.label(ctx, secondaryText.orEmpty(), 14f, FluentTheme.TEXT, true).apply {
                gravity = Gravity.CENTER
                minimumHeight = LauncherSampleUi.px(ctx, 40f)
                background = LauncherSampleUi.pressable(
                    ctx,
                    LauncherSampleUi.rounded(
                        ctx,
                        FluentTheme.SURFACE_2,
                        FluentTheme.CONTROL_RADIUS,
                        FluentTheme.BORDER_STRONG
                    )
                )
                setOnClickListener {
                    onSecondary?.invoke()
                    dialog.dismiss()
                }
            }
            footer.addView(
                secondary,
                LinearLayout.LayoutParams(0, LauncherSampleUi.px(ctx, 40f), 1f).apply {
                    marginStart = LauncherSampleUi.px(ctx, 8f)
                }
            )
        }
        card.addView(
            footer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        dialog.setContentView(card)
        dialog.setCanceledOnTouchOutside(true)
        dialog.window?.apply {
            setBackgroundDrawable(
                LauncherSampleUi.rounded(
                    ctx,
                    FluentTheme.SURFACE,
                    FluentTheme.OVERLAY_RADIUS,
                    FluentTheme.BORDER_STRONG
                )
            )
            setDimAmount(0.55f)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setGravity(Gravity.CENTER)
            if (showKeyboard) {
                setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or
                        WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                )
            }
        }
        dialog.setOnShowListener {
            val width = (
                activity.resources.displayMetrics.widthPixels -
                    LauncherSampleUi.px(activity, 32f)
                ).coerceAtMost(LauncherSampleUi.px(activity, 440f))
            dialog.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
            onShown?.invoke()
        }
        dialog.show()
        return dialog
    }

    private fun listRow(
        context: Context,
        item: Item,
        onClick: (() -> Unit)?
    ): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = LauncherSampleUi.px(context, 64f)
            setPadding(
                LauncherSampleUi.px(context, 24f),
                LauncherSampleUi.px(context, 12f),
                LauncherSampleUi.px(context, 24f),
                LauncherSampleUi.px(context, 12f)
            )
            if (onClick != null) {
                isClickable = true
                isFocusable = true
                setOnClickListener { onClick() }
                background = LauncherSampleUi.pressable(context, null)
            }
        }

        val title = TextView(context).apply {
            text = item.title
            textSize = 15f
            typeface = LauncherSampleUi.SEMIBOLD
            setTextColor(FluentTheme.TEXT.toColorInt())
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            val iconSize = LauncherSampleUi.px(context, 20f)
            val start = item.icon?.let { id ->
                context.getDrawable(id)?.mutate()?.apply {
                    setTint(FluentTheme.TEXT.toColorInt())
                    setBounds(0, 0, iconSize, iconSize)
                }
            }
            val end = if (item.selected) {
                context.getDrawable(R.drawable.lucide_check)?.mutate()?.apply {
                    setTint(FluentTheme.ACCENT.toColorInt())
                    setBounds(0, 0, iconSize, iconSize)
                }
            } else {
                null
            }
            setCompoundDrawablesRelative(start, null, end, null)
            if (start != null || end != null) {
                compoundDrawablePadding = LauncherSampleUi.px(context, 12f)
            }
        }
        row.addView(
            title,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        if (!item.subtitle.isNullOrEmpty()) {
            row.addView(
                TextView(context).apply {
                    text = item.subtitle
                    textSize = 12f
                    setTextColor(FluentTheme.MUTED.toColorInt())
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setPadding(
                        if (item.icon != null) LauncherSampleUi.px(context, 32f) else 0,
                        LauncherSampleUi.px(context, 2f),
                        0,
                        0
                    )
                },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
        return row
    }

    private fun fieldBackground(context: Context, focused: Boolean): GradientDrawable {
        return LauncherSampleUi.rounded(
            context,
            if (focused) FluentTheme.SURFACE else FluentTheme.SURFACE_2,
            FluentTheme.CONTROL_RADIUS,
            if (focused) FluentTheme.ACCENT else FluentTheme.BORDER_STRONG
        )
    }

    private class MaxHeightScrollView(
        context: Context,
        private val maxHeight: Int
    ) : ScrollView(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val heightSpec = View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.AT_MOST)
            super.onMeasure(widthMeasureSpec, heightSpec)
        }
    }
}
