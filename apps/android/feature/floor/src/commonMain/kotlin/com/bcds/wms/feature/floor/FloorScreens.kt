package com.bcds.wms.feature.floor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bcds.wms.core.designsystem.component.BcdsCard
import com.bcds.wms.core.designsystem.component.BcdsOutlinedButton
import com.bcds.wms.core.designsystem.component.BcdsProgressBar
import com.bcds.wms.core.designsystem.component.BcdsScreen
import com.bcds.wms.core.designsystem.component.IconBadge
import com.bcds.wms.core.designsystem.component.KeyValueRow
import com.bcds.wms.core.designsystem.component.MetricRow
import com.bcds.wms.core.designsystem.component.PillTone
import com.bcds.wms.core.designsystem.component.RowDivider
import com.bcds.wms.core.designsystem.component.ScreenPadding
import com.bcds.wms.core.designsystem.component.SectionHeader
import com.bcds.wms.core.designsystem.component.StatusPill
import com.bcds.wms.core.designsystem.component.VarianceBadge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

class FloorViewModel(
    private val repository: FloorRepository,
) : ViewModel() {
    val state = repository.state

    fun scan(number: String, index: Int) = repository.scanReceiptLine(number, index)
    fun setNote(number: String, note: String) = repository.setNote(number, note)
    fun submitReceipt(number: String) = repository.submitReceipt(number)
    fun count(index: Int) = repository.countStock(index)
    fun ignore() = repository.ignoreUnknown()
    fun submitStocktake() = repository.submitStocktake()
    fun setQuery(value: String) = repository.setQuery(value)
    fun setOnline(online: Boolean) = repository.setOnline(online)
    fun retry(id: String) = repository.retry(id)

    fun locate() {
        viewModelScope.launch {
            var value = 8
            repository.setProximity(value)
            while (value < 100) {
                delay(380)
                value = (value + Random.nextInt(8, 18)).coerceAtMost(100)
                repository.setProximity(value)
            }
        }
    }
}


/** Standard list layout for floor screens. */
@Composable
private fun FloorList(content: LazyListScope.() -> Unit) {
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

private fun receiptTone(status: String) = when (status) {
    "Submitted" -> PillTone.Positive
    "In progress" -> PillTone.Info
    else -> PillTone.Warning
}

private fun queueTone(status: String) = when (status) {
    "conflict", "failed" -> PillTone.Negative
    "pending" -> PillTone.Warning
    else -> PillTone.Positive
}

/** Expected / scanned / left on one line, then the action on the right. */
@Composable
private fun ColumnScope.QuantityLine(expected: Int, actual: Int, actualLabel: String, action: @Composable () -> Unit) {
    RowDivider()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Expected $expected · $actualLabel $actual",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        action()
    }
}

@Composable
fun InboundRoute(repository: FloorRepository, onBack: () -> Unit, onOpenReceipt: (String) -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BcdsScreen("Inbound", "Pending deliveries · MAIN", onBack) {
        FloorList {
            item { SectionHeader("Deliveries", trailing = "${state.receipts.size} receipts") }
            itemsIndexed(state.receipts) { _, receipt ->
                val scanned = receipt.lines.sumOf { it.scanned }
                val expected = receipt.lines.sumOf { it.expected }
                BcdsCard(onClick = { onOpenReceipt(receipt.number) }) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Receipt ${receipt.number}", style = MaterialTheme.typography.titleMedium)
                            Text(receipt.supplier, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(receipt.status, receiptTone(receipt.status))
                    }
                    BcdsProgressBar(if (expected == 0) 0f else scanned.toFloat() / expected)
                    Text("$scanned scanned of $expected expected · ${receipt.lines.size} lines · MAIN", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun ReceiptRoute(repository: FloorRepository, receiptId: String, onBack: () -> Unit, onSubmitted: () -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val receipt = state.receipts.firstOrNull { it.number == receiptId }
    if (receipt == null) {
        BcdsScreen("Receipt", receiptId, onBack) { Text("This receipt is not on the device.", Modifier.padding(16.dp)) }
        return
    }
    val mismatch = receipt.mismatched()
    val done = receipt.status == "Submitted"
    val scanned = receipt.lines.sumOf { it.scanned }
    val expected = receipt.lines.sumOf { it.expected }
    BcdsScreen("Receipt $receiptId", receipt.supplier, onBack) {
        FloorList {
            item {
                BcdsCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Goods receipt", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(receipt.status, receiptTone(receipt.status))
                    }
                    MetricRow(listOf("Lines" to "${receipt.lines.size}", "Expected" to "$expected", "Scanned" to "$scanned"))
                    BcdsProgressBar(if (expected == 0) 0f else scanned.toFloat() / expected)
                }
            }
            item { SectionHeader("Lines") }
            itemsIndexed(receipt.lines) { index, line ->
                BcdsCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(line.description, style = MaterialTheme.typography.titleMedium)
                            Text(line.sku, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        VarianceBadge(varianceOf(line.expected, line.scanned))
                    }
                    QuantityLine(line.expected, line.scanned, "scanned") {
                        BcdsOutlinedButton(onClick = { viewModel.scan(receiptId, index) }, enabled = !done) { Text("+ Scan") }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (done) {
                        Text("Already submitted. Waiting in the sync queue.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (mismatch) {
                        OutlinedTextField(
                            value = receipt.note,
                            onValueChange = { viewModel.setNote(receiptId, it) },
                            label = { Text("Exception note") },
                            modifier = Modifier.fillMaxWidth(),
                            supportingText = { Text("Submit stays off until a note is entered.") },
                        )
                    } else {
                        Text("Every line matches. Ready to submit.", color = MaterialTheme.colorScheme.primary)
                    }
                    Button(
                        onClick = {
                            viewModel.submitReceipt(receiptId)
                            onSubmitted()
                        },
                        enabled = !done && (!mismatch || receipt.note.isNotBlank()),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text(if (done) "Submitted" else "Submit receipt") }
                }
            }
        }
    }
}

@Composable
fun SearchRoute(repository: FloorRepository, onBack: () -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BcdsScreen("Search", "Find a tag or item", onBack) {
        FloorList {
            item {
                BcdsCard {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = viewModel::setQuery,
                        label = { Text("EPC, barcode or SKU") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(onClick = viewModel::locate, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Locate tag") }
                }
            }
            item { SectionHeader("Signal") }
            item {
                BcdsCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Proximity", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text("${state.proximity}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    BcdsProgressBar(state.proximity / 100f)
                    Text("0 is no signal. 100 means the tag is under the antenna.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { SectionHeader("Item") }
            item {
                BcdsCard {
                    Text("Navy tee, medium", style = MaterialTheme.typography.titleMedium)
                    KeyValueRow("SKU", "TEE-NVY-M")
                    KeyValueRow("Bin", "A-14")
                    KeyValueRow("On hand", "80")
                    KeyValueRow("EPC prefix", "E2801160")
                }
            }
        }
    }
}

@Composable
fun StocktakeRoute(repository: FloorRepository, onBack: () -> Unit, onReview: () -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val book = state.stock.sumOf { it.expected }
    val counted = state.stock.sumOf { it.counted }
    BcdsScreen("Stocktake", "MAIN · in progress", onBack) {
        FloorList {
            item {
                BcdsCard {
                    MetricRow(listOf("Lines" to "${state.stock.size}", "Book" to "$book", "Counted" to "$counted", "Ignored" to "${state.ignored}"))
                    Text("Unknown tags are ignored. Ignored scans: ${state.ignored}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { SectionHeader("Count lines") }
            itemsIndexed(state.stock) { index, line ->
                BcdsCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(line.description, style = MaterialTheme.typography.titleMedium)
                            Text(line.sku, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        VarianceBadge(varianceOf(line.expected, line.counted))
                    }
                    QuantityLine(line.expected, line.counted, "counted") {
                        BcdsOutlinedButton(onClick = { viewModel.count(index) }) { Text("+ Count") }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BcdsOutlinedButton(onClick = viewModel::ignore, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Scan unknown item") }
                    Button(onClick = onReview, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Review variances") }
                }
            }
        }
    }
}

@Composable
fun ReviewRoute(repository: FloorRepository, onBack: () -> Unit, onSubmitted: () -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BcdsScreen("Variance review", "Expected vs counted", onBack) {
        FloorList {
            item {
                Text(
                    "Red under, green match, purple over. The symbol and the word travel with the colour.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                BcdsCard {
                    state.stock.forEachIndexed { index, line ->
                        if (index > 0) RowDivider()
                        val diff = line.counted - line.expected
                        val signed = if (diff > 0) "+$diff" else "$diff"
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(line.sku, style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace)
                                Text("Expected ${line.expected} · counted ${line.counted} · $signed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            VarianceBadge(varianceOf(line.expected, line.counted))
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        viewModel.submitStocktake()
                        onSubmitted()
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text("Submit stocktake") }
            }
        }
    }
}

@Composable
fun SyncRoute(repository: FloorRepository, onBack: () -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BcdsScreen("Sync queue", if (state.online) "Will send when due" else "Offline. Queued on device", onBack) {
        FloorList {
            item {
                BcdsCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(if (state.online) Icons.Filled.CloudQueue else Icons.Filled.CloudOff)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(if (state.online) "Connected" else "Offline", style = MaterialTheme.typography.titleMedium)
                            Text("${state.outbox.size} items in the outbox", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(if (state.online) "Online" else "Offline", if (state.online) PillTone.Positive else PillTone.Warning)
                    }
                    BcdsOutlinedButton(onClick = { viewModel.setOnline(!state.online) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (state.online) "Go offline" else "Go online and sync")
                    }
                }
            }
            item { SectionHeader("Outbox") }
            itemsIndexed(state.outbox) { _, entry ->
                BcdsCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.operation, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(entry.status.replaceFirstChar { it.uppercase() }, queueTone(entry.status))
                    }
                    Text("Queued ${entry.whenLabel} · this device · floor worker", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (entry.status == "conflict") {
                        Text("Server copy changed. Server wins. Review before retry.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (entry.status == "failed" || entry.status == "conflict") {
                        BcdsOutlinedButton(onClick = { viewModel.retry(entry.id) }, modifier = Modifier.fillMaxWidth()) { Text("Retry now") }
                    }
                }
            }
        }
    }
}

@Composable
fun AlertsRoute(repository: FloorRepository, onBack: () -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BcdsScreen("Alerts", "From the server", onBack) {
        FloorList {
            item { SectionHeader("Messages", trailing = "${state.alerts.size}") }
            itemsIndexed(state.alerts) { index, alert ->
                BcdsCard {
                    Row(verticalAlignment = Alignment.Top) {
                        IconBadge(if (index == 0) Icons.Filled.Notifications else Icons.Filled.Info, size = 36.dp)
                        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(alert.title, style = MaterialTheme.typography.titleSmall)
                            Text(alert.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
