package com.bcds.wms.core.data.auth

/** Talks to the auth backend. [com.bcds.wms.core.data.session.SessionManager] owns the session state. */
interface AuthRepository {
    /** Resumes a saved session. Returns null when there is none or it is no longer valid. */
    suspend fun restoreSession(): AuthStep?

    suspend fun signIn(email: String, password: String): SignInResult

    /** Starts authenticator setup. Throws [NoConnectionException] when offline. */
    suspend fun startMfaEnrollment(): MfaEnrollment

    /** Checks a code for the pending enrollment, or for the user's authenticator. */
    suspend fun verifyMfa(code: String): MfaResult

    suspend fun signOut()

    /** Clears a local demo lock so the built-in account can be used again. */
    suspend fun clearLock() {}
}

/** Used when no Supabase project is configured, so the app still starts. */
class NotConfiguredAuthRepository : AuthRepository {
    private val message = "No backend is configured for this build. See docs/DEVELOPER.md."
    override suspend fun restoreSession(): AuthStep? = null
    override suspend fun signIn(email: String, password: String) = SignInResult.Failed(message)
    override suspend fun startMfaEnrollment(): MfaEnrollment = throw IllegalStateException(message)
    override suspend fun verifyMfa(code: String) = MfaResult.Failed(message)
    override suspend fun signOut() = Unit
}
