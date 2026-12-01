package com.chevstrap.rbx.utility

import com.chevstrap.rbx.App
import java.io.File
import java.util.concurrent.TimeUnit

object RootShell {
    private const val TAG = "RootShell"
    private const val DEFAULT_TIMEOUT_MS = 10_000L
    private const val ROOT_CACHE_MS = 30_000L
    private const val ROBLOX_PROBE_PATH = "/data/data/com.roblox.client"

    data class CommandResult(val exitCode: Int, val stdout: String, val stderr: String)

    class RawResult(val exitCode: Int, val stdout: ByteArray, val stderr: ByteArray)

    enum class SuMode {
        PLAIN,
        MM,
        NSENTER
    }

    private class RawSuResult(val exitCode: Int, val stdout: String) {
        fun isUidZero(): Boolean = exitCode == 0 && stdout.contains("uid=0")
    }

    @Volatile
    private var cachedRootGranted: Boolean? = null

    @Volatile
    private var cachedAt: Long = 0L

    @Volatile
    private var cachedSuMode: SuMode? = null

    @JvmStatic
    fun esc(arg: String): String = "'" + arg.replace("'", "'\"'\"'") + "'"

    @JvmStatic
    fun isSuBinaryPresent(): Boolean {
        val knownPaths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/magisk/.core/bin/su", "/data/adb/magisk/busybox/su")
        if (knownPaths.any { File(it).exists() }) return true

        return try {
            val p = Runtime.getRuntime().exec(arrayOf("which", "su"))
            if (!p.waitFor(3, TimeUnit.SECONDS)) {
                p.destroyForcibly()
                return false
            }
            p.exitValue() == 0
        } catch (_: Exception) {
            false
        }
    }

    @JvmStatic
    @Synchronized
    fun isRootGranted(force: Boolean = false): Boolean {
        if (PrivilegedShell.isGranted()) {
            if (cachedRootGranted != true) {
                cachedSuMode = null
                App.logger.writeLine("$TAG::isRootGranted", "root access granted via Shizuku; resetting cached su mode")
            }
            cachedRootGranted = true
            cachedAt = System.currentTimeMillis()
            App.logger.writeLine("$TAG::isRootGranted", "granted via Shizuku")
            return true
        }

        val now = System.currentTimeMillis()
        if (!force && cachedRootGranted != null && now - cachedAt < ROOT_CACHE_MS) {
            return cachedRootGranted == true
        }

        val granted = try {
            val res = execAsRoot("id", 8_000L)
            res.exitCode == 0 && res.stdout.contains("uid=0")
        } catch (e: Exception) {
            App.logger.writeException("$TAG::isRootGranted", e)
            false
        }

        if (granted && cachedRootGranted != true) {
            cachedSuMode = null
            App.logger.writeLine("$TAG::isRootGranted", "root access granted; resetting cached su mode")
        }

        cachedRootGranted = granted
        cachedAt = now
        App.logger.writeLine("$TAG::isRootGranted", "root granted=$granted")
        return granted
    }

    @JvmStatic
    fun requestRootPermission(): Boolean {
        clearCache()
        PrivilegedShell.requestPermission()
        return isRootGranted(force = true)
    }

    @JvmStatic
    fun clearCache() {
        cachedRootGranted = null
        cachedAt = 0L
        cachedSuMode = null
    }

    @JvmStatic
    @Synchronized
    fun detectSuMode(force: Boolean = false): SuMode {
        if (!force) cachedSuMode?.let { return it }

        val pathProbe = "id && test -e $ROBLOX_PROBE_PATH"
        val mmUid = rawSu(arrayOf("su", "-mm", "-c", "id"))
        val nsUid = rawSu(arrayOf("su", "-c", "nsenter -t 1 -m -- id"))
        val plainUid = rawSu(arrayOf("su", "-c", "id"))
        val mmPath = if (mmUid.isUidZero()) rawSu(arrayOf("su", "-mm", "-c", pathProbe)) else null
        val nsPath = if (nsUid.isUidZero()) rawSu(arrayOf("su", "-c", "nsenter -t 1 -m -- sh -c ${esc(pathProbe)}")) else null
        val plainPath = if (plainUid.isUidZero()) rawSu(arrayOf("su", "-c", pathProbe)) else null

        val detected = when {
            mmPath?.isUidZero() == true -> SuMode.MM
            nsPath?.isUidZero() == true -> SuMode.NSENTER
            plainPath?.isUidZero() == true -> SuMode.PLAIN
            mmUid.isUidZero() -> SuMode.MM
            nsUid.isUidZero() -> SuMode.NSENTER
            plainUid.isUidZero() -> SuMode.PLAIN
            else -> null
        }

        if (detected == null) {
            cachedSuMode = null
            App.logger.writeLine("$TAG::detectSuMode", "su mode unavailable; will retry")
            return SuMode.PLAIN
        }

        cachedSuMode = detected
        App.logger.writeLine("$TAG::detectSuMode", "su mode=$detected")
        return detected
    }

    private fun rawSu(argv: Array<String>, timeoutMs: Long = 8_000L): RawSuResult {
        var process: Process? = null
        return try {
            val p = Runtime.getRuntime().exec(argv)
            process = p
            val out = StringBuilder()
            val t = Thread {
                try {
                    p.inputStream.bufferedReader().useLines { lines -> lines.forEach { out.append(it).append('\n') } }
                } catch (_: Exception) {
                }
            }
            t.isDaemon = true
            t.start()
            val finished = p.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            t.join(3000)
            runCatching { p.outputStream.close() }
            if (!finished) {
                p.destroyForcibly()
                RawSuResult(-1, "")
            } else {
                RawSuResult(p.exitValue(), out.toString())
            }
        } catch (_: Exception) {
            RawSuResult(-1, "")
        } finally {
            closeProcess(process)
        }
    }

    @JvmStatic
    fun execAsRoot(command: String, timeoutMs: Long = DEFAULT_TIMEOUT_MS): CommandResult {
        val bytes = execAsRootBytes(command, timeoutMs)
        return CommandResult(bytes.exitCode, String(bytes.stdout, Charsets.UTF_8), String(bytes.stderr, Charsets.UTF_8))
    }

    @JvmStatic
    fun execAsRootBytes(command: String, timeoutMs: Long = DEFAULT_TIMEOUT_MS): RawResult {
        val privileged = PrivilegedShell.execBytes(command, timeoutMs)
        if (privileged != null && privileged.exitCode == 0) return privileged

        val suResult = execViaSu(command, timeoutMs)
        if (privileged == null || suResult.exitCode == 0) return suResult
        return if (privileged.stdout.isNotEmpty() || privileged.stderr.isNotEmpty()) privileged else suResult
    }

    @JvmStatic
    fun execAsNativeRoot(command: String, timeoutMs: Long = DEFAULT_TIMEOUT_MS): CommandResult {
        val raw = execViaSu(command, timeoutMs)
        return CommandResult(
            raw.exitCode,
            String(raw.stdout, Charsets.UTF_8),
            String(raw.stderr, Charsets.UTF_8)
        )
    }

    private fun execViaSu(command: String, timeoutMs: Long): RawResult {
        var process: Process? = null
        try {
            val argv = when (detectSuMode()) {
                SuMode.MM -> arrayOf("su", "-mm", "-c", command)
                SuMode.NSENTER -> arrayOf("su", "-c", "nsenter -t 1 -m -- sh -c ${esc(command)}")
                SuMode.PLAIN -> arrayOf("su", "-c", command)
            }
            val p = Runtime.getRuntime().exec(argv)
            process = p
            var stdout = ByteArray(0)
            var stderr = ByteArray(0)
            var outErr: Exception? = null

            val tOut = Thread {
                try {
                    stdout = p.inputStream.readBytes()
                } catch (e: Exception) {
                    outErr = e
                }
            }
            val tErr = Thread {
                try {
                    stderr = p.errorStream.readBytes()
                } catch (_: Exception) {
                }
            }
            tOut.start()
            tErr.start()

            if (!p.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                p.destroyForcibly()
                tOut.join(1000)
                tErr.join(1000)
                throw RuntimeException("su command timed out after ${timeoutMs}ms: $command")
            }
            tOut.join(5000)
            tErr.join(5000)
            outErr?.let { throw it }

            runCatching { p.outputStream.close() }
            return RawResult(p.exitValue(), stdout, stderr)
        } finally {
            closeProcess(process)
        }
    }

    private fun closeProcess(process: Process?) {
        runCatching { process?.inputStream?.close() }
        runCatching { process?.errorStream?.close() }
        runCatching { process?.outputStream?.close() }
        process?.destroy()
    }

    private fun testPathViaPrivilegedShell(path: String, flag: String): Boolean {
        val command = "test $flag ${esc(path)}"
        val privileged = PrivilegedShell.execBytes(command, 8_000L)
        if (privileged != null && privileged.exitCode == 0) return true
        return try {
            execViaSu(command, 8_000L).exitCode == 0
        } catch (e: Exception) {
            App.logger.writeException("$TAG::testPathViaPrivilegedShell", e)
            false
        }
    }

    @JvmStatic
    fun exists(path: String): Boolean {
        return testPathViaPrivilegedShell(path, "-e")
    }

    @JvmStatic
    fun isDirectory(path: String): Boolean {
        return testPathViaPrivilegedShell(path, "-d")
    }

    @JvmStatic
    fun isProcessRunning(packageName: String): Boolean {
        return try {
            val res = execAsRoot("pidof ${esc(packageName)} 2>/dev/null", 8_000L)
            res.exitCode == 0 && res.stdout.trim().isNotEmpty()
        } catch (e: Exception) {
            App.logger.writeException("$TAG::isProcessRunning", e)
            true
        }
    }

    @JvmStatic
    fun installedRobloxPackages(): List<String> {
        return try {
            val res = execAsRoot("pm list packages 2>/dev/null", 15_000L)
            if (res.exitCode != 0) return emptyList()
            res.stdout.lineSequence()
                .map { it.trim().removePrefix("package:").trim() }
                .filter { it.contains("roblox", ignoreCase = true) }
                .toList()
        } catch (e: Exception) {
            App.logger.writeException("$TAG::installedRobloxPackages", e)
            emptyList()
        }
    }

    @JvmStatic
    fun diagnoseAccess(paths: List<String>): String {
        val sb = StringBuilder()
        fun probe(label: String, cmd: String) {
            try {
                val r = execAsRoot(cmd, 10_000L)
                sb.append("[$label] exit=${r.exitCode} out=${r.stdout.trim().take(1200)} err=${r.stderr.trim().take(300)}\n")
            } catch (e: Exception) {
                sb.append("[$label] FAILED: ${e.message}\n")
            }
        }
        probe("id", "id")
        probe("id-Z", "id -Z 2>&1 || cat /proc/self/attr/current 2>&1")
        probe("getenforce", "getenforce 2>&1")
        sb.append("[su-mode] ${detectSuMode()}\n")
        for (p in paths) {
            val mm = rawSu(arrayOf("su", "-mm", "-c", "ls -ld ${esc(p)} 2>&1"), 10_000L)
            sb.append("[su-mm ls-ld $p] exit=${mm.exitCode} out=${mm.stdout.trim().take(300)}\n")
            val ns = rawSu(arrayOf("su", "-c", "nsenter -t 1 -m -- ls -ld ${esc(p)} 2>&1"), 10_000L)
            sb.append("[nsenter ls-ld $p] exit=${ns.exitCode} out=${ns.stdout.trim().take(300)}\n")
        }
        val ownPkg = App.appContext?.packageName ?: "com.chevstrap.rbx"
        probe("ls-ld-own", "ls -ld /data/data/$ownPkg 2>&1")
        probe("ls-datadata", "ls /data/data 2>&1 | head -40")
        probe("mountinfo-datadata", "cat /proc/self/mountinfo 2>/dev/null | grep '/data/data' | head -20")
        for (p in paths) {
            probe("ls-ld $p", "ls -ld ${esc(p)} 2>&1")
            probe("test-e $p", "test -e ${esc(p)} && echo EXISTS || echo MISSING-$?")
        }
        probe("ls-datadata-roblox", "ls -ld /data/data/*roblox* /data/user/0/*roblox* 2>&1")
        val report = sb.toString()
        App.logger.writeLine("$TAG::diagnoseAccess", "\n$report")
        return report
    }

    @JvmStatic
    fun listFileNames(dir: String): List<String> {
        return try {
            val res = execAsRoot("ls -1 ${esc(dir)} 2>/dev/null", 8_000L)
            if (res.exitCode != 0) return emptyList()
            res.stdout.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        } catch (e: Exception) {
            App.logger.writeException("$TAG::listFileNames", e)
            emptyList()
        }
    }

    @JvmStatic
    fun latestFileName(dir: String): String? {
        return try {
            val name = execAsRoot("ls -1t ${esc(dir)} 2>/dev/null | head -n 1", 8_000L).stdout.trim()
            if (name.isEmpty()) null else name.substringAfterLast('\n').trim().takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            App.logger.writeException("$TAG::latestFileName", e)
            null
        }
    }

    @JvmStatic
    fun latestLogPath(dirs: List<String>): String? {
        if (dirs.isEmpty()) return null
        return try {
            val globs = dirs.joinToString(" ") { "${esc(it)}/*.log" }
            execAsRoot("ls -1t $globs 2>/dev/null | head -n 1", 8_000L).stdout.trim().takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            App.logger.writeException("$TAG::latestLogPath", e)
            null
        }
    }

    data class LogTarget(val readPath: String, val name: String, val source: String = "newest file")

    @JvmStatic
    fun activeLogTarget(packages: List<String>, dirs: List<String>): LogTarget? {
        try {
            val pids = packages.joinToString(" ") { esc(it) }
            val cmd = "for p in \$(pidof $pids 2>/dev/null); do ls -l /proc/\$p/fd 2>/dev/null | sed -n 's#.* \\([0-9]*\\) -> \\(.*/appData/logs/[^ ]*\\.log\\).*#/proc/'\$p'/fd/\\1|\\2#p'; done | head -n 1"
            val line = execAsRoot(cmd, 8_000L).stdout.trim()
            if (line.contains('|')) return LogTarget(line.substringBefore('|'), line.substringAfter('|'), "open by Roblox process")
        } catch (e: Exception) {
            App.logger.writeException("$TAG::activeLogTarget", e)
        }
        return latestLogPath(dirs)?.let { LogTarget(it, it) }
    }

    @JvmStatic
    fun listLogFiles(dirs: List<String>, limit: Int = 10): List<String> {
        if (dirs.isEmpty()) return emptyList()
        return try {
            val globs = dirs.joinToString(" ") { "${esc(it)}/*.log" }
            val cmd = "ls -1t $globs 2>/dev/null | head -n $limit | while read f; do echo \"\$(stat -c '%s %Y' \"\$f\" 2>/dev/null) \$f\"; done"
            execAsRoot(cmd, 8_000L).stdout.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.map { entry ->
                val parts = entry.split(' ', limit = 3)
                if (parts.size == 3) "${parts[2]} (${parts[0]} bytes, modified ${java.util.Date(parts[1].toLongOrNull()?.times(1000L) ?: 0L)})" else entry
            }.toList()
        } catch (e: Exception) {
            App.logger.writeException("$TAG::listLogFiles", e)
            emptyList()
        }
    }

    @JvmStatic
    fun fileLength(path: String): Long {
        try {
            var res = execAsRoot("stat -L -c %s ${esc(path)} 2>/dev/null", 8_000L)
            res.stdout.trim().toLongOrNull()?.let { return it }

            res = execAsRoot("wc -c < ${esc(path)} 2>/dev/null", 8_000L)
            res.stdout.trim().split(Regex("\\s+")).firstOrNull()?.toLongOrNull()?.let { return it }
        } catch (e: Exception) {
            App.logger.writeException("$TAG::fileLength", e)
        }
        return -1L
    }

    @JvmStatic
    fun readFromOffset(path: String, offset: Long): ByteArray {
        return try {
            val command = if (offset <= 0L) "cat ${esc(path)} 2>/dev/null" else "tail -c +${offset + 1} ${esc(path)} 2>/dev/null"
            val res = execAsRootBytes(command, 15_000L)
            if (res.exitCode != 0) ByteArray(0) else res.stdout
        } catch (e: Exception) {
            App.logger.writeException("$TAG::readFromOffset", e)
            ByteArray(0)
        }
    }
}