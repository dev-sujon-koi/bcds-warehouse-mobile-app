package com.bcds.wms.core.data.auth

/**
 * The built-in floor account always signs in, whether or not a backend is configured.
 * Any other email is passed to [delegate].
 */
class DemoAuthRepository(
    private val delegate: AuthRepository,
) : AuthRepository {

    private var failures = 0
    private var locked = false

    override suspend fun restoreSession(): UserProfile? = delegate.restoreSession()

    override suspend fun signIn(email: String, password: String): SignInResult {
        if (!email.equals(EMAIL, ignoreCase = true)) return delegate.signIn(email, password)
        if (locked) return SignInResult.LockedOut
        if (password != PASSWORD) {
            failures += 1
            if (failures >= MAX_ATTEMPTS) {
                locked = true
                return SignInResult.LockedOut
            }
            return SignInResult.InvalidCredentials(MAX_ATTEMPTS - failures)
        }
        failures = 0
        return SignInResult.Success(PROFILE)
    }

    override suspend fun signOut() = delegate.signOut()

    override suspend fun clearLock() {
        locked = false
        failures = 0
    }

    companion object {
        const val EMAIL = "worker@bcds.com.au"
        const val PASSWORD = "warehouse"
        private const val MAX_ATTEMPTS = 5

        val PROFILE = UserProfile(
            userId = "demo-worker",
            fullName = "Floor worker",
            role = UserRole.STANDARD,
            storeCode = "MAIN",
            storeName = "MAIN",
        )
    }
}
