package com.chevstrap.rbx.utility

import com.chevstrap.rbx.App
import com.chevstrap.rbx.enums.ServerType
import com.chevstrap.rbx.models.entities.ActivityData
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object GamesHistoryStore {

    data class Entry(
        val key: String,
        val placeId: Long,
        val universeId: Long,
        val jobId: String,
        val serverType: ServerType,
        val name: String,
        val creator: String,
        val thumbnailUrl: String,
        val timeJoined: Long,
        val timeLeft: Long
    ) {
        fun rejoin(context: android.content.Context) {
            val data = ActivityData("")
            data.placeId = placeId
            data.jobId = jobId
            data.rejoinServer(context)
        }
    }

    private const val FILE_NAME = "games_history.json"
    private const val MAX_ENTRIES = 100
    private val lock = Any()

    fun keyOf(data: ActivityData): String = "${data.jobId.orEmpty()}|${data.timeJoined?.time ?: 0L}"

    fun upsert(data: ActivityData) {
        if (data.placeId == 0L || data.timeJoined == null) return
        val details = data.universeDetails?.data
        synchronized(lock) {
            val entries = readAll().toMutableList()
            val key = keyOf(data)
            val existing = entries.firstOrNull { it.key == key }
            entries.removeAll { it.key == key }
            entries.add(0, Entry(
                key,
                data.placeId,
                data.universeId,
                data.jobId.orEmpty(),
                data.serverType,
                details?.name?.takeIf { it.isNotBlank() } ?: existing?.name.orEmpty(),
                details?.creator?.name?.takeIf { it.isNotBlank() } ?: existing?.creator.orEmpty(),
                data.universeDetails?.thumbnail?.imageUrl?.takeIf { it.isNotBlank() } ?: existing?.thumbnailUrl.orEmpty(),
                data.timeJoined?.time ?: 0L,
                data.timeLeft?.time ?: 0L
            ))
            write(entries)
        }
    }

    fun remove(data: ActivityData) {
        synchronized(lock) {
            val key = keyOf(data)
            val entries = readAll()
            if (entries.any { it.key == key }) write(entries.filterNot { it.key == key })
        }
    }

    fun read(limit: Int = MAX_ENTRIES): List<Entry> = synchronized(lock) { readAll().take(limit) }

    fun recentGames(limit: Int): List<Entry> = uniqueGames(read(), limit)

    internal fun uniqueGames(entries: List<Entry>, limit: Int): List<Entry> {
        val knownUniverses = entries.filter { it.universeId != 0L }
            .associate { it.placeId to it.universeId }
        val newestFirst = entries.sortedByDescending { it.timeJoined }
        return newestFirst.groupBy { entry ->
            val universe = entry.universeId.takeIf { it != 0L } ?: knownUniverses[entry.placeId]
            if (universe != null) "universe:$universe" else "place:${entry.placeId}"
        }.values.map { sessions ->
            val latest = sessions.first()
            latest.copy(
                name = latest.name.ifBlank { sessions.firstOrNull { it.name.isNotBlank() }?.name.orEmpty() },
                creator = latest.creator.ifBlank { sessions.firstOrNull { it.creator.isNotBlank() }?.creator.orEmpty() },
                thumbnailUrl = latest.thumbnailUrl.ifBlank { sessions.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl.orEmpty() }
            )
        }.take(limit.coerceAtLeast(0))
    }

    private fun readAll(): List<Entry> {
        val file = file() ?: return emptyList()
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                Entry(
                    obj.optString("key"),
                    obj.optLong("placeId"),
                    obj.optLong("universeId"),
                    obj.optString("jobId"),
                    runCatching { ServerType.valueOf(obj.optString("serverType")) }.getOrDefault(ServerType.PUBLIC),
                    obj.optString("name"),
                    obj.optString("creator"),
                    obj.optString("thumbnailUrl"),
                    obj.optLong("timeJoined"),
                    obj.optLong("timeLeft")
                )
            }.sortedByDescending { it.timeJoined }
        } catch (e: Exception) {
            App.logger.writeException("GamesHistoryStore::readAll", e)
            emptyList()
        }
    }

    private fun write(entries: List<Entry>) {
        val file = file() ?: return
        val array = JSONArray()
        entries.sortedByDescending { it.timeJoined }.take(MAX_ENTRIES).forEach {
            array.put(JSONObject()
                .put("key", it.key)
                .put("placeId", it.placeId)
                .put("universeId", it.universeId)
                .put("jobId", it.jobId)
                .put("serverType", it.serverType.name)
                .put("name", it.name)
                .put("creator", it.creator)
                .put("thumbnailUrl", it.thumbnailUrl)
                .put("timeJoined", it.timeJoined)
                .put("timeLeft", it.timeLeft))
        }
        try {
            file.writeText(array.toString())
        } catch (e: Exception) {
            App.logger.writeException("GamesHistoryStore::write", e)
        }
    }

    private fun file(): File? {
        val directory = App.appContext?.filesDir ?: return null
        return File(directory, FILE_NAME)
    }
}
