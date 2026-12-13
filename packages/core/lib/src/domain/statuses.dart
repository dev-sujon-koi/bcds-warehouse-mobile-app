/// Lifecycle of a goods receipt (inbound delivery).
enum ReceiptStatus {
  /// Waiting to be received. Shown on the Pending Inbound list.
  pending,

  /// Scanning has started on this device.
  inProgress,

  /// Submitted on the device; may still be waiting in the outbox.
  submitted,

  /// Accepted by the server.
  completed,
}

/// Lifecycle of a stocktake session on the device.
enum StocktakeStatus { inProgress, submitted, completed }

/// State of a queued write in the offline outbox.
enum OutboxStatus {
  /// Waiting to be sent.
  pending,

  /// Being sent right now.
  inFlight,

  /// Last attempt failed; will retry after a back-off delay.
  failed,

  /// The server rejected it because its data changed. Needs the user.
  conflict,
}

/// Kinds of write the outbox can replay against the server.
enum OutboxOperation { submitReceipt, submitStocktake }
