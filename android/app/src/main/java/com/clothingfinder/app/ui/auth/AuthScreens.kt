package com.clothingfinder.app.ui.auth

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clothingfinder.app.BuildConfig
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(viewModel: LoginViewModel, onBack: () -> Unit, onRegister: () -> Unit, onVerify: () -> Unit, onRecover: () -> Unit, onSignedIn: () -> Unit) {
    var email by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activity = requireNotNull(LocalActivity.current); val scope = rememberCoroutineScope()
    LaunchedEffect(state) { if (state is AuthFormState.Success) onSignedIn() }
    AuthLayout("Sign in", onBack) {
        EmailField(email) { email = it }; PasswordField(password, "Password") { password = it }
        Button(onClick = { viewModel.login(email, password) }, enabled = state !is AuthFormState.Loading) { Text("Sign in") }
        Button(onClick = { scope.launch { runCatching { requestGoogleIdToken(activity, BuildConfig.GOOGLE_SERVER_CLIENT_ID) }.onSuccess(viewModel::google).onFailure { viewModel.reportError(it.message ?: "Google sign-in failed.") } } }) { Text("Continue with Google") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onRegister) { Text("Register") }; Button(onClick = onVerify) { Text("Verify email") }
        }
        Button(onClick = onRecover) { Text("Forgot password") }
        StateMessage(state)
    }
}

@Composable
fun RegistrationScreen(viewModel: AuthActionsViewModel, onBack: () -> Unit) {
    var email by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }
    val state by viewModel.state.collectAsStateWithLifecycle()
    AuthLayout("Create account", onBack) {
        EmailField(email) { email = it }; PasswordField(password, "Password") { password = it }
        Button(onClick = { viewModel.register(email, password) }) { Text("Register") }; StateMessage(state)
    }
}

@Composable
fun VerificationScreen(viewModel: AuthActionsViewModel, onBack: () -> Unit) {
    var token by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }
    val state by viewModel.state.collectAsStateWithLifecycle()
    AuthLayout("Verify email", onBack) {
        OutlinedTextField(token, { token = it }, label = { Text("Verification token") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { viewModel.verify(token) }) { Text("Verify") }
        EmailField(email) { email = it }; Button(onClick = { viewModel.resend(email) }) { Text("Resend verification") }
        StateMessage(state)
    }
}

@Composable
fun RecoveryScreen(viewModel: AuthActionsViewModel, onBack: () -> Unit, onReset: () -> Unit) {
    var email by remember { mutableStateOf("") }; val state by viewModel.state.collectAsStateWithLifecycle()
    AuthLayout("Password recovery", onBack) {
        EmailField(email) { email = it }; Button(onClick = { viewModel.recover(email) }) { Text("Send reset instructions") }
        Button(onClick = onReset) { Text("I have a reset token") }; StateMessage(state)
    }
}

@Composable
fun ResetScreen(viewModel: AuthActionsViewModel, onBack: () -> Unit) {
    var token by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }; val state by viewModel.state.collectAsStateWithLifecycle()
    AuthLayout("Reset password", onBack) {
        OutlinedTextField(token, { token = it }, label = { Text("Reset token") }, modifier = Modifier.fillMaxWidth())
        PasswordField(password, "New password") { password = it }; Button(onClick = { viewModel.reset(token, password) }) { Text("Reset password") }; StateMessage(state)
    }
}

@Composable
fun AccountScreen(viewModel: AccountViewModel, onBack: () -> Unit, onLoggedOut: () -> Unit, onAccountDeleted: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val awaitingConfirm by viewModel.awaitingDeleteConfirmation.collectAsStateWithLifecycle()
    val activity = requireNotNull(LocalActivity.current); val scope = rememberCoroutineScope()
    LaunchedEffect(state) {
        when {
            (state as? AuthFormState.Success)?.message == "Signed out." -> onLoggedOut()
            (state as? AuthFormState.Success)?.message == DELETED_MESSAGE -> onAccountDeleted()
        }
    }
    AuthLayout("Account settings", onBack) {
        if (state is AuthFormState.Success) {
            val user = (state as AuthFormState.Success).user
            if (user != null) { Text(user.email); Text(if (user.isEmailVerified) "Email verified" else "Email not verified"); Text(if (user.googleLinked) "Google linked" else "Google not linked") }
        }
        Button(onClick = { scope.launch { runCatching { requestGoogleIdToken(activity, BuildConfig.GOOGLE_SERVER_CLIENT_ID) }.onSuccess(viewModel::linkGoogle).onFailure { viewModel.reportError(it.message ?: "Google linking failed.") } } }) { Text("Link Google account") }
        Button(onClick = { viewModel.logout() }) { Text("Sign out") }
        if (!awaitingConfirm) {
            Button(
                onClick = { viewModel.requestDeleteAccount() },
                enabled = state !is AuthFormState.Loading,
            ) { Text("Delete account") }
        } else {
            Text(
                "This will permanently delete your account and all associated data. This cannot be undone.",
                color = MaterialTheme.colorScheme.error,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.confirmDeleteAccount() },
                    enabled = state !is AuthFormState.Loading,
                ) { Text("Confirm delete") }
                Button(onClick = { viewModel.cancelDeleteAccount() }) { Text("Cancel") }
            }
        }
        StateMessage(state)
    }
}

@Composable private fun AuthLayout(title: String, onBack: () -> Unit, content: @Composable () -> Unit) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Button(onClick = onBack) { Text("Back") }; Text(title, style = MaterialTheme.typography.headlineMedium); content()
}
@Composable private fun EmailField(value: String, change: (String) -> Unit) = OutlinedTextField(value, change, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
@Composable private fun PasswordField(value: String, label: String, change: (String) -> Unit) = OutlinedTextField(value, change, label = { Text(label) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
@Composable private fun StateMessage(state: AuthFormState) { when (state) { AuthFormState.Loading -> CircularProgressIndicator(); is AuthFormState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error); is AuthFormState.Success -> Text(state.message); AuthFormState.Idle -> Unit } }
