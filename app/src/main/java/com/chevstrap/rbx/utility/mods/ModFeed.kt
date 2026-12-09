package com.chevstrap.rbx.utility.mods

import com.chevstrap.rbx.App
import com.chevstrap.rbx.utility.HTTPFetcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class FeedMod(
    val name: String,
    val description: String,
    val downloadUrl: String,
    val target: String = "script",
    val author: String = ""
)

/**
 * Optional community mod feed. The feed is a JSON document of the shape:
 * { "mods": [ { "name": "...", "description": "...", "url": "...", "target": "font" } ] }
 */
object ModFeed {

    fun url(): String = App.config.data.modFeedUrl.trim()

    suspend fun fetch(url: String = url()): Result<List<FeedMod>> = withContext(Dispatchers.IO) {
        runCatching {
            if (url.isBlank()) error("No mod feed URL configured")
            val response = HTTPFetcher.getJson(url)
            parse(response.toString())
        }
    }

    fun parse(raw: String): List<FeedMod> {
        val root = JSONObject(raw)
        val array = root.optJSONArray("mods")
            ?: root.optJSONArray("items")
            ?: JSONArray()
        val result = ArrayList<FeedMod>(array.length())
        for (index in 0 until array.length()) {
            val entry = array.optJSONObject(index) ?: continue
            val name = entry.optString("name").trim()
            val url = entry.optString("url")
                .ifBlank { entry.optString("downloadUrl") }
                .trim()
            if (name.isEmpty() || url.isEmpty()) continue
            result.add(
                FeedMod(
                    name = name,
                    description = entry.optString("description"),
                    downloadUrl = url,
                    target = entry.optString("target").ifBlank { "script" },
                    author = entry.optString("author")
                )
            )
        }
        return result
    }

    suspend fun download(mod: FeedMod): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val response = HTTPFetcher.getRawText(mod.downloadUrl)
            if (response.isBlank()) error("Empty mod download")
            response
        }
    }
}
