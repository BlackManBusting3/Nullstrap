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
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.components.ComponentUtils
import com.chevstrap.rbx.ui.components.holders.ToggleResult
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.pages.IntegrationsViewModel
import org.json.JSONArray

class LauncherHomeFragment : Fragment() {

    private val toggles = NullToggleRegistry { context }
    private var textviewDesc: TextView? = null
    private var rpcToggle: ToggleResult? = null

    private val activityTrackingMethod = MethodPair(
        NullUiRows.integrationsViewModel,
        IntegrationsViewModel::activityTrackerEnabled
    )

    private val activityListener: (Boolean) -> Unit = { enabled ->
        rpcToggle?.let { toggle ->
            if (enabled) {
                toggle.enable?.run()
            } else {
                toggle.disable?.run()
            }
        }
    }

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

        try {
            textviewDesc?.text =
                "Bootstrap and launch Roblox with NullStrap."

            activityTrackingMethod.addListener(activityListener)

            val parent = view.findViewById<LinearLayout>(R.id.linear2)
            LauncherHome.addPresets(requireContext(), parent, this)
        } catch (e: Exception) {
            App.logger.writeException("LauncherHomeFragment::onViewCreated", e)
        }
    }

    override fun onDestroyView() {
        activityTrackingMethod.removeListener(activityListener)
        rpcToggle = null
        textviewDesc = null
        super.onDestroyView()
    }

    fun addSection(parent: LinearLayout, text: String?) {
        val section = ComponentUtils.addSection(context, text)
        parent.addView(section.sectionContainer)
    }

    fun addDivider(parent: LinearLayout) {
        val divider = ComponentUtils.addDivider(context)
        parent.addView(divider.dividerView)
    }

    fun addButton(
        name: String?,
        description: String?,
        parent: LinearLayout,
        method: MethodAction
    ) {
        val button = ComponentUtils.addButton(context, name, description, method)
        parent.addView(button.buttonView)
    }

    fun addDropdown(
        name: String?,
        description: String?,
        parent: LinearLayout,
        options: JSONArray,
        method: MethodPair<*, String>
    ) {
        val dropdown = ComponentUtils.addDropdown(
            context,
            name,
            description,
            options,
            method
        )
        parent.addView(dropdown.dropDownView)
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
        return toggles.addToggle(
            id,
            name,
            description,
            parent,
            method,
            parentId,
            parentEnabled
        )
    }

    fun addRpcRowWithSettings(
        name: String?,
        description: String?,
        parent: LinearLayout,
        toggleMethod: MethodPair<*, Boolean>,
        settingsBuilder: (LinearLayout) -> Unit
    ): ToggleResult? {
        val ctx = context ?: return null
        val density = resources.displayMetrics.density

        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(
            (12 * density).toInt(),
            (10 * density).toInt(),
            (12 * density).toInt(),
            (10 * density).toInt()
        )

        row.background = GradientDrawable().apply {
            cornerRadius = 18f * density
            setColor("#1C2030".toColorInt())
            setStroke(
                (density + 0.5f).toInt(),
                "#262B3A".toColorInt()
            )
        }

        val toggle = toggles.addToggle(
            "discord_show_game_activity",
            name,
            description,
            row,
            toggleMethod,
            "activity_tracking",
            NullUiRows.integrationsViewModel.activityTrackerEnabled
        ) ?: return null

        rpcToggle = toggle

        toggle.toggleView?.layoutParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        )

        val settingsButton = ComponentUtils.addSmallButton(
            ctx,
            NullUiRows.label(ctx, "nullstrap_rpc_settings", "RPC settings"),
            row
        )

        settingsButton.buttonView?.let { row.addView(it) }

        val settingsPanel = LinearLayout(ctx)
        settingsPanel.orientation = LinearLayout.VERTICAL
        settingsPanel.visibility = View.GONE
        settingsPanel.setPadding(
            (12 * density).toInt(),
            (6 * density).toInt(),
            (12 * density).toInt(),
            (10 * density).toInt()
        )

        settingsBuilder(settingsPanel)
        toggles.propagate("discord_show_game_activity")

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

        val previousClick = toggle.onToggleClick
        toggle.onToggleClick = ToggleResult.OnToggleClickListener { view, checked ->
            previousClick?.onClick(view, checked)
            if (!checked) {
                settingsPanel.visibility = View.GONE
            }
        }

        if (!toggle.isChecked) {
            settingsPanel.visibility = View.GONE
        }

        return toggle
    }
}
