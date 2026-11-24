package com.chevstrap.rbx.utility

import com.chevstrap.rbx.App
import java.io.File
import java.util.concurrent.TimeUnit

object RootShell {
    private const val TAG = "RootShell"
    private const val DEFAULT_TIMEOUT_MS = 10_000L
    private const val ROOT_CACHE_MS = 30_000L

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

        cachedRootGranted = granted
        cachedAt = now
        App.logger.writeLine("$TAG::isRootGranted", "root granted=$granted")
        return granted
    }

    @JvmStatic
    fun requestRootPermission(): Boolean = isRootGranted(force = true)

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

        val mode = when {
            rawSu(arrayOf("su", "-mm", "-c", "id")).isUidZero() -> SuMode.MM
            rawSu(arrayOf("su", "-c", "nsenter -t 1 -m id")).isUidZero() -> SuMode.NSENTER
            else -> SuMode.PLAIN
        }
        cachedSuMode = mode
        App.logger.writeLine("$TAG::detectSuMode", "su mode=$mode")
        return mode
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
        var process: Process? = null
        try {
            val argv = when (detectSuMode()) {
                SuMode.MM -> arrayOf("su", "-mm", "-c", command)
                SuMode.NSENTER -> arrayOf("su", "-c", "nsenter -t 1 -m sh -c ${esc(command)}")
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

    @JvmStatic
    fun exists(path: String): Boolean {
        return try {
            if (execAsRoot("ls -ld ${esc(path)} 2>/dev/null", 8_000L).exitCode == 0) return true
            execAsRoot("test -e ${esc(path)} && echo EXISTS || echo MISSING", 8_000L).stdout.contains("EXISTS")
        } catch (e: Exception) {
            App.logger.writeException("$TAG::exists", e)
            false
        }
    }

    @JvmStatic
    fun isDirectory(path: String): Boolean {
        return try {
            execAsRoot("test -d ${esc(path)} && echo ISDIR || echo NOTDIR", 8_000L).stdout.contains("ISDIR")
        } catch (e: Exception) {
            App.logger.writeException("$TAG::isDirectory", e)
            false
        }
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
    fun isPackageFocused(packageName: String): Boolean {
        return try {
            val command = "(dumpsys window 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' || true); " +
                    "(dumpsys activity activities 2>/dev/null | grep -E 'mResumedActivity|topResumedActivity' || true)"
            val output = execAsRoot(command, 5_000L).stdout.trim()
            if (output.isEmpty()) {
                true
            } else {
                output.contains(packageName, ignoreCase = true)
            }
        } catch (e: Exception) {
            App.logger.writeException("$TAG::isPackageFocused", e)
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
            val ns = rawSu(arrayOf("su", "-c", "nsenter -t 1 -m ls -ld ${esc(p)} 2>&1"), 10_000L)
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

    data class LogTarget(val readPath: String, val name: String)

    @JvmStatic
    fun activeLogTarget(packages: List<String>, dirs: List<String>): LogTarget? {
        try {
            val pids = packages.joinToString(" ") { esc(it) }
            val cmd = "for p in \$(pidof $pids 2>/dev/null); do ls -l /proc/\$p/fd 2>/dev/null | sed -n 's#.* \\([0-9]*\\) -> \\(.*/appData/logs/[^ ]*\\.log\\).*#/proc/'\$p'/fd/\\1|\\2#p'; done | head -n 1"
            val line = execAsRoot(cmd, 8_000L).stdout.trim()
            if (line.contains('|')) return LogTarget(line.substringBefore('|'), line.substringAfter('|'))
        } catch (e: Exception) {
            App.logger.writeException("$TAG::activeLogTarget", e)
        }
        return latestLogPath(dirs)?.let { LogTarget(it, it) }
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