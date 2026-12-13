package com.bcds.wms

import com.bcds.wms.core.common.AppEnvironment
import com.bcds.wms.core.common.ScannerOverride
import com.bcds.wms.di.appConfigFromBuildConfig
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class AppConfigFromBuildConfigTest {

    private fun build(
        env: String = "dev",
        supabaseUrl: String = "",
        scanner: String = "auto",
    ) = appConfigFromBuildConfig(env, supabaseUrl, "", scanner, 15)

    @Test
    fun `maps build values to the app config`() {
        val config = build(env = "STAGING", scanner = "mock")

        assertThat(config.environment).isEqualTo(AppEnvironment.STAGING)
        assertThat(config.scannerOverride).isEqualTo(ScannerOverride.MOCK)
        assertThat(config.sessionTimeout).isEqualTo(15.minutes)
    }

    @Test
    fun `the default build has a valid config`() {
        assertThat(build().isBackendConfigured).isFalse()
    }

    @Test
    fun `an invalid build config fails fast`() {
        assertThrows(IllegalStateException::class.java) { build(supabaseUrl = "http://insecure.example.com") }
    }
}
