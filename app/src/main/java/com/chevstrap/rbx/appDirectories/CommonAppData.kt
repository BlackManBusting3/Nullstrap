package com.chevstrap.rbx.appDirectories

import android.content.pm.PackageManager
import com.chevstrap.rbx.App
import com.chevstrap.rbx.utility.RootShell
import java.io.File

enum class RobloxAccessMode {
    DIRECT,
    ROOT,
    NONE
}

abstract class CommonAppData {
    abstract val executablePackage: String?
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

        try {
            val dataDir = App.appContext!!
                .packageManager
                .getApplicationInfo(packageName, 0)
                .dataDir

            if (dataDir != null) {
                return if (includeFiles) {
                    File(dataDir, "files").absolutePath
                } else {
                    File(dataDir).absolutePath
                }
            } else {
                App.logger.writeLine(
                    "CommonAppData::getRobloxDirectory",
                    "dataDir is null"
                )
            }
        } catch (e: PackageManager.NameNotFoundException) {
            App.logger.writeLine(
                "CommonAppData::getRobloxDirectory",
                "failed getting package $packageName (missing <queries> entry or not installed)"
            )
            App.logger.writeException(
                "CommonAppData::getRobloxDirectory",
                e
            )
        }

        val fallback = App.appContext!!.filesDir.absolutePath
            .replace(
                "/" + App.appContext!!.packageName + "/",
                "/$packageName/"
            )

        val result = if (includeFiles) "$fallback/" else fallback.removeSuffix("/files")
        App.logger.writeLine("CommonAppData::getRobloxDirectory", "using fallback path for $packageName: $result")
        return result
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
            val visiblePackage = rootVisibleRobloxPackage()
            if (visiblePackage != null) {
                App.logger.writeLine(
                    "CommonAppData::isRootAccessAvailable",
                    "ROOT via installed package $visiblePackage"
                )
                return true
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
        for (pkg in KNOWN_ROBLOX_PACKAGES) {
            val dir = getDataDirForPackage(pkg, includeFiles = false) ?: continue
            if (isDirectDirReadable(dir)) {
                App.logger.writeLine("CommonAppData::getAccessMode", "DIRECT via $pkg ($dir)")
                return RobloxAccessMode.DIRECT
            }
        }

        val rootVisiblePackage = rootVisibleRobloxPackage()
        if (rootVisiblePackage != null) {
            App.logger.writeLine(
                "CommonAppData::getAccessMode",
                "ROOT via installed package $rootVisiblePackage"
            )
            return RobloxAccessMode.ROOT
        }

        for (pkg in KNOWN_ROBLOX_PACKAGES) {
            val dir = getDataDirForPackage(pkg, includeFiles = false) ?: continue
            if (isRootDirReadable(dir)) {
                App.logger.writeLine("CommonAppData::getAccessMode", "ROOT via $pkg ($dir)")
                return RobloxAccessMode.ROOT
            }
        }

        if (isDirectAccessAvailable()) return RobloxAccessMode.DIRECT
        if (isRootAccessAvailable()) return RobloxAccessMode.ROOT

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

    fun logDirsForAllPackages(): List<String> = KNOWN_ROBLOX_PACKAGES.mapNotNull { pkg -> executablePathForPackage(pkg)?.let { "$it/logs" } }

    fun findWorkingPackage(): String? {
        for (pkg in KNOWN_ROBLOX_PACKAGES) {
            val dir = getDataDirForPackage(pkg, includeFiles = false) ?: continue
            if (isDirectDirReadable(dir)) return pkg
        }
        rootVisibleRobloxPackage()?.let { return it }
        for (pkg in KNOWN_ROBLOX_PACKAGES) {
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
        try {
            val dataDir = App.appContext!!.packageManager.getApplicationInfo(packageName, 0).dataDir
            if (dataDir != null) {
                return if (includeFiles) File(dataDir, "files").absolutePath else File(dataDir).absolutePath
            }
        } catch (_: PackageManager.NameNotFoundException) {
        } catch (e: Exception) {
            App.logger.writeException("CommonAppData::getDataDirForPackage", e)
        }

        val guess = try {
            val fb = App.appContext!!.filesDir.absolutePath.replace("/" + App.appContext!!.packageName + "/", "/$packageName/")
            if (includeFiles) fb else fb.removeSuffix("/files")
        } catch (_: Exception) {
            null
        }

        val canonical = if (includeFiles) "/data/data/$packageName/files" else "/data/data/$packageName"
        return when {
            guess == null -> canonical
            guess.startsWith("/data/user/") -> canonical
            else -> guess
        }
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
            if (!isRootAccessEnabledByConfig()) return false
            RootShell.isRootGranted() && RootShell.exists(dataDir)
        } catch (_: Exception) {
            false
        }
    }

    private fun rootVisibleRobloxPackage(): String? {
        return try {
            if (!isRootAccessEnabledByConfig()) return null
            if (!RootShell.isRootGranted()) return null

            val installed = RootShell.installedRobloxPackages()
            if (installed.isEmpty()) return null

            val preferred = try {
                executablePackage
            } catch (_: Exception) {
                null
            }

            val ordered = listOfNotNull(preferred) +
                KNOWN_ROBLOX_PACKAGES.filter { it != preferred }

            ordered.firstOrNull { pkg ->
                installed.any { it.equals(pkg, ignoreCase = true) }
            }
        } catch (e: Exception) {
            App.logger.writeException("CommonAppData::rootVisibleRobloxPackage", e)
            null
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