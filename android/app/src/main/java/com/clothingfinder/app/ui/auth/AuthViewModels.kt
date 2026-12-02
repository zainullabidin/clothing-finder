package com.clothingfinder.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clothingfinder.app.data.auth.AuthDataSource
import com.clothingfinder.app.data.auth.api.UserDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthFormState {
    data object Idle : AuthFormState
    data object Loading : AuthFormState
    data class Success(val message: String, val user: UserDto? = null) : AuthFormState
    data class Error(val message: String) : AuthFormState
}

/** Distinct marker so the navigation layer can react to deletion differently from logout. */
val DELETED_MESSAGE = "Account deleted."

class LoginViewModel(private val auth: AuthDataSource) : ViewModel() {
    private val _state = MutableStateFlow<AuthFormState>(AuthFormState.Idle)
    val state: StateFlow<AuthFormState> = _state.asStateFlow()

    fun login(email: String, password: String) = perform { AuthFormState.Success("Signed in.", auth.login(email, password)) }
    fun google(idToken: String) = perform { AuthFormState.Success("Signed in with Google.", auth.googleSignIn(idToken)) }
    fun reportError(message: String) { _state.value = AuthFormState.Error(message) }

    private fun perform(action: suspend () -> AuthFormState) {
        _state.value = AuthFormState.Loading
        viewModelScope.launch {
            _state.value = try { action() } catch (error: Exception) {
                AuthFormState.Error(error.message ?: "Authentication failed.")
            }
        }
    }
}

class AccountViewModel(private val auth: AuthDataSource) : ViewModel() {
    private val _state = MutableStateFlow<AuthFormState>(AuthFormState.Loading)
    val state: StateFlow<AuthFormState> = _state.asStateFlow()

    /** True when the user has tapped "Delete account" once and must confirm. */
    private val _awaitingDeleteConfirmation = MutableStateFlow(false)
    val awaitingDeleteConfirmation: StateFlow<Boolean> = _awaitingDeleteConfirmation.asStateFlow()

    /**
     * The immutable backend user-ID of the account that was just deleted.
     * Set before the success state is emitted so the navigation handler can
     * pass it to [OfflineCacheStore.clearAccount] to wipe account-keyed cache.
     *
     * S-08 coordination note: S-08 must observe [deletedUserId] becoming
     * non-null and discard all pending synchronisation operations for that
     * account rather than replaying them, so deletion remains authoritative.
     */
    private val _deletedUserId = MutableStateFlow<String?>(null)
    val deletedUserId: StateFlow<String?> = _deletedUserId.asStateFlow()

    init { profile() }
    fun profile() = perform { AuthFormState.Success("Account loaded.", auth.profile()) }
    fun linkGoogle(idToken: String) = perform { AuthFormState.Success("Google account linked.", auth.linkGoogle(idToken)) }
    fun logout() = perform { auth.logout(); AuthFormState.Success("Signed out.") }

    /** First tap: show confirmation prompt. */
    fun requestDeleteAccount() { _awaitingDeleteConfirmation.value = true }

    /** User cancelled the confirmation dialog. */
    fun cancelDeleteAccount() { _awaitingDeleteConfirmation.value = false }

    fun confirmDeleteAccount() {
        _awaitingDeleteConfirmation.value = false
        perform {
            val userId = auth.deleteAccount()
            _deletedUserId.value = userId
            AuthFormState.Success(DELETED_MESSAGE)
        }
    }

    fun reportError(message: String) { _state.value = AuthFormState.Error(message) }
    private fun perform(action: suspend () -> AuthFormState) {
        _state.value = AuthFormState.Loading
        viewModelScope.launch { _state.value = try { action() } catch (error: Exception) { AuthFormState.Error(error.message ?: "Request failed.") } }
    }
}

class AuthActionsViewModel(private val auth: AuthDataSource) : ViewModel() {
    private val _state = MutableStateFlow<AuthFormState>(AuthFormState.Idle)
    val state: StateFlow<AuthFormState> = _state.asStateFlow()
    fun register(email: String, password: String) = perform("Check your email to verify the account.") { auth.register(email, password) }
    fun verify(token: String) = perform("Email verified. You can now sign in.") { auth.verifyEmail(token) }
    fun resend(email: String) = perform("If eligible, verification instructions were sent.") { auth.resendVerification(email) }
    fun recover(email: String) = perform("If the account exists, reset instructions were sent.") { auth.requestPasswordReset(email) }
    fun reset(token: String, password: String) = perform("Password reset. Sign in again.") { auth.resetPassword(token, password) }
    private fun perform(message: String, action: suspend () -> Unit) {
        _state.value = AuthFormState.Loading
        viewModelScope.launch { _state.value = try { action(); AuthFormState.Success(message) } catch (error: Exception) { AuthFormState.Error(error.message ?: "Request failed.") } }
    }
}

class AuthViewModelFactory<T : ViewModel>(private val create: () -> T) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <V : ViewModel> create(modelClass: Class<V>): V = create() as V
}
