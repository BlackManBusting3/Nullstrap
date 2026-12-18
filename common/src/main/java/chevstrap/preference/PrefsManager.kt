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
        }
    }

    fun setToken(
        token: String
    ) {
        setEncrypted(
            TOKEN,
            token
        )

        if (token.isNotEmpty()) {
            setOAuthRefreshToken("")
            setOAuthTokenExpiresAt(0L)
        }
    }

    fun getToken(): String =
        getEncrypted(
            TOKEN
        )

    fun setOAuthState(state: String) {
        set(
            OAUTH_STATE,
            state
        )
    }

    fun getOAuthState(): String =
        get(
            OAUTH_STATE,
            ""
        )

    fun setOAuthCodeVerifier(verifier: String) {
        set(
            OAUTH_CODE_VERIFIER,
            verifier
        )
    }

    fun getOAuthCodeVerifier(): String =
        get(
            OAUTH_CODE_VERIFIER,
            ""
        )

    fun setOAuthRefreshToken(token: String) {
        setEncrypted(
            OAUTH_REFRESH_TOKEN,
            token
        )
    }

    fun getOAuthRefreshToken(): String =
        getEncrypted(
            OAUTH_REFRESH_TOKEN
        )

    fun setOAuthTokenExpiresAt(expiresAt: Long) {
        set(
            OAUTH_TOKEN_EXPIRY,
            expiresAt
        )
    }

    fun getOAuthTokenExpiresAt(): Long =
        get(
            OAUTH_TOKEN_EXPIRY,
            0L
        )

    fun clearOAuthPendingFlow() {
        remove(OAUTH_STATE)
        remove(OAUTH_CODE_VERIFIER)
    }

    fun clearOAuthSession() {
        setToken("")
        setOAuthRefreshToken("")
        setOAuthTokenExpiresAt(0L)
        clearOAuthPendingFlow()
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
    const val OAUTH_STATE = "oauth_state"
    const val OAUTH_CODE_VERIFIER = "oauth_code_verifier"
    const val OAUTH_REFRESH_TOKEN = "oauth_refresh_token"
    const val OAUTH_TOKEN_EXPIRY = "oauth_token_expiry"
}