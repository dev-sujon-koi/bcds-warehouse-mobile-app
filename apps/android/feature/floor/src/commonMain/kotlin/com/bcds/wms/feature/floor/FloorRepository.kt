package com.bcds.wms.feature.floor

import com.bcds.wms.core.model.VarianceStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ReceiptLine(val sku: String, val description: String, val expected: Int, val scanned: Int)

data class Receipt(
    val number: String,
    val supplier: String,
    val status: String,
    val lines: List<ReceiptLine>,
    val note: String = "",
)

data class CountLine(val sku: String, val description: String, val expected: Int, val counted: Int)

data class QueueEntry(val id: String, val operation: String, val status: String, val whenLabel: String)

data class FloorAlert(val title: String, val body: String)

data class FloorState(
    val receipts: List<Receipt> = demoReceipts(),
    val stock: List<CountLine> = demoStock(),
    val ignored: Int = 0,
    val outbox: List<QueueEntry> = listOf(
        QueueEntry("r-1", "Submit receipt 33001490", "pending", "09:12"),
        QueueEntry("s-1", "Submit stocktake MAIN", "conflict", "08:40"),
    ),
    val online: Boolean = true,
    val alerts: List<FloorAlert> = listOf(
        FloorAlert("Receipt 33001490 accepted", "Server confirmed the goods receipt. It can leave the outbox."),
        FloorAlert("Stocktake reminder", "MAIN is due for a full count this week."),
    ),
    val query: String = "",
    val proximity: Int = 0,
)

/** Demo floor data shared by every floor screen. Keep one instance for the app's lifetime. */
class FloorRepository {
    private val _state = MutableStateFlow(FloorState())
    val state: StateFlow<FloorState> = _state.asStateFlow()

    fun scanReceiptLine(number: String, index: Int) = _state.update { state ->
        state.copy(
            receipts = state.receipts.map { receipt ->
                if (receipt.number != number) receipt
                else receipt.copy(
                    status = "In progress",
                    lines = receipt.lines.mapIndexed { i, line ->
                        if (i == index) line.copy(scanned = line.scanned + 1) else line
                    },
                )
            },
        )
    }

    fun setNote(number: String, note: String) = _state.update { state ->
        state.copy(receipts = state.receipts.map { if (it.number == number) it.copy(note = note) else it })
    }

    fun submitReceipt(number: String) = _state.update { state ->
        state.copy(
            receipts = state.receipts.map { if (it.number == number) it.copy(status = "Submitted") else it },
            outbox = listOf(QueueEntry("r-$number", "Submit receipt $number", "pending", "now")) + state.outbox,
        )
    }

    fun countStock(index: Int) = _state.update { state ->
        state.copy(stock = state.stock.mapIndexed { i, line -> if (i == index) line.copy(counted = line.counted + 1) else line })
    }

    fun ignoreUnknown() = _state.update { it.copy(ignored = it.ignored + 1) }

    fun submitStocktake() = _state.update { state ->
        state.copy(outbox = listOf(QueueEntry("s-now", "Submit stocktake MAIN", "pending", "now")) + state.outbox)
    }

    fun setQuery(value: String) = _state.update { it.copy(query = value) }

    fun setProximity(value: Int) = _state.update { it.copy(proximity = value.coerceIn(0, 100)) }

    fun setOnline(online: Boolean) = _state.update { it.copy(online = online) }

    fun retry(id: String) = _state.update { state ->
        state.copy(outbox = state.outbox.map { if (it.id == id) it.copy(status = "pending") else it })
    }
}

fun Receipt.mismatched(): Boolean = lines.any { it.scanned != it.expected }

fun varianceOf(expected: Int, actual: Int): VarianceStatus = VarianceStatus.of(expected, actual)

private fun demoReceipts() = listOf(
    Receipt(
        "33001482",
        "Pacific Textiles",
        "Pending",
        listOf(
            ReceiptLine("TEE-NVY-M", "Navy tee, medium", 24, 0),
            ReceiptLine("TEE-NVY-L", "Navy tee, large", 18, 0),
            ReceiptLine("CAP-BLK", "Black cap", 40, 12),
        ),
    ),
    Receipt(
        "33001501",
        "Harbour Freight",
        "In progress",
        listOf(
            ReceiptLine("BOX-A4", "Archive box", 10, 10),
            ReceiptLine("TAPE-48", "Packing tape 48mm", 30, 28),
        ),
    ),
    Receipt(
        "33001490",
        "Metro Cartons",
        "Submitted",
        listOf(ReceiptLine("LBL-50", "Shelf label roll", 6, 6)),
    ),
)

private fun demoStock() = listOf(
    CountLine("TEE-NVY-M", "Navy tee, medium", 80, 80),
    CountLine("TEE-NVY-L", "Navy tee, large", 54, 51),
    CountLine("CAP-BLK", "Black cap", 20, 23),
)
