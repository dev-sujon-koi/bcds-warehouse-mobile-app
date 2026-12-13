package com.bcds.wms.feature.shops

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val Tabs = listOf("Summary", "Products by shop")

/**
 * Warehouse reports. "Summary" totals every shop and counts orders done each
 * day this week; "Products by shop" lists every product's details per shop.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsRoute(
    repository: WarehouseRepository,
    onBack: () -> Unit,
    viewModel: ShopsViewModel = viewModel { ShopsViewModel(repository) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val summary = remember(state) { state.summary(viewModel.today()) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val week = summary.week

    ShopsScaffold("Reports", "Week ${week.first().day.label} – ${week.last().day.label}", onBack) {
        PrimaryTabRow(selectedTabIndex = tab) {
            Tabs.forEachIndexed { index, title ->
                Tab(selected = tab == index, onClick = { tab = index }, text = { Text(title) })
            }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (tab == 0) {
                item { WarehouseOverviewCard(summary) }
                item { DailyOrdersCard(summary) }
                item { ShopSummaryTable(summary) }
            } else {
                items(summary.shops, key = { it.shop.id }) { shop ->
                    ShopProductsCard(shop, state.productsOf(shop.shop.id))
                }
            }
        }
    }
}

/** Orders done each day this week, Monday to Sunday, as bars. */
@Composable
private fun DailyOrdersCard(summary: WarehouseSummary) {
    val max = summary.week.maxOf { it.done }.coerceAtLeast(1)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Orders done this week", style = MaterialTheme.typography.titleMedium)
            Text(
                "${summary.ordersDoneThisWeek} orders, ${summary.week.sumOf { it.units }} items · " +
                    "${summary.ordersDoneToday} today · ${summary.openOrders} still open",
                style = MaterialTheme.typography.bodySmall,
            )
            summary.week.forEach { day ->
                val future = day.day > summary.today
                val isToday = day.day == summary.today
                val label = if (isToday) "${day.day.label} (today)" else day.day.label
                Row(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                        contentDescription = "$label: ${if (future) "not yet" else "${day.done} orders done"}"
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        day.day.label,
                        modifier = Modifier.width(92.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    )
                    Box(Modifier.weight(1f).height(18.dp)) {
                        if (day.done > 0) {
                            Box(
                                Modifier
                                    .fillMaxWidth(day.done.toFloat() / max)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    }
                    Text(
                        if (future) "–" else day.done.toString(),
                        modifier = Modifier.width(28.dp),
                        textAlign = TextAlign.End,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** One row per shop: products, units scanned and left, orders done. */
@Composable
private fun ShopSummaryTable(summary: WarehouseSummary) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("All shops", style = MaterialTheme.typography.titleMedium)
            TableRow("Shop", "Products", "Scanned", "Left", "Orders", header = true)
            HorizontalDivider()
            summary.shops.forEach { shop ->
                TableRow(
                    shop.shop.name,
                    shop.productLines.toString(),
                    "${shop.scannedUnits}/${shop.expectedUnits}",
                    shop.leftUnits.toString(),
                    shop.ordersDoneThisWeek.toString(),
                )
            }
            HorizontalDivider()
            TableRow(
                "Total",
                summary.productLines.toString(),
                "${summary.scannedUnits}/${summary.expectedUnits}",
                summary.leftUnits.toString(),
                summary.ordersDoneThisWeek.toString(),
                header = true,
            )
            Text(
                "Orders: done this week. Scanned: units scanned of units expected.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun TableRow(name: String, products: String, scanned: String, left: String, orders: String, header: Boolean = false) {
    val weight = if (header) FontWeight.Bold else FontWeight.Normal
    val style = MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(2.4f), style = style, fontWeight = weight)
        Text(products, Modifier.weight(1.2f), style = style, fontWeight = weight, textAlign = TextAlign.End)
        Text(scanned, Modifier.weight(1.4f), style = style, fontWeight = weight, textAlign = TextAlign.End)
        Text(left, Modifier.weight(0.9f), style = style, fontWeight = weight, textAlign = TextAlign.End)
        Text(orders, Modifier.weight(1.1f), style = style, fontWeight = weight, textAlign = TextAlign.End)
    }
}

/** Every product a shop holds, with expected, scanned and left. */
@Composable
private fun ShopProductsCard(shop: ShopSummary, products: List<ShopProduct>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(shop.shop.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${shop.shop.section} · ${shop.scannedUnits} of ${shop.expectedUnits} units scanned · ${shop.leftUnits} left",
                style = MaterialTheme.typography.bodySmall,
            )
            HorizontalDivider()
            products.forEach { product ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${product.sku} · ${product.name}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Bin ${product.bin} · expected ${product.expected} · scanned ${product.scanned} · left ${product.left}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Text(
                        when {
                            product.extra > 0 -> "+${product.extra} extra"
                            product.complete -> "Done"
                            product.scanned == 0 -> "Not started"
                            else -> "${product.left} left"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (product.complete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
