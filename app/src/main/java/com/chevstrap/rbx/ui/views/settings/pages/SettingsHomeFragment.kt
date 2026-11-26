package com.chevstrap.rbx.ui.views.settings.pages

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.components.ComponentUtils
import com.chevstrap.rbx.ui.components.holders.ToggleResult
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import org.json.JSONArray

class SettingsHomeFragment : Fragment() {

    private val toggles = NullToggleRegistry { context }
    private var textviewDesc: TextView? = null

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
            textviewDesc?.text = NullUiRows.label(
                context,
                "nullstrap_settings_description",
                "Manage accounts, appearance, and launcher behavior."
            )

            val parent = view.findViewById<LinearLayout>(R.id.linear2)
            SettingsHome.addPresets(requireContext(), parent, this)
        } catch (e: Exception) {
            App.logger.writeException("SettingsHomeFragment::onViewCreated", e)
        }
    }

    override fun onDestroyView() {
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
}
