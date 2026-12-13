package com.bcds.wms.feature.floor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FloorScaffold(title: String, subtitle: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title)
                        Text(subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboundRoute(repository: FloorRepository, onBack: () -> Unit, onOpenReceipt: (String) -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FloorScaffold("Inbound", "Pending deliveries", onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(state.receipts) { _, receipt ->
                val scanned = receipt.lines.sumOf { it.scanned }
                val expected = receipt.lines.sumOf { it.expected }
                Card(onClick = { onOpenReceipt(receipt.number) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(receipt.number, style = MaterialTheme.typography.titleMedium)
                            Text(receipt.status, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(receipt.supplier)
                        Text("$scanned scanned of $expected expected · MAIN", style = MaterialTheme.typography.bodySmall)
                    }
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
        FloorScaffold("Receipt", receiptId, onBack) { Text("This receipt is not on the device.") }
        return
    }
    val mismatch = receipt.mismatched()
    val done = receipt.status == "Submitted"
    FloorScaffold("Receipt $receiptId", receipt.supplier, onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(receipt.lines) { index, line ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(line.sku, style = MaterialTheme.typography.titleMedium)
                                Text(line.description, style = MaterialTheme.typography.bodySmall)
                            }
                            VarianceBadge(varianceOf(line.expected, line.scanned))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Expected ${line.expected} · scanned ${line.scanned}")
                            OutlinedButton(onClick = { viewModel.scan(receiptId, index) }) { Text("+ Scan") }
                        }
                    }
                }
            }
            item {
                if (done) {
                    Text("Already submitted. Waiting in the sync queue.")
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
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) { Text(if (done) "Submitted" else "Submit receipt") }
            }
        }
    }
}

@Composable
fun SearchRoute(repository: FloorRepository, onBack: () -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FloorScaffold("Search", "Find a tag or item", onBack) {
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            label = { Text("EPC, barcode or SKU") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Button(onClick = viewModel::locate, modifier = Modifier.fillMaxWidth()) { Text("Locate tag") }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Proximity", style = MaterialTheme.typography.titleMedium)
                    Text("${state.proximity}")
                }
                LinearProgressIndicator(progress = { state.proximity / 100f }, modifier = Modifier.fillMaxWidth())
                Text("0 is no signal. 100 means the tag is under the antenna.", style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("TEE-NVY-M", style = MaterialTheme.typography.titleMedium)
                Text("Bin A-14 · on hand 80 · EPC prefix E2801160", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun StocktakeRoute(repository: FloorRepository, onBack: () -> Unit, onReview: () -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FloorScaffold("Stocktake", "MAIN · in progress", onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("Unknown tags are ignored. Ignored scans: ${state.ignored}") }
            itemsIndexed(state.stock) { index, line ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(line.sku, style = MaterialTheme.typography.titleMedium)
                                Text(line.description, style = MaterialTheme.typography.bodySmall)
                            }
                            VarianceBadge(varianceOf(line.expected, line.counted))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Book ${line.expected} · counted ${line.counted}")
                            OutlinedButton(onClick = { viewModel.count(index) }) { Text("+ Count") }
                        }
                    }
                }
            }
            item {
                OutlinedButton(onClick = viewModel::ignore, modifier = Modifier.fillMaxWidth()) { Text("Scan unknown item") }
                Button(onClick = onReview, modifier = Modifier.fillMaxWidth()) { Text("Review variances") }
            }
        }
    }
}

@Composable
fun ReviewRoute(repository: FloorRepository, onBack: () -> Unit, onSubmitted: () -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FloorScaffold("Variance review", "Expected vs counted", onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(
                    "Red under, green match, purple over. The symbol and the word travel with the colour.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            itemsIndexed(state.stock) { _, line ->
                val diff = line.counted - line.expected
                val signed = if (diff > 0) "+$diff" else "$diff"
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(line.sku, style = MaterialTheme.typography.titleMedium)
                            Text("Expected ${line.expected} · counted ${line.counted} · $signed", style = MaterialTheme.typography.bodySmall)
                        }
                        VarianceBadge(varianceOf(line.expected, line.counted))
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        viewModel.submitStocktake()
                        onSubmitted()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Submit stocktake") }
            }
        }
    }
}

@Composable
fun SyncRoute(repository: FloorRepository, onBack: () -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FloorScaffold("Sync queue", if (state.online) "Will send when due" else "Offline. Queued on device", onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OutlinedButton(onClick = { viewModel.setOnline(!state.online) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.online) "Go offline" else "Go online and sync")
                }
            }
            itemsIndexed(state.outbox) { _, entry ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.operation, modifier = Modifier.weight(1f))
                            Text(entry.status, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("Queued ${entry.whenLabel} · this device · floor worker", style = MaterialTheme.typography.bodySmall)
                        if (entry.status == "conflict") {
                            Text("Server copy changed. Server wins. Review before retry.", color = MaterialTheme.colorScheme.error)
                        }
                        if (entry.status == "failed" || entry.status == "conflict") {
                            OutlinedButton(onClick = { viewModel.retry(entry.id) }, modifier = Modifier.fillMaxWidth()) { Text("Retry now") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlertsRoute(repository: FloorRepository, onBack: () -> Unit, viewModel: FloorViewModel = viewModel { FloorViewModel(repository) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FloorScaffold("Alerts", "From the server", onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(state.alerts) { _, alert ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(alert.title, style = MaterialTheme.typography.titleMedium)
                        Text(alert.body, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
