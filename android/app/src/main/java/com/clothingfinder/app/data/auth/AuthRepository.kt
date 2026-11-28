package com.clothingfinder.app.data.auth

import com.clothingfinder.app.data.auth.api.AuthApi
import com.clothingfinder.app.data.auth.api.EmailPasswordRequest
import com.clothingfinder.app.data.auth.api.EmailRequest
import com.clothingfinder.app.data.auth.api.GoogleTokenRequest
import com.clothingfinder.app.data.auth.api.RefreshRequest
import com.clothingfinder.app.data.auth.api.ResetPasswordRequest
import com.clothingfinder.app.data.auth.api.TokenRequest
import com.clothingfinder.app.data.auth.api.UserDto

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
        save(api.login(EmailPasswordRequest(email, password)))

    override suspend fun register(email: String, password: String) {
        api.register(EmailPasswordRequest(email, password))
    }

    override suspend fun verifyEmail(token: String) { api.verifyEmail(TokenRequest(token)) }
    override suspend fun resendVerification(email: String) { api.resendVerification(EmailRequest(email)) }
    override suspend fun requestPasswordReset(email: String) { api.passwordRecovery(EmailRequest(email)) }
    override suspend fun resetPassword(token: String, password: String) {
        api.passwordReset(ResetPasswordRequest(token, password))
        sessions.clear()
    }

    override suspend fun googleSignIn(idToken: String): UserDto = save(api.googleSignIn(GoogleTokenRequest(idToken)))

    override suspend fun linkGoogle(idToken: String): UserDto {
        val session = requireSession()
        return api.linkGoogle("Bearer ${session.accessToken}", GoogleTokenRequest(idToken))
    }

    override suspend fun profile(): UserDto {
        val session = requireSession()
        return api.profile("Bearer ${session.accessToken}")
    }

    override suspend fun logout() {
        val session = sessions.load()
        try {
            if (session != null) api.logout("Bearer ${session.accessToken}", RefreshRequest(session.refreshToken))
        } finally {
            sessions.clear()
        }
    }

    override suspend fun deleteAccount(): String {
        val session = requireSession()
        api.deleteAccount("Bearer ${session.accessToken}")
        sessions.clear()
        return session.userId
    }

    private fun save(tokens: com.clothingfinder.app.data.auth.api.TokenPairDto): UserDto {
        sessions.save(AuthSession(tokens.user.id, tokens.access, tokens.refresh))
        return tokens.user
    }

    private fun requireSession(): AuthSession = sessions.load() ?: error("Authentication is required.")
}
