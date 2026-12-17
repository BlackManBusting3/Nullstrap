package com.chevstrap.rbx.utility.playtime

import com.chevstrap.rbx.App
import chevstrap.extensions.FileTool
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lightweight JSON-backed session store (matches the existing GamesHistoryStore pattern so no new
 * database dependency is required).
 */
object PlaytimeStore {

    private const val FILE_NAME = "playtime_sessions.json"

    private val lock = Any()
    private var cachedSessions: List<PlaySession>? = null

    fun record(session: PlaySession) {
        if (session.startedAt <= 0L || session.endedAt <= session.startedAt) return
        synchronized(lock) {
            val sessions = readAll().toMutableList()
            if (sessions.any { it.placeId == session.placeId && it.startedAt == session.startedAt && it.endedAt > session.endedAt }) return
            sessions.removeAll { it.placeId == session.placeId && it.startedAt == session.startedAt }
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
            runCatching { File(file.path + ".bak").delete() }
            cachedSessions = null
        }
    }

    private fun readAll(): List<PlaySession> {
        cachedSessions?.let { return it }
        val file = file() ?: return emptyList()
        if (!file.exists() && !File(file.path + ".bak").exists()) return emptyList<PlaySession>().also { cachedSessions = it }
        return try {
            val array = JSONArray(FileTool.safeRead(file))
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
                .sortedBy { it.startedAt }.also { cachedSessions = it }
        } catch (e: Exception) {
            App.logger.writeException("PlaytimeStore::readAll", e)
            runCatching { if (file.exists()) file.copyTo(File(file.path + ".corrupt-" + System.currentTimeMillis())) }
            emptyList()
        }
    }

    private fun write(sessions: List<PlaySession>) {
        val file = file() ?: return
        val array = JSONArray()
        val sorted = sessions.sortedBy { it.startedAt }
        sorted.forEach { session ->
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
            FileTool.safeWrite(file, array.toString())
            cachedSessions = sorted
        } catch (e: Exception) {
            App.logger.writeException("PlaytimeStore::write", e)
        }
    }

    private fun file(): File? {
        val directory = App.appContext?.filesDir ?: return null
        return File(directory, FILE_NAME)
    }
}
