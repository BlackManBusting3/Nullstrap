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
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.pages.ModsViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.UserModSummary
import com.chevstrap.rbx.ui.viewModels.settings.pages.UserModsStore
import com.chevstrap.rbx.ui.views.customDialogs.ModEditorFragment
import com.chevstrap.rbx.ui.views.customDialogs.FluentDialog
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.utility.mods.ModFeed
import com.chevstrap.rbx.utility.profiles.ProfileStore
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
    private val settings = ModsSettings()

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
        LauncherSampleUi.styleCompactPage(view)

        view.findViewById<TextView>(R.id.textview_desc)?.apply {
            text = ResourceManagerEx.getStringOrEmpty(requireContext(), R.string.menu_mods_description)
            setTextColor(com.chevstrap.rbx.ui.components.FluentTheme.MUTED.toColorInt())
        }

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

        val ctx = requireContext()
        val searchTargets = mutableListOf<LinearLayout>()
        parent.addView(LauncherSampleUi.searchField(ctx, "Search mods") { query -> filterRows(searchTargets, query) })

        Mods.addEveryPresets(ctx, parent, this)
        addBrowserAndProfiles(parent)

        userModsContainer = LauncherSampleUi.collapsibleSection(ctx, parent, "Custom mods", action = LauncherSampleUi.smallButton(ctx, "Add") { showEditor(null) })

        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            if (child is LinearLayout && child.tag == LauncherSampleUi.GROUP_TAG) searchTargets += child
        }

        loadUserMods()
    }

    private fun filterRows(groups: List<LinearLayout>, query: String) {
        groups.forEach { group ->
            var previousVisible = false
            var divider: View? = null
            for (i in 0 until group.childCount) {
                val child = group.getChildAt(i)
                if (child.tag == LauncherSampleUi.DIVIDER_TAG) {
                    divider = child
                    child.visibility = View.GONE
                    continue
                }
                val row = child as? LinearLayout ?: continue
                if (row.tag == LauncherSampleUi.PANEL_TAG) continue
                val text = collectText(row)
                val visible = query.isBlank() || text.contains(query, true)
                row.visibility = if (visible) View.VISIBLE else View.GONE
                divider?.visibility = if (visible && previousVisible) View.VISIBLE else View.GONE
                divider = null
                if (visible) previousVisible = true
            }
        }
    }

    private fun collectText(view: View): String {
        if (view is TextView) return view.text.toString()
        if (view !is ViewGroup) return ""
        return (0 until view.childCount).joinToString(" ") { collectText(view.getChildAt(it)) }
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
                    LauncherSampleUi.addCardRow(container, LauncherSampleUi.row(requireContext(), "No custom mods yet", "Use Add to create one.", R.drawable.lucide_file_text, null))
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

        fun applyRequested(requested: Boolean) {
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
                    } else {
                        method.set(requested)
                        holder?.setChecked(requested, notify = false)
                        android.widget.Toast.makeText(requireContext(), if (requested) "Enabled ${mod.name}" else "Disabled ${mod.name}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        holder = LauncherSampleUi.switch(ctx, enabled) { requested ->
            holder?.setChecked(!requested, notify = false)
            if (!requested) {
                applyRequested(false)
            } else {
                val target = java.io.File(com.chevstrap.rbx.utility.AutoexecStore.dir, modsViewModel.userAutoFileName(mod.fileName))
                holder?.setEnabled(false)
                viewLifecycleOwner.lifecycleScope.launch {
                    val conflict = withContext(Dispatchers.IO) { com.chevstrap.rbx.utility.AutoexecStore.exists(target.name) }
                    if (!isAdded) return@launch
                    holder?.setEnabled(true)
                    val preview = LauncherSampleUi.label(ctx, "Destination: ${target.parent}\nAffected file: ${target.name}\n" +
                        if (conflict) "Conflict: an existing file will be replaced." else "No existing file detected.", 13f, FluentTheme.TEXT).apply {
                        maxLines = Int.MAX_VALUE
                        setPadding(LauncherSampleUi.px(ctx, 24f), 0, LauncherSampleUi.px(ctx, 24f), LauncherSampleUi.px(ctx, 16f))
                    }
                    FluentDialog.showContent(requireActivity(), "Enable ${mod.name}?", preview, "Enable", secondaryText = getString(android.R.string.cancel), onPrimary = {
                        applyRequested(true)
                        true
                    })
                }
            }
        }

        val controls = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        LauncherSampleUi.markWideControl(controls)
        controls.addView(LauncherSampleUi.iconButton(ctx, R.drawable.lucide_settings, LauncherSampleUi.MUTED) { showModActions(mod) }.apply {
            contentDescription = "Actions for ${mod.name}"
        })
        controls.addView(holder!!.view, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = LauncherSampleUi.px(ctx, 10f) })

        LauncherSampleUi.addCardRow(parent, LauncherSampleUi.row(ctx, mod.name, mod.description.ifBlank { null }, R.drawable.lucide_file_text, controls))
    }

    private fun showModActions(mod: UserModSummary) {
        FluentDialog.showList(requireActivity(), mod.name, listOf(
            FluentDialog.Item("Edit or rename") { showEditor(mod) },
            FluentDialog.Item("Duplicate") {
                viewLifecycleOwner.lifecycleScope.launch {
                    val content = withContext(Dispatchers.IO) { UserModsStore.readLoadstring(mod.fileName) }
                    if (!isAdded) return@launch
                    if (content == null) {
                        Frontend.showMessageBox(requireActivity(), "Could not read ${mod.name}")
                    } else {
                        ModEditorFragment().apply {
                            setOriginalFileName(null)
                            setListener(createEditorListener())
                            setValues("${mod.name} copy", mod.description, content)
                            show(childFragmentManager, "mod_editor")
                        }
                    }
                }
            },
            FluentDialog.Item("Delete") { confirmDelete(mod) }
        ), getString(android.R.string.cancel))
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
                    val previousContent = UserModsStore.readLoadstring(mod.fileName)
                    val wasEnabled = modsViewModel.isUserModEnabled(mod.fileName)
                    val deleted = UserModsStore.delete(mod.fileName)

                    if (deleted) {
                        modsViewModel.setUserModEnabled(mod.fileName, "", false)
                    }

                    withContext(Dispatchers.Main) {
                        if (!isAdded) return@withContext

                        if (deleted) {
                            loadUserMods()
                            if (previousContent != null) {
                                view?.let { root ->
                                    com.google.android.material.snackbar.Snackbar.make(root, "Deleted ${mod.name}", com.google.android.material.snackbar.Snackbar.LENGTH_LONG)
                                        .setAction("Undo") {
                                            viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                                                val error = UserModsStore.save(mod.name, mod.description, previousContent)
                                                val restored = error == null && (!wasEnabled || modsViewModel.setUserModEnabled(mod.fileName, previousContent, true))
                                                withContext(Dispatchers.Main) {
                                                    if (!isAdded) return@withContext
                                                    if (restored) loadUserMods() else Frontend.showMessageBox(requireActivity(), "Could not fully restore ${mod.name}: ${error ?: "Auto Exec unavailable"}")
                                                }
                                            }
                                        }.show()
                                }
                            }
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

    private fun addBrowserAndProfiles(parent: LinearLayout) {
        rows.section(parent, "Mod browser & profiles")

        rows.action(
            "Browse community mods",
            "Fetch the JSON feed and install mods without overwriting each other.",
            R.drawable.lucide_file_text,
            MethodAction { showModFeed() },
            true
        )
        rows.textValue(
            title = "Mod feed URL",
            subtitle = "Optional JSON feed of community mods. Leave empty to disable browsing.",
            method = MethodPair(settings, ModsSettings::feedUrl),
            icon = R.drawable.lucide_link_2,
            parent = parent,
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_URI
        )

        rows.dropdown(
            title = "Active profile",
            subtitle = "Applies the selected FastFlag profile and its linked launch settings.",
            options = NullUiRows.options(ProfileStore.profiles().map { it.id to it.name }),
            method = MethodPair(settings, ModsSettings::activeProfileId),
            icon = R.drawable.lucide_user,
            parent = parent
        )
        rows.textValue(
            title = "Virtual space package",
            subtitle = "Package name of the cloned client / virtual space instance bound to this profile.",
            method = MethodPair(settings, ModsSettings::virtualSpacePackage),
            icon = R.drawable.lucide_layers,
            parent = parent,
            inputType = android.text.InputType.TYPE_CLASS_TEXT
        )
    }

    private fun showModFeed() {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val result = ModFeed.fetchWithStatus()
            val feed = result.getOrNull()
            val mods = feed?.mods
            withContext(Dispatchers.Main) {
                if (!isAdded) return@withContext
                if (feed == null) {
                    Frontend.showMessageBox(
                        requireActivity(),
                        "Could not load the community feed: ${result.exceptionOrNull()?.message ?: "unknown error"}"
                    )
                    return@withContext
                }
                if (mods.isNullOrEmpty()) {
                    FluentDialog.showText(requireActivity(), "Community mods", "No mods were found.\nSource: ${feed.source}\n${if (feed.offline) "Offline cache" else "Fetched"} · ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(feed.updatedAt))}", getString(android.R.string.ok))
                    return@withContext
                }
                FluentDialog.showList(
                    activity = requireActivity(),
                    title = "Community mods",
                    subtitle = "${if (feed?.offline == true) "Offline cache" else "Updated"} · ${feed?.updatedAt?.takeIf { it > 0 }?.let { java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it)) } ?: "time unknown"}\n${feed?.source.orEmpty()}",
                    items = mods.map { mod ->
                        FluentDialog.Item(
                            title = mod.name,
                            subtitle = mod.description.ifBlank { mod.target },
                            icon = R.drawable.lucide_file_text,
                            onClick = { previewFeedMod(mod) }
                        )
                    },
                    closeText = ResourceManagerEx.getStringOrEmpty(requireContext(), R.string.common_close),
                    icon = R.drawable.lucide_file_text
                )
            }
        }
    }

    private fun previewFeedMod(mod: com.chevstrap.rbx.utility.mods.FeedMod) {
        viewLifecycleOwner.lifecycleScope.launch {
            val fileName = UserModsStore.fileNameFor(mod.name)
            val conflict = withContext(Dispatchers.IO) {
                UserModsStore.listSummaries().any { it.fileName.equals(fileName, ignoreCase = true) }
            }
            if (!isAdded) return@launch
            val message = "Source: ${mod.downloadUrl}\nFeed category: ${mod.target}\nDestination: Downloads/ChevstrapMods\nAffected file: ${fileName ?: "invalid name"}\n" +
                if (conflict) "A mod with this filename already exists; installation may be rejected." else "No existing mod filename conflict was found."
            val body = LauncherSampleUi.label(requireContext(), message, 13f, FluentTheme.TEXT).apply {
                maxLines = Int.MAX_VALUE
                setPadding(LauncherSampleUi.px(context, 24f), 0, LauncherSampleUi.px(context, 24f), LauncherSampleUi.px(context, 16f))
            }
            FluentDialog.showContent(requireActivity(), "Install ${mod.name}?", body, "Install", secondaryText = getString(android.R.string.cancel), onPrimary = {
                installFeedMod(mod)
                true
            })
        }
    }

    private fun installFeedMod(mod: com.chevstrap.rbx.utility.mods.FeedMod) {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val content = ModFeed.download(mod).getOrNull()
            val error = if (content == null) {
                "download_failed"
            } else {
                UserModsStore.save(mod.name, mod.description, content)
            }
            withContext(Dispatchers.Main) {
                if (!isAdded) return@withContext
                if (error == null) {
                    android.widget.Toast.makeText(
                        requireContext(),
                        "Installed ${mod.name}",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    loadUserMods()
                } else {
                    Frontend.showMessageBox(requireActivity(), "Could not install ${mod.name}: $error")
                }
            }
        }
    }

    private class ModsSettings {
        var feedUrl: String
            get() = App.config.data.modFeedUrl
            set(value) { App.config.data.modFeedUrl = value.trim() }

        var virtualSpacePackage: String
            get() = App.config.data.virtualSpacePackage
            set(value) { App.config.data.virtualSpacePackage = value.trim() }

        var activeProfileId: String
            get() = ProfileStore.active().id
            set(value) { ProfileStore.applyById(value) }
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

    private class ToggleState(initial: Boolean) {
        var value: Boolean = initial
    }
}
