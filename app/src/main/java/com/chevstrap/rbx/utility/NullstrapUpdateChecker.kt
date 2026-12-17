package com.chevstrap.rbx.utility

import com.chevstrap.rbx.BuildConfig
import org.json.JSONObject

object NullstrapUpdateChecker {
    const val RELEASE_URL = "https://github.com/BlackManBusting3/Nullstrap/releases/latest"
    private const val API = "https://api.github.com/repos/BlackManBusting3/Nullstrap"

    fun latestNewerRelease(): String? {
        val release = HTTPFetcher.getJson("$API/releases/latest", mapOf("User-Agent" to "Nullstrap/${BuildConfig.VERSION_NAME}")) as? JSONObject ?: return null
        val tag = release.optString("tag_name").takeIf { it.isNotBlank() } ?: return null
        return tag.takeIf { isNewer(it, BuildConfig.VERSION_NAME) }
    }

    fun isUpdateAvailable(): Boolean = latestNewerRelease() != null

    internal fun shouldShowWarning(release: String, ignoredRelease: String?, ignoreCount: Int): Boolean =
        release != ignoredRelease || ignoreCount < 3

    internal fun isNewer(release: String, installed: String): Boolean {
        fun parse(value: String): List<Int>? {
            val match = Regex("^[vV]?\\.?([0-9]+)\\.([0-9]+)\\.([0-9]+)$").matchEntire(value.trim()) ?: return null
            return match.groupValues.drop(1).map { it.toIntOrNull() ?: return null }
        }
        val latest = parse(release) ?: return false
        val current = parse(installed) ?: return false
        for (index in latest.indices) {
            if (latest[index] != current[index]) return latest[index] > current[index]
        }
        return false
    }
}
