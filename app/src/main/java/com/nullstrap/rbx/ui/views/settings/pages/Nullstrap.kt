package com.nullstrap.rbx.ui.views.settings.pages

import android.content.Context
import android.widget.LinearLayout
import com.nullstrap.rbx.App
import com.nullstrap.rbx.R
import com.nullstrap.rbx.enums.ThemeRecreated
import com.nullstrap.rbx.extensions.ResourceManagerEx
import com.nullstrap.rbx.ui.viewModels.MethodAction
import com.nullstrap.rbx.ui.viewModels.MethodPair
import com.nullstrap.rbx.ui.viewModels.settings.pages.NullstrapViewModel
import org.json.JSONArray
import org.json.JSONObject

object Nullstrap {

    private val viewModel = NullstrapViewModel()

    fun addEveryPresets(
        context: Context,
        parentLayout: LinearLayout,
        fragment: NullstrapFragment
    ) {

        fragment.addSection(
            parentLayout,
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.common_general
            )
        )

        fragment.addAccordionMenu(
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_settings_accordion_title_appearence
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_settings_accordion_description_appearence
            ),
            {
                addA(
                    context,
                    fragment
                )
            },
            1
        )

        fragment.addButton(
            ResourceManagerEx.getStringOrEmpty(
                App.appContext!!,
                R.string.menu_settings_open_logs_viewer_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                App.appContext!!,
                R.string.menu_settings_open_logs_viewer_description
            ),
            MethodAction { viewModel.logExplorer() },
            -1
        )
    }

    private fun addA(
        context: Context,
        fragment: NullstrapFragment
    ) {

        val array = JSONArray()
        for (mode in ThemeRecreated.entries) {
            array.put(
                JSONObject()
                    .put(
                        "label",
                        mode.displayName
                    )
                    .put(
                        "value",
                        mode.name
                    )
            )
        }

        fragment.addDropdown(
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_settings_app_theme_in_app_title
            ),
            "",
            array,
            MethodPair(
                viewModel,
                NullstrapViewModel::appThemeInApp
            ),
            1
        )

        fragment.addButton(
            ResourceManagerEx.getStringOrEmpty(
                App.appContext!!,
                R.string.menu_settings_background_image_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                App.appContext!!,
                R.string.menu_settings_background_image_description
            ),
            MethodAction { viewModel.importCustomAppBackground() },
            1
        )
    }
}