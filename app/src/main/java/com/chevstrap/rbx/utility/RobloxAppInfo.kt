package com.chevstrap.rbx.utility

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.chevstrap.rbx.ConfigManager
import com.chevstrap.rbx.appDirectories.RobloxClientData
import com.chevstrap.rbx.enums.LaunchMode

object RobloxAppInfo {

    data class Entry(val mode: LaunchMode, val packageName: String, val versionName: String?, val versionCode: Long?) {
        val installed: Boolean get() = versionName != null
    }

    private val PACKAGES = mapOf(LaunchMode.Global to "com.roblox.client", LaunchMode.VNG to "com.roblox.client.vnggames", LaunchMode.GalaxyStore to "com.roblox.client.samsunggalaxy")

    fun selectedMode(): LaunchMode {
        val pkg = RobloxClientData().executablePackage
        return PACKAGES.entries.firstOrNull { it.value == pkg }?.key ?: ConfigManager.RobloxAppTypes.keys.first()
    }

    fun all(context: Context): List<Entry> = PACKAGES.map { (mode, pkg) -> read(context, mode, pkg) }

    private fun read(context: Context, mode: LaunchMode, pkg: String): Entry {
        return try {
            val info = context.packageManager.getPackageInfo(pkg, 0)
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
            Entry(mode, pkg, info.versionName ?: "Unknown", code)
        } catch (_: PackageManager.NameNotFoundException) {
            Entry(mode, pkg, null, null)
        }
    }
}