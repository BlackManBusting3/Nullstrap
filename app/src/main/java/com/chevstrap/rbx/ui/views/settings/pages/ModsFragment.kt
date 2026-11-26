package com.chevstrap.rbx.ui.views.settings.pages

import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.EditText
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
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
    private val rows = NullSampleRows { context }
    private var contentRoot: LinearLayout? = null
    private var userModsContainer: LinearLayout? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.page_fragment, container, false)
        manager = ConfigManager.instance
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<TextView>(R.id.textview_desc)?.text =
            ResourceManagerEx.getStringOrEmpty(requireContext(), R.string.menu_mods_description)

        contentRoot = view.findViewById(R.id.linear2)

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val available = modsViewModel.isAutoexecuteAvailable()
            withContext(Dispatchers.Main) {
                if (!isAdded || available) return@withContext
                Frontend.showMessageBox(
                    requireActivity(),
                    ResourceManagerEx.getStringOrEmpty(
                        requireContext(),
                        R.string.dialog_mods_delta_autoexecute_missing
                    )
                )
            }
        }

        reattachEditorListener()
        renderMods()
    }

    override fun onDestroyView() {
        contentRoot = null
        userModsContainer = null
        rows.reset()
        super.onDestroyView()
    }

    fun addSection(parent: LinearLayout, text: String?) {
        rows.section(parent, text.orEmpty())
    }

    fun addToggle(
        name: String?,
        description: String?,
        parent: LinearLayout?,
        method: MethodPair<*, Boolean>?
    ) {
        method ?: return
        val title = name.orEmpty()
        rows.toggle(
            id = "mod_${title.replace(Regex("[^A-Za-z0-9]"), "_")}",
            title = title,
            subtitle = description,
            method = method,
            icon = iconFor(title),
            color = colorFor(title),
            background = backgroundFor(title),
            parent = parent
        )
    }

    fun addTextbox(
        name: String?,
        description: String?,
        parent: LinearLayout?,
        method: MethodPair<*, String>?
    ) {
        method ?: return
        val title = name.orEmpty()
        rows.textValue(
            title = title,
            subtitle = description,
            method = method,
            icon = iconFor(title),
            color = colorFor(title),
            background = backgroundFor(title),
            parent = parent
        )
    }

    fun addDropdown(
        name: String?,
        description: String?,
        parent: LinearLayout?,
        jsonArray: JSONArray?,
        method: MethodPair<*, String>?
    ) {
        method ?: return
        val title = name.orEmpty()
        rows.dropdown(
            title = title,
            subtitle = description,
            options = jsonArray ?: JSONArray(),
            method = method,
            icon = iconFor(title),
            color = colorFor(title),
            background = backgroundFor(title),
            parent = parent
        )
    }

    fun addModRowWithSettings(
        name: String?,
        description: String?,
        parent: LinearLayout,
        toggleMethod: MethodPair<*, Boolean>,
        settingsBuilder: (LinearLayout) -> Unit
    ) {
        val title = name.orEmpty()
        rows.rowWithSettings(
            title = title,
            subtitle = description,
            icon = iconFor(title),
            color = colorFor(title),
            background = backgroundFor(title),
            toggleId = "mod_${title.replace(Regex("[^A-Za-z0-9]"), "_")}",
            toggleMethod = toggleMethod,
            parentId = null,
            settingsBuilder = settingsBuilder,
            parent = parent
        )
    }

    private fun renderMods() {
        val parent = contentRoot ?: return
        parent.removeAllViews()
        rows.reset()

        addSearchField(parent)

        Mods.addEveryPresets(requireContext(), parent, this)

        val header = LauncherSampleUi.sectionTitle(
            requireContext(),
            "Custom mods"
        )
        header.addView(
            LauncherSampleUi.smallButton(requireContext(), "Add") {
                showEditor(null)
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LauncherSampleUi.px(requireContext(), 32f)
            )
        )
        parent.addView(header)

        val card = LauncherSampleUi.card(requireContext())
        parent.addView(card)
        userModsContainer = card

        loadUserMods()
    }

    private fun addSearchField(parent: LinearLayout) {
        val ctx = requireContext()
        val field = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = LauncherSampleUi.rounded(
                ctx,
                LauncherSampleUi.SURFACE,
                14f,
                LauncherSampleUi.BORDER
            )
            setPadding(
                LauncherSampleUi.px(ctx, 12f),
                0,
                LauncherSampleUi.px(ctx, 12f),
                0
            )
        }

        val icon = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LauncherSampleUi.px(ctx, 18f),
                LauncherSampleUi.px(ctx, 18f)
            )
            setImageResource(R.drawable.lucide_search)
            imageTintList = ColorStateList.valueOf(LauncherSampleUi.SUBTLE.toColorInt())
        }

        val input = EditText(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            hint = "Search mods"
            setTextColor(LauncherSampleUi.TEXT.toColorInt())
            setHintTextColor(LauncherSampleUi.SUBTLE.toColorInt())
            background = null
            isSingleLine = true
        }

        val clear = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LauncherSampleUi.px(ctx, 18f),
                LauncherSampleUi.px(ctx, 18f)
            )
            setImageResource(R.drawable.lucide_x)
            imageTintList = ColorStateList.valueOf(LauncherSampleUi.SUBTLE.toColorInt())
            setOnClickListener { input.text?.clear() }
        }

        field.addView(icon)
        field.addView(input)
        field.addView(clear)
        parent.addView(
            field,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LauncherSampleUi.px(ctx, 46f)
            )
        )
    }

    private fun loadUserMods() {
        val container = userModsContainer ?: return

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val summaries = UserModsStore.listSummaries()
            val enabledAutoFiles = modsViewModel.listAutoexecuteFileNames()

            withContext(Dispatchers.Main) {
                if (!isAdded || userModsContainer !== container) return@withContext

                container.removeAllViews()
                if (summaries.isEmpty()) {
                    LauncherSampleUi.addCardRow(
                        container,
                        LauncherSampleUi.row(
                            requireContext(),
                            "No custom mods yet",
                            "Use Add to create one.",
                            R.drawable.lucide_file_text,
                            LauncherSampleUi.ACCENT,
                            LauncherSampleUi.ACCENT_SOFT,
                            null
                        )
                    )
                    return@withContext
                }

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
        val ctx = context ?: return
        val state = ToggleState(enabled)
        val method = MethodPair(state, ToggleState::value)
        var holder: LauncherSampleUi.SwitchHolder? = null

        holder = LauncherSampleUi.switch(ctx, enabled) { requested ->
            holder?.setEnabled(false)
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
                    if (!isAdded) return@withContext

                    holder?.setEnabled(true)

                    if (!ok) {
                        method.set(previous)
                        holder?.setChecked(previous, notify = false)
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

        val edit = LauncherSampleUi.smallButton(ctx, "Edit") {
            showEditor(mod)
        }

        val delete = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LauncherSampleUi.px(ctx, 32f),
                LauncherSampleUi.px(ctx, 32f)
            )
            setImageResource(R.drawable.lucide_trash_2)
            imageTintList = ColorStateList.valueOf(LauncherSampleUi.DANGER.toColorInt())
            setPadding(
                LauncherSampleUi.px(ctx, 7f),
                LauncherSampleUi.px(ctx, 7f),
                LauncherSampleUi.px(ctx, 7f),
                LauncherSampleUi.px(ctx, 7f)
            )
            setOnClickListener { confirmDelete(mod) }
        }

        val controls = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        controls.addView(holder!!.view)
        controls.addView(
            edit,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = LauncherSampleUi.px(ctx, 8f)
            }
        )
        controls.addView(
            delete,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = LauncherSampleUi.px(ctx, 8f)
            }
        )

        LauncherSampleUi.addCardRow(
            parent,
            LauncherSampleUi.row(
                ctx,
                mod.name,
                mod.description.ifBlank { null },
                R.drawable.lucide_file_text,
                "#C4B5FD",
                "#211D3A",
                controls
            )
        )
    }

    private fun showEditor(mod: UserModSummary?) {
        val dialog = ModEditorFragment()

        dialog.setOriginalFileName(mod?.fileName)
        dialog.setListener(createEditorListener())

        if (mod == null) {
            dialog.show(childFragmentManager, "mod_editor")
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
                dialog.show(childFragmentManager, "mod_editor")
            }
        }
    }

    private fun reattachEditorListener() {
        val editor = childFragmentManager.findFragmentByTag("mod_editor") as? ModEditorFragment
            ?: return

        if (editor.isListenerSet()) return

        editor.setListener(createEditorListener())

        val originalFileName = editor.getOriginalFileName() ?: return
        val values = editor.getValues()

        if (values.first.isNotEmpty() || values.third.isNotEmpty()) return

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
                    UserModsStore.save(name, description, loadstring)
                } else {
                    UserModsStore.update(originalFileName, name, description, loadstring)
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

                            if (
                                enabled &&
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
                        modsViewModel.setUserModEnabled(mod.fileName, "", false)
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

    private fun iconFor(title: String): Int {
        return when {
            title.contains("ai", true) ||
                    title.contains("agent", true) -> R.drawable.lucide_bot

            title.contains("paint", true) -> R.drawable.lucide_palette

            title.contains("gui", true) ||
                    title.contains("island", true) ||
                    title.contains("layers", true) -> R.drawable.lucide_layers

            title.contains("performance", true) ||
                    title.contains("fps cap", true) -> R.drawable.lucide_gauge

            title.contains("fps", true) -> R.drawable.lucide_zap

            title.contains("lag", true) -> R.drawable.lucide_activity

            title.contains("script", true) ||
                    title.contains("mod", true) -> R.drawable.lucide_file_text

            else -> R.drawable.lucide_settings
        }
    }

    private fun colorFor(title: String): String {
        return when {
            title.contains("paint", true) ||
                    title.contains("lag", true) -> LauncherSampleUi.WARNING

            title.contains("performance", true) ||
                    title.contains("fps", true) -> LauncherSampleUi.SUCCESS

            title.contains("gui", true) ||
                    title.contains("island", true) ||
                    title.contains("script", true) -> "#C4B5FD"

            else -> LauncherSampleUi.ACCENT
        }
    }

    private fun backgroundFor(title: String): String {
        return when {
            title.contains("paint", true) ||
                    title.contains("lag", true) -> "#312713"

            title.contains("performance", true) ||
                    title.contains("fps", true) -> "#122C25"

            title.contains("gui", true) ||
                    title.contains("island", true) ||
                    title.contains("script", true) -> "#211D3A"

            else -> LauncherSampleUi.ACCENT_SOFT
        }
    }

    private class ToggleState(initial: Boolean) {
        var value: Boolean = initial
    }
}
