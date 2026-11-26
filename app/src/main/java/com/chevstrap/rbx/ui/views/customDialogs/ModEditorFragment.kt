package com.chevstrap.rbx.ui.views.customDialogs

import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.toColorInt
import androidx.fragment.app.DialogFragment
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.components.ComponentUtils

class ModEditorFragment : DialogFragment() {
    interface Listener {
        fun onSave(
            name: String,
            description: String,
            loadstring: String,
            originalFileName: String?
        ): String?
    }

    private var listener: Listener? = null
    private var originalFileName: String? = null

    private var pendingName = ""
    private var pendingDescription = ""
    private var pendingLoadstring = ""

    private var nameInput: EditText? = null
    private var descriptionInput: EditText? = null
    private var loadstringInput: EditText? = null

    fun setListener(listener: Listener) {
        this.listener = listener
    }

    fun setValues(name: String, description: String, loadstring: String) {
        pendingName = name
        pendingDescription = description
        pendingLoadstring = loadstring
        applyValues()
    }

    fun setOriginalFileName(fileName: String?) {
        originalFileName = fileName
    }

    fun getOriginalFileName(): String? {
        return originalFileName
    }

    fun getValues(): Triple<String, String, String> {
        return Triple(
            nameInput?.text?.toString() ?: pendingName,
            descriptionInput?.text?.toString() ?: pendingDescription,
            loadstringInput?.text?.toString() ?: pendingLoadstring
        )
    }

    fun isListenerSet(): Boolean {
        return listener != null
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState != null) {
            originalFileName = savedInstanceState.getString(STATE_ORIGINAL_FILE_NAME)
            pendingName = savedInstanceState.getString(STATE_NAME).orEmpty()
            pendingDescription = savedInstanceState.getString(STATE_DESCRIPTION).orEmpty()
            pendingLoadstring = savedInstanceState.getString(STATE_LOADSTRING).orEmpty()
        }
    }

    override fun onSaveInstanceState(outState: android.os.Bundle) {
        super.onSaveInstanceState(outState)

        outState.putString(STATE_ORIGINAL_FILE_NAME, originalFileName)
        outState.putString(
            STATE_NAME,
            nameInput?.text?.toString() ?: pendingName
        )
        outState.putString(
            STATE_DESCRIPTION,
            descriptionInput?.text?.toString() ?: pendingDescription
        )
        outState.putString(
            STATE_LOADSTRING,
            loadstringInput?.text?.toString() ?: pendingLoadstring
        )
    }

    override fun onCreateDialog(savedInstanceState: android.os.Bundle?): Dialog {
        val context = requireContext()
        val density = resources.displayMetrics.density
        val isDark = App.config.data.appThemeInApp != "light"
        val textColor = if (isDark) "#FFFFFF".toColorInt() else "#000000".toColorInt()
        val hintColor = "#808080".toColorInt()

        fun dp(value: Int): Int {
            return (value * density).toInt()
        }

        fun inputDrawable(): GradientDrawable {
            return GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()

                if (isDark) {
                    setColor("#111111".toColorInt())
                    setStroke(dp(1), "#252525".toColorInt())
                } else {
                    setColor("#FFFFFF".toColorInt())
                    setStroke(dp(1), "#C6C6C6".toColorInt())
                }
            }
        }

        val container = LinearLayout(context)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(dp(20), dp(20), dp(20), dp(20))
        container.background = GradientDrawable().apply {
            cornerRadius = dp(15).toFloat()

            if (isDark) {
                setColor("#060606".toColorInt())
                setStroke(dp(1), "#151515".toColorInt())
            } else {
                setColor("#EFEFEF".toColorInt())
                setStroke(dp(1), "#EAEAEA".toColorInt())
            }
        }

        fun addLabel(textResId: Int, topMargin: Int) {
            val label = TextView(context)
            label.text = getString(textResId)
            label.setTextColor(textColor)
            label.textSize = 13f

            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            params.topMargin = dp(topMargin)

            container.addView(label, params)
        }

        fun addInput(input: EditText) {
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            params.topMargin = dp(4)

            container.addView(input, params)
        }

        val title = TextView(context)
        title.text = getString(
            if (originalFileName == null) {
                R.string.menu_mods_add_mod_title
            } else {
                R.string.menu_mods_edit_mod_title
            }
        )
        title.setTextColor(textColor)
        title.textSize = 18f
        title.setTypeface(title.typeface, Typeface.BOLD)
        container.addView(
            title,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        addLabel(R.string.menu_mods_name_hint, 16)

        nameInput = EditText(context).apply {
            hint = getString(R.string.menu_mods_name_hint)
            setTextColor(textColor)
            setHintTextColor(hintColor)
            textSize = 14f
            inputType = InputType.TYPE_CLASS_TEXT
            isSingleLine = true
            maxLines = 1
            imeOptions = EditorInfo.IME_ACTION_NEXT
            background = inputDrawable()
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        addInput(nameInput!!)

        addLabel(R.string.menu_mods_description_hint, 12)

        descriptionInput = EditText(context).apply {
            hint = getString(R.string.menu_mods_description_hint)
            setTextColor(textColor)
            setHintTextColor(hintColor)
            textSize = 14f
            inputType = InputType.TYPE_CLASS_TEXT
            isSingleLine = true
            maxLines = 1
            imeOptions = EditorInfo.IME_ACTION_NEXT
            background = inputDrawable()
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        addInput(descriptionInput!!)

        addLabel(R.string.menu_mods_loadstring_hint, 12)

        loadstringInput = EditText(context).apply {
            hint = getString(R.string.menu_mods_loadstring_hint)
            setTextColor(textColor)
            setHintTextColor(hintColor)
            textSize = 14f
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            isSingleLine = false
            minLines = 4
            maxLines = 8
            gravity = Gravity.TOP or Gravity.START
            setHorizontallyScrolling(false)
            background = inputDrawable()
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        addInput(loadstringInput!!)

        val buttons = LinearLayout(context)
        buttons.orientation = LinearLayout.HORIZONTAL
        buttons.gravity = Gravity.END

        val saveButton = ComponentUtils.addSmallButton(
            context,
            getString(R.string.menu_mods_save),
            buttons
        )
        saveButton.buttonView?.let { buttons.addView(it) }

        val cancelButton = ComponentUtils.addSmallButton(
            context,
            getString(R.string.common_cancel),
            buttons
        )
        cancelButton.buttonView?.let { buttons.addView(it) }

        saveButton.buttonOne?.setOnClickListener {
            save()
        }

        cancelButton.buttonOne?.setOnClickListener {
            dismiss()
        }

        val buttonParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        buttonParams.topMargin = dp(16)
        container.addView(buttons, buttonParams)

        applyValues()

        val scrollView = ScrollView(context)
        scrollView.isFillViewport = true
        scrollView.addView(
            container,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val dialog = super.onCreateDialog(savedInstanceState)

        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dialog.setCanceledOnTouchOutside(false)
        dialog.setCancelable(false)
        dialog.setContentView(scrollView)

        dialog.window?.let {
            it.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            it.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }

        dialog.setOnShowListener {
            dialog.window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        return dialog
    }

    private fun applyValues() {
        nameInput?.setText(pendingName)
        descriptionInput?.setText(pendingDescription)
        loadstringInput?.setText(pendingLoadstring)
    }

    private fun save() {
        val name = nameInput?.text?.toString()?.trim().orEmpty()
        val description = descriptionInput?.text?.toString()?.trim().orEmpty()
        val loadstring = loadstringInput?.text?.toString()?.trim().orEmpty()

        nameInput?.error = null
        descriptionInput?.error = null
        loadstringInput?.error = null

        if (name.isEmpty()) {
            nameInput?.error = getString(R.string.menu_mods_name_required)
            return
        }

        if (loadstring.isEmpty()) {
            loadstringInput?.error = getString(R.string.menu_mods_loadstring_required)
            return
        }

        val currentListener = listener ?: return
        val error = currentListener.onSave(name, description, loadstring, originalFileName)

        if (error == null) {
            dismiss()
            return
        }

        when (error) {
            "invalid_name",
            "duplicate_name" -> {
                nameInput?.error = getString(
                    if (error == "duplicate_name") {
                        R.string.menu_mods_duplicate_name
                    } else {
                        R.string.menu_mods_name_required
                    }
                )
            }

            "invalid_loadstring" -> {
                loadstringInput?.error = getString(R.string.menu_mods_loadstring_required)
            }

            else -> {
                nameInput?.error = getString(R.string.menu_mods_save_failed)
            }
        }
    }

    companion object {
        private const val STATE_ORIGINAL_FILE_NAME = "original_file_name"
        private const val STATE_NAME = "name"
        private const val STATE_DESCRIPTION = "description"
        private const val STATE_LOADSTRING = "loadstring"
    }
}
