package com.chevstrap.rbx.integrations

import com.chevstrap.rbx.App

sealed interface LogEvent {
    data class Joining(val placeId: Long, val jobId: String, val address: String) : LogEvent
    data class UniverseLoaded(val universeId: Long, val userId: Long) : LogEvent
    data class Connected(val address: String) : LogEvent
    data object Disconnected : LogEvent
    data object AppClosed : LogEvent
    data class RpcMessage(val json: String) : LogEvent
}

object RobloxLogParser {
    private const val TAG = "RobloxLogParser"

    private const val JOINING_ENTRY = "[FLog::Output] ! Joining game"
    private const val UNIVERSE_ENTRY = "[FLog::GameJoinLoadTime] Report game_join_loadtime:"
    private const val CONNECTED_ENTRY = "[DFLog::NetworkClient] Connection accepted from"
    private const val DISCONNECTED_ENTRY = "[FLog::Network] Time to disconnect replication data"
    private const val APP_CLOSED_ENTRY = "[FLog::SingleSurfaceApp] setStage: (stage:None)"
    private const val RPC_ENTRY = "[BloxstrapRPC]"

    private val joiningPattern = Regex("""! Joining game '([0-9a-f\-]{36})' place ([0-9]+) at ([^\s]+)""")
    private val universePattern = Regex("""universeid:([0-9]+).*userid:([0-9]+)""")
    private val connectedPattern = Regex("""Connection accepted from\s+([^|\s]+)""")
    private val rpcPattern = Regex("""\[BloxstrapRPC\] (.*)""")

    fun parse(line: String): LogEvent? = when {
        line.contains(RPC_ENTRY) -> parseRpc(line)
        line.contains(JOINING_ENTRY) -> joiningPattern.find(line)?.let { LogEvent.Joining(it.groupValues[2].toLong(), it.groupValues[1], it.groupValues[3]) } ?: fail("join", line)
        line.contains(UNIVERSE_ENTRY) -> universePattern.find(line)?.let { LogEvent.UniverseLoaded(it.groupValues[1].toLong(), it.groupValues[2].toLong()) } ?: fail("universe", line)
        line.contains(CONNECTED_ENTRY) -> connectedPattern.find(line)?.let { LogEvent.Connected(it.groupValues[1]) } ?: fail("connection", line)
        line.contains(DISCONNECTED_ENTRY) -> LogEvent.Disconnected
        line.contains(APP_CLOSED_ENTRY) -> LogEvent.AppClosed
        else -> null
    }

    private fun parseRpc(line: String): LogEvent? {
        App.logger.writeLine(TAG, "BloxstrapRPC line: $line")
        val json = rpcPattern.find(line)?.groupValues?.get(1)?.trim()
        return if (json.isNullOrEmpty()) fail("RPC message", line) else LogEvent.RpcMessage(json)
    }

    private fun fail(kind: String, line: String): LogEvent? {
        App.logger.writeLine(TAG, "Failed to assert format for $kind entry: $line")
        return null
    }
}