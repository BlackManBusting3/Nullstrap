package com.chevstrap.rbx.utility

import android.net.Uri
import com.chevstrap.rbx.BuildConfig
import org.json.JSONObject

object NullstrapUpdateChecker {
    const val RELEASE_URL = "https://github.com/BlackManBusting3/Nullstrap/releases/latest"
    private const val API = "https://api.github.com/repos/BlackManBusting3/Nullstrap"

    fun isUpdateAvailable(): Boolean {
        val revision = BuildConfig.SOURCE_REVISION
        if (!revision.matches(Regex("[0-9a-fA-F]{40}"))) return false
        val release = HTTPFetcher.getJson("$API/releases/latest") as JSONObject
        val tag = release.optString("tag_name").takeIf { it.isNotBlank() } ?: return false
        val comparison = HTTPFetcher.getJson("$API/compare/$revision...${Uri.encode(tag)}") as JSONObject
        return comparison.optString("status") == "ahead" && comparison.optInt("ahead_by") > 0
    }
}
