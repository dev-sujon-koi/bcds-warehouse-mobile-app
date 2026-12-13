package com.bcds.wms.core.model

/** Lifecycle of a goods receipt (inbound delivery). */
enum class ReceiptStatus {
    /** Waiting to be received. Shown on the Pending Inbound list. */
    PENDING,

    /** Scanning has started on this device. */
    IN_PROGRESS,

    /** Submitted on the device; may still be waiting in the outbox. */
    SUBMITTED,

    /** Accepted by the server. */
    COMPLETED,
}

/** Lifecycle of a stocktake session on the device. */
enum class StocktakeStatus { IN_PROGRESS, SUBMITTED, COMPLETED }

/** State of a queued write in the offline outbox. */
enum class OutboxStatus {
    /** Waiting to be sent. */
    PENDING,

    /** Being sent right now. */
    IN_FLIGHT,

    /** The last attempt failed; it will retry after a back-off delay. */
    FAILED,

    /** The server rejected it because its data changed. Needs the user. */
    CONFLICT,
}

/** Kinds of write the outbox can replay against the server. */
enum class OutboxOperation { SUBMIT_RECEIPT, SUBMIT_STOCKTAKE }
