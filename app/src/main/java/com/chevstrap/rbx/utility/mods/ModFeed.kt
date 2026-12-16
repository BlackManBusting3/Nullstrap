package com.chevstrap.rbx.utility.mods

import com.chevstrap.rbx.App
import chevstrap.extensions.FileTool
import com.chevstrap.rbx.utility.HTTPFetcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class FeedMod(
    val name: String,
    val description: String,
    val downloadUrl: String,
    val target: String = "script",
    val author: String = ""
)

data class FeedResult(val mods: List<FeedMod>, val source: String, val updatedAt: Long, val offline: Boolean)

/**
 * Optional community mod feed. The feed is a JSON document of the shape:
 * { "mods": [ { "name": "...", "description": "...", "url": "...", "target": "font" } ] }
 */
object ModFeed {

    fun url(): String = App.config.data.modFeedUrl.trim()

    suspend fun fetch(url: String = url()): Result<List<FeedMod>> = fetchWithStatus(url).map { it.mods }

    suspend fun fetchWithStatus(url: String = url()): Result<FeedResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (url.isBlank()) error("No mod feed URL configured")
            val context = App.appContext ?: error("App context unavailable")
            val prefs = context.getSharedPreferences("mod_feed_cache", android.content.Context.MODE_PRIVATE)
            val cacheFile = File(context.filesDir, "community_mod_feed.json")
            try {
                val raw = HTTPFetcher.getJson(url).toString()
                val mods = parse(raw)
                val now = System.currentTimeMillis()
                runCatching {
                    FileTool.safeWrite(cacheFile, raw)
                    prefs.edit().putString("source", url).putLong("updated", now).apply()
                }.onFailure { App.logger.writeException("ModFeed::cache", it as? Exception ?: Exception(it)) }
                FeedResult(mods, url, now, false)
            } catch (e: Exception) {
                if (prefs.getString("source", null) != url || !cacheFile.exists()) throw e
                FeedResult(parse(FileTool.safeRead(cacheFile)), url, prefs.getLong("updated", 0L), true)
            }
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
