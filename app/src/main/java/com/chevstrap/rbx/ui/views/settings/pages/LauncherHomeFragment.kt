package com.chevstrap.rbx.ui.views.settings.pages

import android.content.res.ColorStateList
import android.os.Bundle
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
import com.chevstrap.rbx.R
import com.chevstrap.rbx.integrations.RpcStatus
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.utility.DiscordAccount
import com.chevstrap.rbx.utility.PrivilegedShell
import com.chevstrap.rbx.utility.RobloxAppInfo
import com.chevstrap.rbx.utility.RootShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.chevstrap.rbx.ui.components.holders.ToggleResult
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import org.json.JSONArray

class LauncherHomeFragment : Fragment() {

    private val toggles = LauncherToggleRegistry()
    private var rpcToggle: LauncherSampleUi.SwitchHolder? = null
    private var rpcPanel: LinearLayout? = null
    private var rpcExpand: ImageView? = null
    private var currentCard: LinearLayout? = null
    private var currentPanel: LinearLayout? = null
    private var currentPanelId: String? = null
    private var currentParent: LinearLayout? = null
    private var currentSectionTitle: String? = null
    private var rpcBadge: TextView? = null
    private var appBadge: TextView? = null
    private var accessBadge: TextView? = null
    private var appInfoPanel: LinearLayout? = null
    private var resumedOnce = false
    private val rpcListener: () -> Unit = { renderRpcBadge() }
    private var discordRow: LinearLayout? = null
    private val discordListener: () -> Unit = {
        renderDiscordRow()
        renderRpcBadge()
    }

    private val activityListener: (Boolean) -> Unit = { enabled ->
        rpcToggle?.setEnabled(enabled)
        if (!enabled) setRpcExpanded(false)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val view = inflater.inflate(R.layout.page_fragment, container, false)
        view.findViewById<View>(R.id.linear_desc).visibility = View.GONE
        App.savedFragmentActivity = requireActivity()
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        try {
            currentParent = view.findViewById(R.id.linear2)
            toggles.addListener("activity_tracking", activityListener)
            RpcStatus.addListener(rpcListener)
            LauncherHome.addPresets(requireContext(), requireCurrentParent(), this)
        } catch (e: Exception) {
            App.logger.writeException("LauncherHomeFragment::onViewCreated", e)
        }
    }

    override fun onResume() {
        super.onResume()
        if (resumedOnce && rpcBadge != null) {
            renderDiscordRow()
            renderRpcBadge()
            refreshHeroBadges()
        }
        resumedOnce = true
    }

    override fun onDestroyView() {
        RpcStatus.removeListener(rpcListener)
        DiscordAccount.removeListener(discordListener)
        discordRow = null
        rpcBadge = null
        appBadge = null
        accessBadge = null
        appInfoPanel = null
        resumedOnce = false
        rpcToggle = null
        rpcPanel = null
        rpcExpand = null
        currentCard = null
        currentPanel = null
        currentPanelId = null
        currentParent = null
        currentSectionTitle = null
        super.onDestroyView()
    }

    private fun requireCurrentParent(): LinearLayout = currentParent ?: throw IllegalStateException("Launcher parent is not attached")

    private fun ensureCard(): LinearLayout {
        currentCard?.let { return it }
        val group = LauncherSampleUi.group(requireContext())
        currentParent?.addView(group)
        currentCard = group
        return group
    }

    private fun attach(row: View) {
        val panel = currentPanel
        if (panel != null) LauncherSampleUi.addCardRow(panel, row) else LauncherSampleUi.addCardRow(ensureCard(), row)
    }

    private fun setRpcExpanded(expanded: Boolean) {
        rpcPanel?.visibility = if (expanded) View.VISIBLE else View.GONE
        rpcExpand?.animate()?.rotation(if (expanded) 180f else 0f)?.setDuration(150L)?.start()
    }

    fun addHero(parent: LinearLayout, title: String, method: MethodAction) {
        val ctx = requireContext()
        val rpc = LauncherSampleUi.statusBadge(ctx, "RPC", FluentTheme.SUBTLE)
        val app = LauncherSampleUi.statusBadge(ctx, RobloxAppInfo.selectedMode().displayName, FluentTheme.SUBTLE)
        val access = LauncherSampleUi.statusBadge(ctx, "Access", FluentTheme.SUBTLE)
        rpcBadge = rpc
        appBadge = app
        accessBadge = access
        parent.addView(LauncherSampleUi.hero(ctx, title, listOf(rpc, app, access)) { method.invoke() })
        currentCard = null
        currentPanel = null
        currentPanelId = null
        currentSectionTitle = null
        renderRpcBadge()
        refreshHeroBadges()
    }

    private fun renderRpcBadge() {
        val ctx = context ?: return
        val badge = rpcBadge ?: return
        val (text, color) = when (RpcStatus.current()) {
            RpcStatus.State.DISABLED -> "RPC off" to FluentTheme.SUBTLE
            RpcStatus.State.SIGNED_OUT -> "RPC signed out" to FluentTheme.WARNING
            RpcStatus.State.IDLE, RpcStatus.State.CHECKING -> "RPC checking" to FluentTheme.SUBTLE
            RpcStatus.State.CONNECTING -> "RPC connecting" to FluentTheme.WARNING
            RpcStatus.State.CONNECTED -> "RPC ready" to FluentTheme.SUCCESS
            RpcStatus.State.FAILED -> "RPC offline" to FluentTheme.DANGER
        }
        LauncherSampleUi.setStatusBadge(ctx, badge, text, color)
    }

    private fun refreshHeroBadges() {
        val appCtx = context?.applicationContext ?: return
        RpcStatus.probe()
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val selected = RobloxAppInfo.selectedMode()
            val entry = RobloxAppInfo.all(appCtx).firstOrNull { it.mode == selected }
            val root = App.config.data.useRootAccess && RootShell.isRootGranted()
            val shizuku = PrivilegedShell.isGranted()
            withContext(Dispatchers.Main) {
                val ctx = context ?: return@withContext
                appBadge?.let { LauncherSampleUi.setStatusBadge(ctx, it, if (entry?.installed == true) "${selected.displayName} ${entry.versionName}" else "${selected.displayName} missing", if (entry?.installed == true) FluentTheme.SUCCESS else FluentTheme.DANGER) }
                accessBadge?.let {
                    val (text, color) = when {
                        shizuku -> "Shizuku" to FluentTheme.SUCCESS
                        root -> "Root" to FluentTheme.SUCCESS
                        else -> "No root" to FluentTheme.SUBTLE
                    }
                    LauncherSampleUi.setStatusBadge(ctx, it, text, color)
                }
                renderAppInfo()
            }
        }
    }

    fun addAppInfoCard() {
        val ctx = requireContext()
        val panel = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(LauncherSampleUi.px(ctx, 16f), LauncherSampleUi.px(ctx, 12f), LauncherSampleUi.px(ctx, 16f), LauncherSampleUi.px(ctx, 12f))
            background = LauncherSampleUi.rounded(ctx, FluentTheme.SURFACE, FluentTheme.CONTROL_RADIUS, FluentTheme.BORDER)
        }
        ensureCard().addView(panel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, LauncherSampleUi.px(ctx, 3f), 0, LauncherSampleUi.px(ctx, 3f)) })
        appInfoPanel = panel
        renderAppInfo()
    }

    private fun renderAppInfo() {
        val ctx = context ?: return
        val panel = appInfoPanel ?: return
        val selected = RobloxAppInfo.selectedMode()
        val entries = RobloxAppInfo.all(ctx)
        panel.removeAllViews()

        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(ImageView(ctx).apply {
            setImageResource(R.drawable.lucide_smartphone)
            imageTintList = ColorStateList.valueOf(FluentTheme.TEXT.toColorInt())
        }, LinearLayout.LayoutParams(LauncherSampleUi.px(ctx, 20f), LauncherSampleUi.px(ctx, 20f)).apply { marginEnd = LauncherSampleUi.px(ctx, 16f) })
        header.addView(LauncherSampleUi.label(ctx, "Installed Roblox apps", 14f, FluentTheme.TEXT, true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        panel.addView(header)

        entries.forEach { entry ->
            val isSelected = entry.mode == selected
            val line = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(LauncherSampleUi.px(ctx, 36f), LauncherSampleUi.px(ctx, 10f), 0, 0)
            }
            val copy = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            copy.addView(LauncherSampleUi.label(ctx, entry.mode.displayName, 13f, if (entry.installed) FluentTheme.TEXT else FluentTheme.SUBTLE, isSelected))
            copy.addView(LauncherSampleUi.label(ctx, if (entry.installed) "${entry.versionName} (${entry.versionCode})" else "Not installed", 12f, FluentTheme.SUBTLE))
            line.addView(copy, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            if (isSelected) {
                line.addView(LauncherSampleUi.statusBadge(ctx, if (entry.installed) "In use" else "Selected, missing", if (entry.installed) FluentTheme.ACCENT else FluentTheme.DANGER))
            }
            panel.addView(line)
        }
    }

    fun addSection(parent: LinearLayout, text: String?, trailing: String? = null) {
        val title = text.orEmpty()
        currentCard = LauncherSampleUi.collapsibleSection(requireContext(), parent, title, trailing)
        currentPanel = null
        currentPanelId = null
        currentSectionTitle = title
    }

    private fun iconFor(title: String): Int {
        return when {
            title.contains("verified", true) -> R.drawable.lucide_shield_check
            title.contains("joining", true) -> R.drawable.lucide_user
            title.contains("fps", true) -> R.drawable.lucide_zap
            title.contains("anti lag", true) -> R.drawable.lucide_activity
            title.contains("overlay", true) -> R.drawable.lucide_layers
            title.contains("history", true) || title.contains("played", true) || title.contains("recent", true) -> R.drawable.lucide_clock
            title.contains("custom presence", true) -> R.drawable.lucide_sparkles
            title.contains("query server", true) -> R.drawable.lucide_server
            title.contains("online status", true) -> R.drawable.lucide_user
            title.contains("activity", true) || title.contains("presence", true) || title.contains("rpc", true) -> R.drawable.lucide_activity
            title.contains("launch", true) || title.contains("roblox type", true) -> R.drawable.lucide_play
            else -> R.drawable.lucide_settings
        }
    }

    fun onRobloxAppChanged() {
        renderAppInfo()
        refreshHeroBadges()
    }

    fun addInfoRow(title: String, subtitle: String?, icon: Int) {
        attach(LauncherSampleUi.row(requireContext(), title, subtitle, icon, null))
    }

    fun addDiscordAccountRow(method: MethodAction) {
        val ctx = requireContext()
        val identity = NullUiRows.discordIdentity(ctx)
        val row = LauncherSampleUi.row(ctx, identity.first, identity.second, R.drawable.lucide_user, LauncherSampleUi.chevron(ctx), { method.invoke() })
        discordRow = row
        attach(row)
        DiscordAccount.addListener(discordListener)
        DiscordAccount.ensureLoaded()
    }

    private fun renderDiscordRow() {
        val row = discordRow ?: return
        val identity = NullUiRows.discordIdentity(row.context)
        val copy = (0 until row.childCount).map { row.getChildAt(it) }.firstOrNull { it is LinearLayout } as? LinearLayout ?: return
        (copy.getChildAt(0) as? TextView)?.text = identity.first
        copy.findViewWithTag<TextView>(LauncherSampleUi.SUBTITLE_TAG)?.text = identity.second
    }

    fun addButton(name: String?, description: String?, parent: LinearLayout, method: MethodAction, icon: Int? = null) {
        val title = name.orEmpty()
        attach(LauncherSampleUi.row(requireContext(), title, description, icon ?: iconFor(title), LauncherSampleUi.chevron(requireContext()), { method.invoke() }))
    }

    fun addDropdown(name: String?, description: String?, parent: LinearLayout, options: JSONArray, method: MethodPair<*, String>, parentId: String? = null, onChange: ((String) -> Unit)? = null) {
        val title = name.orEmpty()
        if (onChange != null) method.addListener(onChange)
        val holder = LauncherSampleUi.pill(requireContext(), options, method, title)
        toggles.addPill(holder, parentId ?: currentPanelId)
        attach(LauncherSampleUi.row(requireContext(), title, description, iconFor(title), holder.view))
    }

    fun addToggle(id: String, name: String?, description: String?, parent: LinearLayout, method: MethodPair<*, Boolean>, parentId: String? = null, parentEnabled: Boolean? = null): ToggleResult? {
        val title = name.orEmpty()
        val holder = LauncherSampleUi.switch(requireContext(), try { method.get() } catch (_: Exception) { false }) { checked ->
            try { method.set(checked) } catch (_: Exception) {}
            toggles.notify(id, checked)
        }
        toggles.addSwitch(id, holder, currentPanelId ?: parentId, parentEnabled)
        attach(LauncherSampleUi.row(requireContext(), title, description, iconFor(title), holder.view))
        return null
    }

    fun addRpcRowWithSettings(name: String?, description: String?, parent: LinearLayout, toggleMethod: MethodPair<*, Boolean>, settingsBuilder: (LinearLayout) -> Unit): ToggleResult? {
        val ctx = requireContext()
        val title = name.orEmpty()
        val panel = LauncherSampleUi.expanderPanel(ctx)
        rpcPanel = panel

        val holder = LauncherSampleUi.switch(ctx, try { toggleMethod.get() } catch (_: Exception) { false }) { checked ->
            try { toggleMethod.set(checked) } catch (_: Exception) {}
            toggles.notify("discord_show_game_activity", checked)
            if (!checked) setRpcExpanded(false)
            RpcStatus.probe()
            renderRpcBadge()
        }
        toggles.addSwitch("discord_show_game_activity", holder, "activity_tracking", NullUiRows.integrationsViewModel.activityTrackerEnabled)
        rpcToggle = holder

        val expand = LauncherSampleUi.iconButton(ctx, R.drawable.lucide_chevron_down, FluentTheme.MUTED) { setRpcExpanded(panel.visibility != View.VISIBLE) }
        rpcExpand = expand

        val controls = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        controls.addView(holder.view)
        controls.addView(expand)

        val card = ensureCard()
        LauncherSampleUi.addCardRow(card, LauncherSampleUi.row(ctx, title, description, iconFor(title), controls))
        card.addView(panel)

        val previousPanel = currentPanel
        val previousPanelId = currentPanelId
        currentPanel = panel
        currentPanelId = "discord_show_game_activity"
        settingsBuilder(panel)
        currentPanel = previousPanel
        currentPanelId = previousPanelId
        return null
    }
}