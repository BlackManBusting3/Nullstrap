package com.chevstrap.rbx

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.chevstrap.rbx.ui.NotifyIconWrapper
import com.chevstrap.rbx.utility.AfkRejoinService
import com.chevstrap.rbx.utility.GamesHistoryStore

class NotificationReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TOGGLE_DISCORD_RPC_VISIBILITY =
            "com.chevstrap.rbx.action.TOGGLE_DISCORD_RPC_VISIBILITY"
        const val ACTION_REJOIN_LAST = "com.chevstrap.rbx.action.REJOIN_LAST"
        const val ACTION_REGION_HOP = "com.chevstrap.rbx.action.REGION_HOP"
        const val ACTION_STOP_AFK_REJOIN = "com.chevstrap.rbx.action.STOP_AFK_REJOIN"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TOGGLE_DISCORD_RPC_VISIBILITY -> toggleDiscordRpc(context)
            ACTION_REJOIN_LAST, ACTION_REGION_HOP -> rejoinLast(context)
            ACTION_STOP_AFK_REJOIN -> AfkRejoinService.stop(context)
        }
    }

    private fun toggleDiscordRpc(context: Context) {
        CustomWatcher.getInstance().robloxDiscordRPC?.let { robloxDiscordRPC ->
            val toThisVisible = !robloxDiscordRPC.isVisibleState()

            robloxDiscordRPC.setVisibility(toThisVisible)

            NotifyIconWrapper.showDiscordRpcVisibilityNotification(
                context,
                toThisVisible
            )
        }
    }

    private fun rejoinLast(context: Context) {
        try {
            val last = GamesHistoryStore.read(1).firstOrNull() ?: return
            val intent = Intent(context, GameShortcutActivity::class.java).apply {
                action = GameShortcutActivity.ACTION_LAUNCH_GAME
                putExtra(GameShortcutActivity.EXTRA_PLACE_ID, last.placeId)
                putExtra(GameShortcutActivity.EXTRA_JOB_ID, last.jobId)
                putExtra(GameShortcutActivity.EXTRA_GAME_NAME, last.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            App.logger.writeException("NotificationReceiver::rejoinLast", e)
        }
    }
}
