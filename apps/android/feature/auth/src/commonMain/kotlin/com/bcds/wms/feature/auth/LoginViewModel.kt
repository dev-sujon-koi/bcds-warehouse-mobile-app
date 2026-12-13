package com.bcds.wms.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bcds.wms.core.data.auth.SignInResult
import com.bcds.wms.core.data.session.SessionManager
import com.bcds.wms.core.data.session.SessionState
import com.bcds.wms.core.data.session.SignOutReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    /** Set when the account is locked; the form is then disabled. */
    val lockedOut: Boolean = false,
    val notice: String? = null,
) {
    val canSubmit: Boolean
        get() = !isLoading && email.isNotBlank() && password.isNotEmpty()
}

class LoginViewModel(
    private val session: SessionManager,
) : ViewModel() {

    private val _state = MutableStateFlow(
        LoginUiState(
            notice = (session.state.value as? SessionState.SignedOut)
                ?.takeIf { it.reason == SignOutReason.IDLE_TIMEOUT }
                ?.let { "You were signed out after 15 minutes of inactivity." },
        ),
    )
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null, lockedOut = false) }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    fun clearLock() {
        viewModelScope.launch {
            session.clearLock()
            _state.update { it.copy(lockedOut = false, error = null, notice = "Lock cleared. Sign in with the demo account.") }
        }
    }

    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return
        _state.update { it.copy(isLoading = true, error = null, notice = null) }
        viewModelScope.launch {
            val result = session.signIn(current.email, current.password)
            _state.update { state ->
                when (result) {
                    is SignInResult.Success -> state.copy(isLoading = false, password = "")
                    is SignInResult.InvalidCredentials -> state.copy(
                        isLoading = false,
                        password = "",
                        error = "Incorrect email or password. ${attempts(result.attemptsLeft)}",
                    )
                    SignInResult.LockedOut -> state.copy(
                        isLoading = false,
                        password = "",
                        lockedOut = true,
                        error = LOCKED_MESSAGE,
                    )
                    SignInResult.AccountInactive -> state.copy(
                        isLoading = false,
                        error = "This account is not active. Contact your administrator.",
                    )
                    SignInResult.NoConnection -> state.copy(
                        isLoading = false,
                        error = "No connection. Check Wi-Fi and try again.",
                    )
                    is SignInResult.Failed -> state.copy(isLoading = false, error = result.message)
                }
            }
        }
    }

    private fun attempts(left: Int) = if (left == 1) "1 attempt left." else "$left attempts left."

    companion object {
        const val LOCKED_MESSAGE = "Too many failed attempts. Contact your administrator."
    }
}
