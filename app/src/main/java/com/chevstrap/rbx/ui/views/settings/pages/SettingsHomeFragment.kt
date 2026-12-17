package com.chevstrap.rbx.ui.views.settings.pages

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.views.customDialogs.FluentDialog
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.utility.PrivilegeStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.SettingsActivity
import org.json.JSONArray

class SettingsHomeFragment : Fragment() {

    private val rows = NullSampleRows { context }
    private var textviewDesc: TextView? = null
    private val statusRefreshers = mutableListOf<() -> Unit>()
    private var resumedOnce = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.page_fragment, container, false)
        textviewDesc = view.findViewById(R.id.textview_desc)
        App.savedFragmentActivity = requireActivity()
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        LauncherSampleUi.styleCompactPage(view)

        try {
            textviewDesc?.text = NullUiRows.label(
                context,
                "nullstrap_settings_description",
                "Manage accounts, appearance, and launcher behavior."
            )
            textviewDesc?.setTextColor(FluentTheme.MUTED.toColorInt())

            val parent = view.findViewById<LinearLayout>(R.id.linear2)
            rows.reset()
            SettingsHome.addPresets(requireContext(), parent, this)
            LauncherSampleUi.addSectionSearch(parent, "Search settings")
        } catch (e: Exception) {
            App.logger.writeException("SettingsHomeFragment::onViewCreated", e)
        }
    }

    override fun onDestroyView() {
        textviewDesc = null
        statusRefreshers.clear()
        resumedOnce = false
        rows.reset()
        super.onDestroyView()
    }

    fun addSection(parent: LinearLayout, text: String?) {
        rows.section(parent, text.orEmpty())
    }

    fun showProfileComparison() {
        val screen = activity ?: return
        val profiles = com.chevstrap.rbx.utility.profiles.ProfileStore.profiles()
        FluentDialog.showList(screen, "Compare profile", profiles.map { profile ->
            FluentDialog.Item(profile.name, "${profile.flags.size} flags · ${profile.region} · ${profile.virtualSpacePackage.ifBlank { "default space" }}") {
                val current = App.config.data
                val changed = (current.flagTweakFlags.keys + profile.flags.keys).filter { current.flagTweakFlags[it] != profile.flags[it] }
                val detail = "This profile contains ${profile.flags.size} FastFlags.\n" +
                    "Region preference: ${current.preferredRegion} → ${profile.region}\n" +
                    "Virtual space: ${current.virtualSpacePackage.ifBlank { "default" }} → ${profile.virtualSpacePackage.ifBlank { "default" }}\n" +
                    "Flag changes: ${changed.size}\n" + changed.joinToString("\n") { key ->
                        "$key: ${current.flagTweakFlags[key] ?: "(absent)"} → ${profile.flags[key] ?: "(absent)"}"
                    } + "\n\nFastFlags are applied on the next launch when privileged access is available."
                FluentDialog.showText(screen, profile.name, detail, getString(android.R.string.ok))
            }
        }, getString(android.R.string.cancel))
    }

    fun addButton(
        name: String?,
        description: String?,
        parent: LinearLayout,
        method: MethodAction,
        icon: Int? = null
    ) {
        val title = name.orEmpty()
        rows.action(title = title, subtitle = description, icon = icon ?: iconFor(title), method = method, chevron = true)
    }

    fun addDropdown(
        name: String?,
        description: String?,
        parent: LinearLayout,
        options: JSONArray,
        method: MethodPair<*, String>
    ) {
        val title = name.orEmpty()
        rows.dropdown(title = title, subtitle = description, options = options, method = method, icon = iconFor(title))
    }

    fun addTextSetting(title: String, description: String, method: MethodPair<*, String>) {
        rows.textValue(title = title, subtitle = description, method = method, inputType = android.text.InputType.TYPE_CLASS_TEXT)
    }

    fun addToggle(
        id: String,
        name: String?,
        description: String?,
        parent: LinearLayout,
        method: MethodPair<*, Boolean>,
        parentId: String? = null,
        parentEnabled: Boolean? = null,
        icon: Int? = null,
        onToggle: ((Boolean) -> Unit)? = null
    ) {
        val title = name.orEmpty()
        rows.toggle(
            id = id,
            title = title,
            subtitle = description,
            method = method,
            icon = icon ?: iconFor(title),
            parentId = parentId,
            parentEnabled = parentEnabled,
            onToggle = onToggle
        )
    }


    fun addCompactGuiBetaToggle() {
        val ctx = context ?: return
        val title = getString(R.string.settings_compact_gui)
        val subtitle = getString(R.string.settings_compact_gui_description) + " Changes apply immediately."
        val holder = LauncherSampleUi.switch(ctx, App.config.data.compactGuiEnabled) { checked ->
            App.config.data.compactGuiEnabled = checked
            App.saveConfigIfChanged()
            (activity as? SettingsActivity)?.refreshCompactGui()
        }
        rows.row(
            title = title,
            subtitle = subtitle,
            icon = R.drawable.lucide_sparkles,
            control = holder.view
        )
    }

    fun refreshStatuses() {
        statusRefreshers.forEach { it() }
    }

    fun addStatus(title: String, icon: Int, probe: (android.content.Context) -> PrivilegeStatus.Status, background: Boolean = false, onClick: () -> Unit) {
        val ctx = context ?: return
        val badge = LauncherSampleUi.statusBadge(ctx, "Checking", FluentTheme.SUBTLE)
        var row: LinearLayout? = null

        fun refresh() {
            val appCtx = ctx.applicationContext
            viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                val status = try { probe(appCtx) } catch (e: Exception) { App.logger.writeException("SettingsHomeFragment::addStatus", e); null }
                withContext(Dispatchers.Main) {
                    if (view == null || status == null) return@withContext
                    val color = when (status.level) {
                        PrivilegeStatus.Level.ACTIVE -> FluentTheme.SUCCESS
                        PrivilegeStatus.Level.WARNING -> FluentTheme.WARNING
                        PrivilegeStatus.Level.INACTIVE -> FluentTheme.DANGER
                    }
                    LauncherSampleUi.setStatusBadge(ctx, badge, status.text, color)
                    row?.findViewWithTag<TextView>(LauncherSampleUi.SUBTITLE_TAG)?.text = status.detail
                }
            }
        }

        row = rows.row(title = title, subtitle = "Detecting...", icon = icon, control = badge, onClick = {
            LauncherSampleUi.setStatusBadge(ctx, badge, "Checking", FluentTheme.SUBTLE)
            if (background) {
                viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                    try { onClick() } catch (e: Exception) { App.logger.writeException("SettingsHomeFragment::addStatus", e) }
                    withContext(Dispatchers.Main) { if (view != null) refresh() }
                }
            } else {
                onClick()
                badge.postDelayed({ if (view != null) refresh() }, 1500L)
            }
        })
        statusRefreshers.add(::refresh)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (resumedOnce) statusRefreshers.forEach { it() }
        resumedOnce = true
    }

    fun addThemeCards(
        entries: List<Pair<String, String>>,
        method: MethodPair<*, String>
    ) {
        rows.themeCards(entries = entries, method = method)
    }

    private fun iconFor(title: String): Int {
        return when {
            title.contains("account", true) ||
                    title.contains("discord", true) -> R.drawable.lucide_user

            title.contains("theme", true) ||
                    title.contains("background", true) -> R.drawable.lucide_palette

            title.contains("release", true) ||
                    title.contains("server", true) -> R.drawable.lucide_server

            title.contains("root", true) ||
                    title.contains("shizuku", true) -> R.drawable.lucide_shield_check

            title.contains("log", true) -> R.drawable.lucide_file_text

            title.contains("autoexecute", true) -> R.drawable.lucide_folder_open

            title.contains("about", true) -> R.drawable.lucide_info

            else -> R.drawable.lucide_settings
        }
    }
}
