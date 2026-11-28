package com.clothingfinder.app

import com.clothingfinder.app.data.auth.AuthDataSource
import com.clothingfinder.app.data.auth.api.UserDto
import com.clothingfinder.app.ui.auth.AuthFormState
import com.clothingfinder.app.ui.auth.LoginViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun loginFailureProducesValidationErrorState() = runTest {
        val viewModel = LoginViewModel(FailingAuthDataSource())
        viewModel.login("user@example.com", "wrong")
        advanceUntilIdle()
        assertTrue(viewModel.state.value is AuthFormState.Error)
    }
}

private class FailingAuthDataSource : AuthDataSource {
    override fun isSignedIn(): Boolean = false
    override suspend fun login(email: String, password: String): UserDto = error("Invalid email or password")
    override suspend fun register(email: String, password: String) = Unit
    override suspend fun verifyEmail(token: String) = Unit
    override suspend fun resendVerification(email: String) = Unit
    override suspend fun requestPasswordReset(email: String) = Unit
    override suspend fun resetPassword(token: String, password: String) = Unit
    override suspend fun googleSignIn(idToken: String): UserDto = error("unused")
    override suspend fun linkGoogle(idToken: String): UserDto = error("unused")
    override suspend fun profile(): UserDto = error("unused")
    override suspend fun logout() = Unit
    override suspend fun deleteAccount(): String = error("unused")
}
