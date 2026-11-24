package com.chevstrap.rbx.integrations

import android.os.Handler
import android.os.HandlerThread
import android.provider.Settings
import com.chevstrap.rbx.App
import com.chevstrap.rbx.appDirectories.CommonAppData
import com.chevstrap.rbx.ui.FpsOverlay
import com.chevstrap.rbx.ui.ServerInfoOverlay
import com.chevstrap.rbx.utility.RootShell
import kotlin.math.roundToInt

object FpsMonitor {

    private const val TAG = "FpsMonitor"
    private const val INTERVAL_MS = 1_000L
    private const val MAX_SAMPLES = 61
    private const val ROBLOX_GONE_GRACE_MS = 10_000L

    private val lock = Any()

    private var handlerThread: HandlerThread? = null
    private var handler: Handler? = null
    private var running = false
    private var lastRobloxSeenAt = 0L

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
            lastRobloxSeenAt = 0L
        }

        FpsOverlay.dismiss()
    }

    private fun isRunning(): Boolean {
        return synchronized(lock) { running }
    }

    private fun sample() {
        val context = App.appContext ?: return
        val config = App.config.data
        val hasRoot = config.useRootAccess && RootShell.isRootGranted()
        val now = System.currentTimeMillis()

        if (hasRoot && activeRobloxPackage() != null) {
            lastRobloxSeenAt = now
        }

        val withinGrace = !hasRoot ||
                (lastRobloxSeenAt > 0L && now - lastRobloxSeenAt < ROBLOX_GONE_GRACE_MS)

        if (!withinGrace) {
            FpsOverlay.dismiss()
            ServerInfoOverlay.dismiss()
            return
        }

        if (!config.fpsOverlayEnabled || !Settings.canDrawOverlays(context) || !hasRoot) {
            FpsOverlay.dismiss()
            return
        }

        val fps = readFps()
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

    private fun readFps(): String? {
        val layers = RootShell.execAsRoot(
            "dumpsys SurfaceFlinger --list",
            4_000L
        )

        if (layers.exitCode != 0) {
            return null
        }

        val candidates = layers.stdout.lineSequence()
            .map { it.trim() }
            .filter { isUsefulLayer(it) }
            .sortedByDescending { layerPriority(it) }
            .take(16)
            .toList()

        for (layer in candidates) {
            val latency = RootShell.execAsRoot(
                "dumpsys SurfaceFlinger --latency ${RootShell.esc(layer)}",
                2_500L
            )

            val fps = parseLatency(latency.stdout)
            if (fps != null) {
                return fps
            }
        }

        return null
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
            lower.contains("roblox") -> 2
            lower.contains("com.") || lower.contains("org.") -> 1
            else -> 0
        }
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
