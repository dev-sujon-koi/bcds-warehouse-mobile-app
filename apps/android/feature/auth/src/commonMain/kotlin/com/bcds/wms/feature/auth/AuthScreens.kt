package com.bcds.wms.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bcds.wms.core.data.session.SessionManager
import com.bcds.wms.core.designsystem.theme.BcdsTheme

@Composable
fun LoginRoute(session: SessionManager, viewModel: LoginViewModel = viewModel { LoginViewModel(session) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoginScreen(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onClearLock = viewModel::clearLock,
    )
}

@Composable
fun LoginScreen(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClearLock: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (state.lockedOut) {
        AuthScaffold(title = "Account locked", subtitle = "Five failed sign-ins. An administrator must clear the lock, or clear the demo lock below.", modifier = modifier) {
            ErrorText(state.error)
            Button(onClick = onClearLock, modifier = Modifier.fillMaxWidth()) { Text("Clear demo lock") }
        }
        return
    }
    AuthScaffold(title = "BCDS WMS", subtitle = "Sign in with your work account", modifier = modifier) {
        state.notice?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        OutlinedTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = { Text("Email") },
            singleLine = true,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("login_email"),
        )
        OutlinedTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = { Text("Password") },
            singleLine = true,
            enabled = !state.isLoading && !state.lockedOut,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.fillMaxWidth().testTag("login_password"),
        )
        ErrorText(state.error)
        SubmitButton("Sign in", enabled = state.canSubmit && !state.lockedOut, loading = state.isLoading, onClick = onSubmit)
        Text("Demo account  worker@bcds.com.au  ·  warehouse", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun MfaRoute(session: SessionManager, viewModel: MfaViewModel = viewModel { MfaViewModel(session) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MfaScreen(
        state = state,
        onCodeChange = viewModel::onCodeChange,
        onSubmit = viewModel::submit,
        onRetrySetup = viewModel::loadEnrollment,
        onCancel = viewModel::cancel,
    )
}

@Composable
fun MfaScreen(
    state: MfaUiState,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onRetrySetup: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subtitle = if (state.enroll) {
        "Your account needs an authenticator app. Add this key in the app, then enter the 6-digit code."
    } else {
        "Enter the 6-digit code from your authenticator app."
    }
    AuthScaffold(title = "Verification", subtitle = subtitle, modifier = modifier) {
        if (state.enroll) {
            when {
                state.enrollment != null -> SelectionContainer {
                    Text(
                        state.enrollment.secret,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.testTag("mfa_secret"),
                    )
                }
                state.isLoading -> CircularProgressIndicator()
                else -> TextButton(onClick = onRetrySetup) { Text("Try again") }
            }
        }
        OutlinedTextField(
            value = state.code,
            onValueChange = onCodeChange,
            label = { Text("Code") },
            singleLine = true,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.fillMaxWidth().testTag("mfa_code"),
        )
        ErrorText(state.error)
        SubmitButton("Verify", enabled = state.canSubmit, loading = state.isLoading && state.code.isNotEmpty(), onClick = onSubmit)
        TextButton(onClick = onCancel, enabled = !state.isLoading) { Text("Back to sign in") }
    }
}

@Composable
private fun AuthScaffold(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Scaffold(modifier = modifier) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            content()
        }
    }
}

@Composable
private fun ErrorText(error: String?) {
    if (error != null) {
        Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("auth_error"))
    }
}

@Composable
private fun SubmitButton(label: String, enabled: Boolean, loading: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().testTag("auth_submit")) {
        if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text(label)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun LoginScreenPreview() {
    BcdsTheme {
        LoginScreen(LoginUiState(email = "worker@bcds.com.au", error = "Incorrect email or password. 4 attempts left."), {}, {}, {})
    }
}
