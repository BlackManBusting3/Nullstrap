package com.chevstrap.rbx.integrations

import com.chevstrap.rbx.App
import org.json.JSONObject

data class ImageOverride(val assetId: Long? = null, val hoverText: String? = null, val cleared: Boolean = false) {
    fun merge(json: JSONObject): ImageOverride? = when {
        json.optBoolean("clear") -> ImageOverride(cleared = true)
        json.optBoolean("reset") -> null
        else -> copy(
            assetId = json.optLongOrNull("assetId") ?: assetId,
            hoverText = json.optTextOrNull("hoverText") ?: hoverText,
            cleared = false
        )
    }
}

sealed interface TimeOverride {
    data object Cleared : TimeOverride
    data class At(val unixMillis: Long) : TimeOverride
}

data class BloxstrapPresenceOverrides(
    val details: String? = null,
    val state: String? = null,
    val timeStart: TimeOverride? = null,
    val timeEnd: TimeOverride? = null,
    val smallImage: ImageOverride? = null,
    val largeImage: ImageOverride? = null
) {
    fun merge(data: JSONObject, allowSmallImage: Boolean): BloxstrapPresenceOverrides = copy(
        details = mergeText(data, "details", details),
        state = mergeText(data, "state", state),
        timeStart = mergeTime(data, "timeStart", timeStart),
        timeEnd = mergeTime(data, "timeEnd", timeEnd),
        smallImage = if (allowSmallImage) mergeImage(data, "smallImage", smallImage) else smallImage,
        largeImage = mergeImage(data, "largeImage", largeImage)
    )

    private fun mergeText(data: JSONObject, key: String, current: String?): String? {
        val value = data.optTextOrNull(key) ?: return current
        return when {
            value.length > MAX_TEXT_LENGTH -> current.also { App.logger.writeLine(TAG, "'$key' cannot be longer than $MAX_TEXT_LENGTH characters") }
            value == RESET_VALUE -> null
            else -> value
        }
    }

    private fun mergeTime(data: JSONObject, key: String, current: TimeOverride?): TimeOverride? {
        val value = data.optLongOrNull(key) ?: return current
        return if (value == 0L) TimeOverride.Cleared else TimeOverride.At(value * 1000L)
    }

    private fun mergeImage(data: JSONObject, key: String, current: ImageOverride?): ImageOverride? {
        val json = data.optJSONObject(key) ?: return current
        return (current ?: ImageOverride()).merge(json)
    }

    companion object {
        private const val TAG = "BloxstrapPresenceOverrides"
        private const val MAX_TEXT_LENGTH = 128
        private const val RESET_VALUE = "<reset>"
    }
}

private fun JSONObject.optTextOrNull(key: String): String? = if (has(key) && !isNull(key)) optString(key) else null

private fun JSONObject.optLongOrNull(key: String): Long? {
    if (!has(key) || isNull(key)) return null
    return when (val value = opt(key)) {
        is Number -> value.toLong()
        is String -> value.trim().removePrefix("rbxassetid://").removePrefix("asset:").toLongOrNull()
        else -> null
    }
}