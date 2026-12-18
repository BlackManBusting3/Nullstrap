package com.chevstrap.rbx.utility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscordErrorsTest {

    @Test
    fun detectsMissingRpcScopes() {
        assertEquals(listOf("rpc", "rpc.activities.write"), DiscordErrors.missingRequiredScopes(""))
        assertEquals(emptyList<String>(), DiscordErrors.missingRequiredScopes("identify rpc rpc.activities.write"))
        assertEquals(listOf("rpc.activities.write"), DiscordErrors.missingRequiredScopes("identify rpc"))

        val message = DiscordErrors.friendly("Missing scope: rpc.activities.write")
        assertTrue(message.contains("rpc"))
        assertTrue(message.contains("rpc.activities.write"))
    }

    @Test
    fun mapsUnapprovedTesterErrors() {
        val message = DiscordErrors.friendly(
            "{\"message\":\"This account is not an approved tester for this application\"}",
            403
        )
        assertTrue(message.contains("approved tester"))
    }

    @Test
    fun mapsRateLimitErrors() {
        val message = DiscordErrors.friendly(
            "{\"message\":\"You are being rate limited.\",\"retry_after\":1.5}",
            429
        )
        assertTrue(message.contains("rate limit"))
    }

    @Test
    fun mapsRevokedAndGatewayAuthErrors() {
        val revoked = DiscordErrors.friendly(
            "{\"error\":\"invalid_grant\",\"error_description\":\"Token was revoked\"}",
            400
        )
        assertTrue(revoked.contains("revoked"))

        val gateway = DiscordErrors.friendly("Authentication failed", 4004)
        assertTrue(gateway.contains("4004"))
        assertTrue(gateway.contains("approved tester"))
    }

    @Test
    fun trimsPlainErrorMessages() {
        assertEquals(
            "Invalid form body",
            DiscordErrors.extractMessage("  Invalid form body  ")
        )
    }
}
