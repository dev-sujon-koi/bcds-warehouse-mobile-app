package com.bcds.wms.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.bcds.wms.core.database.entity.OutboxEntryEntity
import com.bcds.wms.core.model.OutboxOperation
import com.bcds.wms.core.model.OutboxStatus
import kotlinx.coroutines.flow.Flow
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * Delay before retry number [attempts] (1-based): 5 s, 10 s, 20 s ...
 * capped at 15 minutes.
 */
fun outboxBackoff(attempts: Int): Duration {
    val base = Duration.ofSeconds(5)
    val cap = Duration.ofMinutes(15)
    val exponent = (attempts - 1).coerceIn(0, 20)
    val delay = base.multipliedBy(1L shl exponent)
    return if (delay > cap) cap else delay
}

/** Queue of writes waiting to reach the server. */
@Dao
abstract class OutboxDao {

    /**
     * Adds a write to the queue. Calling again with the same [clientRequestId]
     * returns the existing entry instead of creating a duplicate.
     */
    @Transaction
    open suspend fun enqueue(
        operation: OutboxOperation,
        entityId: String,
        payload: String,
        userId: String,
        deviceId: String,
        clientRequestId: String = UUID.randomUUID().toString(),
        now: Instant = Instant.now(),
    ): OutboxEntryEntity {
        findByRequestId(clientRequestId)?.let { return it }
        val id = insert(
            OutboxEntryEntity(
                clientRequestId = clientRequestId,
                operation = operation,
                entityId = entityId,
                payload = payload,
                status = OutboxStatus.PENDING,
                userId = userId,
                deviceId = deviceId,
                createdAt = now,
                nextAttemptAt = now,
            ),
        )
        return requireNotNull(findById(id))
    }

    /** Entries ready to send now, oldest first. */
    @Query(
        """
        SELECT * FROM outbox_entries
        WHERE status IN ('PENDING', 'FAILED') AND nextAttemptAt <= :now
        ORDER BY id LIMIT :limit
        """,
    )
    abstract suspend fun dueEntries(now: Instant = Instant.now(), limit: Int = 25): List<OutboxEntryEntity>

    /** Number of writes not yet accepted by the server (for the sync badge). */
    @Query("SELECT COUNT(*) FROM outbox_entries WHERE status IN ('PENDING', 'FAILED', 'IN_FLIGHT')")
    abstract fun watchUnsentCount(): Flow<Int>

    /** Entries the server rejected that the user needs to look at. */
    @Query("SELECT * FROM outbox_entries WHERE status = 'CONFLICT' ORDER BY id")
    abstract fun watchConflicts(): Flow<List<OutboxEntryEntity>>

    @Query("SELECT * FROM outbox_entries WHERE entityId = :entityId ORDER BY id DESC LIMIT 1")
    abstract suspend fun findForEntity(entityId: String): OutboxEntryEntity?

    @Query("UPDATE outbox_entries SET status = 'IN_FLIGHT' WHERE id IN (:ids)")
    abstract suspend fun markInFlight(ids: List<Long>)

    /** The server accepted the write, so it leaves the queue. */
    @Query("DELETE FROM outbox_entries WHERE id = :id")
    abstract suspend fun markSucceeded(id: Long)

    /** Records a failed attempt and schedules a retry with back-off. */
    @Transaction
    open suspend fun markFailed(id: Long, error: String, now: Instant = Instant.now()) {
        val entry = findById(id) ?: return
        val attempts = entry.attempts + 1
        update(
            entry.copy(
                status = OutboxStatus.FAILED,
                attempts = attempts,
                lastError = error,
                nextAttemptAt = now.plus(outboxBackoff(attempts)),
            ),
        )
    }

    /** The server's data won. The entry stays visible until the user dismisses it. */
    @Query("UPDATE outbox_entries SET status = 'CONFLICT', lastError = :message WHERE id = :id")
    abstract suspend fun markConflict(id: Long, message: String)

    /** Makes failed entries due immediately (the user pressed "Retry"). */
    @Query("UPDATE outbox_entries SET nextAttemptAt = :now WHERE status = 'FAILED'")
    abstract suspend fun retryNow(now: Instant = Instant.now()): Int

    /** Removes a conflict after the user has seen it. */
    @Query("DELETE FROM outbox_entries WHERE id = :id AND status = 'CONFLICT'")
    abstract suspend fun dismissConflict(id: Long)

    /** Puts entries interrupted mid-send (app killed) back in the queue. */
    @Query("UPDATE outbox_entries SET status = 'PENDING' WHERE status = 'IN_FLIGHT'")
    abstract suspend fun requeueInFlight(): Int

    @Query("SELECT * FROM outbox_entries WHERE id = :id")
    protected abstract suspend fun findById(id: Long): OutboxEntryEntity?

    @Query("SELECT * FROM outbox_entries WHERE clientRequestId = :requestId")
    protected abstract suspend fun findByRequestId(requestId: String): OutboxEntryEntity?

    @Insert
    protected abstract suspend fun insert(entry: OutboxEntryEntity): Long

    @androidx.room.Update
    protected abstract suspend fun update(entry: OutboxEntryEntity)
}
