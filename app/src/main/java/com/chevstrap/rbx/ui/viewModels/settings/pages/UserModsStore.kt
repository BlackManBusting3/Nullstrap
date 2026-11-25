package com.chevstrap.rbx.ui.viewModels.settings.pages

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.chevstrap.rbx.App
import com.chevstrap.rbx.Paths
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class UserMod(
    val fileName: String,
    val name: String,
    val description: String,
    val loadstring: String
)

object UserModsStore {
    private const val INDEX_FILE = "mods.json"
    private const val MOD_FOLDER = "ChevstrapMods"
    private const val MOD_EXTENSION = ".txt"
    private const val KEY_FILE_NAME = "fileName"
    private const val KEY_NAME = "name"
    private const val KEY_DESCRIPTION = "description"

    private val modsRelativePath = "${Environment.DIRECTORY_DOWNLOADS}/$MOD_FOLDER/"

    private data class ModMetadata(
        val name: String,
        val description: String
    )

    private data class ModFile(
        val fileName: String,
        val content: String
    )

    fun list(): List<UserMod> {
        val metadata = readIndex()

        return listModFiles()
            .map { file ->
                val entry = metadata.entries
                    .firstOrNull { it.key.equals(file.fileName, ignoreCase = true) }
                    ?.value
                val displayName = entry?.name?.takeIf { it.isNotBlank() }
                    ?: file.fileName.removeSuffix(MOD_EXTENSION)

                UserMod(
                    fileName = file.fileName,
                    name = displayName,
                    description = entry?.description.orEmpty(),
                    loadstring = file.content
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun save(name: String, description: String, loadstring: String): String? {
        val displayName = name.trim()

        if (displayName.isEmpty()) return "invalid_name"

        val script = loadstring.trim()

        if (script.isEmpty()) return "invalid_loadstring"

        val sanitized = sanitizeFileName(displayName)

        if (sanitized.isEmpty()) return "invalid_name"

        val fileName = sanitized + MOD_EXTENSION
        val index = readIndex()

        if (hasModFile(fileName)) return "duplicate_name"

        if (!writeModFile(fileName, script)) return "write_failed"

        index[fileName] = ModMetadata(displayName, description.trim())

        if (!writeIndex(index)) {
            deleteModFile(fileName)
            return "write_failed"
        }

        return null
    }

    fun update(
        originalFileName: String,
        name: String,
        description: String,
        loadstring: String
    ): String? {
        val previous = listModFiles()
            .firstOrNull { it.fileName.equals(originalFileName, ignoreCase = true) }
            ?: return "write_failed"

        val displayName = name.trim()

        if (displayName.isEmpty()) return "invalid_name"

        val script = loadstring.trim()

        if (script.isEmpty()) return "invalid_loadstring"

        val sanitized = sanitizeFileName(displayName)

        if (sanitized.isEmpty()) return "invalid_name"

        val requestedFileName = sanitized + MOD_EXTENSION
        val isRename = !requestedFileName.equals(originalFileName, ignoreCase = true)
        val targetFileName = if (isRename) requestedFileName else originalFileName
        val index = readIndex()

        if (isRename && hasModFile(requestedFileName, originalFileName)) {
            return "duplicate_name"
        }

        if (!writeModFile(targetFileName, script)) {
            writeModFile(originalFileName, previous.content)
            return "write_failed"
        }

        if (isRename && !deleteModFile(originalFileName)) {
            deleteModFile(targetFileName)
            return "write_failed"
        }

        index.keys
            .filter { it.equals(originalFileName, ignoreCase = true) }
            .forEach { index.remove(it) }
        index[targetFileName] = ModMetadata(displayName, description.trim())

        if (!writeIndex(index)) {
            if (writeModFile(originalFileName, previous.content) && isRename) {
                deleteModFile(targetFileName)
            }

            return "write_failed"
        }

        return null
    }

    fun delete(fileName: String): Boolean {
        if (!deleteModFile(fileName)) return false

        val index = readIndex()
        val metadataChanged = index.keys
            .filter { it.equals(fileName, ignoreCase = true) }
            .onEach { index.remove(it) }
            .isNotEmpty()

        return !metadataChanged || writeIndex(index)
    }

    fun sanitizeFileName(name: String): String {
        var value = name.trim()

        value = value.replace(INVALID_CHARACTERS, "_")
        value = value.replace(WHITESPACE, " ")
        value = value.trim()

        if (value.isEmpty() || value.all { it == '.' }) return ""

        value = value.take(80).trim()

        return value
    }

    private val INVALID_CHARACTERS = Regex("[\\\\/:*?\"<>|]")
    private val WHITESPACE = Regex("\\s+")

    private fun listModFiles(): List<ModFile> {
        val context = App.appContext ?: return emptyList()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME
            )
            val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
            val result = mutableListOf<ModFile>()

            try {
                resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    arrayOf(modsRelativePath),
                    null
                )?.use { cursor ->
                    val idColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameColumn =
                        cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)

                    while (cursor.moveToNext()) {
                        val fileName = cursor.getString(nameColumn) ?: continue

                        if (!fileName.endsWith(MOD_EXTENSION, ignoreCase = true)) continue

                        val uri = ContentUris.withAppendedId(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                            cursor.getLong(idColumn)
                        )
                        val content = readContent(resolver, uri) ?: continue

                        result.add(ModFile(fileName, content))
                    }
                }
            } catch (_: Exception) {
            }

            return result
        }

        val directory = legacyModsDirectory() ?: return emptyList()

        return directory.listFiles { file ->
            file.isFile && file.name.endsWith(MOD_EXTENSION, ignoreCase = true)
        }?.mapNotNull { file ->
            try {
                ModFile(file.name, file.readText())
            } catch (_: Exception) {
                null
            }
        } ?: emptyList()
    }

    private fun hasModFile(fileName: String, ignoreFileName: String? = null): Boolean {
        if (ignoreFileName != null && fileName.equals(ignoreFileName, ignoreCase = true)) {
            return false
        }

        return listModFiles().any { it.fileName.equals(fileName, ignoreCase = true) }
    }

    private fun writeModFile(fileName: String, content: String): Boolean {
        val context = App.appContext ?: return false

        if (hasModFile(fileName) && !deleteModFile(fileName)) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, modsRelativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val uri = try {
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            } catch (_: Exception) {
                null
            } ?: return false

            return try {
                resolver.openOutputStream(uri)?.use { output ->
                    output.write(content.toByteArray())
                } ?: return false

                val pendingComplete = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }

                if (resolver.update(uri, pendingComplete, null, null) <= 0) {
                    try {
                        resolver.delete(uri, null, null)
                    } catch (_: Exception) {
                    }
                    return false
                }

                true
            } catch (_: Exception) {
                try {
                    resolver.delete(uri, null, null)
                } catch (_: Exception) {
                }
                false
            }
        }

        val directory = legacyModsDirectory() ?: return false

        if (!directory.exists() && !directory.mkdirs()) return false

        return try {
            File(directory, fileName).writeText(content)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun deleteModFile(fileName: String): Boolean {
        val context = App.appContext ?: return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME
            )
            val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
            val uris = mutableListOf<Uri>()

            try {
                resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    arrayOf(modsRelativePath),
                    null
                )?.use { cursor ->
                    val idColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameColumn =
                        cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)

                    while (cursor.moveToNext()) {
                        val name = cursor.getString(nameColumn) ?: continue

                        if (!name.equals(fileName, ignoreCase = true)) continue

                        uris.add(
                            ContentUris.withAppendedId(
                                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                                cursor.getLong(idColumn)
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                return false
            }

            if (uris.isEmpty()) return false

            var deleted = true

            for (uri in uris) {
                try {
                    if (resolver.delete(uri, null, null) <= 0) deleted = false
                } catch (_: Exception) {
                    deleted = false
                }
            }

            return deleted
        }

        val directory = legacyModsDirectory() ?: return false
        val file = File(directory, fileName)

        if (!file.exists()) return true

        return try {
            file.delete()
        } catch (_: Exception) {
            false
        }
    }

    private fun readContent(resolver: ContentResolver, uri: Uri): String? {
        return try {
            resolver.openInputStream(uri)?.use { input ->
                input.bufferedReader().use { it.readText() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun legacyModsDirectory(): File? {
        val base = try {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        } catch (_: Exception) {
            return null
        }

        return File(base, MOD_FOLDER)
    }

    private fun indexFile(): File {
        val base = App.appContext?.filesDir ?: File(Paths.localAppData)
        return File(base, INDEX_FILE)
    }

    private fun readIndex(): MutableMap<String, ModMetadata> {
        val result = mutableMapOf<String, ModMetadata>()
        val file = indexFile()

        if (!file.isFile) return result

        try {
            val array = JSONArray(file.readText())

            for (i in 0 until array.length()) {
                val entry = array.optJSONObject(i) ?: continue
                val fileName = entry.optString(KEY_FILE_NAME)

                if (fileName.isEmpty()) continue

                result[fileName] = ModMetadata(
                    name = entry.optString(KEY_NAME),
                    description = entry.optString(KEY_DESCRIPTION)
                )
            }
        } catch (_: Exception) {
        }

        return result
    }

    private fun writeIndex(entries: Map<String, ModMetadata>): Boolean {
        val array = JSONArray()

        entries.entries
            .sortedBy { it.key.lowercase() }
            .forEach { (fileName, metadata) ->
                val entry = JSONObject()

                entry.put(KEY_FILE_NAME, fileName)
                entry.put(KEY_NAME, metadata.name)
                entry.put(KEY_DESCRIPTION, metadata.description)
                array.put(entry)
            }

        return try {
            val file = indexFile()
            file.parentFile?.mkdirs()
            file.writeText(array.toString())
            true
        } catch (_: Exception) {
            false
        }
    }
}
