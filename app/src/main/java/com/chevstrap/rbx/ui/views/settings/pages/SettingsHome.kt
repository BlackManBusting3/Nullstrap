package com.chevstrap.rbx.ui.views.settings.pages

import android.content.Context
import android.widget.LinearLayout
import com.chevstrap.rbx.R
import com.chevstrap.rbx.enums.ThemeRecreated
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.pages.BehaviourViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.ChevstrapViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.IntegrationsViewModel

object SettingsHome {

    fun addPresets(
        context: Context,
        parent: LinearLayout,
        fragment: SettingsHomeFragment
    ) {
        val integrations = NullUiRows.integrationsViewModel
        val behaviour = NullUiRows.behaviourViewModel
        val chevstrap = NullUiRows.chevstrapViewModel

        fragment.addSection(
            parent,
            NullUiRows.string(
                context,
                R.string.menu_discord_account_title,
                "Account"
            )
        )

        val identity = NullUiRows.discordIdentity(context)
        fragment.addButton(
            identity.first,
            identity.second,
            parent,
            MethodAction { integrations.myDiscordAccountPage() }
        )

        fragment.addSection(
            parent,
            NullUiRows.string(
                context,
                R.string.menu_settings_accordion_title_appearence,
                "Appearance"
            )
        )

        fragment.addDropdown(
            NullUiRows.string(
                context,
                R.string.menu_settings_app_theme_in_app_title,
                "App Theme"
            ),
            null,
            parent,
            NullUiRows.options(
                ThemeRecreated.entries.map { it.displayName to it.name }
            ),
            MethodPair(
                chevstrap,
                ChevstrapViewModel::appThemeInApp
            )
        )

        fragment.addButton(
            NullUiRows.string(
                context,
                R.string.menu_settings_background_image_title,
                "Custom Background Image"
            ),
            NullUiRows.string(
                context,
                R.string.menu_settings_background_image_description
            ),
            parent,
            MethodAction { chevstrap.importCustomAppBackground() }
        )

        fragment.addSection(
            parent,
            NullUiRows.string(
                context,
                R.string.menu_behaviour_title,
                "Launcher behavior"
            )
        )

        fragment.addToggle(
            "bring_to_latest_update",
            NullUiRows.string(
                context,
                R.string.menu_behaviour_check_latest_release_title
            ),
            NullUiRows.string(
                context,
                R.string.menu_behaviour_check_latest_release_description
            ),
            parent,
            MethodPair(
                behaviour,
                BehaviourViewModel::bringToLatestUpdate
            )
        )

        fragment.addToggle(
            "use_root_access",
            NullUiRows.string(
                context,
                R.string.menu_behaviour_use_root_access_title
            ),
            NullUiRows.string(
                context,
                R.string.menu_behaviour_use_root_access_description
            ),
            parent,
            MethodPair(
                behaviour,
                BehaviourViewModel::useRootAccess
            )
        )

        fragment.addButton(
            NullUiRows.string(
                context,
                R.string.menu_behaviour_grant_shizuku_permission_title
            ),
            NullUiRows.string(
                context,
                R.string.menu_behaviour_grant_shizuku_permission_description
            ),
            parent,
            MethodAction { behaviour.requestShizukuPermission() }
        )

        fragment.addSection(
            parent,
            NullUiRows.string(
                context,
                R.string.common_general,
                "General"
            )
        )

        fragment.addButton(
            NullUiRows.string(
                context,
                R.string.menu_settings_open_logs_viewer_title
            ),
            NullUiRows.string(
                context,
                R.string.menu_settings_open_logs_viewer_description
            ),
            parent,
            MethodAction { chevstrap.logExplorer() }
        )
    }
}
