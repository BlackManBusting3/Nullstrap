package com.chevstrap.rbx.integrations

import android.app.Activity
import android.os.Handler
import android.os.Looper
import chevstrap.preference.PrefsManager
import com.chevstrap.rbx.App
import com.discord.socialsdk.DiscordSocialSdkInit
import org.json.JSONObject

/** Direct Android RPC uses the account signed into the Discord app, not the OAuth token. */
object DiscordSocialPresence {
    private val main = Handler(Looper.getMainLooper())
    private var initialized = false
    private var started = false
    private var generation = 0L
    private var pending = false
    private val pump = object : Runnable {
        override fun run() {
            if (!started) return
            try {
                var result = nativePoll()
                while (result != null) {
                    val id = result.substringBefore(':').toLongOrNull()
                    val message = result.substringAfter(':')
                    if (id == generation) {
                        pending = false
                        if (message == "OK") RpcStatus.setLive(RpcStatus.State.CONNECTED)
                        else RpcStatus.reportFailure("Discord Social SDK: $message")
                    }
                    result = nativePoll()
                }
                main.postDelayed(this, 50)
            } catch (e: Throwable) {
                started = false
                RpcStatus.reportFailure("Discord Social SDK failed: ${e.message}")
            }
        }
    }

    fun initialize(activity: Activity): Boolean {
        if (!PrefsManager.isSdkMode() || !DiscordSdkDownload.isInstalled(activity)) return false
        return try {
            if (!initialized) {
                System.load(DiscordSdkDownload.library(activity).absolutePath)
                System.loadLibrary("nullstrap_discord")
                initialized = true
            }
            DiscordSocialSdkInit.setEngineActivity(activity)
            true
        } catch (e: Throwable) {
            initialized = false
            App.logger.writeLine("DiscordSocialPresence", "SDK initialization failed: $e")
            RpcStatus.reportFailure("Discord Social SDK could not start: ${e.message}")
            false
        }
    }

    fun update(json: String) = main.post {
        if (!initialized || !PrefsManager.isSdkMode() || !PrefsManager.isSdkInstalled()) {
            RpcStatus.reportFailure("Open Nullstrap before starting Discord Rich Presence.")
            return@post
        }
        try {
            if (!started) {
                nativeStart(RobloxDiscordRPC.APPLICATION_ID.toLong())
                started = true
                main.post(pump)
            }
            val activity = JSONObject(json)
            val assets = activity.optJSONObject("assets")
            val timestamps = activity.optJSONObject("timestamps")
            val buttons = activity.optJSONArray("buttons")
            val urls = activity.optJSONObject("metadata")?.optJSONArray("button_urls")
            val values = arrayOf(
                activity.optString("name", "Roblox"),
                activity.optString("details", ""),
                activity.optString("state", ""),
                assets?.optString("large_image", "").orEmpty(),
                assets?.optString("large_text", "").orEmpty(),
                assets?.optString("small_image", "").orEmpty(),
                assets?.optString("small_text", "").orEmpty(),
                buttons?.optString(0, "").orEmpty(),
                urls?.optString(0, "").orEmpty(),
                buttons?.optString(1, "").orEmpty(),
                urls?.optString(1, "").orEmpty()
            ).map { if (it == "null") "" else it }.toTypedArray()
            val request = ++generation
            pending = true
            RpcStatus.setLive(RpcStatus.State.CONNECTING)
            nativeUpdate(values, (timestamps?.optLong("start") ?: 0L) / 1000,
                (timestamps?.optLong("end") ?: 0L) / 1000, request)
            main.postDelayed({
                if (pending && request == generation) {
                    pending = false
                    RpcStatus.reportFailure(
                        "Discord did not accept the presence update. Make sure the Discord app is installed and signed in."
                    )
                }
            }, 15_000)
        } catch (e: Throwable) {
            RpcStatus.reportFailure("Discord Social SDK failed: ${e.message}")
        }
    }

    fun clear() = main.post {
        generation++
        pending = false
        if (started) runCatching { nativeClear() }
    }

    /** Called on the main thread before removing the downloaded library. */
    fun stopForUninstall() {
        generation++
        pending = false
        main.removeCallbacks(pump)
        if (started) runCatching { nativeStop() }
        started = false
    }

    private external fun nativeStart(appId: Long)
    private external fun nativeUpdate(values: Array<String>, start: Long, end: Long, request: Long)
    private external fun nativeClear()
    private external fun nativeStop()
    private external fun nativePoll(): String?
}
