package com.chevstrap.rbx.ui.views.settings.pages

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
import androidx.lifecycle.lifecycleScope
import com.chevstrap.rbx.App
import com.chevstrap.rbx.ConfigManager
import com.chevstrap.rbx.R
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.ui.Frontend
import com.chevstrap.rbx.ui.components.ComponentUtils
import com.chevstrap.rbx.ui.components.GlassStyle
import com.chevstrap.rbx.ui.components.GlassStyleVariant
import com.chevstrap.rbx.ui.components.holders.DropdownResult
import com.chevstrap.rbx.ui.components.holders.TextboxResult
import com.chevstrap.rbx.ui.components.holders.ToggleResult
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.pages.ModsViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.UserModSummary
import com.chevstrap.rbx.ui.viewModels.settings.pages.UserModsStore
import com.chevstrap.rbx.ui.views.customDialogs.ModEditorFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

class ModsFragment : Fragment() {
    var manager: ConfigManager? = null
    private val modsViewModel = ModsViewModel()
    private var linear1: LinearLayout? = null
    private var textviewDesc: TextView? = null
    private var descriptionContainer: LinearLayout? = null
    private var contentRoot: LinearLayout? = null
    private var userModsContainer: LinearLayout? = null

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

    fun addModRowWithSettings(
        name: String?,
        description: String?,
        parent: LinearLayout,
        toggleMethod: MethodPair<*, Boolean>,
        settingsBuilder: (LinearLayout) -> Unit
    ): ToggleResult? {
        val context = context ?: return null
        val density = resources.displayMetrics.density

        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(
            (12 * density).toInt(),
            (10 * density).toInt(),
            (12 * density).toInt(),
            (10 * density).toInt()
        )

        GlassStyle.apply(
            row,
            GlassStyleVariant.BUTTON,
            18f
        )

        val toggle = ComponentUtils.addToggle(
            context,
            name,
            description,
            toggleMethod
        ) ?: return null

        val toggleView = toggle.toggleView ?: return null

        toggleView.layoutParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        )

        row.addView(toggleView)

        val settingsButton = ComponentUtils.addSmallButton(
            context,
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_settings
            ),
            row
        )

        settingsButton.buttonView?.let {
            row.addView(it)
        }

        val settingsPanel = LinearLayout(context)
        settingsPanel.orientation = LinearLayout.VERTICAL
        settingsPanel.visibility = View.GONE
        settingsPanel.setPadding(
            (12 * density).toInt(),
            (6 * density).toInt(),
            (12 * density).toInt(),
            (10 * density).toInt()
        )

        settingsBuilder(settingsPanel)

        parent.addView(
            row,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (6 * density).toInt()
            }
        )

        parent.addView(
            settingsPanel,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        settingsButton.buttonOne?.setOnClickListener {
            settingsPanel.visibility =
                if (settingsPanel.visibility == View.GONE) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
        }

        toggle.onToggleClick = ToggleResult.OnToggleClickListener { _, enabled ->
            if (!enabled) {
                settingsPanel.visibility = View.GONE
            }
        }

        return toggle
    }

    fun addToggle(
        name: String?,
        description: String?,
        parent: LinearLayout?,
        method: MethodPair<*, Boolean>?
    ): ToggleResult? {
        method ?: return null

        val toggle = ComponentUtils.addToggle(
            context,
            name,
            description,
            method
        )

        parent?.addView(toggle.toggleView)

        return toggle
    }

    fun addTextbox(
        name: String?,
        description: String?,
        parent: LinearLayout?,
        method: MethodPair<*, String>?
    ): TextboxResult? {
        method ?: return null

        val textbox = ComponentUtils.addTextbox(
            context,
            name,
            description,
            method,
            "number"
        )

        parent?.addView(textbox.textboxView)

        return textbox
    }

    fun addDropdown(
        name: String?,
        description: String?,
        parent: LinearLayout?,
        jsonArray: JSONArray?,
        method: MethodPair<*, String>?
    ): DropdownResult? {
        method ?: return null

        val dropdown = ComponentUtils.addDropdown(
            context,
            name,
            description,
            jsonArray,
            method
        )

        parent?.addView(dropdown.dropDownView)
        return dropdown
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

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val available = modsViewModel.isAutoexecuteAvailable()

            withContext(Dispatchers.Main) {
                if (!isAdded) return@withContext

                if (!available) {
                    Frontend.showMessageBox(
                        requireActivity(),
                        ResourceManagerEx.getStringOrEmpty(
                            requireContext(),
                            R.string.dialog_mods_delta_autoexecute_missing
                        )
                    )
                }
            }
        }

        reattachEditorListener()
        renderMods()
    }

    override fun onDestroyView() {
        contentRoot = null
        descriptionContainer = null
        userModsContainer = null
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

        val container = LinearLayout(requireContext())
        container.orientation = LinearLayout.VERTICAL
        userModsContainer = container
        parent.addView(container)

        loadUserMods()
    }

    private fun loadUserMods() {
        val container = userModsContainer ?: return

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val summaries = UserModsStore.listSummaries()
            val enabledAutoFiles = modsViewModel.listAutoexecuteFileNames()

            withContext(Dispatchers.Main) {
                if (!isAdded || userModsContainer !== container) return@withContext

                container.removeAllViews()

                if (summaries.isEmpty()) return@withContext

                addSection(
                    container,
                    ResourceManagerEx.getStringOrEmpty(
                        requireContext(),
                        R.string.menu_mods_section_my_mods
                    )
                )

                for (mod in summaries) {
                    addUserModRow(
                        container,
                        mod,
                        enabledAutoFiles.contains(
                            modsViewModel.userAutoFileName(mod.fileName)
                        )
                    )
                }
            }
        }
    }

    private fun addUserModRow(
        parent: LinearLayout,
        mod: UserModSummary,
        enabled: Boolean
    ) {
        val context = context ?: return
        val density = resources.displayMetrics.density
        val isDark = App.config.data.appThemeInApp == "dark"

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

        val state = ToggleState(enabled)
        val method = MethodPair(state, ToggleState::value)
        val toggle = addToggle(
            mod.name,
            mod.description.ifBlank { null },
            row,
            method
        ) ?: return

        toggle.toggleView?.layoutParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        )

        toggle.onToggleClick = ToggleResult.OnToggleClickListener { _, requested ->
            toggle.isEnabled = false
            toggle.toggleSwitch?.isClickable = false

            val previous = !requested

            viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                val ok = if (requested) {
                    val loadstring = UserModsStore.readLoadstring(mod.fileName)

                    if (loadstring != null) {
                        modsViewModel.setUserModEnabled(
                            mod.fileName,
                            loadstring,
                            true
                        )
                    } else {
                        false
                    }
                } else {
                    modsViewModel.setUserModEnabled(
                        mod.fileName,
                        "",
                        false
                    )
                }

                withContext(Dispatchers.Main) {
                    if (!isAdded || userModsContainer == null) return@withContext

                    toggle.isEnabled = true
                    toggle.toggleSwitch?.isClickable = true

                    if (!ok) {
                        method.set(previous)

                        Frontend.showMessageBox(
                            requireActivity(),
                            ResourceManagerEx.getStringOrEmpty(
                                requireContext(),
                                R.string.menu_mods_toggle_failed
                            )
                        )
                    }
                }
            }
        }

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

    private fun showEditor(mod: UserModSummary?) {
        val dialog = ModEditorFragment()

        dialog.setOriginalFileName(mod?.fileName)
        dialog.setListener(createEditorListener())

        if (mod == null) {
            dialog.show(
                childFragmentManager,
                "mod_editor"
            )
            return
        }

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val loadstring = UserModsStore.readLoadstring(mod.fileName)

            withContext(Dispatchers.Main) {
                if (!isAdded) return@withContext

                dialog.setValues(
                    mod.name,
                    mod.description,
                    loadstring.orEmpty()
                )

                dialog.show(
                    childFragmentManager,
                    "mod_editor"
                )
            }
        }
    }

    private fun reattachEditorListener() {
        val editor = childFragmentManager.findFragmentByTag("mod_editor") as? ModEditorFragment
            ?: return

        if (editor.isListenerSet()) {
            return
        }

        editor.setListener(createEditorListener())

        val originalFileName = editor.getOriginalFileName() ?: return
        val values = editor.getValues()

        if (values.first.isNotEmpty() || values.third.isNotEmpty()) {
            return
        }

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val summary = UserModsStore.listSummaries().firstOrNull {
                it.fileName.equals(originalFileName, ignoreCase = true)
            }
            val loadstring = UserModsStore.readLoadstring(originalFileName)

            withContext(Dispatchers.Main) {
                if (summary == null || loadstring == null || !editor.isAdded) return@withContext

                editor.setValues(
                    summary.name,
                    summary.description,
                    loadstring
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
                    val original = originalFileName
                    val newFileName = UserModsStore.fileNameFor(name)

                    viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                        if (
                            original != null &&
                            modsViewModel.isUserModEnabled(original) &&
                            newFileName != null
                        ) {
                            val enabled = modsViewModel.setUserModEnabled(
                                newFileName,
                                loadstring,
                                true
                            )

                            if (enabled &&
                                !newFileName.equals(original, ignoreCase = true)
                            ) {
                                modsViewModel.setUserModEnabled(
                                    original,
                                    "",
                                    false
                                )
                            }
                        }

                        withContext(Dispatchers.Main) {
                            if (isAdded) loadUserMods()
                        }
                    }
                }

                return error
            }
        }
    }

    private fun confirmDelete(mod: UserModSummary) {
        val message = requireContext().getString(
            R.string.menu_mods_delete_confirm,
            mod.name
        )

        Frontend.showMessageBoxWithRunnable(
            requireActivity(),
            message,
            true,
            Runnable {
                viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                    val deleted = UserModsStore.delete(mod.fileName)

                    if (deleted) {
                        modsViewModel.setUserModEnabled(
                            mod.fileName,
                            "",
                            false
                        )
                    }

                    withContext(Dispatchers.Main) {
                        if (!isAdded) return@withContext

                        if (deleted) {
                            loadUserMods()
                        } else {
                            Frontend.showMessageBox(
                                requireActivity(),
                                ResourceManagerEx.getStringOrEmpty(
                                    requireContext(),
                                    R.string.menu_mods_delete_failed
                                )
                            )
                        }
                    }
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

    private class ToggleState(initial: Boolean) {
        var value: Boolean = initial
    }
}
