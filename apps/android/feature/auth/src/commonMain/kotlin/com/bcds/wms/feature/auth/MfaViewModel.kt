package com.bcds.wms.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bcds.wms.core.data.auth.MfaEnrollment
import com.bcds.wms.core.data.auth.MfaResult
import com.bcds.wms.core.data.session.SessionManager
import com.bcds.wms.core.data.session.SessionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MfaUiState(
    val enroll: Boolean = false,
    /** Secret to type into the authenticator app (enrollment only). */
    val enrollment: MfaEnrollment? = null,
    val code: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
) {
    val canSubmit: Boolean
        get() = !isLoading && code.length == 6 && (!enroll || enrollment != null)
}

class MfaViewModel(
    private val session: SessionManager,
) : ViewModel() {

    private val _state = MutableStateFlow(
        MfaUiState(enroll = (session.state.value as? SessionState.MfaPending)?.enroll == true),
    )
    val state: StateFlow<MfaUiState> = _state.asStateFlow()

    init {
        if (_state.value.enroll) loadEnrollment()
    }

    fun loadEnrollment() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val enrollment = runCatching { session.startMfaEnrollment() }
            _state.update {
                it.copy(
                    isLoading = false,
                    enrollment = enrollment.getOrNull(),
                    error = enrollment.exceptionOrNull()?.let { "Could not start setup. Check Wi-Fi and try again." },
                )
            }
        }
    }

    fun onCodeChange(value: String) {
        _state.update { it.copy(code = value.filter(Char::isDigit).take(6), error = null) }
    }

    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = session.verifyMfa(current.code)
            _state.update {
                when (result) {
                    is MfaResult.Success -> it.copy(isLoading = false)
                    MfaResult.InvalidCode -> it.copy(isLoading = false, code = "", error = "That code is not correct. Try again.")
                    MfaResult.NoConnection -> it.copy(isLoading = false, error = "No connection. Check Wi-Fi and try again.")
                    is MfaResult.Failed -> it.copy(isLoading = false, error = result.message)
                }
            }
        }
    }

    fun cancel() = session.signOut()
}
