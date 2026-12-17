package com.chevstrap.rbx.utility.profiles

import com.chevstrap.rbx.App
import com.chevstrap.rbx.models.persistable.Profile
import java.util.UUID
import com.chevstrap.rbx.utility.FlagTweaks
import com.chevstrap.rbx.ui.viewModels.settings.pages.ModsViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.UserModsStore

/**
 * CRUD/apply layer for FastFlag + mod + virtual space profiles.
 */
object ProfileStore {

    const val DEFAULT_ID = "default"
    private const val DEFAULT_REGION = "auto"

    fun profiles(): List<Profile> {
        val stored = App.config.data.profiles
        if (stored.isNotEmpty()) return stored
        val fallback = Profile(
            id = DEFAULT_ID,
            name = "Default",
            flags = App.config.data.flagTweakFlags,
            region = App.config.data.preferredRegion,
            virtualSpacePackage = App.config.data.virtualSpacePackage,
            builtInTweaks = snapshotTweaks(),
            enabledMods = snapshotMods()
        )
        App.config.data.profiles = listOf(fallback)
        App.config.data.activeProfileId = DEFAULT_ID
        App.saveConfigIfChanged()
        return listOf(fallback)
    }

    fun active(): Profile {
        val id = App.config.data.activeProfileId
        return profiles().firstOrNull { it.id == id } ?: profiles().first()
    }

    fun upsert(profile: Profile) {
        val updated = profiles().toMutableList()
        val index = updated.indexOfFirst { it.id == profile.id }
        if (index >= 0) updated[index] = profile else updated.add(profile)
        App.config.data.profiles = updated
        App.saveConfigIfChanged()
    }

    fun delete(id: String) {
        if (id == DEFAULT_ID) return
        val updated = profiles().filterNot { it.id == id }
        App.config.data.profiles = updated
        if (App.config.data.activeProfileId == id) {
            val replacement = updated.firstOrNull()
            if (replacement != null) {
                apply(replacement)
                return
            }
            App.config.data.activeProfileId = DEFAULT_ID
        }
        App.saveConfigIfChanged()
    }

    fun create(name: String): Profile {
        val trimmed = name.trim().ifBlank { "Profile" }
        val profile = Profile(
            id = "p_${UUID.randomUUID().toString().take(8)}",
            name = trimmed,
            flags = App.config.data.flagTweakFlags,
            region = App.config.data.preferredRegion,
            virtualSpacePackage = App.config.data.virtualSpacePackage,
            builtInTweaks = snapshotTweaks(),
            enabledMods = snapshotMods()
        )
        upsert(profile)
        return profile
    }

    /** Captures the current FFlag set + region + virtual space package into a profile. */
    fun capture(name: String): Profile {
        val profile = Profile(
            id = "p_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "Profile" },
            flags = App.config.data.flagTweakFlags,
            region = App.config.data.preferredRegion,
            virtualSpacePackage = App.config.data.virtualSpacePackage,
            builtInTweaks = snapshotTweaks(),
            enabledMods = snapshotMods()
        )
        upsert(profile)
        return profile
    }

    fun apply(profile: Profile) {
        App.config.data.flagTweakFlags = profile.flags
        if (profile.region.isNotBlank()) {
            App.config.data.preferredRegion = profile.region
        }
        App.config.data.virtualSpacePackage = profile.virtualSpacePackage
        profile.builtInTweaks?.let { tweaks ->
            App.config.data.flagTweakFps = tweaks["fps"] == true
            App.config.data.flagTweakFpsCounter = tweaks["fpsCounter"] == true
            App.config.data.flagTweakSky = tweaks["sky"] == true
            App.config.data.flagTweakGrass = tweaks["grass"] == true
            App.config.data.flagTweakShadows = tweaks["shadows"] == true
            App.config.data.flagTweakTextures = tweaks["textures"] == true
        }
        profile.enabledMods?.takeIf { com.chevstrap.rbx.utility.AutoexecStore.isAvailable() }?.let { saved ->
            val mods = ModsViewModel()
            try {
                if (mods.aiAgentsEnabled != ("builtin:ai" in saved)) mods.aiAgentsEnabled = "builtin:ai" in saved
                if (mods.mspaintEnabled != ("builtin:mspaint" in saved)) mods.mspaintEnabled = "builtin:mspaint" in saved
                if (mods.nullGuiEnabled != ("builtin:nullgui" in saved)) mods.nullGuiEnabled = "builtin:nullgui" in saved
                UserModsStore.listSummaries().forEach { mod ->
                    val shouldEnable = "custom:${mod.fileName}" in saved
                    if (mods.isUserModEnabled(mod.fileName) != shouldEnable) {
                        val content = if (shouldEnable) UserModsStore.readLoadstring(mod.fileName).orEmpty() else ""
                        if (!mods.setUserModEnabled(mod.fileName, content, shouldEnable)) {
                            App.logger.writeLine("ProfileStore::apply", "Could not update mod ${mod.fileName}")
                        }
                    }
                }
            } catch (e: Exception) {
                App.logger.writeException("ProfileStore::apply", e)
            }
        }
        App.config.data.activeProfileId = profile.id
        App.saveConfigIfChanged()
    }

    fun applyById(id: String) {
        profiles().firstOrNull { it.id == id }?.let(::apply)
    }

    fun ensureDefault() {
        profiles()
        if (App.config.data.preferredRegion.isBlank()) {
            App.config.data.preferredRegion = DEFAULT_REGION
        }
    }

    private fun snapshotTweaks(): Map<String, Boolean> = FlagTweaks.currentTweaks().let {
        mapOf("fps" to it.fps, "fpsCounter" to it.fpsCounter, "sky" to it.sky,
            "grass" to it.grass, "shadows" to it.shadows, "textures" to it.textures)
    }

    private fun snapshotMods(): List<String>? {
        return try {
            if (!com.chevstrap.rbx.utility.AutoexecStore.isAvailable()) return null
            val mods = ModsViewModel()
            buildList {
                if (mods.aiAgentsEnabled) add("builtin:ai")
                if (mods.mspaintEnabled) add("builtin:mspaint")
                if (mods.nullGuiEnabled) add("builtin:nullgui")
                UserModsStore.listSummaries().filter { mods.isUserModEnabled(it.fileName) }
                    .forEach { add("custom:${it.fileName}") }
            }
        } catch (e: Exception) {
            App.logger.writeException("ProfileStore::snapshotMods", e)
            null
        }
    }
}
