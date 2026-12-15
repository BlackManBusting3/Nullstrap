package com.chevstrap.rbx.ui.views.settings.pages

import android.content.Context
import android.widget.LinearLayout
import com.chevstrap.rbx.R
import com.chevstrap.rbx.enums.DiscordStatusType
import com.chevstrap.rbx.enums.LaunchMode
import com.chevstrap.rbx.enums.OverlayPosition
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.pages.BehaviourViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.IntegrationsViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.ModsViewModel
import com.chevstrap.rbx.utility.GamesHistoryStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LauncherHome {

    fun addPresets(
        context: Context,
        parent: LinearLayout,
        fragment: LauncherHomeFragment
    ) {
        val behaviour = NullUiRows.behaviourViewModel
        val integrations = NullUiRows.integrationsViewModel

        fragment.addHero(
            parent,
            NullUiRows.string(
                context,
                R.string.launch_menu_launch_roblox,
                "Launch Roblox"
            ),
            MethodAction { NullUiRows.launcherHomeViewModel.launchRoblox() }
        )

        fragment.addSection(
            parent,
            NullUiRows.label(
                context,
                "nullstrap_launch_options_title",
                "Launch options"
            )
        )

        fragment.addDropdown(
            NullUiRows.string(
                context,
                R.string.menu_behaviour_preferred_roblox_app_title,
                "Selected Roblox App"
            ),
            NullUiRows.string(
                context,
                R.string.menu_behaviour_preferred_roblox_app_description
            ),
            parent,
            NullUiRows.options(
                LaunchMode.entries.map { it.displayName to it.name }
            ),
            MethodPair(
                behaviour,
                BehaviourViewModel::preferredRobloxApp
            ),
            onChange = { fragment.onRobloxAppChanged() }
        )

        fragment.addAppInfoCard()

        fragment.addSection(
            parent,
            NullUiRows.label(
                context,
                "nullstrap_rpc_title",
                NullUiRows.string(
                    context,
                    R.string.menu_integrations_section_discord_rich_presence,
                    "Discord Rich Presence"
                )
            )
        )

        fragment.addDiscordAccountRow(MethodAction { integrations.myDiscordAccountPage() })

        fragment.addRpcRowWithSettings(
            NullUiRows.string(
                context,
                R.string.menu_integrations_show_game_activity_title,
                "Show game activity"
            ),
            NullUiRows.string(
                context,
                R.string.menu_integrations_show_game_activity_description
            ),
            parent,
            MethodPair(
                integrations,
                IntegrationsViewModel::showGameActivity
            )
        ) { panel ->
            fragment.addDropdown(
                NullUiRows.string(
                    context,
                    R.string.menu_integrations_discord_status_title
                ),
                NullUiRows.string(
                    context,
                    R.string.menu_integrations_discord_status_description
                ),
                panel,
                NullUiRows.options(
                    DiscordStatusType.entries.map { it.displayName to it.name }
                ),
            MethodPair(
                integrations,
                IntegrationsViewModel::discordSetOnlineStatus
            ),
            parentId = "discord_show_game_activity"
        )

            fragment.addToggle(
                "allow_activity_joining",
                NullUiRows.string(
                    context,
                    R.string.menu_integrations_allow_activity_joining_title
                ),
                NullUiRows.string(
                    context,
                    R.string.menu_integrations_allow_activity_joining_description
                ),
                panel,
                MethodPair(
                    integrations,
                    IntegrationsViewModel::allowActivityJoining
                ),
                "discord_show_game_activity"
            )

            fragment.addToggle(
                "show_roblox_account",
                NullUiRows.string(
                    context,
                    R.string.menu_integrations_show_roblox_account_title
                ),
                NullUiRows.string(
                    context,
                    R.string.menu_integrations_show_roblox_account_description
                ),
                panel,
                MethodPair(
                    integrations,
                    IntegrationsViewModel::showRobloxAccount
                ),
                "discord_show_game_activity"
            )

            fragment.addToggle(
                "discord_allow_custom_presence",
                NullUiRows.string(
                    context,
                    R.string.menu_integrations_allow_custom_presence_title
                ),
                NullUiRows.string(
                    context,
                    R.string.menu_integrations_allow_custom_presence_description
                ),
                panel,
                MethodPair(
                    integrations,
                    IntegrationsViewModel::discordAllowCustomPresence
                ),
                "discord_show_game_activity"
            )

            fragment.addToggle(
                "discord_verified_custom_presence_only",
                NullUiRows.string(
                    context,
                    R.string.menu_integrations_verified_custom_presence_only_title
                ),
                NullUiRows.string(
                    context,
                    R.string.menu_integrations_verified_custom_presence_only_description
                ),
                panel,
                MethodPair(
                    integrations,
                    IntegrationsViewModel::discordVerifiedCustomPresenceOnly
                ),
                "discord_allow_custom_presence"
            )
        }

        fragment.addSection(
            parent,
            NullUiRows.string(
                context,
                R.string.menu_integrations_title,
                "Integrations"
            )
        )

        fragment.addToggle(
            "activity_tracking",
            NullUiRows.string(
                context,
                R.string.menu_integrations_enable_activity_tracking_title
            ),
            NullUiRows.string(
                context,
                R.string.menu_integrations_enable_activity_tracking_description
            ),
            parent,
            MethodPair(
                integrations,
                IntegrationsViewModel::activityTrackerEnabled
            )
        )

        fragment.addExpandableRow(
            id = "afk_auto_rejoin",
            name = "AFK auto-rejoin",
            description = "Reconnect to your last experience after an idle disconnect.",
            method = MethodPair(behaviour, BehaviourViewModel::afkAutoRejoinEnabled),
            icon = R.drawable.lucide_clock
        ) { panel ->
            fragment.addDropdown(
                "Rejoin cooldown",
                "Delay before each attempt.",
                panel,
                NullUiRows.options(listOf("15 seconds" to "15", "30 seconds" to "30", "60 seconds" to "60", "120 seconds" to "120", "5 minutes" to "300")),
                MethodPair(behaviour, BehaviourViewModel::afkAutoRejoinCooldownSeconds),
                parentId = "afk_auto_rejoin"
            )
            fragment.addDropdown(
                "Maximum retries",
                "Stop after this many failed attempts.",
                panel,
                NullUiRows.options(listOf("1 attempt" to "1", "2 attempts" to "2", "3 attempts" to "3", "5 attempts" to "5", "10 attempts" to "10")),
                MethodPair(behaviour, BehaviourViewModel::afkAutoRejoinMaxRetries),
                parentId = "afk_auto_rejoin"
            )
        }

        val mods = ModsViewModel()
        fragment.addExpandableRow(
            id = "dynamic_island",
            name = NullUiRows.string(context, R.string.menu_mods_dynamic_island_title),
            description = NullUiRows.string(context, R.string.menu_mods_dynamic_island_description),
            method = MethodPair(mods, ModsViewModel::dynamicIslandEnabled),
            icon = R.drawable.lucide_activity
        ) { panel ->
            fragment.addDropdown(
                NullUiRows.string(context, R.string.menu_mods_dynamic_island_position_title),
                NullUiRows.string(context, R.string.menu_mods_dynamic_island_position_description),
                panel,
                NullUiRows.options(listOf(
                    NullUiRows.string(context, R.string.enum_dynamic_island_position_top_center) to "top_center",
                    NullUiRows.string(context, R.string.enums_presets_integrations_overlay_position_top_left) to "top_left",
                    NullUiRows.string(context, R.string.enum_dynamic_island_position_bottom_center) to "bottom_center",
                    NullUiRows.string(context, R.string.enums_presets_integrations_overlay_position_bottom_right) to "bottom_right"
                )),
                MethodPair(mods, ModsViewModel::dynamicIslandPosition),
                parentId = "dynamic_island"
            )
            fragment.addDropdown(
                NullUiRows.string(context, R.string.menu_mods_dynamic_island_size_title),
                NullUiRows.string(context, R.string.menu_mods_dynamic_island_size_description),
                panel,
                NullUiRows.options(listOf("75%" to "75", "100%" to "100", "125%" to "125", "150%" to "150")),
                MethodPair(mods, ModsViewModel::dynamicIslandScale),
                parentId = "dynamic_island"
            )
            fragment.addTextSetting(
                NullUiRows.string(context, R.string.menu_mods_dynamic_island_opacity_title),
                NullUiRows.string(context, R.string.menu_mods_dynamic_island_opacity_description),
                MethodPair(mods, ModsViewModel::dynamicIslandOpacity)
            )
            fragment.addTextSetting(
                NullUiRows.string(context, R.string.menu_mods_dynamic_island_radius_title),
                NullUiRows.string(context, R.string.menu_mods_dynamic_island_radius_description),
                MethodPair(mods, ModsViewModel::dynamicIslandCornerRadius)
            )
            fragment.addTextSetting(
                NullUiRows.string(context, R.string.menu_mods_dynamic_island_offset_title),
                NullUiRows.string(context, R.string.menu_mods_dynamic_island_offset_description),
                MethodPair(mods, ModsViewModel::dynamicIslandOffsetDp)
            )
        }

        fragment.addToggle(
            "query_server_location",
            NullUiRows.string(
                context,
                R.string.menu_integrations_query_server_location_title
            ),
            NullUiRows.string(
                context,
                R.string.menu_integrations_query_server_location_description
            ),
            parent,
            MethodPair(
                integrations,
                IntegrationsViewModel::queryServerLocation
            ),
            "activity_tracking"
        )

        fragment.addToggle(
            "fps_overlay_enabled",
            NullUiRows.string(
                context,
                R.string.menu_integrations_fps_overlay_title
            ),
            NullUiRows.string(
                context,
                R.string.menu_integrations_fps_overlay_description
            ),
            parent,
            MethodPair(
                integrations,
                IntegrationsViewModel::fpsOverlayEnabled
            )
        )

        fragment.addDropdown(
            NullUiRows.string(
                context,
                R.string.menu_integrations_fps_overlay_position_title
            ),
            NullUiRows.string(
                context,
                R.string.menu_integrations_fps_overlay_position_description
            ),
            parent,
            NullUiRows.options(
                OverlayPosition.entries.map { it.displayName to it.name }
            ),
            MethodPair(
                integrations,
                IntegrationsViewModel::fpsOverlayPosition
            ),
            parentId = "fps_overlay_enabled"
        )

        fragment.addSection(
            parent,
            NullUiRows.string(
                context,
                R.string.menu_integrations_section_rovalra,
                "RoValra"
            )
        )

        fragment.addButton(
            NullUiRows.string(
                context,
                R.string.menu_integrations_rovalra_datacenters_title
            ),
            NullUiRows.string(
                context,
                R.string.menu_integrations_rovalra_datacenters_description
            ),
            parent,
            MethodAction { integrations.showRoValraDatacenters() },
            R.drawable.lucide_server
        )

        fragment.addButton(
            NullUiRows.string(
                context,
                R.string.menu_integrations_rovalra_underrated_title
            ),
            NullUiRows.string(
                context,
                R.string.menu_integrations_rovalra_underrated_description
            ),
            parent,
            MethodAction { integrations.showRoValraUnderratedGames() },
            R.drawable.lucide_sparkles
        )

        fragment.addButton(
            NullUiRows.string(
                context,
                R.string.menu_integrations_rovalra_server_counts_title
            ),
            NullUiRows.string(
                context,
                R.string.menu_integrations_rovalra_server_counts_description
            ),
            parent,
            MethodAction { integrations.showRoValraServerCounts() },
            R.drawable.lucide_layers
        )

        fragment.addSection(
            parent,
            NullUiRows.label(
                context,
                "nullstrap_recent_activity_title",
                "Recent activity"
            )
        )

        fragment.addButton(
            NullUiRows.string(
                context,
                R.string.menu_integrations_game_history_title,
                "Games History"
            ),
            NullUiRows.string(
                context,
                R.string.menu_integrations_game_history_description
            ),
            parent,
            MethodAction { integrations.serverHistoryDialog() },
            R.drawable.lucide_clock
        )

        val recentGames = GamesHistoryStore.recentGames(3)

        if (recentGames.isEmpty()) {
            fragment.addInfoRow(
                NullUiRows.label(
                    context,
                    "nullstrap_recent_activity_empty",
                    "No recent games yet"
                ),
                null,
                R.drawable.lucide_gamepad_2
            )
        } else {
            for (game in recentGames) {
                fragment.addButton(
                    game.name.ifBlank { "Place ${game.placeId}" },
                    lastPlayedLabel(game.timeJoined),
                    parent,
                    MethodAction { integrations.serverHistoryDialog() },
                    R.drawable.lucide_gamepad_2
                )
            }
        }

        fragment.addSection(
            parent,
            NullUiRows.label(context, "nullstrap_playtime_title", "Playtime")
        )

        fragment.addToggle(
            "playtime_tracking",
            "Track local playtime",
            "Record session start/end times on this device only.",
            parent,
            MethodPair(behaviour, BehaviourViewModel::playtimeTrackingEnabled)
        )

        fragment.addButton(
            "Playtime stats",
            "Total playtime, hours per experience, recent sessions and daily streaks.",
            parent,
            MethodAction {
                (fragment.activity as? com.chevstrap.rbx.SettingsActivity)?.movePage(
                    com.chevstrap.rbx.ui.viewModels.settings.SettingsScreenViewModel.PAGE_PLAYTIME
                )
            },
            R.drawable.lucide_activity
        )
    }

    private fun lastPlayedLabel(playedAtMillis: Long): String {
        val minutes = (
                System.currentTimeMillis() - playedAtMillis
                ) / 60_000L

        return when {
            minutes < 1L -> "Last played just now"
            minutes < 60L -> "Last played $minutes min ago"
            minutes < 1_440L -> "Last played ${minutes / 60L} h ago"
            else -> {
                val formatter =
                    SimpleDateFormat(
                        "MMM d, HH:mm",
                        Locale.getDefault()
                    )

                "Last played ${formatter.format(Date(playedAtMillis))}"
            }
        }
    }
}
