package com.chevstrap.rbx.utility

import com.chevstrap.rbx.App
import org.json.JSONObject

object FlagTweaks {

    private const val FLAGS_PATH = "/data/local/tmp/ClientAppSettings.json"
    private const val BACKUP_PATH = "/data/local/tmp/flagtweaks_refresh_backup"
    private const val FPS_PROP = "debug.graphics.game_default_frame_rate.disabled"
    private val robloxPackage: String get() = com.chevstrap.rbx.appDirectories.RobloxClientData().executablePackage
    private const val TIMEOUT_MS = 20_000L

    data class Tweaks(
        val fps: Boolean,
        val fpsCounter: Boolean,
        val sky: Boolean,
        val grass: Boolean,
        val shadows: Boolean,
        val textures: Boolean
    ) {
        val selectedCount: Int
            get() = listOf(fps, fpsCounter, sky, grass, shadows, textures).count { it }
    }

    data class ShellResult(
        val success: Boolean,
        val output: String
    )

    enum class Mode {
        NATIVE_ROOT,
        SHIZUKU,
        NONE
    }

    @Volatile
    private var cachedMode: Mode? = null

    fun currentTweaks(): Tweaks {
        val data = App.config.data
        return Tweaks(
            fps = data.flagTweakFps,
            fpsCounter = data.flagTweakFpsCounter,
            sky = data.flagTweakSky,
            grass = data.flagTweakGrass,
            shadows = data.flagTweakShadows,
            textures = data.flagTweakTextures
        )
    }

    fun resetTweaks() {
        val data = App.config.data
        data.flagTweakFps = false
        data.flagTweakFpsCounter = false
        data.flagTweakSky = false
        data.flagTweakGrass = false
        data.flagTweakShadows = false
        data.flagTweakTextures = false
        App.saveConfigIfChanged()
    }

    fun hasNativeRoot(): Boolean {
        return App.config.data.useRootAccess && PrivilegeStatus.suGranted()
    }

    fun hasShizuku(): Boolean = PrivilegedShell.isGranted()

    fun mode(): Mode = cachedMode ?: Mode.NONE

    fun refreshMode(): Mode {
        val detected = when {
            hasNativeRoot() -> Mode.NATIVE_ROOT
            hasShizuku() -> Mode.SHIZUKU
            else -> Mode.NONE
        }
        cachedMode = detected
        return detected
    }

    fun requestShizuku(): Boolean {
        PrivilegedShell.requestPermission()
        return hasShizuku()
    }

    fun apply(tweaks: Tweaks, customFlags: Map<String, String>): ShellResult {
        val json = JSONObject()

        customFlags.forEach { (name, value) ->
            if (name.isNotBlank()) {
                json.put(name.trim(), parseValue(value))
            }
        }

        if (tweaks.fps) {
            json.put("DFIntTaskSchedulerTargetFps", 9999)
            json.put("FFlagEnableAndroidVsync", false)
            json.put("FFlagTaskSchedulerLimitTargetFpsTo2402", false)
        }
        if (tweaks.fpsCounter) {
            json.put("FFlagDebugDisplayFPS", true)
        }
        if (tweaks.sky) {
            json.put("FFlagDebugSkyGray", true)
        }
        if (tweaks.grass) {
            json.put("FIntFRMMinGrassDistance", 0)
            json.put("FIntFRMMaxGrassDistance", 0)
        }
        if (tweaks.shadows) {
            json.put("DFFlagDebugPauseVoxelizer", true)
        }
        if (tweaks.textures) {
            json.put("DFFlagTextureQualityOverrideEnabled", true)
            json.put("DFIntTextureQualityOverride", 0)
        }

        val script = StringBuilder()
        script.append("set -e\n")
        if (json.length() == 0) {
            script.append("rm -f $FLAGS_PATH $FLAGS_PATH.new\n")
        } else {
            script.append("cat > $FLAGS_PATH.new <<'CHEVSTRAP_FFLAGS_END'\n")
            script.append(json.toString(2))
            script.append("\nCHEVSTRAP_FFLAGS_END\n")
            script.append("mv -f $FLAGS_PATH.new $FLAGS_PATH\n")
            script.append("chmod 0644 $FLAGS_PATH\n")
        }
        script.append("if ! am force-stop $robloxPackage >/dev/null 2>&1; then echo 'Flags were written, but Roblox could not be force-stopped.'; exit 1; fi\n")
        script.append(if (tweaks.fps) fpsOnScript() else fpsOffScript())
        script.append("echo 'Flags applied.'\n")

        return runShell(script.toString())
    }

    fun view(): ShellResult {
        return runShell(
            "echo '== flags file =='; " +
                "if [ -f $FLAGS_PATH ]; then cat $FLAGS_PATH; else echo '(no flags file)'; fi; " +
                "echo; echo '== fps =='; " +
                "echo fps_prop=$(getprop $FPS_PROP); " +
                "echo peak=$(settings get system peak_refresh_rate) " +
                "min=$(settings get system min_refresh_rate)"
        )
    }

    fun remove(): ShellResult {
        return runShell(
            "set -e\n" +
                "rm -f $FLAGS_PATH $FLAGS_PATH.new\n" +
                fpsOffScript() +
                "if ! am force-stop $robloxPackage >/dev/null 2>&1; then echo 'Flags were removed, but Roblox could not be force-stopped.'; exit 1; fi\n" +
                "echo 'All applied flags removed.'"
        )
    }

    private fun parseValue(value: String): Any {
        val trimmed = value.trim()
        return when {
            trimmed.equals("true", ignoreCase = true) -> true
            trimmed.equals("false", ignoreCase = true) -> false
            trimmed.matches(Regex("-?\\d+")) -> trimmed.toLongOrNull() ?: trimmed
            trimmed.matches(Regex("-?\\d*\\.\\d+")) -> trimmed.toDoubleOrNull() ?: trimmed
            else -> trimmed
        }
    }

    private fun fpsOnScript(): String = "setprop $FPS_PROP true\n"

    private fun fpsOffScript(): String {
        return "if [ -e $BACKUP_PATH ]; then\n" +
            "set -- $(cat $BACKUP_PATH)\n" +
            "if [ \"\$1\" = null ]; then settings delete system peak_refresh_rate; " +
            "else settings put system peak_refresh_rate \"\$1\"; fi\n" +
            "if [ \"\$2\" = null ]; then settings delete system min_refresh_rate; " +
            "else settings put system min_refresh_rate \"\$2\"; fi\n" +
            "rm -f $BACKUP_PATH\n" +
            "fi\n" +
            "setprop $FPS_PROP false\n"
    }

    private fun runShell(command: String): ShellResult {
        val failures = ArrayList<String>()

        if (App.config.data.useRootAccess && mode() == Mode.NATIVE_ROOT) {
            try {
                val result = RootShell.execAsNativeRoot(command, TIMEOUT_MS)
                if (result.exitCode == 0) {
                    return ShellResult(true, result.stdout.ifBlank { result.stderr })
                }
                failures.add("native root (${result.exitCode}): ${result.stderr.ifBlank { result.stdout }.trim()}")
            } catch (e: Exception) {
                failures.add("native root: ${e.message.orEmpty()}")
            }
        }

        if (PrivilegedShell.isGranted()) {
            try {
                val result = PrivilegedShell.execBytes(command, TIMEOUT_MS)
                if (result != null && result.exitCode == 0) {
                    val output = String(result.stdout, Charsets.UTF_8)
                    val error = String(result.stderr, Charsets.UTF_8)
                    return ShellResult(true, output.ifBlank { error })
                }
                if (result != null) {
                    failures.add("shizuku (${result.exitCode}): ${String(result.stderr, Charsets.UTF_8).ifBlank { String(result.stdout, Charsets.UTF_8) }.trim()}")
                }
            } catch (e: Exception) {
                failures.add("shizuku: ${e.message.orEmpty()}")
            }
        }

        return ShellResult(
            success = false,
            output = if (failures.isEmpty()) {
                "No privileged shell is available."
            } else {
                "No privileged shell succeeded.\n\n" + failures.joinToString("\n\n")
            }
        )
    }
}
