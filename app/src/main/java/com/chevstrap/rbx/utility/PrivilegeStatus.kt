package com.chevstrap.rbx.utility

import android.content.Context
import android.content.pm.PackageManager
import com.chevstrap.rbx.App
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

object PrivilegeStatus {

    enum class Level { ACTIVE, WARNING, INACTIVE }

    data class Status(val text: String, val detail: String, val level: Level)

    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    private val ROOT_MANAGERS = linkedMapOf("me.weishu.kernelsu" to "KernelSU", "com.rifsxd.ksunext" to "KernelSU Next", "com.sukisu.ultra" to "SukiSU Ultra", "me.bmax.apatch" to "APatch", "com.topjohnwu.magisk" to "Magisk")

    fun shizuku(context: Context): Status {
        val installed = isInstalled(context, SHIZUKU_PACKAGE)
        val running = PrivilegedShell.isAvailable()

        if (!running) {
            return if (installed) Status("Not running", "Shizuku is installed but the service is not started.", Level.WARNING)
            else Status("Not installed", "Install and start Shizuku to use it.", Level.INACTIVE)
        }

        if (!PrivilegedShell.isGranted()) return Status("No permission", "Shizuku is running. Tap to grant NullStrap permission.", Level.WARNING)

        val mode = when (runCatching { Shizuku.getUid() }.getOrDefault(-1)) {
            0 -> "root"
            2000 -> "ADB"
            else -> "unknown"
        }
        return Status("Active", "Shizuku is running in $mode mode and permission is granted.", Level.ACTIVE)
    }

    fun root(context: Context): Status {
        val suVersion = suVersion()
        val provider = providerFromVersion(suVersion) ?: ROOT_MANAGERS.entries.firstOrNull { isInstalled(context, it.key) }?.value

        if (suVersion == null && !RootShell.isSuBinaryPresent()) {
            return if (provider != null) Status("Not granted", "$provider is installed but su is not available to NullStrap. Allow it in the $provider superuser list.", Level.WARNING)
            else Status("Not detected", "No root solution was found on this device.", Level.INACTIVE)
        }

        val name = provider ?: "Root"
        if (!App.config.data.useRootAccess) return Status("$name detected", "Enable root access below to let NullStrap use su.", Level.WARNING)

        return if (suGranted()) Status("$name active", "Superuser access is granted via $name.", Level.ACTIVE)
        else Status("Not granted", "$name was found but superuser access was denied. Tap to request it again.", Level.WARNING)
    }

    fun suGranted(): Boolean {
        return try {
            val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            if (!p.waitFor(15, TimeUnit.SECONDS)) {
                p.destroyForcibly()
                return false
            }
            p.exitValue() == 0 && p.inputStream.bufferedReader().readText().contains("uid=0")
        } catch (_: Exception) {
            false
        }
    }

    private fun providerFromVersion(version: String?): String? {
        val v = version?.lowercase() ?: return null
        return when {
            v.contains("ksunext") || v.contains("kernelsu next") -> "KernelSU Next"
            v.contains("sukisu") -> "SukiSU Ultra"
            v.contains("kernelsu") -> "KernelSU"
            v.contains("apatch") -> "APatch"
            v.contains("magisk") -> "Magisk"
            else -> null
        }
    }

    private fun suVersion(): String? {
        return try {
            val p = Runtime.getRuntime().exec(arrayOf("su", "-v"))
            if (!p.waitFor(3, TimeUnit.SECONDS)) {
                p.destroyForcibly()
                return null
            }
            p.inputStream.bufferedReader().readText().trim().takeIf { p.exitValue() == 0 && it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    private fun isInstalled(context: Context, pkg: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }
}