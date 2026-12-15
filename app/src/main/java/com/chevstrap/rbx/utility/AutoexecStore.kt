package com.chevstrap.rbx.utility

import com.chevstrap.rbx.App
import java.io.File

object AutoexecStore {

    const val DEFAULT_DIR = "/storage/emulated/0/Delta/Autoexecute"

    private const val LEGACY_FFLAGS_FILE = "NullstrapFFlags.lua"

    val dir: String
        get() = App.config.data.autoexecuteDir.ifBlank { DEFAULT_DIR }

    fun isAvailable(): Boolean {
        if (File(dir).isDirectory) return true
        return rootAvailable() && RootShell.isDirectory(dir)
    }

    fun listFileNames(): Set<String> {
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
        val file = File(dir, fileName)
        if (file.isFile) return true
        return rootAvailable() && RootShell.exists(file.absolutePath)
    }

    fun write(fileName: String, content: String) {
        val file = File(dir, fileName)

        try {
            file.writeText(content)
            return
        } catch (_: Exception) {
        }

        if (!rootAvailable()) return

        RootShell.execAsRoot("printf '%s' ${RootShell.esc(content)} > ${RootShell.esc(file.absolutePath)}")
    }

    fun delete(fileName: String) {
        val file = File(dir, fileName)

        try {
            if (file.delete()) return
        } catch (_: Exception) {
        }

        if (!rootAvailable()) return

        RootShell.execAsRoot("rm -f ${RootShell.esc(file.absolutePath)}")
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