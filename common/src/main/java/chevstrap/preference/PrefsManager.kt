package chevstrap.preference

import android.content.Context
import android.util.Base64
import chevstrap.extensions.EncryptionManager

object PrefsManager {

    private lateinit var kv: FLKVManager

    fun initialize(
        context: Context
    ) {
        if (!::kv.isInitialized) {
            kv = FLKVManager.defaultFLKV(
                context.applicationContext
            )
            rescueRemovedOAuth2Session()
        }
    }

    /**
     * The OAuth2 auth mode was removed. Restore a WebView session that older
     * builds moved into the OAuth2 slots and convert stored OAuth2 mode back
     * to the WebView login, which is the only token-based mode left.
     */
    private fun rescueRemovedOAuth2Session() {
        runCatching {
            val mode = get(DISCORD_AUTH_MODE, "")
            val oauthToken = getEncrypted(OAUTH_ACCESS_TOKEN)
            val hasOAuthData = oauthToken.isNotBlank() ||
                getEncrypted(OAUTH_REFRESH_TOKEN).isNotBlank()
            if (mode != AUTH_MODE_OAUTH2 && !(mode == AUTH_MODE_SDK && hasOAuthData)) return

            val legacyToken = getEncrypted(TOKEN)
            if (legacyToken.isBlank() && oauthToken.isNotBlank()) {
                setEncrypted(TOKEN, oauthToken)
            }
            remove(OAUTH_ACCESS_TOKEN)
            remove(OAUTH_REFRESH_TOKEN)
            remove(OAUTH_TOKEN_EXPIRY)
            remove(OAUTH_SCOPES)
            remove(OAUTH_STATE)
            remove(OAUTH_CODE_VERIFIER)
            remove(OAUTH_REQUESTED_SCOPES)
            remove(OAUTH_CLIENT_ID)
            set(DISCORD_AUTH_MODE, AUTH_MODE_WEBVIEW)
        }
    }

    fun setToken(
        token: String
    ) {
        if (token.isEmpty()) {
            remove(TOKEN)
        } else {
            setEncrypted(
                TOKEN,
                token
            )
        }
    }

    fun getToken(): String =
        getEncrypted(
            TOKEN
        )

    fun clearToken() {
        remove(TOKEN)
    }

    fun setDiscordAuthMode(mode: String) {
        set(
            DISCORD_AUTH_MODE,
            if (mode == AUTH_MODE_SDK) AUTH_MODE_SDK else AUTH_MODE_WEBVIEW
        )
    }

    fun getDiscordAuthMode(): String =
        if (get(DISCORD_AUTH_MODE, AUTH_MODE_WEBVIEW) == AUTH_MODE_SDK) {
            AUTH_MODE_SDK
        } else {
            AUTH_MODE_WEBVIEW
        }

    fun isSdkMode(): Boolean = getDiscordAuthMode() == AUTH_MODE_SDK

    fun setSdkInstalled(installed: Boolean) = set(DISCORD_SDK_INSTALLED, installed)

    fun isSdkInstalled(): Boolean = get(DISCORD_SDK_INSTALLED, false)

    fun getActiveDiscordToken(): String =
        if (isSdkMode()) "" else getToken()

    fun hasDiscordSession(): Boolean =
        if (isSdkMode()) isSdkInstalled() else getToken().isNotBlank()

    fun getDiscordAuthorizationHeader(): String {
        if (isSdkMode() || !hasDiscordSession()) return ""
        return getToken()
    }

    fun clearDiscordSession() {
        remove(OAUTH_ACCESS_TOKEN)
        remove(OAUTH_REFRESH_TOKEN)
        remove(OAUTH_TOKEN_EXPIRY)
        remove(OAUTH_SCOPES)
        remove(OAUTH_STATE)
        remove(OAUTH_CODE_VERIFIER)
        remove(OAUTH_REQUESTED_SCOPES)
        remove(OAUTH_CLIENT_ID)
        clearToken()
        clearDiscordProfileCache()
    }

    fun setDiscordProfileCache(value: String) {
        if (value.isBlank()) remove(DISCORD_PROFILE_CACHE)
        else setEncrypted(DISCORD_PROFILE_CACHE, value)
    }

    fun getDiscordProfileCache(): String = getEncrypted(DISCORD_PROFILE_CACHE)

    fun clearDiscordProfileCache() {
        remove(DISCORD_PROFILE_CACHE)
    }

    private fun setEncrypted(
        key: String,
        value: String
    ) {
        ensureInitialized()

        val encrypted = EncryptionManager.encrypt(
            value.toByteArray()
        )

        set(
            key,
            Base64.encodeToString(
                encrypted,
                Base64.NO_WRAP
            )
        )
    }

    private fun getEncrypted(
        key: String
    ): String {
        ensureInitialized()

        val encoded = get(
            key,
            ""
        )

        if (encoded.isEmpty()) {
            return ""
        }

        return try {
            val encrypted = Base64.decode(
                encoded,
                Base64.NO_WRAP
            )

            val decrypted = EncryptionManager.decrypt(
                encrypted
            )

            String(
                decrypted,
                Charsets.UTF_8
            )
        } catch (_: Throwable) {
            ""
        }
    }

    fun getStatus(): String {
        ensureInitialized()

        return get(
            STATUS,
            ""
        )
    }

    fun setStatus(
        status: String
    ) {
        ensureInitialized()

        set(
            STATUS,
            status
        )
    }

    operator fun set(
        key: String,
        value: Any?
    ): Boolean {
        ensureInitialized()

        return when (value) {
            is String? ->
                kv.encode(
                    key,
                    value
                )

            is Int ->
                kv.encode(
                    key,
                    value
                )

            is Boolean ->
                kv.encode(
                    key,
                    value
                )

            is Float ->
                kv.encode(
                    key,
                    value
                )

            is Long ->
                kv.encode(
                    key,
                    value
                )

            else ->
                throw UnsupportedOperationException(
                    "Not yet implemented"
                )
        }
    }

    private inline operator fun <reified T : Any> get(
        key: String,
        defaultValue: T? = null
    ): T {
        ensureInitialized()

        return when (T::class) {

            String::class ->
                kv.decodeString(
                    key,
                    defaultValue as String? ?: ""
                ) as T

            Int::class ->
                kv.decodeInt(
                    key,
                    defaultValue as? Int ?: -1
                ) as T

            Boolean::class ->
                kv.decodeBool(
                    key,
                    defaultValue as? Boolean ?: false
                ) as T

            Float::class ->
                kv.decodeFloat(
                    key,
                    defaultValue as? Float ?: -1f
                ) as T

            Long::class ->
                kv.decodeLong(
                    key,
                    defaultValue as? Long ?: -1L
                ) as T

            else ->
                throw UnsupportedOperationException(
                    "Not yet implemented"
                )
        }
    }

    fun remove(
        key: String
    ) {
        ensureInitialized()

        kv.removeValueForKey(
            key
        )
    }

    fun ensureInitialized() {
        check(::kv.isInitialized) {
            "PrefsManager is not initialized. Call PrefsManager.initialize(context) first."
        }
    }

    const val TOKEN = "token"
    const val STATUS = "status"
    const val DISCORD_AUTH_MODE = "discord_auth_mode"
    const val AUTH_MODE_WEBVIEW = "webview"
    const val AUTH_MODE_SDK = "sdk"
    const val DISCORD_SDK_INSTALLED = "discord_sdk_installed"
    const val DISCORD_PROFILE_CACHE = "discord_profile_cache"

    // Slots left behind by the removed OAuth2 auth mode. They are only read
    // once during startup to rescue a migrated WebView token, then deleted.
    private const val AUTH_MODE_OAUTH2 = "oauth2"
    private const val OAUTH_ACCESS_TOKEN = "oauth_access_token"
    private const val OAUTH_CLIENT_ID = "oauth_client_id"
    private const val OAUTH_SCOPES = "oauth_scopes"
    private const val OAUTH_STATE = "oauth_state"
    private const val OAUTH_CODE_VERIFIER = "oauth_code_verifier"
    private const val OAUTH_REQUESTED_SCOPES = "oauth_requested_scopes"
    private const val OAUTH_REFRESH_TOKEN = "oauth_refresh_token"
    private const val OAUTH_TOKEN_EXPIRY = "oauth_token_expiry"
}
