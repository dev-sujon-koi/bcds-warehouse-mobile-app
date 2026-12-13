package com.bcds.wms.core.data.auth

import com.bcds.wms.core.common.AppConfig
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

/**
 * Supabase when the build has a backend configured, otherwise a repository
 * that reports the missing setup. The demo account works either way.
 */
fun createAuthRepository(config: AppConfig): AuthRepository {
    val backend = if (!config.isBackendConfigured) {
        NotConfiguredAuthRepository()
    } else {
        SupabaseAuthRepository(
            createSupabaseClient(config.supabaseUrl, config.supabasePublishableKey) {
                install(Auth)
                install(Postgrest)
            },
        )
    }
    return DemoAuthRepository(backend)
}
