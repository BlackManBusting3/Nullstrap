package com.chevstrap.rbx.utility

import com.chevstrap.rbx.App
import java.io.File
import android.net.Uri
import android.provider.DocumentsContract

object AutoexecStore {

    const val DEFAULT_DIR = "/storage/emulated/0/Delta/Autoexecute"

    private const val LEGACY_FFLAGS_FILE = "NullstrapFFlags.lua"

    val dir: String
        get() = App.config.data.autoexecuteDir.ifBlank { DEFAULT_DIR }

    private fun tree(): Uri? = App.config.data.autoexecuteTreeUri.takeIf { it.isNotBlank() }?.let(Uri::parse)

    private fun documents(): Map<String, Uri> {
        val root = tree() ?: return emptyMap()
        val resolver = App.appContext?.contentResolver ?: return emptyMap()
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(root, DocumentsContract.getTreeDocumentId(root))
        val result = linkedMapOf<String, Uri>()
        val cursor = resolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?: throw IllegalStateException("Could not list autoexecute folder")
        cursor.use {
            while (it.moveToNext()) {
                val id = it.getString(0) ?: continue
                val name = it.getString(1) ?: continue
                result[name] = DocumentsContract.buildDocumentUriUsingTree(root, id)
            }
        }
        return result
    }

    fun isAvailable(): Boolean {
        if (tree() != null) return runCatching { documents(); true }.getOrDefault(false)
        if (File(dir).isDirectory) return true
        return rootAvailable() && RootShell.isDirectory(dir)
    }

    fun listFileNames(): Set<String> {
        if (tree() != null) return runCatching { documents().keys.toSet() }.getOrDefault(emptySet())
        val direct = try {
            File(dir).listFiles()?.map { it.name }?.toSet()
        } catch (_: Exception) {
            null
        }

        if (!direct.isNullOrEmpty()) return direct
        if (!rootAvailable()) return emptySet()

        return RootShell.listFileNames(dir).toSet()
    }

    fun exists(fileName: String): Boolean {
        if (tree() != null) return runCatching { documents().containsKey(fileName) }.getOrDefault(false)
        val file = File(dir, fileName)
        if (file.isFile) return true
        return rootAvailable() && RootShell.exists(file.absolutePath)
    }

    fun write(fileName: String, content: String): Boolean {
        if (tree() != null) return runCatching {
            require(fileName.isNotBlank() && !fileName.contains('/') && !fileName.contains('\\'))
            val root = tree()!!
            val resolver = App.appContext!!.contentResolver
            val parent = DocumentsContract.buildDocumentUriUsingTree(root, DocumentsContract.getTreeDocumentId(root))
            val target = documents()[fileName] ?: DocumentsContract.createDocument(resolver, parent, "text/plain", fileName) ?: return@runCatching false
            resolver.openOutputStream(target, "wt")?.use { it.write(content.toByteArray(Charsets.UTF_8)) } ?: return@runCatching false
            true
        }.getOrDefault(false)
        val file = File(dir, fileName)

        try {
            file.writeText(content)
            return true
        } catch (_: Exception) {
        }

        if (!rootAvailable()) return false

        return RootShell.execAsRoot("printf '%s' ${RootShell.esc(content)} > ${RootShell.esc(file.absolutePath)}").exitCode == 0
    }

    fun delete(fileName: String): Boolean {
        if (tree() != null) return runCatching {
            val target = documents()[fileName] ?: return@runCatching true
            DocumentsContract.deleteDocument(App.appContext!!.contentResolver, target)
        }.getOrDefault(false)
        val file = File(dir, fileName)

        try {
            if (file.delete()) return true
            if (File(dir).canRead() && !file.exists()) return true
        } catch (_: Exception) {
        }

        if (!rootAvailable()) return false

        return RootShell.execAsRoot("rm -f ${RootShell.esc(file.absolutePath)}").exitCode == 0
    }

    fun cleanupLegacyFFlags() {
        linkedSetOf(dir, DEFAULT_DIR).forEach { directory ->
            try {
                File(directory, LEGACY_FFLAGS_FILE).delete()
            } catch (_: Exception) {
            }
        }
    }

    fun read(fileName: String): String? {
        if (tree() != null) return runCatching {
            val target = documents()[fileName] ?: return@runCatching null
            App.appContext!!.contentResolver.openInputStream(target)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        val file = File(dir, fileName)

        try {
            if (file.isFile) return file.readText()
        } catch (_: Exception) {
        }

        if (!rootAvailable()) return null

        return try {
            String(RootShell.readFromOffset(file.absolutePath, 0))
        } catch (_: Exception) {
            null
        }
    }

    private fun rootAvailable(): Boolean {
        return App.config.data.useRootAccess && RootShell.isRootGranted()
    }
}
