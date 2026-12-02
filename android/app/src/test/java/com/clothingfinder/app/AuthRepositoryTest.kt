package com.clothingfinder.app

import com.clothingfinder.app.data.auth.AuthRepository
import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.auth.api.AuthApi
import com.google.gson.GsonBuilder
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AuthRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var store: MemorySessionStore
    private lateinit var repository: AuthRepository

    @Before fun setUp() {
        server = MockWebServer().apply { start() }
        store = MemorySessionStore()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build().create(AuthApi::class.java)
        repository = AuthRepository(api, store)
    }

    @After fun tearDown() = server.shutdown()

    @Test fun verifiedLoginStoresTokensUnderImmutableUserId() = runTest {
        server.enqueue(MockResponse().setHeader("Content-Type", "application/json").setBody(
            """{"access":"access-token","refresh":"refresh-token","user":{"id":"user-uuid","email":"user@example.com","is_email_verified":true,"google_linked":false}}"""
        ))
        val user = repository.login("user@example.com", "password")
        assertEquals("user-uuid", user.id)
        assertEquals("user-uuid", store.session?.userId)
        assertEquals("/api/v1/auth/login/", server.takeRequest().path)
    }

    @Test fun logoutClearsLocalCredentialsAfterBackendRequest() = runTest {
        store.save(AuthSession("user-id", "access", "refresh"))
        server.enqueue(MockResponse().setResponseCode(204))
        repository.logout()
        assertNull(store.session)
        assertEquals("Bearer access", server.takeRequest().getHeader("Authorization"))
    }

    @Test fun loginSurfacesSafeUserFacingMessageOnHttp400() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(400)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"non_field_errors":["Invalid email or password."]}""")
        )
        val failure = runCatching { repository.login(" user@example.com ", "NewPass123!") }.exceptionOrNull()
        assertEquals("Invalid email or password.", failure?.message)
        val recorded = server.takeRequest().body.readUtf8()
        assertEquals("""{"email":"user@example.com","password":"NewPass123!"}""", recorded)
    }

    @Test fun resetPasswordSurfacesDetailAndFieldErrorsAndTrimsToken() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(400)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"detail":"Invalid or expired token."}""")
        )
        val tokenFailure = runCatching { repository.resetPassword("  reset-token-123 \n", "NewPass123!") }.exceptionOrNull()
        assertEquals("Invalid or expired token.", tokenFailure?.message)
        val recorded = server.takeRequest().body.readUtf8()
        assertEquals("""{"token":"reset-token-123","new_password":"NewPass123!"}""", recorded)

        server.enqueue(
            MockResponse()
                .setResponseCode(400)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"new_password":["This password is too short. It must contain at least 8 characters."]}""")
        )
        val passwordFailure = runCatching { repository.resetPassword("reset-token-123", "short") }.exceptionOrNull()
        assertEquals("This password is too short. It must contain at least 8 characters.", passwordFailure?.message)
    }
}

private class MemorySessionStore : AuthSessionStore {
    var session: AuthSession? = null
    override fun load(): AuthSession? = session
    override fun save(session: AuthSession) { this.session = session }
    override fun clear() { session = null }
}
