package com.chevstrap.rbx.integrations

import com.chevstrap.rbx.App
import com.chevstrap.rbx.utility.RootShell
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class RobloxLogSource(private val useRoot: Boolean, private val logDirs: List<String>, private val isStopped: () -> Boolean) {

    interface Listener {
        fun onNewLog(path: String)
        fun onLine(line: String)
        fun onIdle(path: String)
    }

    private interface Tailer {
        fun poll(timeoutMs: Long): String?
        fun close()
    }

    fun run(listener: Listener) {
        val tag = "RobloxLogSource::run"
        App.logger.writeLine(tag, "Watching ${if (useRoot) "via root" else "directly"}: $logDirs")

        var current = latestLog()
        var tailer = current?.let { open(it, fromStart = false) }
        var lastLogCheck = System.currentTimeMillis()

        if (current != null) App.logger.writeLine(tag, "Starting from EOF: $current") else App.logger.writeLine(tag, "No existing Roblox log found. Waiting for a new log...")

        try {
            while (!isStopped()) {
                val now = System.currentTimeMillis()
                if (now - lastLogCheck >= LOG_CHECK_MS) {
                    lastLogCheck = now
                    val latest = latestLog()
                    if (latest != null && latest != current) {
                        App.logger.writeLine(tag, "Detected new Roblox log: $latest")
                        tailer?.close()
                        current = latest
                        tailer = open(latest, fromStart = true)
                        listener.onNewLog(latest)
                    }
                }

                val activeTailer = tailer
                val activePath = current
                if (activeTailer == null || activePath == null) {
                    Thread.sleep(POLL_MS)
                    continue
                }

                val line = activeTailer.poll(POLL_MS)
                if (line == null) listener.onIdle(activePath) else if (line.isNotEmpty()) listener.onLine(line)
            }
        } finally {
            tailer?.close()
        }
    }

    private fun latestLog(): String? {
        if (useRoot) return RootShell.latestFile(logDirs, "*.log")
        return logDirs.asSequence()
            .map(::File)
            .filter { it.isDirectory }
            .flatMap { it.listFiles()?.asSequence() ?: emptySequence() }
            .filter { it.isFile && it.name.endsWith(".log") }
            .maxByOrNull { it.lastModified() }
            ?.absolutePath
    }

    private fun open(path: String, fromStart: Boolean): Tailer = if (useRoot) RootTailer(path, fromStart) else FileTailer(path, fromStart)

    private class FileTailer(path: String, fromStart: Boolean) : Tailer {
        private val file = RandomAccessFile(path, "r").apply { if (!fromStart) seek(length()) }

        override fun poll(timeoutMs: Long): String? {
            if (file.length() < file.filePointer) file.seek(0)
            val raw = file.readLine()
            if (raw == null) {
                Thread.sleep(timeoutMs)
                return null
            }
            return String(raw.toByteArray(Charsets.ISO_8859_1), Charsets.UTF_8)
        }

        override fun close() {
            runCatching { file.close() }
        }
    }

    private class RootTailer(private val path: String, private val fromStart: Boolean) : Tailer {
        private val lines = LinkedBlockingQueue<String>()
        private var bytesRead = 0L
        private var process = spawn(if (fromStart) "-n +1" else "-n 0")

        private fun spawn(range: String): Process {
            val p = RootShell.startProcess("tail $range -f ${RootShell.esc(path)} 2>/dev/null")
            runCatching { p.outputStream.close() }
            Thread {
                runCatching { p.inputStream.bufferedReader(Charsets.UTF_8).forEachLine { lines.put(it) } }
            }.apply {
                name = "RobloxLogSource-RootTail"
                isDaemon = true
                start()
            }
            return p
        }

        override fun poll(timeoutMs: Long): String? {
            val line = lines.poll(timeoutMs, TimeUnit.MILLISECONDS)
            if (line != null) {
                bytesRead += line.toByteArray(Charsets.UTF_8).size + 1
                return line.trimEnd('\r')
            }
            if (!process.isAlive) {
                App.logger.writeLine("RobloxLogSource::RootTailer", "Root tail exited, restarting")
                process = spawn(if (fromStart) "-c +${bytesRead + 1}" else "-n 0")
            }
            return null
        }

        override fun close() {
            runCatching { process.destroy() }
        }
    }

    companion object {
        private const val POLL_MS = 500L
        private const val LOG_CHECK_MS = 2_000L
    }
}