package com.chevstrap.rbx.utility

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Base64
import chevstrap.preference.PrefsManager
import com.chevstrap.rbx.App
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

object DiscordOAuth {

    sealed class Result {
        data class Success(val user: DiscordAccount.User) : Result()
        data class Failure(val message: String) : Result()
    }

    private const val CLIENT_ID =
        "1583538475725095014"

    private const val REDIRECT_URI =
        "https://kohapaws.github.io/Nullstrap/callback"

    private const val SCOPES =
        "identify rpc rpc.activities.write"

    private const val AUTHORIZE_URL =
        "https://discord.com/oauth2/authorize"

    private const val TOKEN_URL =
        "https://discord.com/api/oauth2/token"

    private const val USER_URL =
        "https://discord.com/api/users/@me"

    private val client = OkHttpClient()
    private val main = Handler(Looper.getMainLooper())
    private val secureRandom = SecureRandom()

    fun isOAuthCallback(uri: Uri?): Boolean {
        if (uri == null) return false
        if (!"nullstrap".equals(uri.scheme, ignoreCase = true)) return false
        if (!"oauth".equals(uri.host, ignoreCase = true)) return false
        return uri.path?.startsWith("/callback") == true
    }

    fun beginLogin(context: Context): String? {
        return try {
            val verifier = randomUrlSafe(32)
            val state = randomUrlSafe(32)

            PrefsManager.setOAuthCodeVerifier(verifier)
            PrefsManager.setOAuthState(state)

            val uri = Uri.parse(AUTHORIZE_URL)
                .buildUpon()
                .appendQueryParameter("response_type", "code")
                .appendQueryParameter("client_id", CLIENT_ID)
                .appendQueryParameter("redirect_uri", REDIRECT_URI)
                .appendQueryParameter("scope", SCOPES)
                .appendQueryParameter("state", state)
                .appendQueryParameter("code_challenge", challenge(verifier))
                .appendQueryParameter("code_challenge_method", "S256")
                .appendQueryParameter("prompt", "consent")
                .build()

            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            null
        } catch (_: ActivityNotFoundException) {
            "No browser is available to open Discord."
        } catch (e: Exception) {
            App.logger.writeException("DiscordOAuth::beginLogin", e)
            e.message?.takeIf { it.isNotBlank() } ?: "Could not open Discord sign-in."
        }
    }

    fun handleCallback(
        uri: Uri,
        onResult: (Result) -> Unit
    ) {
        Thread {
            val result = try {
                completeCallback(uri)
            } catch (e: Exception) {
                App.logger.writeException("DiscordOAuth::handleCallback", e)
                Result.Failure(friendlyNetworkMessage(e))
            }

            main.post { onResult(result) }
        }.start()
    }

    private fun completeCallback(uri: Uri): Result {
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            PrefsManager.clearOAuthPendingFlow()
            return Result.Failure(
                if (error.equals("access_denied", ignoreCase = true)) {
                    "Discord sign-in was canceled."
                } else {
                    uri.getQueryParameter("error_description")
                        ?.takeIf { it.isNotBlank() }
                        ?: "Discord could not complete sign-in ($error)."
                }
            )
        }

        val code = uri.getQueryParameter("code")
        if (code.isNullOrBlank()) {
            PrefsManager.clearOAuthPendingFlow()
            return Result.Failure("Discord did not return an authorization code.")
        }

        val state = uri.getQueryParameter("state")
        val expectedState = PrefsManager.getOAuthState()
        val verifier = PrefsManager.getOAuthCodeVerifier()
        PrefsManager.clearOAuthPendingFlow()

        if (expectedState.isBlank() || state.isNullOrBlank() || state != expectedState) {
            return Result.Failure(
                if (expectedState.isBlank()) {
                    "Discord sign-in session expired. Please try again."
                } else {
                    "Discord sign-in state did not match. Please try again."
                }
            )
        }

        if (verifier.isBlank()) {
            return Result.Failure("Discord sign-in session expired. Please try again.")
        }

        val tokenResponse = post(
            TOKEN_URL,
            FormBody.Builder()
                .add("client_id", CLIENT_ID)
                .add("grant_type", "authorization_code")
                .add("code", code)
                .add("redirect_uri", REDIRECT_URI)
                .add("code_verifier", verifier)
                .build()
        )

        val tokenCode = tokenResponse.code
        val tokenBody = tokenResponse.body.string()
        tokenResponse.close()

        if (!tokenResponse.isSuccessful) {
            App.logger.writeLine(
                "DiscordOAuth::completeCallback",
                "Token exchange failed ($tokenCode): $tokenBody"
            )
            return Result.Failure(tokenErrorMessage(tokenBody, tokenCode))
        }

        val tokens = JSONObject(tokenBody)
        val accessToken = tokens.optString("access_token").orEmpty()
        if (accessToken.isBlank()) {
            return Result.Failure("Discord did not return an access token.")
        }

        val refreshToken = tokens.optString("refresh_token").orEmpty()
        val expiresIn = tokens.optLong("expires_in", 0L)
        val expiresAt = if (expiresIn > 0L) {
            System.currentTimeMillis() + expiresIn * 1000L
        } else {
            0L
        }

        PrefsManager.setToken(accessToken)
        PrefsManager.setOAuthRefreshToken(refreshToken)
        PrefsManager.setOAuthTokenExpiresAt(expiresAt)

        val profileRequest = Request.Builder()
            .url(USER_URL)
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .build()

        client.newCall(profileRequest).execute().use { profileResponse ->
            if (!profileResponse.isSuccessful) {
                val body = profileResponse.body.string()
                val profileCode = profileResponse.code
                App.logger.writeLine(
                    "DiscordOAuth::completeCallback",
                    "Profile fetch failed ($profileCode): $body"
                )
                PrefsManager.clearOAuthSession()
                return Result.Failure(
                    if (profileCode == 401 || profileCode == 403) {
                        "Discord session expired. Please sign in again."
                    } else {
                        "Could not load your Discord profile (HTTP $profileCode)."
                    }
                )
            }

            val profile = JSONObject(profileResponse.body.string())
            val user = DiscordAccount.applyOAuthProfile(profile)
            return Result.Success(user)
        }
    }

    private fun post(
        url: String,
        body: FormBody
    ): okhttp3.Response {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .post(body)
            .build()
        return client.newCall(request).execute()
    }

    private fun tokenErrorMessage(
        body: String,
        code: Int
    ): String {
        val description = try {
            val json = JSONObject(body)
            json.optString("error_description").orEmpty()
                .ifBlank { json.optString("error").orEmpty() }
        } catch (_: Exception) {
            ""
        }

        if (description.equals("invalid grant", ignoreCase = true) ||
            description.equals("invalid_grant", ignoreCase = true)
        ) {
            return "Discord sign-in code expired. Please try again."
        }

        return description.takeIf { it.isNotBlank() }
            ?: "Discord sign-in failed (HTTP $code)."
    }

    private fun friendlyNetworkMessage(e: Exception): String {
        val message = e.message?.takeIf { it.isNotBlank() }
            ?: return "Could not reach Discord. Check your connection and try again."
        return if (message.contains("failed to connect", ignoreCase = true) ||
            message.contains("timeout", ignoreCase = true) ||
            message.contains("unable to resolve", ignoreCase = true)
        ) {
            "Could not reach Discord. Check your connection and try again."
        } else {
            message
        }
    }

    private fun randomUrlSafe(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(
            bytes,
            Base64.URL_SAFE or Base64.NO_WRAP
        ).trimEnd('=')
    }

    private fun challenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(
            digest,
            Base64.URL_SAFE or Base64.NO_WRAP
        ).trimEnd('=')
    }
}
