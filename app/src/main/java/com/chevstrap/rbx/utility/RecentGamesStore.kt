package com.chevstrap.rbx.utility

import com.chevstrap.rbx.App
import java.io.File

object RecentGamesStore {

    data class Entry(val name: String, val playedAtMillis: Long)

    private const val FILE_NAME = "recent_games.txt"
    private const val MAX_ENTRIES = 20

    fun record(name: String) {
        val trimmed = name.trim().ifBlank { return }
        val file = file() ?: return
        val now = System.currentTimeMillis()

        val entries = readAll()
            .filterNot { it.name.equals(trimmed, ignoreCase = true) }
            .toMutableList()

        entries.add(0, Entry(trimmed, now))

        val text = entries
            .take(MAX_ENTRIES)
            .joinToString("\n") {
                "${it.name.replace('\t', ' ')}\t${it.playedAtMillis}"
            }

        try {
            file.writeText(text)
        } catch (_: Exception) {
        }
    }

    fun read(limit: Int = 3): List<Entry> {
        return readAll().take(limit)
    }

    private fun readAll(): List<Entry> {
        val file = file() ?: return emptyList()

        return try {
            file.readLines().mapNotNull { line ->
                val parts = line.split("\t", limit = 2)
                if (parts.size != 2) return@mapNotNull null

                val playedAtMillis = parts[1].trim().toLongOrNull()
                    ?: return@mapNotNull null

                val gameName = parts[0].trim()
                if (gameName.isEmpty()) {
                    null
                } else {
                    Entry(gameName, playedAtMillis)
                }
            }.sortedByDescending { it.playedAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun file(): File? {
        val directory = App.appContext?.filesDir ?: return null
        return File(directory, FILE_NAME)
    }
}
