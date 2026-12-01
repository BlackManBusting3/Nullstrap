package com.chevstrap.rbx.ui.viewModels.settings.pages

import com.chevstrap.rbx.App
import com.chevstrap.rbx.utility.AutoexecStore
import org.json.JSONObject

class FFlagsViewModel {

    var enabled: Boolean
        get() = App.config.data.fastFlagsEnabled
        set(value) {
            App.config.data.fastFlagsEnabled = value
            sync()
        }

    val flags: Map<String, String>
        get() = App.config.data.fastFlags

    val tweakFlags: Map<String, String>
        get() = App.config.data.flagTweakFlags

    var flagTweakFps: Boolean
        get() = App.config.data.flagTweakFps
        set(value) { App.config.data.flagTweakFps = value }

    var flagTweakFpsCounter: Boolean
        get() = App.config.data.flagTweakFpsCounter
        set(value) { App.config.data.flagTweakFpsCounter = value }

    var flagTweakSky: Boolean
        get() = App.config.data.flagTweakSky
        set(value) { App.config.data.flagTweakSky = value }

    var flagTweakGrass: Boolean
        get() = App.config.data.flagTweakGrass
        set(value) { App.config.data.flagTweakGrass = value }

    var flagTweakShadows: Boolean
        get() = App.config.data.flagTweakShadows
        set(value) { App.config.data.flagTweakShadows = value }

    var flagTweakTextures: Boolean
        get() = App.config.data.flagTweakTextures
        set(value) { App.config.data.flagTweakTextures = value }

    fun isAutoexecuteAvailable(): Boolean = AutoexecStore.isAvailable()

    fun set(name: String, value: String, previousName: String? = null) {
        val key = name.trim()
        if (key.isEmpty()) return

        val updated = LinkedHashMap(flags)
        if (previousName != null && previousName != key) updated.remove(previousName)
        updated[key] = value.trim()
        save(updated)
    }

    fun setTweakFlag(name: String, value: String, previousName: String? = null) {
        val key = name.trim()
        if (key.isEmpty()) return

        val updated = LinkedHashMap(tweakFlags)
        if (previousName != null && previousName != key) updated.remove(previousName)
        updated[key] = value.trim()
        App.config.data.flagTweakFlags = updated.toMap()
        App.saveConfigIfChanged()
    }

    fun removeTweakFlag(name: String) {
        App.config.data.flagTweakFlags = tweakFlags - name
        App.saveConfigIfChanged()
    }

    fun remove(name: String) {
        save(flags - name)
    }

    fun clear() {
        save(emptyMap())
    }

    fun importJson(text: String): Int? {
        val json = try {
            JSONObject(text.trim())
        } catch (_: Exception) {
            return null
        }

        val updated = LinkedHashMap(flags)
        var count = 0
        for (key in json.keys()) {
            val name = key.trim()
            if (name.isEmpty()) continue
            updated[name] = json.opt(key)?.toString().orEmpty()
            count++
        }

        save(updated)
        return count
    }

    fun exportJson(): String {
        val json = JSONObject()
        flags.forEach { (name, value) -> json.put(name, value) }
        return json.toString(2)
    }

    fun sync() {
        if (!enabled || flags.isEmpty()) {
            AutoexecStore.delete(FILE_NAME)
            return
        }

        if (!AutoexecStore.isAvailable()) return

        AutoexecStore.write(FILE_NAME, renderScript(flags))
    }

    private fun save(updated: Map<String, String>) {
        App.config.data.fastFlags = updated.toMap()
        sync()
    }

    private fun renderScript(flags: Map<String, String>): String {
        return flags.entries.joinToString("\n") { (name, value) ->
            "pcall(setfflag, ${luaString(name)}, ${luaString(value)})"
        }
    }

    private fun luaString(value: String): String {
        val escaped = value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
        return "\"$escaped\""
    }

    companion object {
        const val FILE_NAME = "NullstrapFFlags.lua"
    }
}