package com.bcds.wms.feature.auth

import com.bcds.wms.core.data.auth.AuthRepository
import com.bcds.wms.core.data.auth.AuthStep
import com.bcds.wms.core.data.auth.MfaEnrollment
import com.bcds.wms.core.data.auth.MfaResult
import com.bcds.wms.core.data.auth.SignInResult
import com.bcds.wms.core.data.auth.UserProfile
import com.bcds.wms.core.data.auth.UserRole
import com.bcds.wms.core.data.session.SessionManager
import com.bcds.wms.core.data.session.SessionState
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelsTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val profile = UserProfile("u1", "Sam Worker", UserRole.STANDARD, "MAIN", "Main Warehouse", false)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeRepo : AuthRepository {
        val signInResults = ArrayDeque<SignInResult>()
        var mfaResult: MfaResult = MfaResult.InvalidCode
        override suspend fun restoreSession(): AuthStep? = null
        override suspend fun signIn(email: String, password: String) = signInResults.removeFirst()
        override suspend fun startMfaEnrollment() = MfaEnrollment("JBSWY3DPEHPK3PXP", "otpauth://totp/x")
        override suspend fun verifyMfa(code: String) = mfaResult
        override suspend fun signOut() = Unit
    }

    private fun TestScope.session(repo: FakeRepo) =
        SessionManager(repo, 15.minutes, backgroundScope, testScheduler.timeSource)

    private fun LoginViewModel.enter(email: String = "worker@bcds.com.au", password: String = "pw") {
        onEmailChange(email)
        onPasswordChange(password)
        submit()
    }

    @Test
    fun `submit is disabled until both fields are filled`() = runTest(dispatcher) {
        val vm = LoginViewModel(session(FakeRepo()))
        assertThat(vm.state.value.canSubmit).isFalse()
        vm.onEmailChange("a@b.c")
        assertThat(vm.state.value.canSubmit).isFalse()
        vm.onPasswordChange("x")
        assertThat(vm.state.value.canSubmit).isTrue()
    }

    @Test
    fun `TC-01 successful login signs the user in`() = runTest(dispatcher) {
        val repo = FakeRepo().apply { signInResults += SignInResult.Success(AuthStep.SignedIn(profile)) }
        val session = session(repo)
        LoginViewModel(session).enter()
        assertThat(session.state.value).isEqualTo(SessionState.SignedIn(profile))
    }

    @Test
    fun `TC-02 each failure shows an error, then lockout`() = runTest(dispatcher) {
        val repo = FakeRepo().apply {
            (4 downTo 1).forEach { signInResults += SignInResult.InvalidCredentials(it) }
            signInResults += SignInResult.LockedOut
        }
        val vm = LoginViewModel(session(repo))

        vm.enter()
        assertThat(vm.state.value.error).isEqualTo("Incorrect email or password. 4 attempts left.")
        assertThat(vm.state.value.password).isEmpty()
        repeat(3) { vm.enter() }
        assertThat(vm.state.value.error).isEqualTo("Incorrect email or password. 1 attempt left.")

        vm.enter()
        assertThat(vm.state.value.error).isEqualTo(LoginViewModel.LOCKED_MESSAGE)
        assertThat(vm.state.value.lockedOut).isTrue()
    }

    @Test
    fun `no connection is explained`() = runTest(dispatcher) {
        val repo = FakeRepo().apply { signInResults += SignInResult.NoConnection }
        val vm = LoginViewModel(session(repo))
        vm.enter()
        assertThat(vm.state.value.error).contains("No connection")
        assertThat(vm.state.value.isLoading).isFalse()
    }

    @Test
    fun `TC-03 correct MFA code signs in, wrong code is rejected`() = runTest(dispatcher) {
        val repo = FakeRepo().apply { signInResults += SignInResult.Success(AuthStep.VerifyMfa) }
        val session = session(repo)
        LoginViewModel(session).enter()
        val mfa = MfaViewModel(session)
        assertThat(mfa.state.value.enroll).isFalse()

        mfa.onCodeChange("12a34567")
        assertThat(mfa.state.value.code).isEqualTo("123456")
        mfa.submit()
        assertThat(mfa.state.value.error).isEqualTo("That code is not correct. Try again.")
        assertThat(session.state.value).isEqualTo(SessionState.MfaPending(enroll = false))

        repo.mfaResult = MfaResult.Success(profile)
        mfa.onCodeChange("654321")
        mfa.submit()
        assertThat(session.state.value).isEqualTo(SessionState.SignedIn(profile))
    }

    @Test
    fun `enrollment shows the secret before a code can be entered`() = runTest(dispatcher) {
        val repo = FakeRepo().apply { signInResults += SignInResult.Success(AuthStep.EnrollMfa) }
        val session = session(repo)
        LoginViewModel(session).enter()
        val mfa = MfaViewModel(session)

        assertThat(mfa.state.value.enroll).isTrue()
        assertThat(mfa.state.value.enrollment?.secret).isEqualTo("JBSWY3DPEHPK3PXP")
    }
}
