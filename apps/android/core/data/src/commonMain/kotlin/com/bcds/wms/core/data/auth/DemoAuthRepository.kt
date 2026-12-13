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
    private var pending = false

    override suspend fun restoreSession(): AuthStep? = delegate.restoreSession()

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
        pending = true
        return SignInResult.Success(AuthStep.EnrollMfa)
    }

    override suspend fun startMfaEnrollment(): MfaEnrollment {
        if (!pending) return delegate.startMfaEnrollment()
        return MfaEnrollment(secret = SECRET, otpAuthUri = "otpauth://totp/BCDS:$EMAIL?secret=$SECRET")
    }

    override suspend fun verifyMfa(code: String): MfaResult {
        if (!pending) return delegate.verifyMfa(code)
        if (code.length != 6 || code == REJECTED_CODE) return MfaResult.InvalidCode
        pending = false
        return MfaResult.Success(PROFILE)
    }

    override suspend fun signOut() {
        pending = false
        delegate.signOut()
    }

    override suspend fun clearLock() {
        locked = false
        failures = 0
        pending = false
    }

    companion object {
        const val EMAIL = "worker@bcds.com.au"
        const val PASSWORD = "warehouse"
        const val SECRET = "JBSWY3DPEHPK3PXP"
        const val REJECTED_CODE = "000000"
        private const val MAX_ATTEMPTS = 5

        val PROFILE = UserProfile(
            userId = "demo-worker",
            fullName = "Floor worker",
            role = UserRole.STANDARD,
            storeCode = "MAIN",
            storeName = "MAIN",
            mfaRequired = true,
        )
    }
}
