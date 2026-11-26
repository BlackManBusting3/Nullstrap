package com.chevstrap.rbx.ui.views.settings.pages

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.viewModels.MethodPair
import org.json.JSONArray

object LauncherSampleUi {

    const val BG = "#0F1115"
    const val SURFACE = "#171C25"
    const val SURFACE_2 = "#1D2430"
    const val SURFACE_3 = "#232B38"
    const val BORDER = "#2A3341"
    const val BORDER_STRONG = "#3A4658"
    const val TEXT = "#F4F7FB"
    const val MUTED = "#94A3B8"
    const val SUBTLE = "#64748B"
    const val ACCENT = "#A78BFA"
    const val ACCENT_2 = "#818CF8"
    const val ACCENT_SOFT = "#241C3A"
    const val SUCCESS = "#34D399"
    const val WARNING = "#FBBF24"
    const val DANGER = "#FB7185"

    fun px(context: Context, value: Float): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    fun rounded(
        context: Context,
        color: String,
        radiusDp: Float,
        stroke: String? = null,
        strokeDp: Float = 1f
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color.toColorInt())
            cornerRadius = px(context, radiusDp).toFloat()
            if (stroke != null) {
                setStroke(
                    px(context, strokeDp),
                    stroke.toColorInt()
                )
            }
        }
    }

    fun accentGradient(context: Context, radiusDp: Float = 0f): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(ACCENT.toColorInt(), ACCENT_2.toColorInt())
        ).apply {
            cornerRadius = px(context, radiusDp).toFloat()
        }
    }

    fun label(
        context: Context,
        content: String,
        sizeSp: Float,
        color: String,
        bold: Boolean = false
    ): TextView {
        return TextView(context).apply {
            text = content
            textSize = sizeSp
            setTextColor(color.toColorInt())
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
    }

    fun sectionTitle(
        context: Context,
        title: String,
        trailing: String? = null
    ): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                px(context, 2f),
                px(context, 20f),
                px(context, 2f),
                px(context, 10f)
            )

            addView(
                label(
                    context,
                    title.uppercase(),
                    12f,
                    MUTED,
                    true
                ).apply {
                    letterSpacing = 0.06f
                },
                LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            if (!trailing.isNullOrEmpty()) {
                addView(
                    label(
                        context,
                        trailing,
                        11f,
                        SUBTLE
                    )
                )
            }
        }
    }

    fun card(context: Context): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(
                context,
                SURFACE,
                14f,
                BORDER
            )
            clipToOutline = true
        }
    }

    fun addCardRow(card: LinearLayout, row: View) {
        if (card.childCount > 0) {
            card.addView(
                View(card.context).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        px(card.context, 1f)
                    )
                    setBackgroundColor(BORDER.toColorInt())
                }
            )
        }

        card.addView(row)
    }

    fun row(
        context: Context,
        title: String,
        subtitle: String?,
        badgeIcon: Int,
        badgeColor: String,
        badgeBackground: String,
        control: View?,
        onClick: (() -> Unit)? = null,
        horizontalPaddingDp: Float = 14f
    ): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = px(context, 64f)
            setPadding(
                px(context, horizontalPaddingDp),
                px(context, 12f),
                px(context, horizontalPaddingDp),
                px(context, 12f)
            )
            isClickable = onClick != null
            isFocusable = onClick != null
            if (onClick != null) setOnClickListener { onClick() }
        }

        val badge = ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                px(context, 38f),
                px(context, 38f)
            )
            setImageResource(badgeIcon)
            imageTintList = ColorStateList.valueOf(badgeColor.toColorInt())
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(
                px(context, 9f),
                px(context, 9f),
                px(context, 9f),
                px(context, 9f)
            )
            background = rounded(
                context,
                badgeBackground,
                12f,
                BORDER
            )
        }

        row.addView(badge)

        val copy = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }

        copy.addView(
            label(
                context,
                title,
                14f,
                TEXT,
                true
            )
        )

        if (!subtitle.isNullOrEmpty()) {
            copy.addView(
                label(
                    context,
                    subtitle,
                    12f,
                    MUTED
                ).apply {
                    setPadding(0, px(context, 3f), 0, 0)
                }
            )
        }

        row.addView(
            copy,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                setMargins(
                    px(context, 12f),
                    0,
                    px(context, 12f),
                    0
                )
            }
        )

        val endControl = control ?: if (onClick != null) {
            chevron(context)
        } else {
            null
        }

        if (endControl != null) {
            row.addView(endControl)
        }

        return row
    }

    fun smallButton(
        context: Context,
        text: String,
        onClick: () -> Unit
    ): TextView {
        return label(
            context,
            text,
            11f,
            TEXT,
            true
        ).apply {
            gravity = Gravity.CENTER
            setPadding(
                px(context, 11f),
                0,
                px(context, 11f),
                0
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                px(context, 32f)
            )
            background = rounded(
                context,
                SURFACE_2,
                9f,
                BORDER_STRONG
            )
            setOnClickListener { onClick() }
        }
    }

    fun chevron(context: Context): View {
        return ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                px(context, 32f),
                px(context, 32f)
            )
            setImageResource(R.drawable.lucide_chevron_right)
            imageTintList = ColorStateList.valueOf(MUTED.toColorInt())
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(
                px(context, 7f),
                px(context, 7f),
                px(context, 7f),
                px(context, 7f)
            )
        }
    }

    fun primaryButton(
        context: Context,
        text: String,
        onClick: () -> Unit
    ): TextView {
        return label(
            context,
            text,
            14f,
            "#04121B",
            true
        ).apply {
            gravity = Gravity.CENTER
            minimumHeight = px(context, 44f)
            background = accentGradient(context, 10f)
            compoundDrawablePadding = px(context, 8f)
            val play = ContextCompat.getDrawable(context, R.drawable.lucide_play)?.mutate()
            play?.setBounds(0, 0, px(context, 16f), px(context, 16f))
            play?.setTint("#04121B".toColorInt())
            setCompoundDrawables(play, null, null, null)
            setOnClickListener { onClick() }
        }
    }

    fun hero(
        context: Context,
        title: String,
        subtitle: String,
        meta: List<String>,
        onClick: () -> Unit
    ): LinearLayout {
        val hero = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                px(context, 18f),
                px(context, 18f),
                px(context, 18f),
                px(context, 18f)
            )
            background = rounded(
                context,
                SURFACE_2,
                18f,
                BORDER_STRONG
            )
        }

        val top = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val badge = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                px(context, 10f),
                px(context, 6f),
                px(context, 10f),
                px(context, 6f)
            )
            background = rounded(
                context,
                "#122C25",
                999f,
                "#235A48"
            )
        }

        badge.addView(
            View(context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    px(context, 7f),
                    px(context, 7f)
                )
                background = rounded(context, SUCCESS, 999f)
            }
        )

        badge.addView(
            label(
                context,
                "RPC ready",
                11f,
                "#A7F3D0",
                true
            ).apply {
                setPadding(px(context, 7f), 0, 0, 0)
            }
        )

        top.addView(
            badge,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        top.addView(
            ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    px(context, 22f),
                    px(context, 22f)
                )
                setImageResource(R.drawable.bootstrapper_icon)
                imageTintList = ColorStateList.valueOf(ACCENT.toColorInt())
            }
        )

        hero.addView(top)

        hero.addView(
            label(
                context,
                title,
                25f,
                TEXT,
                true
            ).apply {
                setPadding(0, px(context, 16f), 0, px(context, 4f))
            }
        )

        hero.addView(
            label(
                context,
                subtitle,
                13f,
                MUTED
            )
        )

        val metaRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, px(context, 15f), 0, 0)
        }

        for (item in meta) {
            val pill = label(
                context,
                item,
                11f,
                "#CBD5E1"
            ).apply {
                setPadding(
                    px(context, 9f),
                    px(context, 6f),
                    px(context, 9f),
                    px(context, 6f)
                )
                background = rounded(
                    context,
                    SURFACE,
                    999f,
                    BORDER
                )
            }

            metaRow.addView(
                pill,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, px(context, 8f), 0)
                }
            )
        }

        hero.addView(metaRow)

        hero.addView(
            primaryButton(context, "Launch Roblox", onClick).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = px(context, 16f)
                }
            }
        )

        return hero
    }

    class SwitchHolder(
        val view: View,
        private val render: (Boolean, Boolean) -> Unit,
        private val onChange: (Boolean) -> Unit
    ) {
        var isChecked: Boolean = false
            private set

        var isEnabled: Boolean = true
            private set

        private val listeners = mutableListOf<(Boolean) -> Unit>()

        fun setChecked(value: Boolean, notify: Boolean = true) {
            if (isChecked == value && notify) return

            isChecked = value
            render(isChecked, isEnabled)

            if (notify) {
                onChange(value)
                listeners.toList().forEach { it(value) }
            }
        }

        fun setEnabled(value: Boolean) {
            isEnabled = value
            view.isEnabled = value
            render(isChecked, isEnabled)
        }

        fun addListener(listener: (Boolean) -> Unit) {
            listeners += listener
        }
    }

    fun switch(
        context: Context,
        initial: Boolean,
        onChange: (Boolean) -> Unit
    ): SwitchHolder {
        val track = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                px(context, 46f),
                px(context, 28f)
            )
            isClickable = true
        }

        val thumb = View(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                px(context, 20f),
                px(context, 20f),
                Gravity.CENTER_VERTICAL
            ).apply {
                leftMargin = px(context, 3f)
            }
            background = rounded(context, "#D7DFEA", 999f)
        }

        track.addView(thumb)

        fun render(checked: Boolean, enabled: Boolean) {
            track.background = if (checked) {
                accentGradient(context, 999f).apply {
                    setStroke(px(context, 1f), BORDER_STRONG.toColorInt())
                }
            } else {
                rounded(
                    context,
                    SURFACE_3,
                    999f,
                    BORDER_STRONG
                )
            }

            thumb.layoutParams = (thumb.layoutParams as FrameLayout.LayoutParams).apply {
                leftMargin = if (checked) px(context, 21f) else px(context, 3f)
            }

            thumb.setBackgroundColor(
                if (checked) "#FFFFFF".toColorInt() else "#D7DFEA".toColorInt()
            )
            thumb.background = rounded(
                context,
                if (checked) "#FFFFFF" else "#D7DFEA",
                999f
            )
            track.alpha = if (enabled) 1f else 0.4f
        }

        lateinit var holder: SwitchHolder

        holder = SwitchHolder(track, ::render, onChange)
        holder.setChecked(initial, notify = false)
        render(initial, true)

        track.setOnClickListener {
            if (holder.isEnabled) {
                holder.setChecked(!holder.isChecked)
            }
        }

        return holder
    }

    open class PillHolder(val view: View) {
        open fun setEnabled(value: Boolean) {
            view.isEnabled = value
            view.alpha = if (value) 1f else 0.4f
        }
    }

    fun pill(
        context: Context,
        options: JSONArray,
        method: MethodPair<*, String>
    ): PillHolder {
        val labels = ArrayList<String>()
        val values = ArrayList<String>()

        for (i in 0 until options.length()) {
            val item = options.optJSONObject(i) ?: continue
            labels.add(item.optString("label", ""))
            values.add(item.optString("value", ""))
        }

        val currentValue = try {
            method.get()
        } catch (_: Exception) {
            ""
        }

        var selected = values.indexOf(currentValue)

        if (selected < 0) selected = 0

        val pill = label(
            context,
            if (labels.isEmpty()) "" else labels[selected],
            12f,
            TEXT,
            true
        ).apply {
            maxWidth = px(context, 146f)
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            compoundDrawablePadding = px(context, 4f)
            val down = ContextCompat.getDrawable(
                context,
                R.drawable.lucide_chevron_down
            )?.mutate()
            down?.setBounds(0, 0, px(context, 16f), px(context, 16f))
            down?.setTint(SUBTLE.toColorInt())
            setCompoundDrawables(null, null, down, null)
            setPadding(
                px(context, 12f),
                0,
                px(context, 12f),
                0
            )
            minimumHeight = px(context, 34f)
            background = rounded(
                context,
                SURFACE_2,
                999f,
                BORDER_STRONG
            )
        }

        val holder = PillHolder(pill)

        pill.setOnClickListener {
            if (!holder.view.isEnabled) return@setOnClickListener

            AlertDialog.Builder(context)
                .setTitle(null)
                .setSingleChoiceItems(
                    labels.toTypedArray(),
                    selected
                ) { dialog, which ->
                    selected = which
                    pill.text = labels[which]
                    values.getOrNull(which)?.let { value ->
                        try {
                            method.set(value)
                        } catch (_: Exception) {
                        }
                    }
                    dialog.dismiss()
                }
                .show()
        }

        return holder
    }
}

class LauncherToggleRegistry {

    private val switches = mutableMapOf<String, LauncherSampleUi.SwitchHolder>()
    private val parentOf = mutableMapOf<String, String>()
    private val childSwitches = mutableMapOf<String, MutableList<LauncherSampleUi.SwitchHolder>>()
    private val childPills = mutableMapOf<String, MutableList<LauncherSampleUi.PillHolder>>()
    private val listeners = mutableMapOf<String, MutableList<(Boolean) -> Unit>>()

    fun addSwitch(
        id: String,
        holder: LauncherSampleUi.SwitchHolder,
        parentId: String? = null,
        parentEnabled: Boolean? = null
    ) {
        switches[id] = holder

        if (parentId != null) {
            parentOf[id] = parentId
            childSwitches.getOrPut(parentId) { mutableListOf() }.add(holder)
            holder.setEnabled(
                parentEnabled ?: switches[parentId]?.isChecked ?: false
            )
        } else {
            holder.setEnabled(true)
        }
    }

    fun addPill(
        holder: LauncherSampleUi.PillHolder,
        parentId: String? = null
    ) {
        if (parentId != null) {
            childPills.getOrPut(parentId) { mutableListOf() }.add(holder)
            holder.setEnabled(switches[parentId]?.isChecked ?: false)
        }
    }

    fun addListener(id: String, listener: (Boolean) -> Unit) {
        listeners.getOrPut(id) { mutableListOf() }.add(listener)
    }

    fun get(id: String): LauncherSampleUi.SwitchHolder? = switches[id]

    fun notify(id: String, value: Boolean) {
        listeners[id]?.toList()?.forEach { it(value) }
        propagate(id)
    }

    fun propagate(id: String?) {
        if (id == null) return

        val enabled = switches[id]?.isChecked ?: return

        childSwitches[id]?.forEach { child ->
            child.setEnabled(enabled)
        }

        childPills[id]?.forEach { child ->
            child.setEnabled(enabled)
        }

        parentOf.filter { it.value == id }.keys.forEach { childId ->
            propagate(childId)
        }
    }
}
