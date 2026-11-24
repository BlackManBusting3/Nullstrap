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
    private const val LAST_FPS_TTL_MS = 5_000L

    private data class FrameCount(val count: Long, val at: Long)

    private val lock = Any()

    private var handlerThread: HandlerThread? = null
    private var handler: Handler? = null
    private var running = false
    private var lastFps: String? = null
    private var lastFpsAt = 0L
    private var lastFrameCount: FrameCount? = null
    private var lastFrameCountPackage: String? = null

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
            lastFps = null
            lastFpsAt = 0L
            lastFrameCount = null
            lastFrameCountPackage = null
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
        val now = System.currentTimeMillis()

        if (fps != null) {
            lastFps = fps
            lastFpsAt = now
        }

        val displayFps = fps ?: lastFps?.takeIf { now - lastFpsAt < LAST_FPS_TTL_MS }
        val text = if (displayFps == null) {
            "FPS --"
        } else {
            "FPS $displayFps"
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
        if (lastFrameCountPackage != packageName) {
            lastFrameCount = null
            lastFrameCountPackage = packageName
        }

        val gfxInfo = RootShell.execAsRoot(
            "dumpsys gfxinfo ${RootShell.esc(packageName)}",
            4_000L
        )

        val counterFps = parseTotalFrames(gfxInfo.stdout)
        if (counterFps != null) {
            return counterFps
        }

        val frameStats = RootShell.execAsRoot(
            "dumpsys gfxinfo ${RootShell.esc(packageName)} framestats",
            5_000L
        )

        val statsFps = parseFrameStats(frameStats.stdout)
        if (statsFps != null) {
            return statsFps
        }

        val layers = RootShell.execAsRoot(
            "dumpsys SurfaceFlinger --list",
            4_000L
        )

        if (layers.exitCode == 0) {
            val allLayers = layers.stdout.lineSequence()
                .map { it.trim() }
                .filter { isUsefulLayer(it) }
                .toList()

            val robloxLayers = allLayers.filter {
                it.contains(packageName, ignoreCase = true) ||
                        it.contains("roblox", ignoreCase = true)
            }.distinct().sortedByDescending { layerPriority(it) }

            val otherLayers = allLayers.filter {
                !it.contains(packageName, ignoreCase = true) &&
                        !it.contains("roblox", ignoreCase = true)
            }.distinct().sortedByDescending { layerPriority(it) }

            val prioritized = (robloxLayers + otherLayers).take(20)

            for (layer in prioritized + packageName) {
                val latency = RootShell.execAsRoot(
                    "dumpsys SurfaceFlinger --latency ${RootShell.esc(layer)}",
                    2_500L
                )

                val fps = parseLatency(latency.stdout)
                if (fps != null) {
                    return fps
                }
            }
        }

        val gpuStats = RootShell.execAsRoot(
            "dumpsys gpu",
            3_000L
        )

        return parseGpuFps(gpuStats.stdout)
    }

    private fun isUsefulLayer(name: String): Boolean {
        if (name.isEmpty()) {
            return false
        }

        val lower = name.lowercase()
        val ignored = listOf(
            "statusbar",
            "navigationbar",
            "wallpaper",
            "inputmethod",
            "toast",
            "popupwindow",
            "surfaceflinger",
            "keyguard",
            "sysui",
            "display"
        )

        return ignored.none { lower.contains(it) }
    }

    private fun layerPriority(name: String): Int {
        val lower = name.lowercase()

        return when {
            lower.contains("surfaceview") -> 5
            lower.contains("activity") -> 4
            lower.contains("game") -> 3
            lower.contains("com.") || lower.contains("org.") -> 2
            else -> 1
        }
    }

    private fun parseTotalFrames(output: String): String? {
        val match = Regex("""Total frames rendered:\s*(\d+)""").find(output)
            ?: return null

        val count = match.groupValues[1].toLongOrNull() ?: return null
        val now = System.currentTimeMillis()
        val previous = lastFrameCount
        lastFrameCount = FrameCount(count, now)

        if (previous == null || count < previous.count) {
            return null
        }

        val elapsed = now - previous.at
        if (elapsed < 500L || elapsed > 5_000L) {
            return null
        }

        val fps = ((count - previous.count) * 1_000.0 / elapsed).roundToInt()
        return if (fps in 1..240) fps.toString() else null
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

        return fpsFromTimestamps(timestamps, 1_000_000_000.0)
    }

    private fun parseLatency(output: String): String? {
        val lines = output.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val header = lines.firstOrNull()?.toLongOrNull()?.takeIf { it > 0L }
        val timestamps = mutableListOf<Long>()

        for (line in lines) {
            val columns = line.split(Regex("\\s+"))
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

        return fpsFromTimestamps(timestamps, latencyScale(header))
    }

    private fun latencyScale(header: Long?): Double? {
        return when {
            header == null -> null
            header < 100_000L -> 1_000_000.0
            header < 10_000_000L -> 1_000.0
            else -> 1_000_000_000.0
        }
    }

    private fun parseGpuFps(output: String): String? {
        val match = Regex("""(?i)\bfps\s*[:=]?\s*([0-9]+(?:\.[0-9]+)?)""")
            .find(output)
            ?: return null

        val fps = match.groupValues[1].toFloatOrNull()?.roundToInt() ?: return null
        return if (fps in 1..240) fps.toString() else null
    }

    private fun fpsFromTimestamps(
        timestamps: List<Long>,
        fixedScale: Double? = null
    ): String? {
        val samples = timestamps
            .distinct()
            .sorted()
            .takeLast(MAX_SAMPLES)

        if (samples.size < 4) {
            return null
        }

        val sortedDeltas = samples.zipWithNext()
            .map { it.second - it.first }
            .filter { it > 0L }
            .sorted()

        if (sortedDeltas.isEmpty()) {
            return null
        }

        val medianDelta = sortedDeltas[sortedDeltas.size / 2].toDouble()
        val scale = fixedScale ?: when {
            medianDelta < 100_000.0 -> 1_000_000.0
            medianDelta < 10_000_000.0 -> 1_000.0
            else -> 1_000_000_000.0
        }

        val fps = (scale / medianDelta).roundToInt()
        return if (fps in 1..240) fps.toString() else null
    }
}
