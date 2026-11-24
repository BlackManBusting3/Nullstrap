package com.nullstrap.rbx.ui.viewModels.main

import com.nullstrap.rbx.App
import com.nullstrap.rbx.LaunchHandler
import com.nullstrap.rbx.LaunchSettings
import com.nullstrap.rbx.MainActivity
import com.nullstrap.rbx.ui.viewModels.GlobalViewModel

class MainMenuScreenViewModel {

    fun menuSettings() {
        try {
            val launchSettings = LaunchSettings(arrayOf("-menu"))
            val launchHandler = LaunchHandler(launchSettings)

            launchHandler.run()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun projectWikiPage() {
        try {
            GlobalViewModel.openWebpage(
                App.appContext,
                App.PROJECT_WIKI
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun launchRoblox() {
        try {
            val launchSettings = LaunchSettings(arrayOf("-client"))
            val launchHandler = LaunchHandler(launchSettings)

            val mainActivity = App.savedMainActivity
            if (mainActivity is MainActivity) {
                launchHandler.setFragmentManager(
                    mainActivity.supportFragmentManager
                )

                launchHandler.run()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}