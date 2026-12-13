package com.bcds.wms.feature.shops

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bcds.wms.core.designsystem.component.VarianceBadge
import com.bcds.wms.core.model.VarianceStatus
import com.bcds.wms.scanner.ScanEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class ShopsViewModel(private val repository: WarehouseRepository) : ViewModel() {
    val state = repository.state

    fun today(): Day = repository.today()

    fun scanProduct(shopId: String, sku: String) = repository.scanProduct(shopId, sku)

    fun scanCode(shopId: String, code: String) {
        if (code.isNotBlank()) repository.scanCode(shopId, code)
    }

    fun completeOrder(orderId: String) = repository.completeOrder(orderId)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShopsScaffold(title: String, subtitle: String, onBack: () -> Unit, content: @Composable () -> Unit) {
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
        Column(Modifier.fillMaxSize().padding(padding)) { content() }
    }
}

private val ListPadding = PaddingValues(16.dp)

/** The shops section: the warehouse at a glance, then every shop. */
@Composable
fun ShopsRoute(
    repository: WarehouseRepository,
    onBack: () -> Unit,
    onOpenShop: (String) -> Unit,
    onOpenReports: () -> Unit,
    viewModel: ShopsViewModel = viewModel { ShopsViewModel(repository) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val summary = remember(state) { state.summary(viewModel.today()) }
    ShopsScaffold("Shops", "${summary.shopCount} shops in the warehouse", onBack) {
        LazyColumn(contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { WarehouseOverviewCard(summary) }
            item {
                OutlinedButton(onClick = onOpenReports, modifier = Modifier.fillMaxWidth()) { Text("Open reports") }
            }
            item { Text("Shops", style = MaterialTheme.typography.titleLarge) }
            items(summary.shops, key = { it.shop.id }) { shop ->
                Card(onClick = { onOpenShop(shop.shop.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(shop.shop.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("${percent(shop.progress)}%", color = MaterialTheme.colorScheme.primary)
                        }
                        Text(shop.shop.section, style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(progress = { shop.progress }, modifier = Modifier.fillMaxWidth())
                        Text(
                            "${shop.productLines} products · ${shop.scannedUnits} of ${shop.expectedUnits} units scanned · ${shop.leftUnits} left",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            "Orders: ${shop.ordersDoneThisWeek} done this week · ${shop.openOrders} open",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

/** Shops, products, scanning progress and orders for the whole warehouse. */
@Composable
internal fun WarehouseOverviewCard(summary: WarehouseSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Warehouse overview", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth()) {
                Stat("Shops", summary.shopCount.toString(), Modifier.weight(1f))
                Stat("Products", summary.productLines.toString(), Modifier.weight(1f))
                Stat("Scanned", summary.scannedUnits.toString(), Modifier.weight(1f))
                Stat("Left", summary.leftUnits.toString(), Modifier.weight(1f))
            }
            LinearProgressIndicator(progress = { summary.progress }, modifier = Modifier.fillMaxWidth())
            Text(
                "${percent(summary.progress)}% of ${summary.expectedUnits} units scanned · " +
                    "${summary.linesLeft} of ${summary.productLines} products still to scan",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "Orders done: ${summary.ordersDoneToday} today · ${summary.ordersDoneThisWeek} this week · " +
                    "${summary.openOrders} open",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
internal fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

internal fun percent(progress: Float): Int = (progress * 100).toInt().coerceIn(0, 100)

/**
 * One shop: its details, scanning progress, products and orders.
 *
 * @param scans codes from the hardware scanner; each counts against this shop.
 */
@Composable
fun ShopDetailRoute(
    repository: WarehouseRepository,
    shopId: String,
    onBack: () -> Unit,
    scans: Flow<ScanEvent> = emptyFlow(),
    viewModel: ShopsViewModel = viewModel { ShopsViewModel(repository) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val shop = state.shop(shopId)
    if (shop == null) {
        ShopsScaffold("Shop", shopId, onBack) { Text("This shop is not on the device.", Modifier.padding(16.dp)) }
        return
    }
    LaunchedEffect(shopId, scans) { scans.collect { viewModel.scanCode(shopId, it.code) } }

    val today = viewModel.today()
    val summary = remember(state) { state.summaryOf(shop, today) }
    val products = state.productsOf(shopId)
    val orders = state.ordersOf(shopId).sortedWith(compareBy<ShopOrder> { it.done }.thenByDescending { it.completedOn ?: it.placedOn })
    var code by rememberSaveable { mutableStateOf("") }

    ShopsScaffold(shop.name, shop.section, onBack) {
        LazyColumn(contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Contact: ${shop.contact}", style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth()) {
                            Stat("Products", summary.productLines.toString(), Modifier.weight(1f))
                            Stat("Scanned", summary.scannedUnits.toString(), Modifier.weight(1f))
                            Stat("Left", summary.leftUnits.toString(), Modifier.weight(1f))
                            Stat("Done", "${summary.linesComplete}/${summary.productLines}", Modifier.weight(1f))
                        }
                        LinearProgressIndicator(progress = { summary.progress }, modifier = Modifier.fillMaxWidth())
                        Text(
                            "${summary.scannedUnits} of ${summary.expectedUnits} units scanned" +
                                if (summary.extraUnits > 0) " · ${summary.extraUnits} extra found" else "",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Scan products", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Pull the trigger, or type a barcode, SKU or RFID tag.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it },
                            label = { Text("Barcode, SKU or tag") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                viewModel.scanCode(shopId, code)
                                code = ""
                            }),
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                viewModel.scanCode(shopId, code)
                                code = ""
                            },
                            enabled = code.isNotBlank(),
                        ) { Text("Add") }
                    }
                    state.lastScan[shopId]?.let { ScanMessage(it) }
                }
            }
            item { Text("Products (${products.size})", style = MaterialTheme.typography.titleLarge) }
            items(products, key = { "p-${it.sku}" }) { product ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(product.name, style = MaterialTheme.typography.titleMedium)
                                Text("${product.sku} · bin ${product.bin} · ${product.barcode}", style = MaterialTheme.typography.bodySmall)
                            }
                            VarianceBadge(VarianceStatus.of(product.expected, product.scanned))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Expected ${product.expected} · scanned ${product.scanned} · left ${product.left}")
                            OutlinedButton(
                                onClick = { viewModel.scanProduct(shopId, product.sku) },
                                modifier = Modifier.semantics { contentDescription = "Scan one ${product.name}" },
                            ) { Text("+ Scan") }
                        }
                    }
                }
            }
            item { Text("Orders (${summary.ordersDoneThisWeek} done this week · ${summary.openOrders} open)", style = MaterialTheme.typography.titleLarge) }
            items(orders, key = { "o-${it.id}" }) { order ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${order.id} · ${order.items} items", style = MaterialTheme.typography.titleMedium)
                            Text(
                                order.completedOn?.let { "Done ${it.label}" } ?: "Open · placed ${order.placedOn.label}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (!order.done) {
                            Button(onClick = { viewModel.completeOrder(order.id) }) { Text("Mark done") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanMessage(result: ScanResult) {
    val colors = MaterialTheme.colorScheme
    val (text, isError) = when (result) {
        is ScanResult.Counted ->
            "Counted ${result.product.name}: ${result.product.scanned} of ${result.product.expected}" to false
        is ScanResult.AlreadyCounted -> "Tag ${result.code} was already counted for ${result.product.name}" to false
        is ScanResult.WrongShop -> "${result.product.name} belongs to ${result.owner.name}. Not counted here." to true
        is ScanResult.Unknown -> "No product with code ${result.code}" to true
    }
    Text(text, color = if (isError) colors.error else colors.primary, style = MaterialTheme.typography.bodyMedium)
}
