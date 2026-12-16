package com.bcds.wms.core.data.session

import com.bcds.wms.core.data.auth.AuthRepository
import com.bcds.wms.core.data.auth.SignInResult
import com.bcds.wms.core.data.auth.UserProfile
import com.bcds.wms.core.data.auth.UserRole
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SessionManagerTest {

    private val profile = UserProfile("u1", "Sam Worker", UserRole.STANDARD, "MAIN", "Main Warehouse")

    private class FakeRepo(
        var restored: UserProfile? = null,
        var signInResult: SignInResult = SignInResult.NoConnection,
    ) : AuthRepository {
        var signOuts = 0
        override suspend fun restoreSession() = restored
        override suspend fun signIn(email: String, password: String) = signInResult
        override suspend fun signOut() { signOuts++ }
    }

    private fun TestScope.manager(repo: FakeRepo) =
        SessionManager(repo, 15.minutes, backgroundScope, testScheduler.timeSource).also { runCurrent() }

    @Test
    fun `starts signed out when there is no saved session`() = runTest {
        val session = manager(FakeRepo())
        assertThat(session.state.value).isEqualTo(SessionState.SignedOut())
    }

    @Test
    fun `restores a saved session`() = runTest {
        val session = manager(FakeRepo(restored = profile))
        assertThat(session.state.value).isEqualTo(SessionState.SignedIn(profile))
    }

    @Test
    fun `failed sign-in keeps the user signed out`() = runTest {
        val session = manager(FakeRepo(signInResult = SignInResult.InvalidCredentials(4)))
        assertThat(session.signIn("a@b.c", "x")).isEqualTo(SignInResult.InvalidCredentials(4))
        assertThat(session.state.value).isInstanceOf(SessionState.SignedOut::class.java)
    }

    @Test
    fun `TC-09 signs out after 15 idle minutes`() = runTest {
        val repo = FakeRepo(signInResult = SignInResult.Success(profile))
        val session = manager(repo)
        session.signIn("a@b.c", "x")

        advanceTimeBy(15.minutes - 1.seconds)
        assertThat(session.state.value).isEqualTo(SessionState.SignedIn(profile))

        advanceTimeBy(2.seconds)
        assertThat(session.state.value).isEqualTo(SessionState.SignedOut(SignOutReason.IDLE_TIMEOUT))
        runCurrent()
        assertThat(repo.signOuts).isEqualTo(1)
    }

    @Test
    fun `interaction resets the idle timer`() = runTest {
        val session = manager(FakeRepo(signInResult = SignInResult.Success(profile)))
        session.signIn("a@b.c", "x")

        advanceTimeBy(10.minutes)
        session.onUserInteraction()
        advanceTimeBy(10.minutes)
        assertThat(session.state.value).isEqualTo(SessionState.SignedIn(profile))

        advanceTimeBy(6.minutes)
        assertThat(session.state.value).isEqualTo(SessionState.SignedOut(SignOutReason.IDLE_TIMEOUT))
    }

    @Test
    fun `user sign-out is recorded as such`() = runTest {
        val session = manager(FakeRepo(signInResult = SignInResult.Success(profile)))
        session.signIn("a@b.c", "x")
        session.signOut()
        assertThat(session.state.value).isEqualTo(SessionState.SignedOut(SignOutReason.USER))
    }
}
