package com.chevstrap.rbx.integrations

import com.chevstrap.rbx.App
import com.chevstrap.rbx.CustomWatcher
import com.chevstrap.rbx.WatcherService
import com.chevstrap.rbx.appDirectories.RobloxAccessMode
import com.chevstrap.rbx.appDirectories.RobloxClientData
import com.chevstrap.rbx.enums.ServerType
import com.chevstrap.rbx.models.entities.ActivityData
import com.chevstrap.rbx.ui.NotifyIconWrapper
import com.chevstrap.rbx.utility.RootShell
import java.util.Date
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.concurrent.Volatile

class ActivityWatcher {

    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    val history: MutableList<ActivityData?> = ArrayList()

    private var discordRPC: RobloxDiscordRPC? = null

    @Volatile
    var isStopMonitoring = false
        private set

    @Volatile
    var isLoopRunning = false
        private set

    @Volatile
    var isInExperience = false
        private set

    @Volatile
    var isEnableRPC = false
        private set

    @Volatile
    @JvmField
    var data: ActivityData? = null

    private var lastProcessCheck = 0L
    private var lastSeenAlive = 0L

    private fun start() {
        val tag = "ActivityWatcher::start"
        data = ActivityData("")
        isEnableRPC = App.config.data.showGameActivity
        discordRPC = CustomWatcher.getInstance().robloxDiscordRPC
        App.isLastLogFoundOrMaybeNot = true

        val clientData = RobloxClientData()
        val accessMode = runCatching { clientData.getAccessMode() }.getOrDefault(RobloxAccessMode.NONE)
        App.logger.writeLine(tag, "Roblox access mode: $accessMode")

        if (accessMode == RobloxAccessMode.NONE) {
            App.logger.writeLine(tag, "No readable Roblox directory (need Virtual Space or root)")
            return
        }

        val logDirs = (listOfNotNull(clientData.executablePath?.let { "$it/logs" }) + clientData.logDirsForAllPackages()).distinct()
        val source = RobloxLogSource(accessMode == RobloxAccessMode.ROOT, logDirs) { isStopMonitoring }

        try {
            source.run(object : RobloxLogSource.Listener {
                override fun onNewLog(path: String) {
                    if (isInExperience) endRobloxSession("New Roblox log detected")
                }

                override fun onLine(line: String) {
                    lastSeenAlive = System.currentTimeMillis()
                    handleLogEntry(line)
                }

                override fun onIdle(path: String) {
                    if (accessMode == RobloxAccessMode.ROOT) checkProcessAlive(path)
                }
            })
        } catch (_: InterruptedException) {
            App.logger.writeLine(tag, "Activity watcher stopped")
            Thread.currentThread().interrupt()
        } catch (e: Exception) {
            App.logger.writeLine(tag, "Unexpected error in activity watcher!")
            App.logger.writeException(tag, e)
        }
    }

    private fun checkProcessAlive(logPath: String) {
        val now = System.currentTimeMillis()
        if (!isInExperience) {
            lastSeenAlive = now
            return
        }
        if (now - lastProcessCheck < PROCESS_CHECK_INTERVAL_MS) return
        lastProcessCheck = now

        val packageName = packagePattern.find(logPath)?.groupValues?.get(1) ?: return
        if (RootShell.isProcessRunning(packageName)) {
            lastSeenAlive = now
        } else if (now - lastSeenAlive >= PROCESS_GONE_TIMEOUT_MS) {
            endRobloxSession("Roblox process $packageName has not been running for ${PROCESS_GONE_TIMEOUT_MS}ms")
        }
    }

    private fun handleLogEntry(line: String) {
        val event = RobloxLogParser.parse(line) ?: return
        try {
            when (event) {
                is LogEvent.Joining -> onJoining(event)
                is LogEvent.UniverseLoaded -> onUniverseLoaded(event)
                is LogEvent.Connected -> onConnected(event)
                LogEvent.Disconnected -> finishActiveActivity()
                LogEvent.AppClosed -> if (isInExperience && data?.universeId != 0L) endRobloxSession("Roblox closed")
                is LogEvent.RpcMessage -> if (isInExperience && isEnableRPC) discordRPC?.onRpcMessage(event.json)
            }
        } catch (e: Exception) {
            App.logger.writeLine("ActivityWatcher::handleLogEntry", "Failed to handle $event")
            App.logger.writeException("ActivityWatcher::handleLogEntry", e)
        }
    }

    private fun onJoining(event: LogEvent.Joining) {
        finishActiveActivity()
        App.logger.writeLine("ActivityWatcher::onJoining", "Joining game: placeId=${event.placeId}, jobId=${event.jobId}, serverIP=${event.address}")

        val activityData = ActivityData("")
        activityData.timeJoined = Date()
        activityData.placeId = event.placeId
        activityData.jobId = event.jobId
        updateServerType(activityData)

        data = activityData
        isInExperience = true
        lastSeenAlive = System.currentTimeMillis()
    }

    private fun onUniverseLoaded(event: LogEvent.UniverseLoaded) {
        val activityData = data ?: return
        if (!isInExperience) return

        activityData.userId = event.userId
        activityData.setUniverseId(event.universeId) { success ->
            if (success && isInExperience && data === activityData) {
                updateServerType(activityData)
                if (isEnableRPC) discordRPC?.onSessionChanged()
            }
        }
    }

    private fun onConnected(event: LogEvent.Connected) {
        val activityData = data ?: return
        if (!isInExperience) return

        activityData.machineAddress = event.address
        if (activityData.universeId == 0L) {
            App.logger.writeLine("ActivityWatcher::onConnected", "Connected to ${event.address} before universe was known")
            return
        }

        App.appContext?.let {
            NotifyIconWrapper.showConnectionNotification(it, activityData, event.address, activityData.universeId.toString())
            if (isEnableRPC) NotifyIconWrapper.showDiscordRpcVisibilityNotification(it, discordRPC?.isVisibleState() == true)
        }
    }

    private fun updateServerType(activityData: ActivityData) {
        val rootPlaceId = activityData.rootPlaceId
        val placeId = activityData.placeId
        activityData.serverType = if (rootPlaceId == 0L || placeId == 0L || rootPlaceId == placeId) ServerType.PUBLIC else ServerType.RESERVED
    }

    @Synchronized
    private fun finishActiveActivity() {
        val activityData = data ?: return
        if (!isInExperience || activityData.placeId == 0L) return

        activityData.timeLeft = Date()
        updateServerType(activityData)
        addToHistory(activityData)

        isInExperience = false
        data = ActivityData("")

        App.appContext?.let {
            NotifyIconWrapper.hideConnectionNotification(it)
            NotifyIconWrapper.hideDiscordRpcVisibilityNotification(it)
        }

        if (isEnableRPC) discordRPC?.onSessionChanged()
    }

    private fun addToHistory(activityData: ActivityData) {
        val previous = history.lastOrNull()

        if (previous != null && previous.universeId == activityData.universeId && (previous.serverType == ServerType.RESERVED || activityData.serverType == ServerType.RESERVED)) {
            previous.timeJoined = listOfNotNull(previous.timeJoined, activityData.timeJoined).minOrNull()
            previous.timeLeft = listOfNotNull(previous.timeLeft, activityData.timeLeft).maxOrNull()
            App.logger.writeLine("ActivityWatcher::addToHistory", "Merged reserved server into previous game history: universeId=${activityData.universeId}")
            return
        }

        history.add(activityData)
        App.logger.writeLine("ActivityWatcher::addToHistory", "Added game history: serverType=${activityData.serverType}, rootPlaceId=${activityData.rootPlaceId}, placeId=${activityData.placeId}, universeId=${activityData.universeId}")
    }

    private fun endRobloxSession(reason: String) {
        App.logger.writeLine("ActivityWatcher::endRobloxSession", "$reason. Waiting for Roblox to start again.")
        isEnableRPC = App.config.data.showGameActivity
        finishActiveActivity()
    }

    internal fun isInExperienceState(): Boolean = isInExperience

    internal fun getActivityData(): ActivityData? = data

    fun dispose() {
        if (isStopMonitoring) return

        finishActiveActivity()
        isStopMonitoring = true
        App.logger.writeLine("ActivityWatcher::dispose", "Disposing activity watcher session")

        try {
            discordRPC?.dispose()
        } catch (e: Exception) {
            App.logger.writeException("ActivityWatcher::dispose", e)
        }

        App.appContext?.let {
            NotifyIconWrapper.hideConnectionNotification(it)
            NotifyIconWrapper.hideDiscordRpcVisibilityNotification(it)
        }

        if (!executor.isShutdown) executor.shutdownNow()
    }

    fun runWatcher() {
        val tag = "ActivityWatcher::runWatcher"

        if (isStopMonitoring || executor.isShutdown) {
            App.logger.writeLine(tag, "Cannot start activity watcher because it has been disposed")
            return
        }

        App.logger.writeLine(tag, "Starting activity watcher session")

        try {
            isLoopRunning = true
            WatcherService.start(App.appContext)
            executor.submit {
                try {
                    start()
                } finally {
                    isLoopRunning = false
                    App.logger.writeLine(tag, "Activity watcher loop ended")
                }
            }
        } catch (e: Exception) {
            isLoopRunning = false
            App.logger.writeLine(tag, "Failed to submit activity watcher task")
            App.logger.writeException(tag, e)
        }
    }

    companion object {
        private const val PROCESS_CHECK_INTERVAL_MS = 3_000L
        private const val PROCESS_GONE_TIMEOUT_MS = 15_000L
        private val packagePattern = Regex("""/(com\.roblox[^/]*)/""")
    }
}