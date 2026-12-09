package com.chevstrap.rbx.utility.playtime

import com.chevstrap.rbx.App
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lightweight JSON-backed session store (matches the existing GamesHistoryStore pattern so no new
 * database dependency is required).
 */
object PlaytimeStore {

    private const val FILE_NAME = "playtime_sessions.json"
    private const val MAX_SESSIONS = 2_000

    private val lock = Any()

    fun record(session: PlaySession) {
        if (session.startedAt <= 0L || session.endedAt <= session.startedAt) return
        synchronized(lock) {
            val sessions = readAll().toMutableList()
            sessions.add(session)
            write(sessions)
        }
    }

    fun read(): List<PlaySession> = synchronized(lock) { readAll() }

    fun summary(now: Long = System.currentTimeMillis()): PlaytimeSummary =
        PlaytimeCalculator.summarize(read(), now)

    fun clear() {
        synchronized(lock) {
            val file = file() ?: return
            runCatching { file.delete() }
        }
    }

    private fun readAll(): List<PlaySession> {
        val file = file() ?: return emptyList()
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                PlaySession(
                    placeId = obj.optLong("placeId"),
                    universeId = obj.optLong("universeId"),
                    name = obj.optString("name"),
                    creator = obj.optString("creator"),
                    startedAt = obj.optLong("startedAt"),
                    endedAt = obj.optLong("endedAt")
                )
            }.filter { it.startedAt > 0L }
                .sortedBy { it.startedAt }
                .takeLast(MAX_SESSIONS)
        } catch (e: Exception) {
            App.logger.writeException("PlaytimeStore::readAll", e)
            emptyList()
        }
    }

    private fun write(sessions: List<PlaySession>) {
        val file = file() ?: return
        val array = JSONArray()
        sessions.sortedBy { it.startedAt }.takeLast(MAX_SESSIONS).forEach { session ->
            array.put(
                JSONObject()
                    .put("placeId", session.placeId)
                    .put("universeId", session.universeId)
                    .put("name", session.name)
                    .put("creator", session.creator)
                    .put("startedAt", session.startedAt)
                    .put("endedAt", session.endedAt)
            )
        }
        try {
            file.writeText(array.toString())
        } catch (e: Exception) {
            App.logger.writeException("PlaytimeStore::write", e)
        }
    }

    private fun file(): File? {
        val directory = App.appContext?.filesDir ?: return null
        return File(directory, FILE_NAME)
    }
}
