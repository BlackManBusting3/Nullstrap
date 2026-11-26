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
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import org.json.JSONArray

class SettingsHomeFragment : Fragment() {

    private val rows = NullSampleRows { context }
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
            rows.reset()
            SettingsHome.addPresets(requireContext(), parent, this)
        } catch (e: Exception) {
            App.logger.writeException("SettingsHomeFragment::onViewCreated", e)
        }
    }

    override fun onDestroyView() {
        textviewDesc = null
        rows.reset()
        super.onDestroyView()
    }

    fun addSection(parent: LinearLayout, text: String?) {
        rows.section(parent, text.orEmpty())
    }

    fun addButton(
        name: String?,
        description: String?,
        parent: LinearLayout,
        method: MethodAction
    ) {
        val title = name.orEmpty()
        rows.action(
            title = title,
            subtitle = description,
            icon = iconFor(title),
            color = colorFor(title),
            background = backgroundFor(title),
            method = method,
            chevron = true
        )
    }

    fun addDropdown(
        name: String?,
        description: String?,
        parent: LinearLayout,
        options: JSONArray,
        method: MethodPair<*, String>
    ) {
        val title = name.orEmpty()
        rows.dropdown(
            title = title,
            subtitle = description,
            options = options,
            method = method,
            icon = iconFor(title),
            color = colorFor(title),
            background = backgroundFor(title)
        )
    }

    fun addToggle(
        id: String,
        name: String?,
        description: String?,
        parent: LinearLayout,
        method: MethodPair<*, Boolean>,
        parentId: String? = null,
        parentEnabled: Boolean? = null
    ) {
        val title = name.orEmpty()
        rows.toggle(
            id = id,
            title = title,
            subtitle = description,
            method = method,
            icon = iconFor(title),
            color = colorFor(title),
            background = backgroundFor(title),
            parentId = parentId,
            parentEnabled = parentEnabled
        )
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

            else -> R.drawable.lucide_settings
        }
    }

    private fun colorFor(title: String): String {
        return when {
            title.contains("account", true) ||
                    title.contains("discord", true) -> LauncherSampleUi.ACCENT

            title.contains("theme", true) ||
                    title.contains("background", true) -> LauncherSampleUi.WARNING

            title.contains("root", true) ||
                    title.contains("shizuku", true) -> LauncherSampleUi.SUCCESS

            else -> "#C4B5FD"
        }
    }

    private fun backgroundFor(title: String): String {
        return when {
            title.contains("theme", true) ||
                    title.contains("background", true) -> "#312713"

            title.contains("root", true) ||
                    title.contains("shizuku", true) -> "#122C25"

            else -> LauncherSampleUi.ACCENT_SOFT
        }
    }
}
