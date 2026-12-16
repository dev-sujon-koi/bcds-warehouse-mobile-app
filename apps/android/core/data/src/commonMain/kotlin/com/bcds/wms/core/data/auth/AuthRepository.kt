package com.bcds.wms.core.data.auth

/** Talks to the auth backend. [com.bcds.wms.core.data.session.SessionManager] owns the session state. */
interface AuthRepository {
    /** Resumes a saved session. Returns null when there is none or it is no longer valid. */
    suspend fun restoreSession(): UserProfile?

    suspend fun signIn(email: String, password: String): SignInResult

    suspend fun signOut()

    /** Clears a local demo lock so the built-in account can be used again. */
    suspend fun clearLock() {}
}

/** Used when no Supabase project is configured, so the app still starts. */
class NotConfiguredAuthRepository : AuthRepository {
    private val message = "No backend is configured for this build. See docs/DEVELOPER.md."
    override suspend fun restoreSession(): UserProfile? = null
    override suspend fun signIn(email: String, password: String) = SignInResult.Failed(message)
    override suspend fun signOut() = Unit
}
