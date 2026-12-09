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
                "nullstrap_region_title",
                "Region & quick actions"
            )
        )

        fragment.addDropdown(
            "Preferred server region",
            "Used by the Region hop action in the in-game notification and Quick Settings tile.",
            parent,
            NullUiRows.options(com.chevstrap.rbx.utility.RegionPreferences.REGIONS),
            MethodPair(behaviour, BehaviourViewModel::preferredRegion)
        )

        fragment.addToggle(
            "afk_auto_rejoin",
            "AFK auto-rejoin",
            "Detect an idle disconnect and relaunch the last experience. Cooldown and retry limits prevent crash loops.",
            parent,
            MethodPair(behaviour, BehaviourViewModel::afkAutoRejoinEnabled)
        )

        fragment.addDropdown(
            "AFK rejoin cooldown",
            "Delay before each relaunch attempt.",
            parent,
            NullUiRows.options(listOf("15" to "15 seconds", "30" to "30 seconds", "60" to "60 seconds", "120" to "120 seconds", "300" to "5 minutes")),
            MethodPair(behaviour, BehaviourViewModel::afkAutoRejoinCooldownSeconds),
            "afk_auto_rejoin"
        )

        fragment.addDropdown(
            "AFK rejoin max retries",
            "Give up after this many failed attempts.",
            parent,
            NullUiRows.options(listOf("1" to "1 attempt", "2" to "2 attempts", "3" to "3 attempts", "5" to "5 attempts", "10" to "10 attempts")),
            MethodPair(behaviour, BehaviourViewModel::afkAutoRejoinMaxRetries),
            "afk_auto_rejoin"
        )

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
