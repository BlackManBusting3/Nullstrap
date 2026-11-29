package com.chevstrap.rbx.ui.views.customDialogs

import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.method.LinkMovementMethod
import android.text.util.Linkify
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.DialogFragment
import com.chevstrap.rbx.R
import androidx.core.graphics.toColorInt
import androidx.core.graphics.drawable.toDrawable
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.ui.views.settings.pages.LauncherSampleUi

class MessageboxFragment : DialogFragment() {
    private var listener: MessageboxListener? = null
    private var messageText = "Default message"
    private var linear1: LinearLayout? = null
    private var textview3: TextView? = null
    private var titleView: TextView? = null
    private var iconView: ImageView? = null
    private var footer: LinearLayout? = null
    private var cancelDisabled = false
    private var okToYes = false
    private var reportExceptionDisabled = false
    private var moreInformation: String? = null
    private var extraButtonText: String? = null
    private var onExtraClicked: Runnable? = null

    fun setExtraButton(text: String, onClick: Runnable) {
        extraButtonText = text
        onExtraClicked = onClick
    }

    fun setMessageboxListener(listener: MessageboxListener) {
        this.listener = listener
    }

    fun setMessageText(text: String?) {
        if (text != null) {
            this.messageText = text
        }
    }

    fun disableCancel() {
        this.cancelDisabled = true
    }

    fun replaceOKWithYes() {
        this.okToYes = true
    }

    fun setMoreInformation(text: String?) {
        this.moreInformation = text
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requireActivity().onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (!cancelDisabled) {
                        dismiss()
                    }
                }
            }
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.messagebox_fragment, container, false)
        initialize(view)
        initializeLogic()

        return view
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)

        if (dialog.window != null) {
            dialog.window!!.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        }

        dialog.setCanceledOnTouchOutside(false)
        dialog.setCancelable(false)

        return dialog
    }

    override fun onStart() {
        super.onStart()
        val ctx = context ?: return
        val width = (ctx.resources.displayMetrics.widthPixels - LauncherSampleUi.px(ctx, 32f)).coerceAtMost(LauncherSampleUi.px(ctx, 440f))
        dialog?.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun initialize(view: View) {
        var okButtonText = ResourceManagerEx.getStringOrEmpty(requireContext(), R.string.common_ok)

        linear1 = view.findViewById(R.id.linear1)
        val linear2 = view.findViewById<LinearLayout>(R.id.linear2)
        footer = linear2
        textview3 = view.findViewById(R.id.textview3)
        titleView = view.findViewById(R.id.textview_title)
        iconView = view.findViewById(R.id.imageview1)

        val linearMoreInformation = view.findViewById<LinearLayout>(R.id.linear_more_information)
        val textviewMoreInformation = view.findViewById<TextView>(R.id.textview_more_information)

        if (okToYes) {
            okButtonText = ResourceManagerEx.getStringOrEmpty(requireContext(), R.string.common_yes)
        }

        val showCancel = okToYes && !cancelDisabled
        val hasExtra = extraButtonText != null
        val buttonOk = addButton(okButtonText, linear2, true, showCancel || hasExtra)
        val buttonCancel = if (showCancel) addButton(ResourceManagerEx.getStringOrEmpty(requireContext(), R.string.common_no), linear2, false, true) else null
        val buttonExtra = if (hasExtra) addButton(extraButtonText, linear2, false, true) else null

        buttonExtra?.setOnClickListener { _: View? ->
            dismiss()
            onExtraClicked?.run()
        }

        if (moreInformation != null) {
            textviewMoreInformation.text = moreInformation
            linearMoreInformation.visibility = View.VISIBLE
        } else {
            linearMoreInformation.visibility = View.GONE
        }

        linearMoreInformation.background = LauncherSampleUi.rounded(requireContext(), FluentTheme.SUBTLE_FILL, FluentTheme.CONTROL_RADIUS, FluentTheme.BORDER_STRONG)
        textviewMoreInformation.setTextColor(FluentTheme.MUTED.toColorInt())

        buttonOk?.setOnClickListener { _: View? ->
            if (listener != null) listener!!.onOkClicked()
            dismiss()
        }

        buttonCancel?.setOnClickListener { _: View? ->
            if (listener != null) listener!!.onCancelClicked()
            dismiss()
        }
    }

    private fun initializeLogic() {
        val ctx = requireContext()
        val radius = LauncherSampleUi.px(ctx, FluentTheme.OVERLAY_RADIUS).toFloat()

        linear1!!.background = LauncherSampleUi.rounded(ctx, FluentTheme.SURFACE, FluentTheme.OVERLAY_RADIUS, FluentTheme.BORDER_STRONG)
        linear1!!.clipToOutline = true
        footer?.background = GradientDrawable().apply {
            setColor(FluentTheme.BG.toColorInt())
            cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, radius, radius, radius, radius)
        }

        titleView?.setTextColor(FluentTheme.TEXT.toColorInt())
        iconView?.imageTintList = ColorStateList.valueOf(FluentTheme.WARNING.toColorInt())
        textview3!!.setTextColor(FluentTheme.MUTED.toColorInt())
        textview3!!.setLinkTextColor(FluentTheme.ACCENT.toColorInt())

        if (messageText.isNotEmpty()) {
            textview3!!.text = messageText

            Linkify.addLinks(textview3!!, Linkify.WEB_URLS)
            textview3!!.movementMethod = LinkMovementMethod.getInstance()
        }
    }

    private fun addButton(name: String?, parent: LinearLayout, primary: Boolean, split: Boolean): View? {
        val ctx = context ?: return null
        val button = if (primary) {
            LauncherSampleUi.accentButton(ctx, name.orEmpty()) {}
        } else {
            LauncherSampleUi.label(ctx, name.orEmpty(), 14f, FluentTheme.TEXT, true).apply {
                gravity = Gravity.CENTER
                minimumHeight = LauncherSampleUi.px(ctx, 40f)
                background = LauncherSampleUi.pressable(ctx, LauncherSampleUi.rounded(ctx, FluentTheme.SURFACE_2, FluentTheme.CONTROL_RADIUS, FluentTheme.BORDER_STRONG))
            }
        }

        val params = if (split) LinearLayout.LayoutParams(0, LauncherSampleUi.px(ctx, 40f), 1f) else LinearLayout.LayoutParams(LauncherSampleUi.px(ctx, 130f), LauncherSampleUi.px(ctx, 40f))
        if (parent.childCount > 0) params.marginStart = LauncherSampleUi.px(ctx, 8f)
        parent.addView(button, params)
        return button
    }

    interface MessageboxListener {
        fun onOkClicked()
        fun onCancelClicked()
    }
}
