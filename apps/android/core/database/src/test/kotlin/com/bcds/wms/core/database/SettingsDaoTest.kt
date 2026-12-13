package com.bcds.wms.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.bcds.wms.core.database.dao.SettingKeys
import com.bcds.wms.core.database.dao.SettingsDao
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class SettingsDaoTest {

    private lateinit var db: BcdsDatabase
    private lateinit var settings: SettingsDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BcdsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settings = db.settingsDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `stores and overwrites typed values`() = runTest {
        assertThat(settings.getInt(SettingKeys.RFID_POWER)).isNull()

        settings.setInt(SettingKeys.RFID_POWER, 200)
        settings.setInt(SettingKeys.RFID_POWER, 270)
        settings.setBoolean(SettingKeys.SCAN_BEEP, false)
        settings.setFloat(SettingKeys.TEXT_SCALE, 1.3f)

        assertThat(settings.getInt(SettingKeys.RFID_POWER)).isEqualTo(270)
        assertThat(settings.getBoolean(SettingKeys.SCAN_BEEP)).isFalse()
        assertThat(settings.getFloat(SettingKeys.TEXT_SCALE)).isEqualTo(1.3f)
    }

    @Test
    fun `instants round-trip`() = runTest {
        val at = Instant.parse("2026-11-04T10:30:00Z")
        settings.setInstant(SettingKeys.LAST_SYNC_AT, at)
        assertThat(settings.getInstant(SettingKeys.LAST_SYNC_AT)).isEqualTo(at)
    }

    @Test
    fun `remove deletes a value`() = runTest {
        settings.setString(SettingKeys.DEVICE_ID, "abc")
        settings.remove(SettingKeys.DEVICE_ID)
        assertThat(settings.getString(SettingKeys.DEVICE_ID)).isNull()
    }

    @Test
    fun `watchBoolean emits changes`() = runTest {
        settings.watchBoolean(SettingKeys.HIGH_CONTRAST).test {
            assertThat(awaitItem()).isNull()
            settings.setBoolean(SettingKeys.HIGH_CONTRAST, true)
            assertThat(awaitItem()).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }
}
