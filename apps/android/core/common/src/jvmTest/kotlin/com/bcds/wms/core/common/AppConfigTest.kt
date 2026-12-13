package com.bcds.wms.core.common

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.time.Duration

class AppConfigTest {

    private val valid = AppConfig(
        environment = AppEnvironment.PROD,
        supabaseUrl = "https://example.supabase.co",
        supabasePublishableKey = "sb_publishable_abc",
    )

    @Test
    fun `defaults run in dev with no backend`() {
        val config = AppConfig()
        assertThat(config.isBackendConfigured).isFalse()
        assertThat(config.validate()).isEmpty()
    }

    @Test
    fun `a complete production config is valid`() {
        assertThat(valid.isBackendConfigured).isTrue()
        assertThat(valid.validate()).isEmpty()
    }

    @Test
    fun `rejects plain HTTP`() {
        val problems = valid.copy(supabaseUrl = "http://example.supabase.co").validate()
        assertThat(problems).contains("Supabase URL must use HTTPS.")
    }

    @Test
    fun `rejects a secret key`() {
        val problems = valid.copy(supabasePublishableKey = "sb_secret_abc").validate()
        assertThat(problems).contains("Use the Supabase publishable key, never a secret key.")
    }

    @Test
    fun `production requires a backend`() {
        assertThat(valid.copy(supabaseUrl = "").validate()).hasSize(1)
    }

    @Test
    fun `session timeout must be positive`() {
        assertThat(valid.copy(sessionTimeout = Duration.ZERO).validate()).hasSize(1)
    }

    @Test
    fun `parseEnum is case-insensitive with a fallback`() {
        assertThat(AppConfig.parseEnum(" mock ", ScannerOverride.AUTO)).isEqualTo(ScannerOverride.MOCK)
        assertThat(AppConfig.parseEnum("nonsense", ScannerOverride.AUTO)).isEqualTo(ScannerOverride.AUTO)
    }
}
