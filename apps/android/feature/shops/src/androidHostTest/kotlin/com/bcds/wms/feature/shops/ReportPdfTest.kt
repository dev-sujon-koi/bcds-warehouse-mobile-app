package com.bcds.wms.feature.shops

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File

class ReportPdfTest {

    private val thursday = Day.of(2026, 12, 10)
    private val data = demoWarehouse(thursday)

    /** Also kept in build/reports/pdf so the layout can be looked at. */
    private fun text(report: PdfReport): String {
        File("build/reports/pdf").apply { mkdirs() }.resolve(report.fileName).writeBytes(report.bytes)
        return report.bytes.toString(Charsets.ISO_8859_1)
    }

    @Test
    fun `summary report lists every shop and both weeks`() {
        val report = data.summaryPdf(thursday)
        val pdf = text(report)

        assertThat(report.fileName).isEqualTo("BCDS_Summary_Report_2026-12-10.pdf")
        assertThat(pdf).startsWith("%PDF-1.4")
        assertThat(pdf.trimEnd()).endsWith("%%EOF")
        data.shops.forEach { assertThat(pdf).contains("(${it.name})") }
        assertThat(pdf).contains("(Warehouse Summary Report)")
        assertThat(pdf).contains("(This week)")
        assertThat(pdf).contains("(Last week)")
        assertThat(pdf).contains("(Page 1 of ")
    }

    @Test
    fun `product report lists every product`() {
        val pdf = text(data.productsPdf(thursday))
        data.products.forEach { assertThat(pdf).contains("(${it.sku})") }
    }

    @Test
    fun `cross-reference offsets point at their objects`() {
        val pdf = text(data.productsPdf(thursday))
        val xref = pdf.substringAfterLast("startxref\n").substringBefore('\n').toInt()
        assertThat(pdf.substring(xref)).startsWith("xref")
        val offsets = Regex("(\\d{10}) 00000 n").findAll(pdf.substring(xref)).map { it.groupValues[1].toInt() }.toList()
        offsets.forEachIndexed { i, offset -> assertThat(pdf.substring(offset)).startsWith("${i + 1} 0 obj") }
        // Stream lengths must match their contents.
        Regex("<< /Length (\\d+) >>\nstream\n(.*?)endstream", RegexOption.DOT_MATCHES_ALL).findAll(pdf).forEach {
            assertThat(it.groupValues[2].length).isEqualTo(it.groupValues[1].toInt())
        }
    }
}
