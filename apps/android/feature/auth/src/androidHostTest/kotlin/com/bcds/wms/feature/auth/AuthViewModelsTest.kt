package com.bcds.wms.feature.auth

import com.bcds.wms.core.data.auth.AuthRepository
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
    private val profile = UserProfile("u1", "Sam Worker", UserRole.STANDARD, "MAIN", "Main Warehouse")

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeRepo : AuthRepository {
        val signInResults = ArrayDeque<SignInResult>()
        override suspend fun restoreSession(): UserProfile? = null
        override suspend fun signIn(email: String, password: String) = signInResults.removeFirst()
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
        val repo = FakeRepo().apply { signInResults += SignInResult.Success(profile) }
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

}
