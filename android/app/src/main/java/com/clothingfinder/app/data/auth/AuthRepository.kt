package com.clothingfinder.app.data.auth

import com.clothingfinder.app.data.auth.api.AuthApi
import com.clothingfinder.app.data.auth.api.EmailPasswordRequest
import com.clothingfinder.app.data.auth.api.EmailRequest
import com.clothingfinder.app.data.auth.api.GoogleTokenRequest
import com.clothingfinder.app.data.auth.api.RefreshRequest
import com.clothingfinder.app.data.auth.api.ResetPasswordRequest
import com.clothingfinder.app.data.auth.api.TokenRequest
import com.clothingfinder.app.data.auth.api.UserDto
import com.google.gson.JsonParser
import retrofit2.HttpException

interface AuthDataSource {
    fun isSignedIn(): Boolean
    suspend fun login(email: String, password: String): UserDto
    suspend fun register(email: String, password: String)
    suspend fun verifyEmail(token: String)
    suspend fun resendVerification(email: String)
    suspend fun requestPasswordReset(email: String)
    suspend fun resetPassword(token: String, password: String)
    suspend fun googleSignIn(idToken: String): UserDto
    suspend fun linkGoogle(idToken: String): UserDto
    suspend fun profile(): UserDto
    suspend fun logout()
    /**
     * Requests account deletion from the backend, then clears local credentials.
     * Returns the [userId] of the now-deleted account so callers can wipe
     * account-keyed offline cache entries (S-06) without needing to query the
     * session store after it has been cleared.
     *
     * S-08 coordination note: S-08 must check the returned [userId] against
     * any pending synchronisation queue and discard all operations for that
     * account before this method returns to prevent replay after deletion.
     */
    suspend fun deleteAccount(): String
}

class AuthRepository(
    private val api: AuthApi,
    private val sessions: AuthSessionStore,
) : AuthDataSource {
    override fun isSignedIn(): Boolean = sessions.load() != null
    override suspend fun login(email: String, password: String): UserDto =
        safeAuthCall { save(api.login(EmailPasswordRequest(email.trim(), password))) }

    override suspend fun register(email: String, password: String) {
        safeAuthCall { api.register(EmailPasswordRequest(email.trim(), password)) }
    }

    override suspend fun verifyEmail(token: String) {
        safeAuthCall { api.verifyEmail(TokenRequest(token.trim())) }
    }
    override suspend fun resendVerification(email: String) {
        safeAuthCall { api.resendVerification(EmailRequest(email.trim())) }
    }
    override suspend fun requestPasswordReset(email: String) {
        safeAuthCall { api.passwordRecovery(EmailRequest(email.trim())) }
    }
    override suspend fun resetPassword(token: String, password: String) {
        safeAuthCall { api.passwordReset(ResetPasswordRequest(token.trim(), password)) }
        sessions.clear()
    }

    override suspend fun googleSignIn(idToken: String): UserDto =
        safeAuthCall { save(api.googleSignIn(GoogleTokenRequest(idToken))) }

    override suspend fun linkGoogle(idToken: String): UserDto {
        val session = requireSession()
        return safeAuthCall { api.linkGoogle("Bearer ${session.accessToken}", GoogleTokenRequest(idToken)) }
    }

    override suspend fun profile(): UserDto {
        val session = requireSession()
        return safeAuthCall { api.profile("Bearer ${session.accessToken}") }
    }

    override suspend fun logout() {
        val session = sessions.load()
        try {
            if (session != null) {
                safeAuthCall { api.logout("Bearer ${session.accessToken}", RefreshRequest(session.refreshToken)) }
            }
        } finally {
            sessions.clear()
        }
    }

    override suspend fun deleteAccount(): String {
        val session = requireSession()
        safeAuthCall { api.deleteAccount("Bearer ${session.accessToken}") }
        sessions.clear()
        return session.userId
    }

    private fun save(tokens: com.clothingfinder.app.data.auth.api.TokenPairDto): UserDto {
        sessions.save(AuthSession(tokens.user.id, tokens.access, tokens.refresh))
        return tokens.user
    }

    private fun requireSession(): AuthSession = sessions.load() ?: error("Authentication is required.")

    private suspend fun <T> safeAuthCall(block: suspend () -> T): T {
        return try {
            block()
        } catch (error: HttpException) {
            val detail = extractErrorDetail(error)
            val fallback = when (error.code()) {
                400 -> "Please check your input and try again."
                401 -> "Authentication failed. Please sign in again."
                403 -> "Email verification is required."
                409 -> "This account conflicts with an existing sign-in method."
                else -> "Request failed (HTTP ${error.code()})."
            }
            throw IllegalStateException(detail ?: fallback, error)
        }
    }

    private fun extractErrorDetail(error: HttpException): String? {
        val raw = runCatching { error.response()?.errorBody()?.string() }.getOrNull() ?: return null
        return runCatching {
            val element = JsonParser.parseString(raw)
            if (!element.isJsonObject) return@runCatching null
            val obj = element.asJsonObject
            val preferredKeys = listOf(
                "detail",
                "non_field_errors",
                "new_password",
                "password",
                "email",
                "token",
                "id_token",
                "refresh",
            )
            for (key in preferredKeys) {
                if (!obj.has(key)) continue
                val value = obj.get(key)
                when {
                    value.isJsonPrimitive && value.asString.isNotBlank() -> return@runCatching value.asString
                    value.isJsonArray -> {
                        val first = value.asJsonArray.firstOrNull()
                        if (first != null && first.isJsonPrimitive && first.asString.isNotBlank()) {
                            return@runCatching first.asString
                        }
                    }
                }
            }
            for ((_, value) in obj.entrySet()) {
                when {
                    value.isJsonPrimitive && value.asString.isNotBlank() -> return@runCatching value.asString
                    value.isJsonArray -> {
                        val first = value.asJsonArray.firstOrNull()
                        if (first != null && first.isJsonPrimitive && first.asString.isNotBlank()) {
                            return@runCatching first.asString
                        }
                    }
                }
            }
            null
        }.getOrNull()
    }
}
