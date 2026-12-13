package com.bcds.wms.feature.shops

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.bcds.wms.core.designsystem.component.grouped
import com.bcds.wms.core.designsystem.theme.BcdsTheme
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

/** Where a shop's scanning stands, as a status pill. */
@Composable
internal fun ProgressPill(shop: ShopSummary) {
    when {
        shop.leftUnits == 0 -> StatusPill("Completed", PillTone.Positive)
        shop.scannedUnits == 0 -> StatusPill("Not started", PillTone.Neutral)
        else -> StatusPill("In progress", PillTone.Info)
    }
}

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
    BcdsScreen("Shops", "${summary.shopCount} shops in the warehouse", onBack) {
        LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { WarehouseOverviewCard(summary) }
            item {
                BcdsOutlinedButton(
                    onClick = onOpenReports,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.Assessment, contentDescription = null)
                    Text("  Open reports")
                }
            }
            item { SectionHeader("Shops", trailing = "${summary.shopCount} total") }
            items(summary.shops, key = { it.shop.id }) { shop ->
                BcdsCard(onClick = { onOpenShop(shop.shop.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Filled.Store)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(shop.shop.name, style = MaterialTheme.typography.titleMedium)
                            Text(shop.shop.section, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ProgressPill(shop)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BcdsProgressBar(shop.progress, Modifier.weight(1f))
                        Text("  ${percent(shop.progress)}%", style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        "${shop.productLines} products · ${shop.scannedUnits.grouped()} of ${shop.expectedUnits.grouped()} units scanned · ${shop.leftUnits.grouped()} left",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Orders: ${shop.ordersDoneThisWeek} done this week · ${shop.openOrders} open",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Shops, products, scanning progress and orders for the whole warehouse. */
@Composable
internal fun WarehouseOverviewCard(summary: WarehouseSummary) {
    BcdsCard {
        Text("Warehouse overview", style = MaterialTheme.typography.titleMedium)
        MetricRow(
            listOf(
                "Shops" to summary.shopCount.toString(),
                "Products" to summary.productLines.toString(),
                "Scanned" to summary.scannedUnits.grouped(),
                "Left" to summary.leftUnits.grouped(),
            ),
        )
        BcdsProgressBar(summary.progress)
        Text(
            "${percent(summary.progress)}% of ${summary.expectedUnits.grouped()} units scanned · " +
                "${summary.linesLeft} of ${summary.productLines} products still to scan",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RowDivider()
        Text(
            "Orders done: ${summary.ordersDoneToday} today · ${summary.ordersDoneThisWeek} this week · " +
                "${summary.openOrders} open",
            style = MaterialTheme.typography.bodySmall,
        )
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
        BcdsScreen("Shop", shopId, onBack) { Text("This shop is not on the device.", Modifier.padding(16.dp)) }
        return
    }
    LaunchedEffect(shopId, scans) { scans.collect { viewModel.scanCode(shopId, it.code) } }

    val today = viewModel.today()
    val summary = remember(state) { state.summaryOf(shop, today) }
    val products = state.productsOf(shopId)
    val orders = state.ordersOf(shopId).sortedWith(compareBy<ShopOrder> { it.done }.thenByDescending { it.completedOn ?: it.placedOn })
    var code by rememberSaveable { mutableStateOf("") }

    var showAllDone by rememberSaveable { mutableStateOf(false) }
    val open = orders.filter { !it.done }
    val done = orders.filter { it.done }
    val shownOrders = open + if (showAllDone) done else done.take(5)

    BcdsScreen(shop.name, shop.section, onBack) {
        LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                BcdsCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Shop details", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        ProgressPill(summary)
                    }
                    KeyValueRow("Section", shop.section)
                    KeyValueRow("Contact", shop.contact)
                    RowDivider()
                    MetricRow(
                        listOf(
                            "Products" to summary.productLines.toString(),
                            "Scanned" to summary.scannedUnits.grouped(),
                            "Left" to summary.leftUnits.grouped(),
                            "Done" to "${summary.linesComplete}/${summary.productLines}",
                        ),
                    )
                    BcdsProgressBar(summary.progress)
                    Text(
                        "${summary.scannedUnits.grouped()} of ${summary.expectedUnits.grouped()} units scanned" +
                            if (summary.extraUnits > 0) " · ${summary.extraUnits} extra found" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { SectionHeader("Scan products") }
            item {
                BcdsCard {
                    Text(
                        "Pull the trigger, or type a barcode, SKU or RFID tag.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.heightIn(min = 52.dp),
                        ) { Text("Add") }
                    }
                    state.lastScan[shopId]?.let { ScanMessage(it) }
                }
            }
            item { SectionHeader("Products", trailing = "${products.size} items") }
            items(products, key = { "p-${it.sku}" }) { product ->
                BcdsCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(product.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${product.sku} · bin ${product.bin}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                product.barcode,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        VarianceBadge(VarianceStatus.of(product.expected, product.scanned))
                    }
                    RowDivider()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Expected ${product.expected} · scanned ${product.scanned} · left ${product.left}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        BcdsOutlinedButton(
                            onClick = { viewModel.scanProduct(shopId, product.sku) },
                            modifier = Modifier.semantics { contentDescription = "Scan one ${product.name}" },
                        ) { Text("+ Scan") }
                    }
                }
            }
            item {
                SectionHeader("Orders", trailing = "${summary.ordersDoneThisWeek} done this week · ${summary.openOrders} open")
            }
            items(shownOrders, key = { "o-${it.id}" }) { order ->
                BcdsCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${order.id} · ${order.items} items", style = MaterialTheme.typography.titleSmall)
                            Text(
                                order.completedOn?.let { "Done ${it.label}" } ?: "Open · placed ${order.placedOn.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (order.done) {
                            StatusPill("Completed", PillTone.Positive)
                        } else {
                            Button(onClick = { viewModel.completeOrder(order.id) }, shape = MaterialTheme.shapes.medium) { Text("Mark done") }
                        }
                    }
                }
            }
            if (done.size > 5) {
                item {
                    BcdsOutlinedButton(
                        onClick = { showAllDone = !showAllDone },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (showAllDone) "Show recent only" else "Show all ${done.size} completed orders") }
                }
            }
        }
    }
}

@Composable
private fun ScanMessage(result: ScanResult) {
    val (text, tone) = when (result) {
        is ScanResult.Counted ->
            "Counted ${result.product.name}: ${result.product.scanned} of ${result.product.expected}" to PillTone.Positive
        is ScanResult.AlreadyCounted -> "Tag ${result.code} was already counted for ${result.product.name}" to PillTone.Neutral
        is ScanResult.WrongShop -> "${result.product.name} belongs to ${result.owner.name}. Not counted here." to PillTone.Negative
        is ScanResult.Unknown -> "No product with code ${result.code}" to PillTone.Negative
    }
    val colors = MaterialTheme.colorScheme
    val color = when (tone) {
        PillTone.Negative -> colors.error
        PillTone.Positive -> BcdsTheme.statusColors.match
        else -> colors.onSurfaceVariant
    }
    Surface(shape = MaterialTheme.shapes.medium, color = color.copy(alpha = 0.10f), modifier = Modifier.fillMaxWidth()) {
        Text(text, color = color, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
    }
}
