package com.chevstrap.rbx.ui.views.settings.pages

import android.content.Context
import android.widget.LinearLayout
import com.chevstrap.rbx.R
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.pages.ModsViewModel
import org.json.JSONArray
import org.json.JSONObject

object Mods {

    private val viewModel = ModsViewModel()

    fun addEveryPresets(
        context: Context,
        parentLayout: LinearLayout?,
        fragment: ModsFragment
    ) {
        val parent = parentLayout ?: return

        fun option(labelRes: Int, value: String): JSONObject =
            JSONObject()
                .put(
                    "label",
                    ResourceManagerEx.getStringOrEmpty(context, labelRes)
                )
                .put("value", value)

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
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_ai_agents_description
            ),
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
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_mspaint_description
            ),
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
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_null_gui_description
            ),
            parent,
            MethodPair(
                viewModel,
                ModsViewModel::nullGuiEnabled
            )
        )

        fragment.addModRowWithSettings(
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_dynamic_island_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_mods_dynamic_island_description
            ),
            parent,
            MethodPair(
                viewModel,
                ModsViewModel::dynamicIslandEnabled
            )
        ) { settings ->

            fragment.addSection(
                settings,
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_section_dynamic_island_appearance
                )
            )

            fragment.addDropdown(
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_dynamic_island_position_title
                ),
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_dynamic_island_position_description
                ),
                settings,
                JSONArray()
                    .put(
                        option(
                            R.string.enum_dynamic_island_position_top_center,
                            "top_center"
                        )
                    )
                    .put(
                        option(
                            R.string.enums_presets_integrations_overlay_position_top_left,
                            "top_left"
                        )
                    )
                    .put(
                        option(
                            R.string.enums_presets_integrations_overlay_position_top_right,
                            "top_right"
                        )
                    )
                    .put(
                        option(
                            R.string.enums_presets_integrations_overlay_position_bottom_left,
                            "bottom_left"
                        )
                    )
                    .put(
                        option(
                            R.string.enum_dynamic_island_position_bottom_center,
                            "bottom_center"
                        )
                    )
                    .put(
                        option(
                            R.string.enums_presets_integrations_overlay_position_bottom_right,
                            "bottom_right"
                        )
                    ),
                MethodPair(
                    viewModel,
                    ModsViewModel::dynamicIslandPosition
                )
            )

            fragment.addDropdown(
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_dynamic_island_size_title
                ),
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_dynamic_island_size_description
                ),
                settings,
                JSONArray()
                    .put(JSONObject().put("label", "75%").put("value", "75"))
                    .put(JSONObject().put("label", "100%").put("value", "100"))
                    .put(JSONObject().put("label", "125%").put("value", "125"))
                    .put(JSONObject().put("label", "150%").put("value", "150")),
                MethodPair(
                    viewModel,
                    ModsViewModel::dynamicIslandScale
                )
            )

            fragment.addTextbox(
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_dynamic_island_opacity_title
                ),
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_dynamic_island_opacity_description
                ),
                settings,
                MethodPair(
                    viewModel,
                    ModsViewModel::dynamicIslandOpacity
                )
            )

            fragment.addTextbox(
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_dynamic_island_radius_title
                ),
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_dynamic_island_radius_description
                ),
                settings,
                MethodPair(
                    viewModel,
                    ModsViewModel::dynamicIslandCornerRadius
                )
            )

            fragment.addTextbox(
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_dynamic_island_offset_title
                ),
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_dynamic_island_offset_description
                ),
                settings,
                MethodPair(
                    viewModel,
                    ModsViewModel::dynamicIslandOffsetDp
                )
            )
        }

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

            fragment.addDropdown(
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_performance_mode_title
                ),
                ResourceManagerEx.getStringOrEmpty(
                    context,
                    R.string.menu_mods_performance_mode_description
                ),
                settings,
                JSONArray()
                    .put(
                        option(
                            R.string.menu_mods_performance_mode_fps_unlock,
                            "fps_unlock"
                        )
                    )
                    .put(
                        option(
                            R.string.menu_mods_performance_mode_anti_lag,
                            "anti_lag"
                        )
                    ),
                MethodPair(
                    viewModel,
                    ModsViewModel::performanceMode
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
