package com.chevstrap.rbx.ui.views.settings.pages

import android.content.Context
import android.widget.LinearLayout
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.enums.DiscordStatusType
import com.chevstrap.rbx.enums.OverlayPosition
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.pages.IntegrationsViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.BehaviourViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.ModsViewModel
import org.json.JSONArray
import org.json.JSONObject

object Integrations {

    private val viewModel = IntegrationsViewModel()

    fun addEveryPresets(
        context: Context,
        parentLayout: LinearLayout,
        fragment: IntegrationsFragment
    ) {
        val behaviour = BehaviourViewModel()
        val mods = ModsViewModel()
        fun options(vararg choices: Pair<String, String>) = JSONArray().apply {
            choices.forEach { (value, label) -> put(JSONObject().put("value", value).put("label", label)) }
        }
        fragment.addSection(parentLayout, "AFK auto-rejoin")
        fragment.addToggle("afk_auto_rejoin", "AFK auto-rejoin", "Relaunch the last experience after an idle disconnect.", parentLayout, MethodPair(behaviour, BehaviourViewModel::afkAutoRejoinEnabled), null)
        fragment.addDropdown("afk_cooldown", "Rejoin cooldown", "Delay before each attempt.", parentLayout,
            options("15" to "15 seconds", "30" to "30 seconds", "60" to "60 seconds", "120" to "120 seconds", "300" to "5 minutes"),
            MethodPair(behaviour, BehaviourViewModel::afkAutoRejoinCooldownSeconds), "afk_auto_rejoin")
        fragment.addDropdown("afk_retries", "Maximum retries", "Give up after this many failed attempts.", parentLayout,
            options("1" to "1 attempt", "2" to "2 attempts", "3" to "3 attempts", "5" to "5 attempts", "10" to "10 attempts"),
            MethodPair(behaviour, BehaviourViewModel::afkAutoRejoinMaxRetries), "afk_auto_rejoin")

        fragment.addSection(parentLayout, context.getString(R.string.menu_mods_dynamic_island_title))
        fragment.addToggle("dynamic_island", context.getString(R.string.menu_mods_dynamic_island_title), context.getString(R.string.menu_mods_dynamic_island_description), parentLayout, MethodPair(mods, ModsViewModel::dynamicIslandEnabled), null)
        fragment.addDropdown("island_position", context.getString(R.string.menu_mods_dynamic_island_position_title), context.getString(R.string.menu_mods_dynamic_island_position_description), parentLayout,
            options("top_center" to context.getString(R.string.enum_dynamic_island_position_top_center), "top_left" to context.getString(R.string.enums_presets_integrations_overlay_position_top_left), "bottom_center" to context.getString(R.string.enum_dynamic_island_position_bottom_center), "bottom_right" to context.getString(R.string.enums_presets_integrations_overlay_position_bottom_right)),
            MethodPair(mods, ModsViewModel::dynamicIslandPosition), "dynamic_island")
        fragment.addDropdown("island_size", context.getString(R.string.menu_mods_dynamic_island_size_title), context.getString(R.string.menu_mods_dynamic_island_size_description), parentLayout,
            options("75" to "75%", "100" to "100%", "125" to "125%", "150" to "150%"), MethodPair(mods, ModsViewModel::dynamicIslandScale), "dynamic_island")
        fragment.addTextbox(context.getString(R.string.menu_mods_dynamic_island_opacity_title), context.getString(R.string.menu_mods_dynamic_island_opacity_description), parentLayout, MethodPair(mods, ModsViewModel::dynamicIslandOpacity), "number")
        fragment.addTextbox(context.getString(R.string.menu_mods_dynamic_island_radius_title), context.getString(R.string.menu_mods_dynamic_island_radius_description), parentLayout, MethodPair(mods, ModsViewModel::dynamicIslandCornerRadius), "number")
        fragment.addTextbox(context.getString(R.string.menu_mods_dynamic_island_offset_title), context.getString(R.string.menu_mods_dynamic_island_offset_description), parentLayout, MethodPair(mods, ModsViewModel::dynamicIslandOffsetDp), "number")

        fragment.addSection(
            parentLayout,
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_section_activity_tracking
            )
        )

        fragment.addToggle(
            "enable_activity_tracking",
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_enable_activity_tracking_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_enable_activity_tracking_description
            ),
            parentLayout,
            MethodPair(
                viewModel,
                IntegrationsViewModel::activityTrackerEnabled
            ),
            null
        )

        fragment.addToggle(
            "query_server_location",
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_query_server_location_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_query_server_location_description
            ),
            parentLayout,
            MethodPair(
                viewModel,
                IntegrationsViewModel::queryServerLocation
            ),
            "enable_activity_tracking"
        )

        fragment.addButton(
            ResourceManagerEx.getStringOrEmpty(
                App.appContext!!,
                R.string.menu_integrations_game_history_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                App.appContext!!,
                R.string.menu_integrations_game_history_description
            ),
            parentLayout,
            MethodAction { viewModel.serverHistoryDialog() },
        )

        fragment.addSection(
            parentLayout,
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_section_overlays
            )
        )

        fragment.addToggle(
            "fps_overlay_enabled",
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_fps_overlay_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_fps_overlay_description
            ),
            parentLayout,
            MethodPair(
                viewModel,
                IntegrationsViewModel::fpsOverlayEnabled
            ),
            null
        )

        val overlayPositionArray = JSONArray()
        for (position in OverlayPosition.entries) {
            overlayPositionArray.put(
                JSONObject()
                    .put("label", position.displayName)
                    .put("value", position.name)
            )
        }

        fragment.addDropdown(
            "fps_overlay_position",
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_fps_overlay_position_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_fps_overlay_position_description
            ),
            parentLayout,
            overlayPositionArray,
            MethodPair(
                viewModel,
                IntegrationsViewModel::fpsOverlayPosition
            ),
            null
        )

        fragment.addSection(
            parentLayout,
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_section_discord_gateway
            )
        )

        val array = JSONArray()
        for (mode in DiscordStatusType.entries) {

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
            "discord_set_status",
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_discord_status_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_discord_status_description
            ),
            parentLayout,
            array,
            MethodPair(
                viewModel,
                IntegrationsViewModel::discordSetOnlineStatus
            ),
            null
        )

        fragment.addSection(
            parentLayout,
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_section_discord_rich_presence
            )
        )

        fragment.addToggle(
            "discord_show_game_activity",
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_show_game_activity_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_show_game_activity_description
            ),
            parentLayout,
            MethodPair(
                viewModel,
                IntegrationsViewModel::showGameActivity
            ),
            "enable_activity_tracking"
        )

        fragment.addToggle(
            "allow_activity_joining",
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_allow_activity_joining_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_allow_activity_joining_description
            ),
            parentLayout,
            MethodPair(
                viewModel,
                IntegrationsViewModel::allowActivityJoining
            ),
            "discord_show_game_activity"
        )

        fragment.addToggle(
            "show_roblox_account",
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_show_roblox_account_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_show_game_activity_description
            ),
            parentLayout,
            MethodPair(
                viewModel,
                IntegrationsViewModel::showRobloxAccount
            ),
            "discord_show_game_activity"
        )

        fragment.addToggle(
            "discord_allow_custom_presence",
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_allow_custom_presence_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_allow_custom_presence_description
            ),
            parentLayout,
            MethodPair(
                viewModel,
                IntegrationsViewModel::discordAllowCustomPresence
            ),
            "discord_show_game_activity"
        )

        fragment.addToggle(
            "discord_verified_custom_presence_only",
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_verified_custom_presence_only_title
            ),
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.menu_integrations_verified_custom_presence_only_description
            ),
            parentLayout,
            MethodPair(
                viewModel,
                IntegrationsViewModel::discordVerifiedCustomPresenceOnly
            ),
            "discord_allow_custom_presence"
        )

    }
}
