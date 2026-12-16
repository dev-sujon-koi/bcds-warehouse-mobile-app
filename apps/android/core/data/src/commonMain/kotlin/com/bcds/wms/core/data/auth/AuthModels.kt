package com.bcds.wms.core.data.auth

enum class UserRole { STANDARD, ADMIN }

/** The signed-in worker, with the store they are assigned to. */
data class UserProfile(
    val userId: String,
    val fullName: String,
    val role: UserRole,
    val storeCode: String?,
    val storeName: String?,
)

sealed interface SignInResult {
    data class Success(val profile: UserProfile) : SignInResult
    data class InvalidCredentials(val attemptsLeft: Int) : SignInResult
    data object LockedOut : SignInResult
    data object AccountInactive : SignInResult
    data object NoConnection : SignInResult
    data class Failed(val message: String) : SignInResult
}

/** Thrown by [AuthRepository] when the device cannot reach the backend. */
class NoConnectionException(cause: Throwable? = null) : Exception("No connection", cause)
