package com.chevstrap.rbx.ui.views.settings.pages

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.components.holders.ToggleResult
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import org.json.JSONArray

class LauncherHomeFragment : Fragment() {

    private val toggles = LauncherToggleRegistry()
    private var rpcToggle: LauncherSampleUi.SwitchHolder? = null
    private var rpcPanel: LinearLayout? = null
    private var currentCard: LinearLayout? = null
    private var currentPanel: LinearLayout? = null
    private var currentPanelId: String? = null
    private var currentParent: LinearLayout? = null
    private var currentSectionTitle: String? = null

    private val activityListener: (Boolean) -> Unit = { enabled ->
        rpcToggle?.setEnabled(enabled)

        if (!enabled) {
            rpcPanel?.visibility = View.GONE
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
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
            LauncherHome.addPresets(requireContext(), requireCurrentParent(), this)
        } catch (e: Exception) {
            App.logger.writeException("LauncherHomeFragment::onViewCreated", e)
        }
    }

    override fun onDestroyView() {
        rpcToggle = null
        rpcPanel = null
        currentCard = null
        currentPanel = null
        currentPanelId = null
        currentParent = null
        currentSectionTitle = null
        super.onDestroyView()
    }

    private fun requireCurrentParent(): LinearLayout {
        return currentParent ?: throw IllegalStateException("Launcher parent is not attached")
    }

    private fun ensureCard(): LinearLayout {
        currentCard?.let { return it }

        val card = LauncherSampleUi.card(requireContext())
        currentParent?.addView(card)
        currentCard = card
        return card
    }

    fun addHero(
        parent: LinearLayout,
        title: String,
        subtitle: String,
        meta: List<String>,
        method: MethodAction
    ) {
        parent.addView(
            LauncherSampleUi.hero(
                requireContext(),
                title,
                subtitle,
                meta
            ) {
                method.invoke()
            }
        )

        currentCard = null
        currentPanel = null
        currentPanelId = null
        currentSectionTitle = null
    }

    fun addSection(parent: LinearLayout, text: String?) {
        val title = text.orEmpty()
        val trailing = if (title.equals("Recent activity", true)) {
            "Saved locally"
        } else {
            null
        }

        parent.addView(
            LauncherSampleUi.sectionTitle(
                requireContext(),
                title,
                trailing
            )
        )

        val card = LauncherSampleUi.card(requireContext())
        parent.addView(card)
        currentCard = card
        currentPanel = null
        currentPanelId = null
        currentSectionTitle = title
    }

    private fun badgeStyle(title: String): Triple<Int, String, String> {
        return when {
            title.contains("verified", true) ->
                Triple(
                    R.drawable.lucide_shield_check,
                    LauncherSampleUi.DANGER,
                    "#342027"
                )

            title.contains("joining", true) ->
                Triple(
                    R.drawable.lucide_user,
                    LauncherSampleUi.SUCCESS,
                    "#122C25"
                )

            title.contains("fps", true) ->
                Triple(
                    R.drawable.lucide_zap,
                    LauncherSampleUi.SUCCESS,
                    "#122C25"
                )

            title.contains("anti lag", true) ->
                Triple(
                    R.drawable.lucide_activity,
                    LauncherSampleUi.WARNING,
                    "#312713"
                )

            title.contains("overlay", true) ->
                Triple(
                    R.drawable.lucide_layers,
                    LauncherSampleUi.WARNING,
                    "#312713"
                )

            title.contains("history", true) ||
                    title.contains("played", true) ||
                    title.contains("recent", true) ->
                Triple(
                    R.drawable.lucide_clock,
                    LauncherSampleUi.WARNING,
                    "#312713"
                )

            title.contains("custom presence", true) ->
                Triple(
                    R.drawable.lucide_sparkles,
                    LauncherSampleUi.WARNING,
                    "#312713"
                )

            title.contains("query server", true) ->
                Triple(
                    R.drawable.lucide_server,
                    "#C4B5FD",
                    "#211D3A"
                )

            title.contains("online status", true) ->
                Triple(
                    R.drawable.lucide_user,
                    "#C4B5FD",
                    "#211D3A"
                )

            title.contains("activity", true) ||
                    title.contains("presence", true) ||
                    title.contains("rpc", true) ->
                Triple(
                    R.drawable.lucide_activity,
                    "#C4B5FD",
                    "#211D3A"
                )

            title.contains("launch", true) ->
                Triple(
                    R.drawable.lucide_play,
                    LauncherSampleUi.ACCENT,
                    LauncherSampleUi.ACCENT_SOFT
                )

            else ->
                Triple(
                    R.drawable.lucide_settings,
                    LauncherSampleUi.ACCENT,
                    LauncherSampleUi.ACCENT_SOFT
                )
        }
    }

    fun addButton(
        name: String?,
        description: String?,
        parent: LinearLayout,
        method: MethodAction
    ) {
        val title = name.orEmpty()
        val style = badgeStyle(title)
        val compact = currentPanel != null
        val isChevron = currentSectionTitle.equals("Recent activity", true) ||
                title.contains("history", true) ||
                title.contains("played", true) ||
                title.contains("recent", true) ||
                title.contains("Login", true) ||
                title.contains("Java", true) ||
                title.contains("#", true)

        val control = if (isChevron) {
            LauncherSampleUi.chevron(requireContext())
        } else {
            LauncherSampleUi.smallButton(requireContext(), "Open") {
                method.invoke()
            }
        }

        val row = LauncherSampleUi.row(
            requireContext(),
            title,
            description,
            style.first,
            style.second,
            style.third,
            control,
            if (isChevron) {
                { method.invoke() }
            } else {
                null
            },
            if (compact) 2f else 14f
        )

        if (compact) {
            currentPanel?.let { LauncherSampleUi.addCardRow(it, row) }
        } else {
            LauncherSampleUi.addCardRow(
                ensureCard(),
                row
            )
        }
    }

    fun addDropdown(
        name: String?,
        description: String?,
        parent: LinearLayout,
        options: JSONArray,
        method: MethodPair<*, String>,
        parentId: String? = null
    ) {
        val title = name.orEmpty()
        val style = badgeStyle(title)
        val holder = LauncherSampleUi.pill(
            requireContext(),
            options,
            method
        )

        toggles.addPill(
            holder,
            parentId ?: currentPanelId
        )

        val compact = currentPanel != null
        val row = LauncherSampleUi.row(
            requireContext(),
            title,
            description,
            style.first,
            style.second,
            style.third,
            holder.view,
            null,
            if (compact) 2f else 14f
        )

        if (compact) {
            currentPanel?.let { LauncherSampleUi.addCardRow(it, row) }
        } else {
            LauncherSampleUi.addCardRow(
                ensureCard(),
                row
            )
        }
    }

    fun addToggle(
        id: String,
        name: String?,
        description: String?,
        parent: LinearLayout,
        method: MethodPair<*, Boolean>,
        parentId: String? = null,
        parentEnabled: Boolean? = null
    ): ToggleResult? {
        val title = name.orEmpty()
        val style = badgeStyle(title)

        val holder = LauncherSampleUi.switch(
            requireContext(),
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
        }

        toggles.addSwitch(
            id,
            holder,
            currentPanelId ?: parentId,
            parentEnabled
        )

        val compact = currentPanel != null
        val row = LauncherSampleUi.row(
            requireContext(),
            title,
            description,
            style.first,
            style.second,
            style.third,
            holder.view,
            null,
            if (compact) 2f else 14f
        )

        if (compact) {
            currentPanel?.let { LauncherSampleUi.addCardRow(it, row) }
        } else {
            LauncherSampleUi.addCardRow(
                ensureCard(),
                row
            )
        }

        return null
    }

    fun addRpcRowWithSettings(
        name: String?,
        description: String?,
        parent: LinearLayout,
        toggleMethod: MethodPair<*, Boolean>,
        settingsBuilder: (LinearLayout) -> Unit
    ): ToggleResult? {
        val ctx = requireContext()
        val title = name.orEmpty()
        val style = badgeStyle(title)

        val panel = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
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

        val settingsButton = LauncherSampleUi.smallButton(
            ctx,
            "RPC settings"
        ) {
            panel.visibility =
                if (panel.visibility == View.GONE) View.VISIBLE else View.GONE
        }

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
            toggles.notify("discord_show_game_activity", checked)

            if (!checked) {
                panel.visibility = View.GONE
            }
        }

        toggles.addSwitch(
            "discord_show_game_activity",
            holder,
            "activity_tracking",
            NullUiRows.integrationsViewModel.activityTrackerEnabled
        )

        rpcToggle = holder
        rpcPanel = panel

        val controlContainer = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        controlContainer.addView(settingsButton)
        controlContainer.addView(
            holder.view,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = LauncherSampleUi.px(ctx, 8f)
            }
        )

        val row = LauncherSampleUi.row(
            ctx,
            title,
            description,
            style.first,
            style.second,
            style.third,
            controlContainer
        )

        val card = ensureCard()
        LauncherSampleUi.addCardRow(card, row)
        card.addView(panel)

        val previousPanel = currentPanel
        val previousPanelId = currentPanelId
        currentPanel = panel
        currentPanelId = "discord_show_game_activity"
        settingsBuilder(panel)
        currentPanel = previousPanel
        currentPanelId = previousPanelId

        toggles.addListener("discord_show_game_activity") { checked ->
            if (!checked) {
                panel.visibility = View.GONE
            }
        }

        return null
    }
}
