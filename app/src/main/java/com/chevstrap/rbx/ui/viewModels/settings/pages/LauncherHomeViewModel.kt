package com.chevstrap.rbx.ui.viewModels.settings.pages

import com.chevstrap.rbx.App
import com.chevstrap.rbx.LaunchHandler
import com.chevstrap.rbx.LaunchSettings
import com.chevstrap.rbx.MainActivity
import com.chevstrap.rbx.SettingsActivity

class LauncherHomeViewModel {

    fun launchRoblox() {
        try {
            val launchSettings = LaunchSettings(arrayOf("-client"))
            val launchHandler = LaunchHandler(launchSettings)

            val settingsActivity = App.savedSettingsActivity
            if (settingsActivity is SettingsActivity) {
                launchHandler.setFragmentManager(settingsActivity.supportFragmentManager)
                launchHandler.run()
                return
            }

            val mainActivity = App.savedMainActivity
            if (mainActivity is MainActivity) {
                launchHandler.setFragmentManager(mainActivity.supportFragmentManager)
                launchHandler.run()
            }
        } catch (e: Exception) {
            App.logger.writeException("LauncherHomeViewModel::launchRoblox", e)
        }
    }
}
