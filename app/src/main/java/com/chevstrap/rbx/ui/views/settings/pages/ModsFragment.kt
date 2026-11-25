package com.chevstrap.rbx.ui.views.settings.pages

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import com.chevstrap.rbx.App
import com.chevstrap.rbx.ConfigManager
import com.chevstrap.rbx.R
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.ui.Frontend
import com.chevstrap.rbx.ui.components.ComponentUtils
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.pages.ModsViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.UserMod
import com.chevstrap.rbx.ui.viewModels.settings.pages.UserModsStore
import com.chevstrap.rbx.ui.views.customDialogs.ModEditorFragment

class ModsFragment : Fragment() {
    var manager: ConfigManager? = null
    private var linear1: LinearLayout? = null
    private var textviewDesc: TextView? = null
    private var descriptionContainer: LinearLayout? = null
    private var contentRoot: LinearLayout? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.page_fragment, container, false)
        manager = ConfigManager.instance
        try {
            initialize(view)
            initializeLogic()
        } catch (_: Exception) {
        }
        App.savedFragmentActivity = this.requireActivity()
        return view
    }

    private fun initialize(view: View) {
        linear1 = view.findViewById(R.id.linear1)
        descriptionContainer = view.findViewById(R.id.linear_desc)
        textviewDesc = view.findViewById(R.id.textview_desc)
    }

    private fun initializeLogic() {
        textviewDesc?.text = ResourceManagerEx.getStringOrEmpty(requireContext(), R.string.menu_mods_description)
        linear1?.let { aStyleButton1(it) }
    }

    fun addSection(parent: LinearLayout, text: String?) {
        val section = ComponentUtils.addSection(context, text)
        parent.addView(section.sectionContainer)
    }

    fun addToggle(
        name: String?,
        description: String?,
        parent: LinearLayout?,
        method: MethodPair<*, Boolean>?
    ) {
        method ?: return

        val toggle = ComponentUtils.addToggle(
            context,
            name,
            description,
            method
        )

        parent?.addView(toggle.toggleView)
    }

    fun addButton(
        name: String?,
        description: String?,
        parent: LinearLayout?,
        method: MethodAction
    ) {
        val button = ComponentUtils.addButton(
            context,
            name,
            description,
            method
        )

        parent?.addView(button.buttonView)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        contentRoot = view.findViewById(R.id.linear2)
        descriptionContainer = view.findViewById(R.id.linear_desc)

        if (!ModsViewModel().isAutoexecuteAvailable()) {
            Frontend.showMessageBox(
                requireActivity(),
                ResourceManagerEx.getStringOrEmpty(
                    requireContext(),
                    R.string.dialog_mods_delta_autoexecute_missing
                )
            )
        }

        reattachEditorListener()
        renderMods()
    }

    override fun onDestroyView() {
        contentRoot = null
        descriptionContainer = null
        super.onDestroyView()
    }

    private fun renderMods() {
        val parent = contentRoot ?: return

        parent.removeAllViews()

        descriptionContainer?.let { parent.addView(it) }

        Mods.addEveryPresets(requireContext(), parent, this)

        addButton(
            ResourceManagerEx.getStringOrEmpty(
                requireContext(),
                R.string.menu_mods_add_mod_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                requireContext(),
                R.string.menu_mods_add_mod_description
            ),
            parent,
            MethodAction {
                showEditor(null)
            }
        )

        val mods = UserModsStore.list()

        if (mods.isEmpty()) {
            return
        }

        addSection(
            parent,
            ResourceManagerEx.getStringOrEmpty(
                requireContext(),
                R.string.menu_mods_section_my_mods
            )
        )

        for (mod in mods) {
            addUserModRow(parent, mod)
        }
    }

    private fun addUserModRow(parent: LinearLayout, mod: UserMod) {
        val context = context ?: return
        val density = resources.displayMetrics.density
        val isDark = App.config.data.appThemeInApp == "dark"
        val textColor = if (isDark) {
            "#FFFFFF".toColorInt()
        } else {
            "#000000".toColorInt()
        }

        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(
            (12 * density).toInt(),
            (10 * density).toInt(),
            (12 * density).toInt(),
            (10 * density).toInt()
        )

        row.background = GradientDrawable().apply {
            cornerRadius = 10f * density

            if (isDark) {
                setColor("#111111".toColorInt())
                setStroke(
                    (1 * density).toInt(),
                    "#252525".toColorInt()
                )
            } else {
                setColor("#FFFFFF".toColorInt())
                setStroke(
                    (1 * density).toInt(),
                    "#C6C6C6".toColorInt()
                )
            }
        }

        val textColumn = LinearLayout(context)
        textColumn.orientation = LinearLayout.VERTICAL

        val nameView = TextView(context)
        nameView.text = mod.name
        nameView.setTextColor(textColor)
        nameView.textSize = 15f
        nameView.setTypeface(nameView.typeface, Typeface.BOLD)
        textColumn.addView(nameView)

        if (mod.description.isNotEmpty()) {
            val descriptionView = TextView(context)
            descriptionView.text = mod.description
            descriptionView.setTextColor(textColor)
            descriptionView.textSize = 12f
            textColumn.addView(descriptionView)
        }

        row.addView(
            textColumn,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        val actions = LinearLayout(context)
        actions.orientation = LinearLayout.HORIZONTAL
        actions.gravity = Gravity.END

        val editButton = ComponentUtils.addSmallButton(
            context,
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_edit
            ),
            actions
        )
        editButton.buttonView?.let { actions.addView(it) }

        val deleteButton = ComponentUtils.addSmallButton(
            context,
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_delete
            ),
            actions
        )
        deleteButton.buttonView?.let { actions.addView(it) }

        editButton.buttonOne?.setOnClickListener {
            showEditor(mod)
        }

        deleteButton.buttonOne?.setOnClickListener {
            confirmDelete(mod)
        }

        row.addView(actions)

        parent.addView(
            row,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (6 * density).toInt()
            }
        )
    }

    private fun showEditor(mod: UserMod?) {
        val dialog = ModEditorFragment()

        dialog.setOriginalFileName(mod?.fileName)

        if (mod != null) {
            dialog.setValues(
                mod.name,
                mod.description,
                mod.loadstring
            )
        }

        dialog.setListener(createEditorListener())

        dialog.show(
            childFragmentManager,
            "mod_editor"
        )
    }

    private fun reattachEditorListener() {
        val editor = childFragmentManager.findFragmentByTag("mod_editor") as? ModEditorFragment
            ?: return

        if (editor.isListenerSet()) {
            return
        }

        editor.setListener(createEditorListener())

        val originalFileName = editor.getOriginalFileName()
        val values = editor.getValues()

        if (originalFileName != null &&
            values.first.isEmpty() &&
            values.third.isEmpty()
        ) {
            val mod = UserModsStore.list().find {
                it.fileName.equals(originalFileName, ignoreCase = true)
            }

            if (mod != null) {
                editor.setValues(
                    mod.name,
                    mod.description,
                    mod.loadstring
                )
            }
        }
    }

    private fun createEditorListener(): ModEditorFragment.Listener {
        return object : ModEditorFragment.Listener {
            override fun onSave(
                name: String,
                description: String,
                loadstring: String,
                originalFileName: String?
            ): String? {
                val error = if (originalFileName == null) {
                    UserModsStore.save(
                        name,
                        description,
                        loadstring
                    )
                } else {
                    UserModsStore.update(
                        originalFileName,
                        name,
                        description,
                        loadstring
                    )
                }

                if (error == null) {
                    renderMods()
                }

                return error
            }
        }
    }

    private fun confirmDelete(mod: UserMod) {
        val message = requireContext().getString(
            R.string.menu_mods_delete_confirm,
            mod.name
        )

        Frontend.showMessageBoxWithRunnable(
            requireActivity(),
            message,
            true,
            Runnable {
                if (UserModsStore.delete(mod.fileName)) {
                    renderMods()
                } else {
                    Frontend.showMessageBox(
                        requireActivity(),
                        ResourceManagerEx.getStringOrEmpty(
                            requireContext(),
                            R.string.menu_mods_delete_failed
                        )
                    )
                }
            },
            null
        )
    }

    private fun aStyleButton1(button: LinearLayout) {
        val drawable = GradientDrawable()
        drawable.cornerRadius = 30f
        drawable.setColor("#151515".toColorInt())
        button.background = drawable
    }
}
