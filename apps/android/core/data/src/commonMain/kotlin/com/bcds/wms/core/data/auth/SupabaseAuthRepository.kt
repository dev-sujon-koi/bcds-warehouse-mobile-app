package com.bcds.wms.core.data.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.mfa.AuthenticatorAssuranceLevel
import io.github.jan.supabase.auth.mfa.FactorType
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.io.IOException
import kotlinx.serialization.json.put

/**
 * Supabase Auth with the lockout functions from
 * `supabase/migrations/20261112000000_m2_auth.sql`.
 */
class SupabaseAuthRepository(private val client: SupabaseClient) : AuthRepository {

    private var pendingFactorId: String? = null

    override suspend fun restoreSession(): AuthStep? = try {
        client.auth.awaitInitialization()
        if (client.auth.currentSessionOrNull() == null) null else nextStep()
    } catch (e: AuthRestException) {
        null
    }

    override suspend fun signIn(email: String, password: String): SignInResult = network {
        if (rpc("login_status", email).locked) return@network SignInResult.LockedOut
        try {
            client.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
        } catch (e: AuthRestException) {
            val status = rpc("record_login_failure", email)
            return@network if (status.locked) {
                SignInResult.LockedOut
            } else {
                SignInResult.InvalidCredentials(status.attemptsLeft)
            }
        }
        client.postgrest.rpc("record_login_success")
        val step = nextStep()
        if (step == null) {
            client.auth.signOut()
            SignInResult.AccountInactive
        } else {
            SignInResult.Success(step)
        }
    }

    override suspend fun startMfaEnrollment(): MfaEnrollment = try {
        // Remove setups that were started but never finished, or enroll is refused.
        client.auth.mfa.retrieveFactorsForCurrentUser()
            .filter { !it.isVerified }
            .forEach { client.auth.mfa.unenroll(it.id) }
        val factor = client.auth.mfa.enroll(FactorType.TOTP, friendlyName = "BCDS handheld")
        pendingFactorId = factor.id
        MfaEnrollment(secret = factor.data.secret, otpAuthUri = factor.data.uri)
    } catch (e: HttpRequestException) {
        throw NoConnectionException(e)
    } catch (e: IOException) {
        throw NoConnectionException(e)
    }

    override suspend fun verifyMfa(code: String): MfaResult = try {
        val factorId = pendingFactorId
            ?: client.auth.mfa.verifiedFactors.firstOrNull()?.id
        if (factorId == null) {
            MfaResult.Failed("No authenticator is set up for this account.")
        } else {
            client.auth.mfa.createChallengeAndVerify(factorId, code)
            pendingFactorId = null
            val profile = loadProfile()
            if (profile == null) MfaResult.Failed("Account is not active.") else MfaResult.Success(profile)
        }
    } catch (e: AuthRestException) {
        MfaResult.InvalidCode
    } catch (e: HttpRequestException) {
        MfaResult.NoConnection
    } catch (e: IOException) {
        MfaResult.NoConnection
    }

    override suspend fun signOut() {
        pendingFactorId = null
        client.auth.signOut()
    }

    /** Returns null when the account has no usable profile (inactive or locked). */
    private suspend fun nextStep(): AuthStep? {
        val profile = loadProfile() ?: return null
        val level = client.auth.mfa.getAuthenticatorAssuranceLevel()
        return when {
            level.current == AuthenticatorAssuranceLevel.AAL1 && level.next == AuthenticatorAssuranceLevel.AAL2 ->
                AuthStep.VerifyMfa
            profile.mfaRequired && level.current == AuthenticatorAssuranceLevel.AAL1 -> AuthStep.EnrollMfa
            else -> AuthStep.SignedIn(profile)
        }
    }

    private suspend fun loadProfile(): UserProfile? {
        val allowed = client.postgrest.rpc("current_user_allowed").decodeAs<Boolean>()
        if (!allowed) return null
        val userId = client.auth.currentUserOrNull()?.id ?: return null
        return client.from("profiles")
            .select(Columns.raw("user_id, full_name, role, mfa_required, stores(code, name)")) {
                filter { eq("user_id", userId) }
            }
            .decodeSingleOrNull<ProfileRow>()
            ?.toProfile()
    }

    private suspend fun rpc(function: String, email: String): LoginStatusRow =
        client.postgrest.rpc(function, buildJsonObject { put("p_email", email) }).decodeAs()

    private inline fun network(block: () -> SignInResult): SignInResult = try {
        block()
    } catch (e: HttpRequestException) {
        SignInResult.NoConnection
    } catch (e: IOException) {
        SignInResult.NoConnection
    } catch (e: AuthRestException) {
        SignInResult.Failed(e.message ?: "Sign-in failed.")
    }
}

@Serializable
internal data class LoginStatusRow(
    val locked: Boolean,
    @SerialName("attempts_left") val attemptsLeft: Int,
)

@Serializable
internal data class StoreRow(val code: String, val name: String)

@Serializable
internal data class ProfileRow(
    @SerialName("user_id") val userId: String,
    @SerialName("full_name") val fullName: String,
    val role: String,
    @SerialName("mfa_required") val mfaRequired: Boolean,
    val stores: StoreRow? = null,
) {
    fun toProfile() = UserProfile(
        userId = userId,
        fullName = fullName,
        role = if (role == "admin") UserRole.ADMIN else UserRole.STANDARD,
        storeCode = stores?.code,
        storeName = stores?.name,
        mfaRequired = mfaRequired,
    )
}
