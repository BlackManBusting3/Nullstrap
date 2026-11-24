package com.chevstrap.rbx.integrations

import android.os.Handler
import android.os.HandlerThread
import android.provider.Settings
import com.chevstrap.rbx.App
import com.chevstrap.rbx.appDirectories.CommonAppData
import com.chevstrap.rbx.ui.FpsOverlay
import com.chevstrap.rbx.utility.RootShell
import kotlin.math.roundToInt

object FpsMonitor {

    private const val TAG = "FpsMonitor"
    private const val INTERVAL_MS = 1_000L
    private const val MAX_SAMPLES = 61

    private val lock = Any()

    private var handlerThread: HandlerThread? = null
    private var handler: Handler? = null
    private var running = false

    private val sampleRunnable = object : Runnable {
        override fun run() {
            if (!isRunning()) {
                return
            }

            try {
                sample()
            } catch (e: Exception) {
                App.logger.writeException(TAG, e)
            }

            handler?.postDelayed(this, INTERVAL_MS)
        }
    }

    @JvmStatic
    fun start() {
        synchronized(lock) {
            if (running) {
                return
            }

            running = true

            val thread = HandlerThread("chevstrap-fps-monitor")
            thread.start()

            val createdHandler = Handler(thread.looper)
            handlerThread = thread
            handler = createdHandler

            createdHandler.post(sampleRunnable)
        }
    }

    @JvmStatic
    fun stop() {
        synchronized(lock) {
            running = false
            handler?.removeCallbacks(sampleRunnable)
            handler = null

            handlerThread?.quitSafely()
            handlerThread = null
        }

        FpsOverlay.dismiss()
    }

    private fun isRunning(): Boolean {
        return synchronized(lock) { running }
    }

    private fun sample() {
        val context = App.appContext ?: return
        val config = App.config.data

        if (!config.fpsOverlayEnabled) {
            FpsOverlay.dismiss()
            return
        }

        if (!Settings.canDrawOverlays(context)) {
            FpsOverlay.dismiss()
            return
        }

        if (!config.useRootAccess || !RootShell.isRootGranted()) {
            FpsOverlay.dismiss()
            return
        }

        val packageName = activeRobloxPackage()
        if (packageName == null) {
            FpsOverlay.dismiss()
            return
        }

        val fps = readFps(packageName)
        val text = if (fps == null) {
            "FPS --"
        } else {
            "FPS $fps"
        }

        FpsOverlay.show(
            context,
            text,
            config.fpsOverlayPosition
        )
    }

    private fun activeRobloxPackage(): String? {
        for (packageName in CommonAppData.KNOWN_ROBLOX_PACKAGES) {
            if (RootShell.isProcessRunning(packageName)) {
                return packageName
            }
        }

        return null
    }

    private fun readFps(packageName: String): String? {
        val layers = RootShell.execAsRoot(
            "dumpsys SurfaceFlinger --list",
            4_000L
        )

        if (layers.exitCode == 0) {
            val candidates = layers.stdout.lineSequence()
                .map { it.trim() }
                .filter {
                    it.isNotEmpty() && (
                            it.contains(packageName, ignoreCase = true) ||
                                    it.contains("roblox", ignoreCase = true)
                            )
                }
                .take(6)
                .toList()

            for (layer in candidates + packageName) {
                val latency = RootShell.execAsRoot(
                    "dumpsys SurfaceFlinger --latency ${RootShell.esc(layer)}",
                    3_000L
                )

                val fps = parseLatency(latency.stdout)
                if (fps != null) {
                    return fps
                }
            }
        }

        val frameStats = RootShell.execAsRoot(
            "dumpsys gfxinfo ${RootShell.esc(packageName)} framestats",
            5_000L
        )

        return parseFrameStats(frameStats.stdout)
    }

    private fun parseLatency(output: String): String? {
        val timestamps = mutableListOf<Long>()

        for (line in output.lineSequence()) {
            val columns = line.trim().split(Regex("\\s+"))
            if (columns.size < 2) {
                continue
            }

            val timestamp =
                columns.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
                    ?: columns.getOrNull(2)?.toLongOrNull()?.takeIf { it > 0L }
                    ?: columns.getOrNull(0)?.toLongOrNull()?.takeIf { it > 0L }
                    ?: continue

            timestamps.add(timestamp)
        }

        return fpsFromTimestamps(timestamps)
    }

    private fun parseFrameStats(output: String): String? {
        val timestamps = mutableListOf<Long>()
        var inProfileData = false

        for (line in output.lineSequence()) {
            val trimmed = line.trim()

            if (trimmed == "---PROFILEDATA---") {
                inProfileData = true
                continue
            }

            if (!inProfileData || trimmed.isEmpty()) {
                continue
            }

            if (trimmed.startsWith("---")) {
                inProfileData = false
                continue
            }

            val columns = trimmed.split(",")
            if (columns.size < 4) {
                inProfileData = false
                continue
            }

            val timestamp = columns.last().trim().toLongOrNull()
            if (timestamp != null && timestamp > 0L) {
                timestamps.add(timestamp)
            } else {
                inProfileData = false
            }
        }

        return fpsFromTimestamps(timestamps)
    }

    private fun fpsFromTimestamps(timestamps: List<Long>): String? {
        val samples = timestamps
            .distinct()
            .sorted()
            .takeLast(MAX_SAMPLES)

        if (samples.size < 4) {
            return null
        }

        val deltas = samples.zipWithNext()
            .map { it.second - it.first }
            .filter { it > 0L }

        if (deltas.isEmpty()) {
            return null
        }

        val averageDelta = deltas.average()
        if (averageDelta <= 0.0) {
            return null
        }

        val fps = (1_000_000_000.0 / averageDelta).roundToInt()
        if (fps < 1 || fps > 240) {
            return null
        }

        return fps.toString()
    }
}
