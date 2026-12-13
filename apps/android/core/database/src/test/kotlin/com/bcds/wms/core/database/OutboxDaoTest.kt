package com.bcds.wms.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bcds.wms.core.database.dao.OutboxDao
import com.bcds.wms.core.database.dao.outboxBackoff
import com.bcds.wms.core.database.entity.OutboxEntryEntity
import com.bcds.wms.core.model.OutboxOperation
import com.bcds.wms.core.model.OutboxStatus
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class OutboxDaoTest {

    private lateinit var db: BcdsDatabase
    private lateinit var outbox: OutboxDao
    private val t0 = Instant.parse("2026-11-04T09:00:00Z")

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BcdsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        outbox = db.outboxDao()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun enqueue(requestId: String? = null, entity: String = "GR-1"): OutboxEntryEntity =
        if (requestId == null) {
            outbox.enqueue(OutboxOperation.SUBMIT_RECEIPT, entity, """{"lines":[]}""", "user-1", "device-1", now = t0)
        } else {
            outbox.enqueue(OutboxOperation.SUBMIT_RECEIPT, entity, """{"lines":[]}""", "user-1", "device-1", requestId, t0)
        }

    @Test
    fun `enqueue records who, where and when`() = runTest {
        val entry = enqueue()

        assertThat(entry.status).isEqualTo(OutboxStatus.PENDING)
        assertThat(entry.userId).isEqualTo("user-1")
        assertThat(entry.deviceId).isEqualTo("device-1")
        assertThat(entry.createdAt).isEqualTo(t0)
        assertThat(entry.clientRequestId).isNotEmpty()
        assertThat(entry.payload).isEqualTo("""{"lines":[]}""")
    }

    @Test
    fun `enqueue is idempotent per clientRequestId`() = runTest {
        val first = enqueue(requestId = "req-1")
        val second = enqueue(requestId = "req-1")

        assertThat(second.id).isEqualTo(first.id)
        assertThat(outbox.dueEntries(now = t0)).hasSize(1)
    }

    @Test
    fun `failed entries back off before retrying`() = runTest {
        val entry = enqueue()
        outbox.markInFlight(listOf(entry.id))
        outbox.markFailed(entry.id, "timeout", now = t0)

        assertThat(outbox.dueEntries(now = t0)).isEmpty()
        val retry = outbox.dueEntries(now = t0.plusSeconds(5)).single()
        assertThat(retry.attempts).isEqualTo(1)
        assertThat(retry.lastError).isEqualTo("timeout")
        assertThat(retry.status).isEqualTo(OutboxStatus.FAILED)
    }

    @Test
    fun `retryNow makes failed entries due immediately`() = runTest {
        val entry = enqueue()
        outbox.markFailed(entry.id, "offline", now = t0)

        assertThat(outbox.retryNow(now = t0)).isEqualTo(1)
        assertThat(outbox.dueEntries(now = t0)).hasSize(1)
    }

    @Test
    fun `succeeded entries leave the queue`() = runTest {
        val entry = enqueue()
        outbox.markSucceeded(entry.id)
        assertThat(outbox.dueEntries(now = t0)).isEmpty()
    }

    @Test
    fun `conflicts are not retried and are listed for the user`() = runTest {
        val entry = enqueue()
        outbox.markConflict(entry.id, "Receipt already completed")

        assertThat(outbox.dueEntries(now = t0.plus(Duration.ofDays(1)))).isEmpty()
        val conflict = outbox.watchConflicts().first().single()
        assertThat(conflict.lastError).isEqualTo("Receipt already completed")

        outbox.dismissConflict(entry.id)
        assertThat(outbox.watchConflicts().first()).isEmpty()
    }

    @Test
    fun `unsent count covers pending, failed and in-flight`() = runTest {
        val a = enqueue(entity = "A")
        val b = enqueue(entity = "B")
        val c = enqueue(entity = "C")
        val d = enqueue(entity = "D")

        assertThat(outbox.watchUnsentCount().first()).isEqualTo(4)

        outbox.markFailed(b.id, "x", now = t0)
        outbox.markInFlight(listOf(c.id))
        outbox.markConflict(d.id, "y")
        outbox.markSucceeded(a.id)

        // B (failed) and C (in flight) still need sending; D is a conflict.
        assertThat(outbox.watchUnsentCount().first()).isEqualTo(2)
    }

    @Test
    fun `requeueInFlight recovers entries interrupted by an app kill`() = runTest {
        val entry = enqueue()
        outbox.markInFlight(listOf(entry.id))

        assertThat(outbox.requeueInFlight()).isEqualTo(1)
        assertThat(outbox.dueEntries(now = t0).single().status).isEqualTo(OutboxStatus.PENDING)
    }

    @Test
    fun `back-off doubles from 5 seconds and caps at 15 minutes`() {
        assertThat(outboxBackoff(1)).isEqualTo(Duration.ofSeconds(5))
        assertThat(outboxBackoff(2)).isEqualTo(Duration.ofSeconds(10))
        assertThat(outboxBackoff(4)).isEqualTo(Duration.ofSeconds(40))
        assertThat(outboxBackoff(30)).isEqualTo(Duration.ofMinutes(15))
    }
}
