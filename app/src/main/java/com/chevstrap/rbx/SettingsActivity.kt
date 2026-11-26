package com.chevstrap.rbx

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts.GetContent
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.chevstrap.rbx.appDirectories.RobloxAccessMode
import com.chevstrap.rbx.appDirectories.RobloxClientData
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.integrations.DynamicIslandMonitor
import com.chevstrap.rbx.extensions.applySystemBarInsets
import com.chevstrap.rbx.models.persistable.ConfigData
import com.chevstrap.rbx.ui.Frontend
import com.chevstrap.rbx.ui.components.ResponsiveLayout
import com.chevstrap.rbx.ui.views.settings.pages.AboutOneFragment
import com.chevstrap.rbx.ui.views.settings.pages.AccountFragment
import com.chevstrap.rbx.ui.views.settings.pages.ChevstrapFragment
import com.chevstrap.rbx.ui.views.settings.pages.LauncherHomeFragment
import com.chevstrap.rbx.ui.views.settings.pages.IntegrationsFragment
import com.chevstrap.rbx.ui.views.settings.pages.LogViewerFragment
import com.chevstrap.rbx.ui.views.settings.pages.LoginWebFragment
import com.chevstrap.rbx.ui.views.settings.pages.ModsFragment
import com.chevstrap.rbx.ui.views.settings.pages.SettingsHomeFragment
import com.chevstrap.rbx.ui.views.settings.SettingsScreen
import com.chevstrap.rbx.ui.viewModels.settings.SettingsScreenViewModel
import com.chevstrap.rbx.utility.AppPermissions
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class SettingsActivity : AppCompatActivity() {
    private lateinit var viewModel: SettingsScreenViewModel

    private lateinit var settingsScreen: SettingsScreen

    lateinit var imagePickerLauncher: ActivityResultLauncher<String>

    private var overlayPermissionRequested = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.settings)
        applySystemBarInsets()

        App.savedSettingsActivity = this
        App.savedMainActivity = this

        viewModel = ViewModelProvider(this)[
            SettingsScreenViewModel::class.java
        ]

        settingsScreen = SettingsScreen(
            this,
            viewModel
        )

        try {
            initialize()
            initializeLogic()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                e.message,
                Toast.LENGTH_LONG
            ).show()
        }

        registerImagePicker()
        setupBackButton()
    }

    private fun initialize() {
        Installer().handleUpgrades()
        settingsScreen.initialize()
        setupButtons()
    }

    private fun setupButtons() {

        settingsScreen
            .getContentContainer()

        findViewById<android.widget.ImageView>(R.id.imageview_search)?.setOnClickListener {
            val pages = arrayOf("Launcher", "Mods", "Settings", "About")
            AlertDialog.Builder(this)
                .setTitle("Search pages")
                .setItems(pages) { _, which -> movePage(pages[which]) }
                .show()
        }

        findViewById<android.widget.LinearLayout>(
            R.id.button_close
        )?.setOnClickListener {
            showMessageBoxUnsavedChanges()
        }

        findViewById<android.widget.LinearLayout>(
            R.id.button_save
        )?.setOnClickListener {
            App.config.save()
        }

        findViewById<android.widget.LinearLayout>(
            R.id.button_saveandlaunch
        )?.setOnClickListener {
            launchClient()
        }
    }

    private fun launchClient() {

        try {

            App.config.save()

            val args = arrayOf("-client")

            val launchSettings =
                LaunchSettings(args)

            val launchHandler =
                LaunchHandler(launchSettings)

            launchHandler.setFragmentManager(
                supportFragmentManager
            )

            launchHandler.run()

        } catch (e: Exception) {

            Toast.makeText(
                this,
                e.message ?: "Failed to launch",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun initializeLogic() {
        val config = resources.configuration

        App.isSmallMode =
            ResponsiveLayout.isSmallMode(config)

        settingsScreen.updateSmallMode(
            App.isSmallMode
        )

        setupListeners()
        checkFirst()

        if (CustomWatcher.isWatchingEnabled()) {
            WatcherService.start(applicationContext)
            CustomWatcher.resumeRpc()
        }

        settingsScreen.updateTheme(
            App.config.data.appThemeInApp
        ) {
            window.decorView.post {
                if (!isFinishing && !isDestroyed) {
                    movePage(
                        SettingsScreenViewModel.PAGE_LAUNCHER
                    )
                }
            }
        }
    }

    private fun setupListeners() {
        App.addSmallModeListener(
            smallModeListener
        )

        App.config.listen(ConfigData::appThemeInApp) { value ->
            runOnUiThread {
                settingsScreen.updateTheme(value) {
                    refreshCurrentPage()
                }
            }
        }

        App.config.listen(ConfigData::backgroundImageUri) { _ ->
            runOnUiThread {
                settingsScreen.updateTheme(App.config.data.appThemeInApp) {
                    refreshCurrentPage()
                }
            }
        }
    }

    private val smallModeListener:
            (Boolean) -> Unit = { isSmall ->

        runOnUiThread {
            settingsScreen.updateSmallMode(
                isSmall
            )
        }
    }

    override fun onConfigurationChanged(
        newConfig: Configuration
    ) {

        super.onConfigurationChanged(
            newConfig
        )

        val newSmallMode =
            ResponsiveLayout.isSmallMode(
                newConfig
            )

        App.isSmallMode =
            newSmallMode

        settingsScreen.updateSmallMode(
            newSmallMode
        )
    }

    fun movePage(whatPage: String) {
        movePage(
            whatPage,
            false,
            null
        )
    }

    fun movePage(
        whatPage: String,
        text: String?
    ) {
        movePage(
            whatPage,
            false,
            text
        )
    }

    fun movePage(
        whatPage: String,
        backPage: Boolean,
        text: String?
    ) {

        try {

            if (
                backPage &&
                viewModel.currentPage == whatPage
            ) {
                viewModel.setPage(
                    null,
                    null
                )
            }

            if (
                !viewModel.moveToPage(
                    whatPage,
                    text
                )
            ) {
                return
            }

            settingsScreen
                .getContentContainer()
                ?.animate()
                ?.alpha(0f)
                ?.setDuration(120L)
                ?.withEndAction {
                    proceedToNextPage(
                        whatPage,
                        text
                    )
                }
                ?.start()
                ?: proceedToNextPage(whatPage, text)

        } catch (e: Exception) {

            Frontend.showExceptionDialog(
                App.savedFragmentActivity,
                ResourceManagerEx.getStringOrEmpty(
                    App.appContext,
                    R.string.dialog_failed_to_navigate_to_a_page
                ),
                e
            )
        }
    }

    private fun proceedToNextPage(
        whatPage: String,
        text: String?
    ) {

        val fragment = try {

            createFragment(
                whatPage,
                text
            )

        } catch (e: Exception) {

            Frontend.showExceptionDialog(
                App.savedFragmentActivity,
                ResourceManagerEx.getStringOrEmpty(
                    App.appContext,
                    R.string.dialog_failed_to_navigate_to_a_page
                ),
                e
            )

            return
        }

        settingsScreen.setPageTitle(
            viewModel.getPageTitle(whatPage)
        )

        supportFragmentManager
            .beginTransaction()
            .replace(
                R.id.linear20,
                fragment
            )
            .runOnCommit {

                settingsScreen.refreshCurrentButton()

                val content =
                    settingsScreen.getContentContainer()

                settingsScreen.fadeIn(content)
                settingsScreen.animatePage(content)
            }
            .commit()
    }

    private fun refreshCurrentPage() {

        val page =
            viewModel.currentPage ?: return

        val fragment = try {

            createFragment(
                page,
                viewModel.currentLogText
            )

        } catch (e: Exception) {
            Frontend.showExceptionDialog(
                App.savedFragmentActivity,
                ResourceManagerEx.getStringOrEmpty(
                    App.appContext,
                    R.string.dialog_failed_to_refresh_page
                ),
                e
            )

            return
        }

        supportFragmentManager
            .beginTransaction()
            .replace(
                R.id.linear20,
                fragment
            )
            .runOnCommit {

                settingsScreen.refreshCurrentButton()
                settingsScreen.updateAllButtons()

                val content =
                    settingsScreen.getContentContainer()

                settingsScreen.fadeIn(content)
                settingsScreen.animatePage(content)
            }
            .commit()
    }

    private fun createFragment(
        page: String,
        text: String? = null
    ): androidx.fragment.app.Fragment {

        return when (page) {

            SettingsScreenViewModel.PAGE_INTEGRATIONS ->
                IntegrationsFragment()

            SettingsScreenViewModel.PAGE_MODS ->
                ModsFragment()

            SettingsScreenViewModel.PAGE_LAUNCHER ->
                LauncherHomeFragment()

            SettingsScreenViewModel.PAGE_SETTINGS ->
                SettingsHomeFragment()

            SettingsScreenViewModel.PAGE_ABOUT ->
                AboutOneFragment()

            SettingsScreenViewModel.PAGE_LOGGED ->
                AccountFragment()

            SettingsScreenViewModel.PAGE_LOGIN_WEB ->
                LoginWebFragment()

            SettingsScreenViewModel.PAGE_LOG_VIEWER ->
                LogViewerFragment.newInstance(
                    text.orEmpty()
                )

            else ->
                throw IllegalArgumentException(
                    "Unknown page: $page"
                )
        }
    }

    fun handleImagePicker() {
        val intent = Intent(
            Intent.ACTION_OPEN_DOCUMENT
        ).apply {
            addCategory(
                Intent.CATEGORY_OPENABLE
            )

            type = "image/*"

            flags =
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        }

        imagePickerLauncher.launch(
            intent.type
        )
    }

    fun saveImageAndUpdateState(
        uri: Uri?
    ) {

        if (uri == null) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            lifecycleScope.launch {

                saveImageAsync(uri)

                settingsScreen.updateTheme(
                    App.config.data.appThemeInApp
                ) {
                    refreshCurrentPage()
                }
            }

        } else {

            lifecycleScope.launch {

                if (!AppPermissions.request(
                        this@SettingsActivity,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    )
                ) {
                    return@launch
                }

                saveImageAsync(uri)

                settingsScreen.updateTheme(
                    App.config.data.appThemeInApp
                ) {
                    refreshCurrentPage()
                }
            }
        }
    }

    private suspend fun saveImageAsync(
        uri: Uri
    ) {

            val folder =
                File(Paths.localAppData)

        if (!folder.exists()) {
            folder.mkdirs()
        }

        val targetFile =
            File(folder, "background.png")

        try {

            contentResolver
                .openInputStream(uri)
                ?.use { input ->

                    FileOutputStream(
                        targetFile
                    ).use { output ->
                        input.copyTo(output)
                    }
                }

            App.config.data.backgroundImageUri =
                targetFile.absolutePath

            App.config.save()

        } catch (e: Exception) {

            Frontend.showExceptionDialog(
                App.savedFragmentActivity,
                ResourceManagerEx.getStringOrEmpty(
                    App.appContext,
                    R.string.dialog_failed_to_save_background
                ),
                e
            )
        }
    }

    fun removeBackgroundImage(): Boolean {

        return try {

            val file =
                File(
                    Paths.localAppData,
                    "background.png"
                )

            if (file.exists()) {
                file.delete()
                App.config.checkForChanges()
            } else {
                true
            }

        } catch (_: Exception) {
            false
        }
    }

    private fun checkFirst() {
        val robloxData =
            RobloxClientData()

        val directSuccess = try {
            robloxData.isDirectAccessAvailable()
        } catch (_: Exception) {
            false
        }

        if (directSuccess) {
            App.logger.writeLine("SettingsActivity::checkFirst", "Roblox directory accessible directly (${RobloxAccessMode.DIRECT})")
            return
        }

        Thread {
            val mode = try {
                robloxData.getAccessMode()
            } catch (e: Exception) {
                App.logger.writeException("SettingsActivity::checkFirst", e)
                RobloxAccessMode.NONE
            }

            App.logger.writeLine("SettingsActivity::checkFirst", "Roblox access mode: $mode")

            if (mode != RobloxAccessMode.NONE) return@Thread

            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                Frontend.showMessageBoxWithRunnable(
                    this,
                    ResourceManagerEx.getStringOrEmpty(
                        App.appContext,
                        R.string.dialog_access_to_roblox_directories_is_blocked
                    ) +
                            " " + "https://github.com/FrosSky/Chevstrap/wiki/Access-to-Roblox-directories-is-blocked",
                    false,
                    { finish() },
                    null
                )
            }
        }.start()
    }

    private fun setupBackButton() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {

                    when (viewModel.currentPage) {

                        SettingsScreenViewModel.PAGE_LOG_VIEWER ->
                            movePage(
                                SettingsScreenViewModel.PAGE_SETTINGS
                            )

                        SettingsScreenViewModel.PAGE_LOGGED,
                        SettingsScreenViewModel.PAGE_LOGIN_WEB ->
                            movePage(
                                SettingsScreenViewModel.PAGE_SETTINGS
                            )

                        else ->
                            showMessageBoxUnsavedChanges()
                    }
                }
            }
        )
    }

    private fun registerImagePicker() {

        imagePickerLauncher =
            registerForActivityResult(
                GetContent()
            ) { uri ->

                saveImageAndUpdateState(uri)
            }
    }

    fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        if (Settings.canDrawOverlays(this)) return

        overlayPermissionRequested = true

        Frontend.showMessageBoxWithRunnable(
            App.savedFragmentActivity,
            ResourceManagerEx.getStringOrEmpty(
                App.appContext,
                R.string.dialog_feature_requires_overlay_permission
            ),
            true,
            {
                try {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } catch (_: ActivityNotFoundException) {
                    overlayPermissionRequested = false

                    Frontend.showMessageBox(
                        App.savedFragmentActivity,
                        ResourceManagerEx.getStringOrEmpty(
                            App.appContext,
                            R.string.dialog_feature_requires_overlay_permission
                        )
                    )
                }
            },
            {
                overlayPermissionRequested = false
            }
        )
    }

    fun requestNotificationListenerAccess() {
        try {
            startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            )
        } catch (_: ActivityNotFoundException) {
            Frontend.showMessageBox(
                App.savedFragmentActivity,
                ResourceManagerEx.getStringOrEmpty(
                    App.appContext,
                    R.string.dialog_feature_requires_notification_access
                )
            )
        }
    }

    override fun onResume() {
        super.onResume()

        if (App.config.data.showGameActivity) {
            CustomWatcher.resumeRpc()
        }

        if (App.config.data.dynamicIslandEnabled) {
            DynamicIslandMonitor.refresh(applicationContext)
        }

        if (overlayPermissionRequested) {
            overlayPermissionRequested = false
            try {
                refreshCurrentPage()
            } catch (_: Exception) {
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        AppPermissions.handleResult(
            requestCode,
            grantResults
        )
    }

    fun showMessageBoxUnsavedChanges() {
        if (App.config.hasUnsavedChanges()) {

            Frontend.showMessageBoxWithRunnable(
                App.savedFragmentActivity,
                ResourceManagerEx.getStringOrEmpty(
                    App.appContext,
                    R.string.dialog_unsaved_changes
                ),
                true,
                {
                    finish()
                },
                {}
            )

        } else {
            finish()
        }
    }

    override fun onDestroy() {

        if (App.savedSettingsActivity === this) {
            App.savedSettingsActivity = null
        }

        App.config.clearListeners()
        App.removeSmallModeListener(
            smallModeListener
        )

        settingsScreen.clear()

        if (!isChangingConfigurations) {
            CustomWatcher.stopRpc()

            if (!CustomWatcher.isWatchingEnabled()) {
                CustomWatcher.getInstance().dispose()
            }
        }

        super.onDestroy()
    }
}
