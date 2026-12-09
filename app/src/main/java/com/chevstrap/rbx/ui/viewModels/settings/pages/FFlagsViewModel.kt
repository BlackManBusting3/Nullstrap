package com.chevstrap.rbx.ui.viewModels.settings.pages

import com.chevstrap.rbx.App

class FFlagsViewModel {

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

    fun clearTweakFlags() {
        if (tweakFlags.isEmpty()) return
        App.config.data.flagTweakFlags = emptyMap()
        App.saveConfigIfChanged()
    }
}
