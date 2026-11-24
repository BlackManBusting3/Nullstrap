package com.nullstrap.rbx.enums

import com.nullstrap.rbx.App
import com.nullstrap.rbx.R
import com.nullstrap.rbx.extensions.ResourceManagerEx

enum class LaunchMode(@JvmField val displayName: String) {
    Global(ResourceManagerEx.getStringOrEmpty(App.appContext!!, R.string.enums_presets_behaviour_roblox_global)),
    VNG(ResourceManagerEx.getStringOrEmpty(App.appContext!!, R.string.enums_presets_behaviour_roblox_vng)),
    GalaxyStore(ResourceManagerEx.getStringOrEmpty(App.appContext!!, R.string.enums_presets_behaviour_roblox_galaxy_store));

}