package com.chevstrap.rbx.ui.viewModels.settings.pages

import android.provider.Settings
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.SettingsActivity
import com.chevstrap.rbx.WatcherService
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.integrations.DynamicIslandMonitor
import com.chevstrap.rbx.ui.DynamicIslandOverlay
import com.chevstrap.rbx.ui.Frontend
import com.chevstrap.rbx.utility.RootShell
import java.io.File

class ModsViewModel {

    var aiAgentsEnabled: Boolean
        get() = isModPresent(AI_AGENTS_FILE)
        set(value) {
            applyMod(AI_AGENTS_FILE, AI_AGENTS_CONTENT, value)
        }

    var mspaintEnabled: Boolean
        get() = isModPresent(MSPAINT_FILE)
        set(value) {
            applyMod(MSPAINT_FILE, MSPAINT_CONTENT, value)
        }

    var nullGuiEnabled: Boolean
        get() = isModPresent(NULL_GUI_FILE)
        set(value) {
            applyMod(NULL_GUI_FILE, NULL_GUI_CONTENT, value)
        }

    var fpsUnlockEnabled: Boolean
        get() = getFpsModState().fpsUnlockEnabled
        set(value) {
            applyFpsMod(
                getFpsModState().copy(
                    fpsUnlockEnabled = value
                )
            )
        }

    var antiLagEnabled: Boolean
        get() = getFpsModState().antiLagEnabled
        set(value) {
            applyFpsMod(
                getFpsModState().copy(
                    antiLagEnabled = value
                )
            )
        }

    var performanceSettingsEnabled: Boolean
        get() {
            val state = getFpsModState()
            return state.fpsUnlockEnabled || state.antiLagEnabled
        }
        set(value) {
            val state = getFpsModState()

            if (!value) {
                applyFpsMod(
                    state.copy(
                        fpsUnlockEnabled = false,
                        antiLagEnabled = false
                    )
                )
                return
            }

            val antiLag =
                performanceMode == PERFORMANCE_MODE_ANTI_LAG

            applyFpsMod(
                state.copy(
                    fpsUnlockEnabled = !antiLag,
                    antiLagEnabled = antiLag
                )
            )
        }

    var performanceMode: String
        get() = currentPerformanceMode()
        set(value) {
            val mode =
                if (value == PERFORMANCE_MODE_ANTI_LAG) {
                    PERFORMANCE_MODE_ANTI_LAG
                } else {
                    PERFORMANCE_MODE_FPS_UNLOCK
                }

            App.config.data.performanceMode = mode

            val state = getFpsModState()

            applyFpsMod(
                state.copy(
                    fpsUnlockEnabled =
                        mode == PERFORMANCE_MODE_FPS_UNLOCK,
                    antiLagEnabled =
                        mode == PERFORMANCE_MODE_ANTI_LAG
                )
            )
        }

    var fpsCapText: String
        get() = normalizeFpsCap(App.config.data.fpsUnlockCap)
        set(value) {
            val cap = normalizeFpsCap(value)
            App.config.data.fpsUnlockCap = cap

            val state = getFpsModState()
            if (state.fpsUnlockEnabled) {
                applyFpsMod(
                    state.copy(
                        fpsCap = cap
                    )
                )
            }
        }

    var dynamicIslandEnabled: Boolean
        get() {
            val context = App.appContext ?: return false

            return overlayPermissionGranted(context) &&
                    notificationAccessGranted(context) &&
                    App.config.data.dynamicIslandEnabled
        }
        set(value) {
            if (!value) {
                App.config.data.dynamicIslandEnabled = false
                DynamicIslandMonitor.stop()
                DynamicIslandOverlay.dismiss()
                return
            }

            val context = App.appContext ?: return

            if (!overlayPermissionGranted(context)) {
                (App.savedFragmentActivity as? SettingsActivity)
                    ?.requestOverlayPermission()

                showMessage(
                    R.string.dialog_feature_requires_overlay_permission
                )
                return
            }

            if (!notificationAccessGranted(context)) {
                (App.savedFragmentActivity as? SettingsActivity)
                    ?.requestNotificationListenerAccess()

                showMessage(
                    R.string.dialog_feature_requires_notification_access
                )
                return
            }

            App.config.data.dynamicIslandEnabled = true
            WatcherService.start(context)
            DynamicIslandMonitor.start(context)
        }

    var dynamicIslandPosition: String
        get() = App.config.data.dynamicIslandPosition
            .takeIf { it in DYNAMIC_ISLAND_POSITIONS }
            ?: "top_center"
        set(value) {
            App.config.data.dynamicIslandPosition =
                value.takeIf { it in DYNAMIC_ISLAND_POSITIONS }
                    ?: "top_center"
        }

    var dynamicIslandScale: String
        get() = normalizeIntSetting(
            App.config.data.dynamicIslandScale,
            50,
            200,
            100
        ).toString()
        set(value) {
            App.config.data.dynamicIslandScale = normalizeIntSetting(
                value,
                50,
                200,
                100
            )
        }

    var dynamicIslandOpacity: String
        get() = normalizeIntSetting(
            App.config.data.dynamicIslandOpacity,
            10,
            100,
            90
        ).toString()
        set(value) {
            App.config.data.dynamicIslandOpacity = normalizeIntSetting(
                value,
                10,
                100,
                90
            )
        }

    var dynamicIslandCornerRadius: String
        get() = normalizeIntSetting(
            App.config.data.dynamicIslandCornerRadius,
            0,
            48,
            24
        ).toString()
        set(value) {
            App.config.data.dynamicIslandCornerRadius = normalizeIntSetting(
                value,
                0,
                48,
                24
            )
        }

    var dynamicIslandOffsetDp: String
        get() = normalizeIntSetting(
            App.config.data.dynamicIslandOffsetDp,
            0,
            200,
            24
        ).toString()
        set(value) {
            App.config.data.dynamicIslandOffsetDp = normalizeIntSetting(
                value,
                0,
                200,
                24
            )
        }

    fun isAutoexecuteAvailable(): Boolean {
        if (File(AUTOEXECUTE_DIR).isDirectory) return true
        return rootAvailable() && RootShell.isDirectory(AUTOEXECUTE_DIR)
    }

    fun userAutoFileName(userFileName: String): String {
        return "ChevstrapUser_$userFileName"
    }

    fun listAutoexecuteFileNames(): Set<String> {
        val direct = try {
            File(AUTOEXECUTE_DIR)
                .listFiles()
                ?.map { it.name }
                ?.toSet()
        } catch (_: Exception) {
            null
        }

        if (!direct.isNullOrEmpty()) return direct

        if (!rootAvailable()) return emptySet()

        return RootShell.listFileNames(AUTOEXECUTE_DIR).toSet()
    }

    fun isUserModEnabled(userFileName: String): Boolean {
        return isModPresent(userAutoFileName(userFileName))
    }

    fun setUserModEnabled(
        userFileName: String,
        loadstring: String,
        enabled: Boolean
    ): Boolean {
        if (enabled && loadstring.isBlank()) return false

        val autoFileName = userAutoFileName(userFileName)

        if (enabled) {
            if (!isAutoexecuteAvailable()) return false
            writeMod(autoFileName, loadstring)
        } else {
            deleteMod(autoFileName)
        }

        return isModPresent(autoFileName) == enabled
    }

    private fun applyMod(fileName: String, content: String, enabled: Boolean) {
        if (enabled) {
            if (!isAutoexecuteAvailable()) {
                showMissingWarning()
                return
            }

            writeMod(fileName, content)
        } else {
            deleteMod(fileName)
        }
    }

    private fun isModPresent(fileName: String): Boolean {
        val file = File(AUTOEXECUTE_DIR, fileName)

        if (file.isFile) return true

        return rootAvailable() && RootShell.exists(file.absolutePath)
    }

    private fun writeMod(fileName: String, content: String) {
        val file = File(AUTOEXECUTE_DIR, fileName)

        try {
            file.writeText(content)
            return
        } catch (_: Exception) {
        }

        if (!rootAvailable()) return

        RootShell.execAsRoot(
            "printf '%s' ${RootShell.esc(content)} > ${RootShell.esc(file.absolutePath)}"
        )
    }

    private fun deleteMod(fileName: String) {
        val file = File(AUTOEXECUTE_DIR, fileName)

        try {
            if (file.delete()) return
        } catch (_: Exception) {
        }

        if (!rootAvailable()) return

        RootShell.execAsRoot("rm -f ${RootShell.esc(file.absolutePath)}")
    }

    private fun rootAvailable(): Boolean {
        return App.config.data.useRootAccess && RootShell.isRootGranted()
    }

    private fun overlayPermissionGranted(context: android.content.Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    private fun notificationAccessGranted(context: android.content.Context): Boolean {
        val listeners =
            Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false

        return listeners
            .split(':')
            .any { it.substringBefore("/") == context.packageName }
    }

    private fun showMessage(stringResId: Int) {
        Frontend.showMessageBox(
            App.savedFragmentActivity,
            ResourceManagerEx.getStringOrEmpty(
                App.appContext,
                stringResId
            )
        )
    }

    private fun currentPerformanceMode(): String {
        val state = getFpsModState()

        if (state.antiLagEnabled && !state.fpsUnlockEnabled) {
            return PERFORMANCE_MODE_ANTI_LAG
        }

        return if (App.config.data.performanceMode == PERFORMANCE_MODE_ANTI_LAG) {
            PERFORMANCE_MODE_ANTI_LAG
        } else {
            PERFORMANCE_MODE_FPS_UNLOCK
        }
    }

    private fun getFpsModState(): FpsModState {
        val content = readMod(FPS_ANTI_LAG_FILE)
            ?: return FpsModState(
                false,
                false,
                normalizeFpsCap(App.config.data.fpsUnlockCap)
            )

        val cap =
            FPS_CAP_REGEX
                .find(content)
                ?.groupValues
                ?.getOrNull(1)
                ?.let(::normalizeFpsCap)
                ?: normalizeFpsCap(App.config.data.fpsUnlockCap)

        return FpsModState(
            content.contains("setfpscap("),
            content.contains("local function AntiLag()"),
            cap
        )
    }

    private fun readMod(fileName: String): String? {
        val file = File(AUTOEXECUTE_DIR, fileName)

        try {
            if (file.isFile) return file.readText()
        } catch (_: Exception) {
        }

        if (!rootAvailable()) return null

        return try {
            String(RootShell.readFromOffset(file.absolutePath, 0))
        } catch (_: Exception) {
            null
        }
    }

    private fun normalizeIntSetting(
        value: Int,
        min: Int,
        max: Int,
        default: Int
    ): Int = value.takeIf { it in min..max } ?: default

    private fun normalizeIntSetting(
        value: String,
        min: Int,
        max: Int,
        default: Int
    ): Int {
        val digits = value.filter { it.isDigit() }.take(3)
        return digits.toIntOrNull()
            ?.coerceIn(min, max)
            ?: default
    }

    private fun normalizeFpsCap(value: String): String {
        val digits = value.filter { it.isDigit() }.take(3)
        val number = digits.toIntOrNull() ?: return DEFAULT_FPS_CAP

        return when {
            number < 1 -> "1"
            number > MAX_FPS_CAP -> MAX_FPS_CAP.toString()
            else -> number.toString()
        }
    }

    private fun fpsUnlockContent(cap: String): String =
        """
        if setfpscap then
            setfpscap($cap)
        end

        pcall(function()
            setfflag("TaskSchedulerTargetFps", $cap)
        end)
        """.trimIndent()

    private fun renderFpsMod(state: FpsModState): String =
        listOfNotNull(
            fpsUnlockContent(state.fpsCap)
                .takeIf { state.fpsUnlockEnabled },
            ANTI_LAG_CONTENT
                .takeIf { state.antiLagEnabled }
        ).joinToString("\n\n")

    private fun applyFpsMod(state: FpsModState) {
        if (!state.fpsUnlockEnabled && !state.antiLagEnabled) {
            deleteMod(FPS_ANTI_LAG_FILE)
            return
        }

        if (!isAutoexecuteAvailable()) {
            showMissingWarning()
            return
        }

        writeMod(FPS_ANTI_LAG_FILE, renderFpsMod(state))
    }

    private fun showMissingWarning() {
        val activity = App.savedFragmentActivity ?: return
        val context = App.appContext ?: activity

        Frontend.showMessageBox(
            activity,
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.dialog_mods_delta_autoexecute_missing
            )
        )
    }

    private data class FpsModState(
        val fpsUnlockEnabled: Boolean,
        val antiLagEnabled: Boolean,
        val fpsCap: String
    )

    companion object {
        private const val AUTOEXECUTE_DIR = "/storage/emulated/0/Delta/Autoexecute"

        private const val AI_AGENTS_FILE = "InRobloxAIAgents"
        private const val MSPAINT_FILE = "Mspaint"
        private const val NULL_GUI_FILE = "NullscapeJavaGUI"

        private const val AI_AGENTS_CONTENT =
            "loadstring(game:HttpGet(\"https://raw.githubusercontent.com/CarlDV/ProjectUAI /main/dist/uai.lua\"))()"

        private const val MSPAINT_CONTENT =
            "loadstring(game:HttpGet(\"https://www.mspaint.cc/loader.luau\"))()ttpGet(\"https://www.mspaint.cc/loader.luau\"))()"

        private const val NULL_GUI_CONTENT =
            "loadstring(game:HttpGet('https://raw.githubusercontent.com/BlackManBusting3/Null-gui-fork/refs/heads/main/nullfinal.lua'))()"

        private const val FPS_ANTI_LAG_FILE = "ChevstrapFpsUnlockerAntiLag"
        private const val DEFAULT_FPS_CAP = "120"

        private const val PERFORMANCE_MODE_FPS_UNLOCK = "fps_unlock"
        private const val PERFORMANCE_MODE_ANTI_LAG = "anti_lag"

        private val DYNAMIC_ISLAND_POSITIONS =
            setOf(
                "top_center",
                "top_left",
                "top_right",
                "bottom_left",
                "bottom_center",
                "bottom_right"
            )
        private const val MAX_FPS_CAP = 240

        private val FPS_CAP_REGEX =
            Regex("setfpscap\\((\\d+)\\)")

        private val ANTI_LAG_CONTENT =
            """
            local function AntiLag()
                local lighting = game:GetService("Lighting")
                local terrain = workspace.Terrain

                lighting.GlobalShadows = false
                lighting.FogEnd = 9e9
                lighting.Brightness = 1
                pcall(function()
                    sethiddenproperty(lighting, "Technology", 2)
                end)

                terrain.WaterWaveSize = 0
                terrain.WaterWaveSpeed = 0
                terrain.WaterReflectance = 0
                terrain.WaterTransparency = 0
                pcall(function()
                    sethiddenproperty(terrain, "Decoration", false)
                end)

                for _, v in pairs(workspace:GetDescendants()) do
                    if v:IsA("ParticleEmitter") or v:IsA("Trail") or v:IsA("Smoke") or v:IsA("Fire") or v:IsA("Sparkles") then
                        v.Enabled = false
                    elseif v:IsA("BasePart") and not v:IsA("MeshPart") then
                        v.Material = Enum.Material.Plastic
                        v.Reflectance = 0
                    end
                end
            end

            AntiLag()
            """.trimIndent()
    }
}
