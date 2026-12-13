package com.bcds.wms.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
    AuthScaffold(title = "Welcome back", subtitle = "Sign in with your BCDS work account to continue.", modifier = modifier) {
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
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("DEMO ACCOUNT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("worker@bcds.com.au  ·  warehouse", style = MaterialTheme.typography.bodySmall)
            }
        }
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
    val colors = MaterialTheme.colorScheme
    Scaffold(modifier = modifier, containerColor = colors.background) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // Brand band
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.primary)
                    .padding(top = 56.dp, bottom = 72.dp, start = 24.dp, end = 24.dp),
            ) {
                Surface(shape = MaterialTheme.shapes.large, color = colors.onPrimary.copy(alpha = 0.12f), modifier = Modifier.size(64.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Warehouse, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(36.dp))
                    }
                }
                Text("BCDS Solutions", style = MaterialTheme.typography.labelSmall, color = colors.onPrimary.copy(alpha = 0.8f))
                Text("Warehouse Management System", style = MaterialTheme.typography.titleMedium, color = colors.onPrimary)
            }
            // Form card, overlapping the band
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .offset(y = (-44).dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    content()
                }
            }
            Text(
                "For authorised BCDS personnel only.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.offset(y = (-28).dp),
            )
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
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("auth_submit"),
    ) {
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
