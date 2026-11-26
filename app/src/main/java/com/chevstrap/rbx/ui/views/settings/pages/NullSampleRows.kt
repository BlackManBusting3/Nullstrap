package com.chevstrap.rbx.ui.views.settings.pages

import android.content.Context
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.toColorInt
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair

class NullSampleRows(private val context: () -> Context?) {

    val toggles = LauncherToggleRegistry()

    private var currentCard: LinearLayout? = null

    fun reset() {
        currentCard = null
    }

    fun section(
        parent: LinearLayout,
        title: String,
        trailing: String? = null
    ) {
        val ctx = context() ?: return
        parent.addView(LauncherSampleUi.sectionTitle(ctx, title, trailing))
        val card = LauncherSampleUi.card(ctx)
        parent.addView(card)
        currentCard = card
    }

    fun row(
        parent: LinearLayout? = null,
        title: String,
        subtitle: String? = null,
        icon: Int = R.drawable.lucide_settings,
        color: String = LauncherSampleUi.ACCENT,
        background: String = LauncherSampleUi.ACCENT_SOFT,
        control: android.view.View? = null,
        onClick: (() -> Unit)? = null
    ): LinearLayout? {
        val ctx = context() ?: return null
        val target = parent ?: currentCard ?: return null
        val row = LauncherSampleUi.row(
            ctx,
            title,
            subtitle,
            icon,
            color,
            background,
            control,
            onClick
        )
        LauncherSampleUi.addCardRow(target, row)
        return row
    }

    fun action(
        title: String,
        subtitle: String?,
        icon: Int,
        color: String = LauncherSampleUi.ACCENT,
        background: String = LauncherSampleUi.ACCENT_SOFT,
        method: MethodAction,
        chevron: Boolean = false
    ) {
        val ctx = context() ?: return
        row(
            title = title,
            subtitle = subtitle,
            icon = icon,
            color = color,
            background = background,
            control = if (chevron) LauncherSampleUi.chevron(ctx) else null,
            onClick = { method.invoke() }
        )
    }

    fun toggle(
        id: String,
        title: String,
        subtitle: String?,
        method: MethodPair<*, Boolean>,
        icon: Int = R.drawable.lucide_settings,
        color: String = LauncherSampleUi.ACCENT,
        background: String = LauncherSampleUi.ACCENT_SOFT,
        parentId: String? = null,
        parentEnabled: Boolean? = null,
        onToggle: ((Boolean) -> Unit)? = null,
        parent: LinearLayout? = null
    ): LauncherSampleUi.SwitchHolder? {
        val ctx = context() ?: return null
        val holder = LauncherSampleUi.switch(
            ctx,
            try {
                method.get()
            } catch (_: Exception) {
                false
            }
        ) { checked ->
            try {
                method.set(checked)
            } catch (_: Exception) {
            }
            toggles.notify(id, checked)
            onToggle?.invoke(checked)
        }

        toggles.addSwitch(id, holder, parentId, parentEnabled)

        row(
            parent = parent,
            title = title,
            subtitle = subtitle,
            icon = icon,
            color = color,
            background = background,
            control = holder.view
        )

        return holder
    }

    fun dropdown(
        title: String,
        subtitle: String?,
        options: org.json.JSONArray,
        method: MethodPair<*, String>,
        icon: Int = R.drawable.lucide_settings,
        color: String = LauncherSampleUi.ACCENT,
        background: String = LauncherSampleUi.ACCENT_SOFT,
        parentId: String? = null,
        parent: LinearLayout? = null
    ) {
        val ctx = context() ?: return
        val holder = LauncherSampleUi.pill(ctx, options, method)
        toggles.addPill(holder, parentId)
        row(
            parent = parent,
            title = title,
            subtitle = subtitle,
            icon = icon,
            color = color,
            background = background,
            control = holder.view
        )
    }

    fun textValue(
        title: String,
        subtitle: String?,
        method: MethodPair<*, String>,
        icon: Int = R.drawable.lucide_settings,
        color: String = LauncherSampleUi.ACCENT,
        background: String = LauncherSampleUi.ACCENT_SOFT,
        parentId: String? = null,
        parent: LinearLayout? = null
    ) {
        val ctx = context() ?: return
        val initial = try {
            method.get()
        } catch (_: Exception) {
            ""
        }
        var button: android.widget.TextView? = null
        button = LauncherSampleUi.smallButton(ctx, initial) {
            val input = EditText(ctx).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                setText(initial)
                gravity = Gravity.CENTER
            }
            AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(input)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    val value = input.text.toString()
                    button?.text = value
                    try {
                        method.set(value)
                    } catch (_: Exception) {
                    }
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }

        val valueButton = button ?: return

        if (parentId != null) {
            toggles.addPill(object : LauncherSampleUi.PillHolder(valueButton) {
                override fun setEnabled(value: Boolean) {
                    valueButton.isEnabled = value
                    valueButton.alpha = if (value) 1f else 0.4f
                }
            }, parentId)
        }

        row(
            parent = parent,
            title = title,
            subtitle = subtitle,
            icon = icon,
            color = color,
            background = background,
            control = valueButton
        )
    }

    fun panel(
        parent: LinearLayout? = null,
        settingsBuilder: (LinearLayout) -> Unit
    ): LinearLayout? {
        val ctx = context() ?: return null
        val target = parent ?: currentCard ?: return null
        val panel = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = android.view.View.GONE
            background = LauncherSampleUi.rounded(
                ctx,
                LauncherSampleUi.SURFACE_2,
                14f,
                LauncherSampleUi.BORDER
            )
            setPadding(
                LauncherSampleUi.px(ctx, 6f),
                LauncherSampleUi.px(ctx, 6f),
                LauncherSampleUi.px(ctx, 6f),
                LauncherSampleUi.px(ctx, 12f)
            )
        }
        settingsBuilder(panel)
        target.addView(panel)
        return panel
    }

    fun rowWithSettings(
        title: String,
        subtitle: String?,
        icon: Int,
        color: String,
        background: String,
        toggleId: String,
        toggleMethod: MethodPair<*, Boolean>,
        parentId: String?,
        settingsBuilder: (LinearLayout) -> Unit,
        parent: LinearLayout? = null
    ) {
        val ctx = context() ?: return

        var settingsPanel: LinearLayout? = null

        val holder = LauncherSampleUi.switch(
            ctx,
            try {
                toggleMethod.get()
            } catch (_: Exception) {
                false
            }
        ) { checked ->
            try {
                toggleMethod.set(checked)
            } catch (_: Exception) {
            }
            toggles.notify(toggleId, checked)
            if (!checked) settingsPanel?.visibility = android.view.View.GONE
        }

        toggles.addSwitch(toggleId, holder, parentId)

        val button = LauncherSampleUi.smallButton(ctx, "Settings") {
            val current = settingsPanel
            if (current != null) {
                current.visibility = if (current.visibility == android.view.View.GONE) {
                    android.view.View.VISIBLE
                } else {
                    android.view.View.GONE
                }
            }
        }

        val controls = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        controls.addView(button)
        controls.addView(
            holder.view,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = LauncherSampleUi.px(ctx, 8f)
            }
        )

        row(
            parent = parent,
            title = title,
            subtitle = subtitle,
            icon = icon,
            color = color,
            background = background,
            control = controls
        )

        settingsPanel = panel(parent, settingsBuilder)
    }

    fun themeCards(
        parent: LinearLayout? = null,
        entries: List<Pair<String, String>>,
        method: MethodPair<*, String>
    ) {
        val ctx = context() ?: return
        val target = parent ?: currentCard ?: return
        val holder = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(
                LauncherSampleUi.px(ctx, 14f),
                LauncherSampleUi.px(ctx, 8f),
                LauncherSampleUi.px(ctx, 14f),
                LauncherSampleUi.px(ctx, 14f)
            )
        }

        fun swatch(index: Int) {
            holder.removeAllViews()
            entries.forEachIndexed { i, entry ->
                val selected = i == index
                val card = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LauncherSampleUi.px(ctx, 72f),
                        1f
                    ).apply {
                        if (i > 0) marginStart = LauncherSampleUi.px(ctx, 8f)
                    }
                    setPadding(
                        LauncherSampleUi.px(ctx, 6f),
                        LauncherSampleUi.px(ctx, 8f),
                        LauncherSampleUi.px(ctx, 6f),
                        LauncherSampleUi.px(ctx, 8f)
                    )
                    background = LauncherSampleUi.rounded(
                        ctx,
                        if (selected) LauncherSampleUi.SURFACE_3 else LauncherSampleUi.SURFACE_2,
                        12f,
                        if (selected) LauncherSampleUi.ACCENT else LauncherSampleUi.BORDER
                    )
                    setOnClickListener {
                        try {
                            method.set(entry.second)
                        } catch (_: Exception) {
                        }
                        swatch(i)
                    }
                }

                val check = ImageView(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LauncherSampleUi.px(ctx, 18f),
                        LauncherSampleUi.px(ctx, 18f)
                    )
                    setImageResource(R.drawable.lucide_check)
                    imageTintList = android.content.res.ColorStateList.valueOf(
                        LauncherSampleUi.ACCENT.toColorInt()
                    )
                    visibility = if (selected) android.view.View.VISIBLE else android.view.View.INVISIBLE
                }
                card.addView(check)

                card.addView(
                    TextView(ctx).apply {
                        text = entry.first
                        textSize = 11f
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                        setTextColor(LauncherSampleUi.TEXT.toColorInt())
                        gravity = Gravity.CENTER
                        setPadding(0, LauncherSampleUi.px(ctx, 6f), 0, 0)
                    }
                )
                holder.addView(card)
            }
        }

        val current = try {
            method.get()
        } catch (_: Exception) {
            ""
        }
        swatch(entries.indexOfFirst { it.second.equals(current, true) }.let {
            if (it < 0) 0 else it
        })

        target.addView(holder)
    }
}
