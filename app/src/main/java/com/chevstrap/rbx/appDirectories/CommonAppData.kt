package com.chevstrap.rbx.appDirectories

import android.content.pm.PackageManager
import com.chevstrap.rbx.App
import com.chevstrap.rbx.utility.PrivilegedShell
import com.chevstrap.rbx.utility.RootShell
import java.io.File

enum class RobloxAccessMode {
    DIRECT,
    ROOT,
    SHIZUKU,
    NONE
}

abstract class CommonAppData {
    abstract val executablePackage: String?

    private data class VirtualPaths(val at: Long, val paths: List<String>)
    private val virtualPathCache = mutableMapOf<String, VirtualPaths>()

    val executablePath: String?
        get() {
            try {
                val robloxDir = this.robloxDirectory
                if (robloxDir != null) {
                    return File(robloxDir, "appData").absolutePath
                }
            } catch (e: Exception) {
                App.logger.writeException("CommonAppData::getExecutablePath", e)
            }
            return null
        }

    val robloxDirectory: String?
        get() = getRobloxDirectory(includeFiles = true)

    fun getRobloxDirectory(includeFiles: Boolean): String? {
        val packageName = this.executablePackage ?: return null
        val candidates = getDataDirCandidates(packageName, includeFiles)

        App.logger.writeLine(
            "CommonAppData::getRobloxDirectory",
            "candidates for $packageName: $candidates"
        )

        candidates.firstOrNull { isDirectDirReadable(it) }?.let { return it }
        candidates.firstOrNull { isRootDirReadable(it) }?.let { return it }
        return candidates.firstOrNull()
    }

    fun isDirectAccessAvailable(): Boolean {
        return try {
            val path = getRobloxDirectory(false) ?: run {
                App.logger.writeLine("CommonAppData::isDirectAccessAvailable", "null path")
                return false
            }
            val dir = File(path)
            val exists = dir.exists()
            val isDir = dir.isDirectory
            val listOk = runCatching { dir.listFiles() != null }.getOrDefault(false)
            App.logger.writeLine("CommonAppData::isDirectAccessAvailable", "path=$path exists=$exists isDir=$isDir listOk=$listOk")
            exists && isDir && listOk
        } catch (e: Exception) {
            App.logger.writeException("CommonAppData::isDirectAccessAvailable", e)
            false
        }
    }

    fun isRootAccessAvailable(): Boolean {
        return try {
            if (!isRootAccessEnabledByConfig()) {
                App.logger.writeLine("CommonAppData::isRootAccessAvailable", "disabled by config")
                return false
            }
            val path = getRobloxDirectory(false) ?: run {
                App.logger.writeLine("CommonAppData::isRootAccessAvailable", "null path")
                return false
            }
            val granted = RootShell.isRootGranted()
            val exists = granted && RootShell.exists(path)
            App.logger.writeLine("CommonAppData::isRootAccessAvailable", "path=$path granted=$granted existsViaSu=$exists")
            exists
        } catch (e: Exception) {
            App.logger.writeException("CommonAppData::isRootAccessAvailable", e)
            false
        }
    }

    fun getAccessMode(): RobloxAccessMode {
        var rootCandidate: String? = null
        for (pkg in candidatePackages()) {
            val dir = getDataDirForPackage(pkg, includeFiles = false) ?: continue
            if (isDirectDirReadable(dir)) {
                App.logger.writeLine("CommonAppData::getAccessMode", "DIRECT via $pkg ($dir)")
                return RobloxAccessMode.DIRECT
            }
            if (rootCandidate == null && isRootDirReadable(dir)) {
                rootCandidate = pkg
            }
        }
        if (rootCandidate != null) {
            App.logger.writeLine("CommonAppData::getAccessMode", "ROOT via $rootCandidate")
            return RobloxAccessMode.ROOT
        }

        if (isDirectAccessAvailable()) return RobloxAccessMode.DIRECT
        if (isRootAccessAvailable()) return RobloxAccessMode.ROOT

        if (PrivilegedShell.isGranted()) {
            App.logger.writeLine("CommonAppData::getAccessMode", "SHIZUKU (uid=${PrivilegedShell.uid()}), data dirs not readable, using logcat")
            return RobloxAccessMode.SHIZUKU
        }

        if (isRootAccessEnabledByConfig() && RootShell.isRootGranted()) {
            App.logger.writeLine("CommonAppData::getAccessMode", "NONE; roblox packages visible to root: " + RootShell.installedRobloxPackages())
            RootShell.diagnoseAccess(KNOWN_ROBLOX_PACKAGES.map { "/data/data/$it" })
        } else {
            App.logger.writeLine("CommonAppData::getAccessMode", "NONE")
        }
        return RobloxAccessMode.NONE
    }

    fun executablePathForPackage(packageName: String): String? {
        return try {
            val robloxDir = getDataDirForPackage(packageName, includeFiles = true) ?: return null
            File(robloxDir, "appData").absolutePath
        } catch (e: Exception) {
            App.logger.writeException("CommonAppData::executablePathForPackage", e)
            null
        }
    }

    private fun candidatePackages(): List<String> = (listOfNotNull(executablePackage) + KNOWN_ROBLOX_PACKAGES).distinct()

    fun logDirsForAllPackages(): List<String> = candidatePackages().mapNotNull { pkg -> executablePathForPackage(pkg)?.let { "$it/logs" } }

    fun findWorkingPackage(): String? {
        for (pkg in candidatePackages()) {
            val dir = getDataDirForPackage(pkg, includeFiles = false) ?: continue
            if (isDirectDirReadable(dir)) return pkg
        }
        for (pkg in candidatePackages()) {
            val dir = getDataDirForPackage(pkg, includeFiles = false) ?: continue
            if (isRootDirReadable(dir)) return pkg
        }
        return try {
            executablePackage
        } catch (_: Exception) {
            null
        }
    }

    fun isAccessible(): Boolean = getAccessMode() != RobloxAccessMode.NONE

    fun getDataDirForPackage(packageName: String, includeFiles: Boolean): String? {
        val candidates = getDataDirCandidates(packageName, includeFiles)

        App.logger.writeLine(
            "CommonAppData::getDataDirForPackage",
            "candidates for $packageName: $candidates"
        )

        candidates.firstOrNull { isDirectDirReadable(it) }?.let { return it }
        candidates.firstOrNull { isRootDirReadable(it) }?.let { return it }
        return candidates.firstOrNull()
    }

    private fun getDataDirCandidates(packageName: String, includeFiles: Boolean): List<String> {
        val candidates = linkedSetOf<String>()

        fun addCandidate(path: String?) {
            if (path.isNullOrBlank()) return
            val value = if (includeFiles) {
                if (path.endsWith("/files")) path else "$path/files"
            } else {
                path.removeSuffix("/files")
            }
            candidates.add(value)
        }

        try {
            val dataDir = App.appContext!!.packageManager.getApplicationInfo(packageName, 0).dataDir
            addCandidate(dataDir)
        } catch (_: PackageManager.NameNotFoundException) {
        } catch (e: Exception) {
            App.logger.writeException("CommonAppData::getDataDirCandidates", e)
        }

        val self = App.appContext!!.packageName
        val filesDir = try {
            App.appContext!!.filesDir.absolutePath
        } catch (_: Exception) {
            null
        }

        if (filesDir != null) {
            addCandidate(filesDir.replace("/$self/", "/$packageName/"))

            Regex("""/virtual/data/user/[^/]+/""")
                .find(filesDir)
                ?.let { match ->
                    addCandidate(
                        filesDir.substring(
                            0,
                            match.range.last + 1
                        ) + packageName
                    )
                }

            Regex("""/virtual/data/""")
                .find(filesDir)
                ?.let { match ->
                    val prefix = filesDir.substring(
                        0,
                        match.range.last + 1
                    )
                    addCandidate("${prefix}user/0/$packageName")
                    addCandidate("${prefix}app/$packageName")
                }
        }

        virtualSpaceCandidates(packageName).forEach { addCandidate(it) }

        addCandidate("/data/data/$packageName")
        return candidates.toList()
    }

    @Synchronized
    private fun virtualSpaceCandidates(packageName: String): List<String> {
        val now = System.currentTimeMillis()
        val cached = virtualPathCache[packageName]
        if (cached != null && now - cached.at < 15_000L) return cached.paths
        if (!isRootAccessEnabledByConfig() || !RootShell.isRootGranted()) return emptyList()

        val quotedPackage = RootShell.esc(packageName)
        val patterns = listOf(
            "/data/data/*/virtual/data/user/*/$quotedPackage",
            "/data/user/0/*/virtual/data/user/*/$quotedPackage",
            "/data/data/*/virtual/data/user/0/$quotedPackage",
            "/data/user/0/*/virtual/data/user/0/$quotedPackage",
            "/data/data/*/virtual/app/$quotedPackage",
            "/data/user/0/*/virtual/app/$quotedPackage"
        )
        val command = "ls -d ${patterns.joinToString(" ")} 2>/dev/null | sort -u | head -40"

        val paths = try {
            RootShell.execAsRoot(command, 10_000L).stdout.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toList()
        } catch (e: Exception) {
            App.logger.writeException("CommonAppData::virtualSpaceCandidates", e)
            emptyList()
        }

        if (paths.isNotEmpty()) {
            virtualPathCache[packageName] = VirtualPaths(now, paths)
        }
        return paths
    }

    private fun isDirectDirReadable(dataDir: String): Boolean {
        return try {
            val dir = File(dataDir)
            dir.exists() && dir.isDirectory && runCatching { dir.listFiles() != null }.getOrDefault(false)
        } catch (_: Exception) {
            false
        }
    }

    private fun isRootDirReadable(dataDir: String): Boolean {
        return try {
            if (!isRootAccessEnabledByConfig()) return PrivilegedShell.execBytes("test -e ${RootShell.esc(dataDir)}", 8_000L)?.exitCode == 0
            RootShell.isRootGranted() && RootShell.exists(dataDir)
        } catch (_: Exception) {
            false
        }
    }

    private fun isRootAccessEnabledByConfig(): Boolean {
        return try {
            App.config.data.useRootAccess
        } catch (_: Exception) {
            true
        }
    }

    companion object {
        @JvmStatic
        val KNOWN_ROBLOX_PACKAGES: List<String> = listOf("com.roblox.client", "com.roblox.client.vnggames", "com.roblox.client.samsunggalaxy")
    }
}
