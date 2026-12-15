package com.chevstrap.rbx.ui.views.settings.pages

import android.content.Context
import android.widget.LinearLayout
import com.chevstrap.rbx.R
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.pages.ModsViewModel

object Mods {

    private val viewModel = ModsViewModel()

    fun addEveryPresets(
        context: Context,
        parentLayout: LinearLayout?,
        fragment: ModsFragment
    ) {
        val parent = parentLayout ?: return

        fragment.addSection(
            parent,
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_section_recommended_mods
            )
        )

        fragment.addToggle(
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_ai_agents_title
            ),
            null,
            parent,
            MethodPair(
                viewModel,
                ModsViewModel::aiAgentsEnabled
            )
        )

        fragment.addToggle(
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_mspaint_title
            ),
            null,
            parent,
            MethodPair(
                viewModel,
                ModsViewModel::mspaintEnabled
            )
        )

        fragment.addToggle(
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_null_gui_title
            ),
            null,
            parent,
            MethodPair(
                viewModel,
                ModsViewModel::nullGuiEnabled
            )
        )

        fragment.addModRowWithSettings(
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_performance_settings_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_performance_settings_description
            ),
            parent,
            MethodPair(
                viewModel,
                ModsViewModel::performanceSettingsEnabled
            )
        ) { settings ->

            fragment.addToggle(
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_fps_unlock_title
                ),
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_fps_unlock_description
                ),
                settings,
                MethodPair(
                    viewModel,
                    ModsViewModel::fpsUnlockEnabled
                )
            )

            fragment.addToggle(
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_anti_lag_title
                ),
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_anti_lag_description
                ),
                settings,
                MethodPair(
                    viewModel,
                    ModsViewModel::antiLagEnabled
                )
            )

            fragment.addTextbox(
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_fps_cap_title
                ),
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_fps_cap_description
                ),
                settings,
                MethodPair(
                    viewModel,
                    ModsViewModel::fpsCapText
                )
            )
        }
    }
}
