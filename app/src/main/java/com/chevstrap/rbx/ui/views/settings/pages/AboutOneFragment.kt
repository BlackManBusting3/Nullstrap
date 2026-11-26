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
import com.chevstrap.rbx.ConfigManager
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.ui.viewModels.MethodAction

class AboutOneFragment : Fragment() {
    private val rows = NullSampleRows { context }
    private var textviewDesc: TextView? = null
    var manager: ConfigManager? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.page_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        manager = ConfigManager.instance
        App.savedFragmentActivity = requireActivity()

        textviewDesc = view.findViewById(R.id.textview_desc)
        textviewDesc?.text = ResourceManagerEx.getStringOrEmpty(
            requireContext(),
            R.string.about_description
        )

        val parent = view.findViewById<LinearLayout>(R.id.linear2)
        rows.reset()
        AboutOne.addEveryPresets(requireContext(), parent, this)
    }

    override fun onDestroyView() {
        textviewDesc = null
        rows.reset()
        super.onDestroyView()
    }

    fun addSection(parent: LinearLayout?, text: String?) {
        if (parent == null) return
        rows.section(parent, text.orEmpty())
    }

    fun addButton(
        name: String?,
        description: String?,
        method: MethodAction,
        icon: Int,
        color: String,
        background: String
    ) {
        rows.action(
            title = name.orEmpty(),
            subtitle = description,
            icon = icon,
            color = color,
            background = background,
            method = method,
            chevron = true
        )
    }
}
