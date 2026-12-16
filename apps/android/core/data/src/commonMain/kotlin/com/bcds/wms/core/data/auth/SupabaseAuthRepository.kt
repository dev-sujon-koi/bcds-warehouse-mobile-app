package com.bcds.wms.core.data.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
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

    override suspend fun restoreSession(): UserProfile? = try {
        client.auth.awaitInitialization()
        if (client.auth.currentSessionOrNull() == null) null else loadProfile()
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
        val profile = loadProfile()
        if (profile == null) {
            client.auth.signOut()
            SignInResult.AccountInactive
        } else {
            SignInResult.Success(profile)
        }
    }

    override suspend fun signOut() {
        client.auth.signOut()
    }

    /** Returns null when the account has no usable profile (inactive or locked). */
    private suspend fun loadProfile(): UserProfile? {
        val allowed = client.postgrest.rpc("current_user_allowed").decodeAs<Boolean>()
        if (!allowed) return null
        val userId = client.auth.currentUserOrNull()?.id ?: return null
        return client.from("profiles")
            .select(Columns.raw("user_id, full_name, role, stores(code, name)")) {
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
    val stores: StoreRow? = null,
) {
    fun toProfile() = UserProfile(
        userId = userId,
        fullName = fullName,
        role = if (role == "admin") UserRole.ADMIN else UserRole.STANDARD,
        storeCode = stores?.code,
        storeName = stores?.name,
    )
}
