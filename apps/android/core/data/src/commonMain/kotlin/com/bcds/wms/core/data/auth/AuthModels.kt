package com.bcds.wms.core.data.auth

enum class UserRole { STANDARD, ADMIN }

/** The signed-in worker, with the store they are assigned to. */
data class UserProfile(
    val userId: String,
    val fullName: String,
    val role: UserRole,
    val storeCode: String?,
    val storeName: String?,
    val mfaRequired: Boolean,
)

/** What has to happen after the password is accepted. */
sealed interface AuthStep {
    data class SignedIn(val profile: UserProfile) : AuthStep

    /** The user has an authenticator app set up and must enter a code. */
    data object VerifyMfa : AuthStep

    /** The user's profile requires MFA but no authenticator is set up yet. */
    data object EnrollMfa : AuthStep
}

sealed interface SignInResult {
    data class Success(val step: AuthStep) : SignInResult
    data class InvalidCredentials(val attemptsLeft: Int) : SignInResult
    data object LockedOut : SignInResult
    data object AccountInactive : SignInResult
    data object NoConnection : SignInResult
    data class Failed(val message: String) : SignInResult
}

/** Shown while setting up an authenticator app. */
data class MfaEnrollment(val secret: String, val otpAuthUri: String)

sealed interface MfaResult {
    data class Success(val profile: UserProfile) : MfaResult
    data object InvalidCode : MfaResult
    data object NoConnection : MfaResult
    data class Failed(val message: String) : MfaResult
}

/** Thrown by [AuthRepository] when the device cannot reach the backend. */
class NoConnectionException(cause: Throwable? = null) : Exception("No connection", cause)
