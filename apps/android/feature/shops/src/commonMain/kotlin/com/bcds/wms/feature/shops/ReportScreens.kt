package com.bcds.wms.feature.shops

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import com.bcds.wms.core.common.ExportResult
import com.bcds.wms.core.common.FileExporter
import com.bcds.wms.core.designsystem.component.BcdsOutlinedButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.bcds.wms.core.designsystem.component.BcdsCard
import com.bcds.wms.core.designsystem.component.BcdsProgressBar
import com.bcds.wms.core.designsystem.component.BcdsScreen
import com.bcds.wms.core.designsystem.component.KeyValueRow
import com.bcds.wms.core.designsystem.component.MetricRow
import com.bcds.wms.core.designsystem.component.PillTone
import com.bcds.wms.core.designsystem.component.RowDivider
import com.bcds.wms.core.designsystem.component.ScreenPadding
import com.bcds.wms.core.designsystem.component.SectionHeader
import com.bcds.wms.core.designsystem.component.StatusPill
import com.bcds.wms.core.designsystem.component.grouped

private val Tabs = listOf("Summary", "Products by shop")

/**
 * Warehouse reports. "Summary" totals every shop and counts orders done each
 * day of this week or last week; "Products by shop" lists every product's
 * details per shop.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsRoute(
    repository: WarehouseRepository,
    onBack: () -> Unit,
    exporter: FileExporter = FileExporter.Unavailable,
    viewModel: ShopsViewModel = viewModel { ShopsViewModel(repository) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val summary = remember(state) { state.summary(viewModel.today()) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var weeksBack by rememberSaveable { mutableIntStateOf(0) }
    val days = remember(state, weeksBack) { state.dailyOrders(summary.today - 7 * weeksBack) }
    val week = summary.week
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var exported by remember(tab) { mutableStateOf<ExportResult?>(null) }

    fun export() {
        exporting = true
        scope.launch {
            val report = withContext(Dispatchers.Default) {
                if (tab == 0) state.summaryPdf(summary.today) else state.productsPdf(summary.today)
            }
            exported = exporter.exportPdf(report.fileName, report.bytes)
            exporting = false
        }
    }

    BcdsScreen("Reports", "Week ${week.first().day.label} – ${week.last().day.label}", onBack) {
        PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
            Tabs.forEachIndexed { index, title ->
                Tab(selected = tab == index, onClick = { tab = index }, text = { Text(title) })
            }
        }
        LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (tab == 0) {
                item { ReportHeader("Warehouse Summary Report", summary.today) }
                item { ExportPanel(exporting, exported, ::export) }
                item { WarehouseOverviewCard(summary) }
                item { SectionHeader("Orders by day") }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = weeksBack == 0, onClick = { weeksBack = 0 }, label = { Text("This week") })
                        FilterChip(selected = weeksBack == 1, onClick = { weeksBack = 1 }, label = { Text("Last week") })
                    }
                }
                item { DailyOrdersCard(days, summary.today, summary.openOrders, weeksBack) }
                item { SectionHeader("Shop performance", trailing = "This week") }
                item { ShopSummaryTable(summary) }
            } else {
                item { ReportHeader("Product Detail Report", summary.today) }
                item { ExportPanel(exporting, exported, ::export) }
                items(summary.shops, key = { it.shop.id }) { shop ->
                    ShopProductsCard(shop, state.productsOf(shop.shop.id))
                }
            }
        }
    }
}

/** The export button and what happened to the last export. */
@Composable
private fun ExportPanel(exporting: Boolean, result: ExportResult?, onExport: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onExport,
            enabled = !exporting,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (exporting) "Creating PDF..." else "Export as PDF")
        }
        if (result != null) {
            BcdsCard {
                Text(
                    result.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (result.success) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                )
                result.open?.let { open ->
                    BcdsOutlinedButton(onClick = open, modifier = Modifier.fillMaxWidth()) { Text("Open PDF") }
                }
            }
        }
    }
}

/** The title block that heads each report. */
@Composable
private fun ReportHeader(title: String, today: Day) {
    BcdsCard {
        Text("BCDS SOLUTIONS · MAIN WAREHOUSE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleLarge)
        KeyValueRow("Reporting week", "${today.weekStart.label} – ${(today.weekStart + 6).label}")
        KeyValueRow("Generated", "${today.label} ${today.civil.first}")
    }
}

/** Orders done each day of one week, Monday to Sunday, as bars. */
@Composable
private fun DailyOrdersCard(days: List<DailyOrders>, today: Day, openOrders: Int, weeksBack: Int) {
    val max = days.maxOf { it.done }.coerceAtLeast(1)
    val total = days.sumOf { it.done }
    BcdsCard {
        Text(
            if (weeksBack == 0) "Orders done this week" else "Orders done last week",
            style = MaterialTheme.typography.titleMedium,
        )
        MetricRow(
            listOf(
                "Orders" to total.toString(),
                "Items" to days.sumOf { it.units }.grouped(),
                "Open now" to openOrders.toString(),
            ),
        )
        RowDivider()
        days.forEach { day ->
            val future = day.day > today
            val isToday = day.day == today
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
                Box(
                    Modifier.weight(1f).height(16.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    if (day.done > 0) {
                        Box(
                            Modifier
                                .fillMaxWidth(day.done.toFloat() / max)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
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

/** One row per shop: products, units scanned and left, orders done. */
@Composable
private fun ShopSummaryTable(summary: WarehouseSummary) {
    BcdsCard {
        Text("All shops", style = MaterialTheme.typography.titleMedium)
        TableRow("Shop", "SKUs", "Scanned", "Left", "Orders", header = true)
        RowDivider()
        summary.shops.forEach { shop ->
            TableRow(
                shop.shop.name,
                shop.productLines.toString(),
                "${shop.scannedUnits.grouped()}/${shop.expectedUnits.grouped()}",
                shop.leftUnits.grouped(),
                shop.ordersDoneThisWeek.toString(),
            )
            RowDivider()
        }
        TableRow(
            "Total",
            summary.productLines.toString(),
            "${summary.scannedUnits.grouped()}/${summary.expectedUnits.grouped()}",
            summary.leftUnits.grouped(),
            summary.ordersDoneThisWeek.toString(),
            header = true,
        )
        Text(
            "Orders: done this week. Scanned: units scanned of units expected.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TableRow(name: String, products: String, scanned: String, left: String, orders: String, header: Boolean = false) {
    val weight = if (header) FontWeight.Bold else FontWeight.Normal
    val style = MaterialTheme.typography.bodySmall
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(2.4f), style = style, fontWeight = weight)
        Text(products, Modifier.weight(0.8f), style = style, fontWeight = weight, textAlign = TextAlign.End)
        Text(scanned, Modifier.weight(1.6f), style = style, fontWeight = weight, textAlign = TextAlign.End)
        Text(left, Modifier.weight(0.8f), style = style, fontWeight = weight, textAlign = TextAlign.End)
        Text(orders, Modifier.weight(1.1f), style = style, fontWeight = weight, textAlign = TextAlign.End)
    }
}

/** Every product a shop holds, with expected, scanned and left. */
@Composable
private fun ShopProductsCard(shop: ShopSummary, products: List<ShopProduct>) {
    BcdsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(shop.shop.name, style = MaterialTheme.typography.titleMedium)
                Text(shop.shop.section, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ProgressPill(shop)
        }
        BcdsProgressBar(shop.progress)
        Text(
            "${shop.scannedUnits.grouped()} of ${shop.expectedUnits.grouped()} units scanned · ${shop.leftUnits.grouped()} left",
            style = MaterialTheme.typography.bodySmall,
        )
        products.forEach { product ->
            RowDivider()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("${product.sku} · ${product.name}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Bin ${product.bin} · expected ${product.expected} · scanned ${product.scanned} · left ${product.left}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when {
                    product.extra > 0 -> StatusPill("+${product.extra} extra", PillTone.Accent)
                    product.complete -> StatusPill("Done", PillTone.Positive)
                    product.scanned == 0 -> StatusPill("Not started", PillTone.Neutral)
                    else -> StatusPill("${product.left} left", PillTone.Warning)
                }
            }
        }
    }
}
