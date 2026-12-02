package com.clothingfinder.app.ui.auth

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clothingfinder.app.BuildConfig
import com.clothingfinder.app.ui.theme.BannerTone
import com.clothingfinder.app.ui.theme.FashionCard
import com.clothingfinder.app.ui.theme.FashionColors
import com.clothingfinder.app.ui.theme.FashionNoticeBanner
import com.clothingfinder.app.ui.theme.FashionPrimaryButton
import com.clothingfinder.app.ui.theme.FashionScaffold
import com.clothingfinder.app.ui.theme.FashionSecondaryButton
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(viewModel: LoginViewModel, onBack: () -> Unit, onRegister: () -> Unit, onVerify: () -> Unit, onRecover: () -> Unit, onSignedIn: () -> Unit) {
    var email by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activity = requireNotNull(LocalActivity.current); val scope = rememberCoroutineScope()
    LaunchedEffect(state) { if (state is AuthFormState.Success) onSignedIn() }
    AuthLayout("Sign in", onBack) {
        EmailField(email) { email = it }
        PasswordField(password, "Password") { password = it }
        FashionPrimaryButton(
            text = "Sign in",
            onClick = { viewModel.login(email, password) },
            enabled = state !is AuthFormState.Loading,
            modifier = Modifier.fillMaxWidth(),
        )
        FashionSecondaryButton(
            text = "Continue with Google",
            onClick = {
                scope.launch {
                    runCatching { requestGoogleIdToken(activity, BuildConfig.GOOGLE_SERVER_CLIENT_ID) }
                        .onSuccess(viewModel::google)
                        .onFailure { viewModel.reportError(it.message ?: "Google sign-in failed.") }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FashionSecondaryButton(text = "Register", onClick = onRegister, modifier = Modifier.weight(1f))
            FashionSecondaryButton(text = "Verify email", onClick = onVerify, modifier = Modifier.weight(1f))
        }
        FashionSecondaryButton(
            text = "Forgot password",
            onClick = onRecover,
            modifier = Modifier.fillMaxWidth(),
        )
        StateMessage(state)
    }
}

@Composable
fun RegistrationScreen(viewModel: AuthActionsViewModel, onBack: () -> Unit) {
    var email by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }
    val state by viewModel.state.collectAsStateWithLifecycle()
    AuthLayout("Create account", onBack) {
        EmailField(email) { email = it }
        PasswordField(password, "Password") { password = it }
        FashionPrimaryButton(
            text = "Register",
            onClick = { viewModel.register(email, password) },
            enabled = state !is AuthFormState.Loading,
            modifier = Modifier.fillMaxWidth(),
        )
        StateMessage(state)
    }
}

@Composable
fun VerificationScreen(viewModel: AuthActionsViewModel, onBack: () -> Unit) {
    var token by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }
    val state by viewModel.state.collectAsStateWithLifecycle()
    AuthLayout("Verify email", onBack) {
        OutlinedTextField(token, { token = it }, label = { Text("Verification token") }, modifier = Modifier.fillMaxWidth())
        FashionPrimaryButton(
            text = "Verify",
            onClick = { viewModel.verify(token) },
            enabled = state !is AuthFormState.Loading,
            modifier = Modifier.fillMaxWidth(),
        )
        EmailField(email) { email = it }
        FashionSecondaryButton(
            text = "Resend verification",
            onClick = { viewModel.resend(email) },
            enabled = state !is AuthFormState.Loading,
            modifier = Modifier.fillMaxWidth(),
        )
        StateMessage(state)
    }
}

@Composable
fun RecoveryScreen(viewModel: AuthActionsViewModel, onBack: () -> Unit, onReset: () -> Unit) {
    var email by remember { mutableStateOf("") }; val state by viewModel.state.collectAsStateWithLifecycle()
    AuthLayout("Password recovery", onBack) {
        EmailField(email) { email = it }
        FashionPrimaryButton(
            text = "Send reset instructions",
            onClick = { viewModel.recover(email) },
            enabled = state !is AuthFormState.Loading,
            modifier = Modifier.fillMaxWidth(),
        )
        FashionSecondaryButton(
            text = "I have a reset token",
            onClick = onReset,
            modifier = Modifier.fillMaxWidth(),
        )
        StateMessage(state)
    }
}

@Composable
fun ResetScreen(viewModel: AuthActionsViewModel, onBack: () -> Unit) {
    var token by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }; val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state) {
        if (state is AuthFormState.Success) {
            token = ""
            password = ""
        }
    }
    AuthLayout("Reset password", onBack) {
        OutlinedTextField(token, { token = it }, label = { Text("Reset token") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        PasswordField(password, "New password") { password = it }
        FashionPrimaryButton(
            text = "Reset password",
            onClick = { viewModel.reset(token.trim(), password) },
            enabled = state !is AuthFormState.Loading,
            modifier = Modifier.fillMaxWidth(),
        )
        StateMessage(state)
    }
}

@Composable
fun AccountScreen(
    viewModel: AccountViewModel,
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    onAccountDeleted: () -> Unit,
    onSizeProfile: () -> Unit = {},
) {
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
            if (user != null) {
                FashionCard {
                    Text(user.email, style = MaterialTheme.typography.titleMedium, color = FashionColors.ObsidianInk)
                    Text(
                        text = if (user.isEmailVerified) "Email verified" else "Email not verified",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (user.isEmailVerified) FashionColors.ForestAccent else FashionColors.AmberWarn,
                    )
                    Text(
                        text = if (user.googleLinked) "Google linked" else "Google not linked",
                        style = MaterialTheme.typography.bodySmall,
                        color = FashionColors.MutedSlate,
                    )
                }
            }
        }
        FashionPrimaryButton(
            text = "Personal Size Profile",
            onClick = onSizeProfile,
            modifier = Modifier.fillMaxWidth(),
        )
        FashionSecondaryButton(
            text = "Link Google account",
            onClick = {
                scope.launch {
                    runCatching { requestGoogleIdToken(activity, BuildConfig.GOOGLE_SERVER_CLIENT_ID) }
                        .onSuccess(viewModel::linkGoogle)
                        .onFailure { viewModel.reportError(it.message ?: "Google linking failed.") }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        FashionSecondaryButton(
            text = "Sign out",
            onClick = { viewModel.logout() },
            modifier = Modifier.fillMaxWidth(),
        )
        if (!awaitingConfirm) {
            FashionSecondaryButton(
                text = "Delete account",
                onClick = { viewModel.requestDeleteAccount() },
                enabled = state !is AuthFormState.Loading,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            FashionNoticeBanner(
                text = "This will permanently delete your account and all associated data. This cannot be undone.",
                tone = BannerTone.Error,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.confirmDeleteAccount() },
                    enabled = state !is AuthFormState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = FashionColors.CrimsonError),
                    modifier = Modifier.weight(1f),
                ) { Text("Confirm delete") }
                FashionSecondaryButton(
                    text = "Cancel",
                    onClick = { viewModel.cancelDeleteAccount() },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        StateMessage(state)
    }
}

@Composable
private fun AuthLayout(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    FashionScaffold(title = title, onBack = onBack) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun EmailField(value: String, change: (String) -> Unit) =
    OutlinedTextField(
        value,
        change,
        label = { Text("Email") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false),
        modifier = Modifier.fillMaxWidth(),
    )

@Composable
private fun PasswordField(value: String, label: String, change: (String) -> Unit) =
    OutlinedTextField(
        value,
        change,
        label = { Text(label) },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
        modifier = Modifier.fillMaxWidth(),
    )

@Composable
private fun StateMessage(state: AuthFormState) {
    when (state) {
        AuthFormState.Loading -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = FashionColors.ObsidianInk)
            Text("Processing…", style = MaterialTheme.typography.bodySmall, color = FashionColors.MutedSlate)
        }
        is AuthFormState.Error -> FashionNoticeBanner(text = state.message, tone = BannerTone.Error)
        is AuthFormState.Success -> FashionNoticeBanner(text = state.message, tone = BannerTone.Success)
        AuthFormState.Idle -> Unit
    }
}
