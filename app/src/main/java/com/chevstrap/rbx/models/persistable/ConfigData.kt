package com.chevstrap.rbx.models.persistable

import kotlinx.serialization.Serializable

@Serializable
data class ConfigData(
    var activityTrackerEnabled: Boolean = false,
    var appThemeInApp: String = "midnight",
    var backgroundImageUri: String = "",
    var showGameActivity: Boolean = false,
    var allowActivityJoining: Boolean = false,
    var showRobloxAccount: Boolean = false,
    var locale: String? = null,
    var manualUpdateBootstrapper: Boolean = true,
    var preferredRobloxApp: String = "global",
    var useRootAccess: Boolean = true,
    var serverLocationIndicatorEnabled: Boolean = false,
    var fpsOverlayEnabled: Boolean = false,
    var fpsOverlayPosition: String = "bottom_right",
    var dynamicIslandEnabled: Boolean = false,
    var dynamicIslandPosition: String = "top_center",
    var dynamicIslandScale: Int = 100,
    var dynamicIslandOpacity: Int = 90,
    var dynamicIslandCornerRadius: Int = 24,
    var dynamicIslandOffsetDp: Int = 24,
    var fpsUnlockCap: String = "120",
    var performanceMode: String = "fps_unlock",
    var discordSetOnlineStatus: String = "online",
    var discordAllowCustomPresence: Boolean = false,
    var discordVerifiedCustomPresenceOnly: Boolean = false,
    var autoexecuteDir: String = "/storage/emulated/0/Delta/Autoexecute",
    var flagTweakFps: Boolean = false,
    var flagTweakFpsCounter: Boolean = false,
    var flagTweakSky: Boolean = false,
    var flagTweakGrass: Boolean = false,
    var flagTweakShadows: Boolean = false,
    var flagTweakTextures: Boolean = false,
    var flagTweakFlags: Map<String, String> = emptyMap(),
)