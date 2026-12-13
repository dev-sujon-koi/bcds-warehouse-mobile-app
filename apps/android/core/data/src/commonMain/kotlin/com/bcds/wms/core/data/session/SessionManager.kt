package com.bcds.wms.core.data.session

import com.bcds.wms.core.data.auth.AuthRepository
import com.bcds.wms.core.data.auth.AuthStep
import com.bcds.wms.core.data.auth.MfaResult
import com.bcds.wms.core.data.auth.SignInResult
import com.bcds.wms.core.data.auth.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

enum class SignOutReason { USER, IDLE_TIMEOUT }

sealed interface SessionState {
    data object Restoring : SessionState
    data class SignedOut(val reason: SignOutReason? = null) : SessionState
    data class MfaPending(val enroll: Boolean) : SessionState
    data class SignedIn(val profile: UserProfile) : SessionState
}

/**
 * Single source of truth for who is signed in. Signs the user out after
 * [idleTimeout] without interaction (TC-09). The activity reports touches
 * through [onUserInteraction] and calls [checkIdle] when it resumes, because
 * timers pause while the device sleeps.
 */
class SessionManager(
    private val repository: AuthRepository,
    private val idleTimeout: Duration,
    private val scope: CoroutineScope,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private val _state = MutableStateFlow<SessionState>(SessionState.Restoring)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private var lastInteraction: TimeMark = timeSource.markNow()
    private var idleJob: Job? = null

    init {
        scope.launch {
            val step = runCatching { repository.restoreSession() }.getOrNull()
            // A half-finished MFA login is not resumed: start again from the password.
            if (step is AuthStep.SignedIn) enter(step) else {
                if (step != null) runCatching { repository.signOut() }
                _state.value = SessionState.SignedOut()
            }
        }
    }

    suspend fun signIn(email: String, password: String): SignInResult {
        val result = repository.signIn(email.trim(), password)
        if (result is SignInResult.Success) enter(result.step)
        return result
    }

    suspend fun verifyMfa(code: String): MfaResult {
        val result = repository.verifyMfa(code.trim())
        if (result is MfaResult.Success) enter(AuthStep.SignedIn(result.profile))
        return result
    }

    suspend fun startMfaEnrollment() = repository.startMfaEnrollment()

    suspend fun clearLock() = repository.clearLock()

    fun signOut(reason: SignOutReason = SignOutReason.USER) {
        idleJob?.cancel()
        _state.value = SessionState.SignedOut(reason)
        scope.launch { runCatching { repository.signOut() } }
    }

    fun onUserInteraction() {
        lastInteraction = timeSource.markNow()
    }

    /** Signs out now if the idle limit has already passed. */
    fun checkIdle() {
        if (isActive() && lastInteraction.elapsedNow() >= idleTimeout) {
            signOut(SignOutReason.IDLE_TIMEOUT)
        }
    }

    private fun isActive() = _state.value is SessionState.SignedIn || _state.value is SessionState.MfaPending

    private fun enter(step: AuthStep) {
        _state.value = when (step) {
            is AuthStep.SignedIn -> SessionState.SignedIn(step.profile)
            AuthStep.VerifyMfa -> SessionState.MfaPending(enroll = false)
            AuthStep.EnrollMfa -> SessionState.MfaPending(enroll = true)
        }
        onUserInteraction()
        startIdleWatch()
    }

    private fun startIdleWatch() {
        idleJob?.cancel()
        idleJob = scope.launch {
            while (true) {
                val remaining = idleTimeout - lastInteraction.elapsedNow()
                if (!remaining.isPositive()) {
                    signOut(SignOutReason.IDLE_TIMEOUT)
                    break
                }
                delay(remaining)
            }
        }
    }
}
