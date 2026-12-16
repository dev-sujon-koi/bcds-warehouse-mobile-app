package com.bcds.wms.feature.shops

import com.bcds.wms.core.designsystem.component.grouped

/** A report ready to hand to the device. */
class PdfReport(val fileName: String, val bytes: ByteArray)

/** The warehouse summary: key figures, orders by day for two weeks, and every shop. */
fun WarehouseState.summaryPdf(today: Day): PdfReport {
    val summary = summary(today)
    val lastWeek = dailyOrders(today - 7)
    val report = ReportLayout("Warehouse Summary Report", today)

    report.section("Warehouse overview")
    report.figures(
        "Shops" to summary.shopCount.grouped(),
        "Products" to summary.productLines.grouped(),
        "Units scanned" to summary.scannedUnits.grouped(),
        "Units left" to summary.leftUnits.grouped(),
        "Open orders" to summary.openOrders.grouped(),
    )
    report.note(
        "${percent(summary.progress)}% of ${summary.expectedUnits.grouped()} expected units scanned. " +
            "${summary.linesLeft} of ${summary.productLines} products still to scan.",
    )

    report.section("Orders done by day")
    val days = listOf(Column("Day", 135f), Column("This week", 95f, true), Column("Items", 95f, true), Column("Last week", 95f, true), Column("Items", 95f, true))
    report.table(
        days,
        summary.week.mapIndexed { i, day ->
            val future = day.day > today
            listOf(
                day.day.weekdayName + " " + day.day.label.substringAfter(' '),
                if (future) "-" else day.done.grouped(),
                if (future) "-" else day.units.grouped(),
                lastWeek[i].done.grouped(),
                lastWeek[i].units.grouped(),
            )
        },
        total = listOf(
            "Total",
            summary.week.sumOf { it.done }.grouped(),
            summary.week.sumOf { it.units }.grouped(),
            lastWeek.sumOf { it.done }.grouped(),
            lastWeek.sumOf { it.units }.grouped(),
        ),
    )

    report.section("Shop performance")
    report.table(
        listOf(
            Column("Shop", 160f), Column("Products", 55f, true), Column("Expected", 65f, true), Column("Scanned", 65f, true),
            Column("Left", 45f, true), Column("Orders (week)", 80f, true), Column("Open", 45f, true),
        ),
        summary.shops.map {
            listOf(
                it.shop.name, it.productLines.grouped(), it.expectedUnits.grouped(), it.scannedUnits.grouped(),
                it.leftUnits.grouped(), it.ordersDoneThisWeek.grouped(), it.openOrders.grouped(),
            )
        },
        total = listOf(
            "Total", summary.productLines.grouped(), summary.expectedUnits.grouped(), summary.scannedUnits.grouped(),
            summary.leftUnits.grouped(), summary.ordersDoneThisWeek.grouped(), summary.openOrders.grouped(),
        ),
    )
    return PdfReport("BCDS_Summary_Report_$today.pdf", report.finish())
}

/** Every product's details, grouped by shop. */
fun WarehouseState.productsPdf(today: Day): PdfReport {
    val report = ReportLayout("Product Detail Report", today)
    val columns = listOf(
        Column("SKU", 85f), Column("Product", 180f), Column("Bin", 38f), Column("Expected", 55f, true),
        Column("Scanned", 55f, true), Column("Left", 40f, true), Column("Status", 62f, true),
    )
    shops.forEach { shop ->
        val totals = summaryOf(shop, today)
        report.section("${shop.name}  –  ${shop.section}", keepWith = 80f)
        report.note(
            "Contact: ${shop.contact}. ${totals.scannedUnits.grouped()} of ${totals.expectedUnits.grouped()} units scanned, " +
                "${totals.leftUnits.grouped()} left.",
        )
        report.table(
            columns,
            productsOf(shop.id).map { p ->
                val status = when {
                    p.extra > 0 -> "+${p.extra} extra"
                    p.complete -> "Done"
                    p.scanned == 0 -> "Not started"
                    else -> "In progress"
                }
                listOf(p.sku, p.name, p.bin, p.expected.grouped(), p.scanned.grouped(), p.left.grouped(), status)
            },
        )
    }
    return PdfReport("BCDS_Product_Report_$today.pdf", report.finish())
}

private class Column(val title: String, val width: Float, val right: Boolean = false)

/** Lays report blocks down the page, starting new pages as needed. */
private class ReportLayout(title: String, private val today: Day) {
    private val pdf = PdfDocument()
    private var y = 0f

    init {
        pdf.newPage()
        pdf.rect(0f, 0f, PdfDocument.WIDTH, 92f, PdfColor.Navy)
        pdf.text(LEFT, 30f, "BCDS SOLUTIONS  ·  MAIN WAREHOUSE", 9f, bold = true, color = PdfColor.White)
        pdf.text(LEFT, 54f, title, 20f, bold = true, color = PdfColor.White)
        val week = "Reporting week ${today.weekStart.label} – ${(today.weekStart + 6).label}"
        pdf.text(LEFT, 74f, "$week  ·  Generated ${today.label} ${today.civil.first}", 9.5f, color = PdfColor.White)
        y = 112f
    }

    private fun ensure(height: Float) {
        if (y + height > BOTTOM) {
            pdf.newPage()
            y = 48f
        }
    }

    /** A heading; [keepWith] is the space that must follow it on the same page. */
    fun section(title: String, keepWith: Float = 60f) {
        ensure(34f + keepWith)
        y += 22f
        pdf.text(LEFT, y, title, 12.5f, bold = true, color = PdfColor.Navy)
        y += 10f
    }

    fun note(value: String) {
        ensure(16f)
        y += 8f
        pdf.text(LEFT, y, value, 9f, color = PdfColor.Grey)
        y += 8f
    }

    fun figures(vararg figures: Pair<String, String>) {
        ensure(46f)
        val width = (RIGHT - LEFT) / figures.size
        figures.forEachIndexed { i, (label, value) ->
            val x = LEFT + i * width
            pdf.rect(x, y, width - 6f, 40f, PdfColor.Tint)
            pdf.text(x + 8f, y + 19f, value, 15f, bold = true)
            pdf.text(x + 8f, y + 32f, label, 8f, color = PdfColor.Grey)
        }
        y += 44f
    }

    fun table(columns: List<Column>, rows: List<List<String>>, total: List<String>? = null) {
        fun header() {
            pdf.rect(LEFT, y, RIGHT - LEFT, ROW, PdfColor.Tint)
            cells(columns, columns.map { it.title }, bold = true)
            y += ROW
        }
        ensure(ROW * 3)
        header()
        (rows + listOfNotNull(total)).forEachIndexed { index, row ->
            if (y + ROW > BOTTOM) {
                pdf.newPage()
                y = 48f
                header()
            }
            cells(columns, row, bold = total != null && index == rows.size)
            y += ROW
            pdf.rect(LEFT, y, RIGHT - LEFT, 0.6f, PdfColor.Rule)
        }
    }

    private fun cells(columns: List<Column>, values: List<String>, bold: Boolean) {
        var x = LEFT
        columns.zip(values).forEach { (column, value) ->
            val text = fit(value, column.width - 8f, bold)
            pdf.text(if (column.right) x + column.width - 4f else x + 4f, y + 12f, text, SIZE, bold, alignRight = column.right)
            x += column.width
        }
    }

    /** Shortens text that would run into the next column. */
    private fun fit(value: String, width: Float, bold: Boolean): String {
        if (PdfDocument.width(value, SIZE, bold) <= width) return value
        var cut = value
        while (cut.isNotEmpty() && PdfDocument.width("$cut…", SIZE, bold) > width) cut = cut.dropLast(1)
        return "${cut.trimEnd()}…"
    }

    fun finish(): ByteArray {
        repeat(pdf.pageCount) { page ->
            pdf.text(LEFT, 818f, "BCDS WMS  ·  For internal use", 8f, color = PdfColor.Grey, page = page)
            pdf.text(RIGHT, 818f, "Page ${page + 1} of ${pdf.pageCount}", 8f, color = PdfColor.Grey, alignRight = true, page = page)
        }
        return pdf.toByteArray()
    }

    private companion object {
        const val LEFT = 40f
        const val RIGHT = 555f
        const val BOTTOM = 795f
        const val ROW = 18f
        const val SIZE = 8.5f
    }
}
