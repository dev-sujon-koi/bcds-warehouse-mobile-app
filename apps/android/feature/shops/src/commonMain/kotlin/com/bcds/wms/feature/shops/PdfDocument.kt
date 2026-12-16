package com.bcds.wms.feature.shops

/** An RGB colour, each part 0 to 1. */
internal data class PdfColor(val r: Float, val g: Float, val b: Float) {
    companion object {
        val Black = PdfColor(0.08f, 0.13f, 0.17f)
        val Grey = PdfColor(0.34f, 0.39f, 0.44f)
        val White = PdfColor(1f, 1f, 1f)
        val Navy = PdfColor(0.07f, 0.21f, 0.36f)
        val Tint = PdfColor(0.91f, 0.93f, 0.96f)
        val Rule = PdfColor(0.84f, 0.86f, 0.89f)
    }
}

/**
 * A small writer for A4 text-and-table PDFs, using the built-in Helvetica
 * fonts so nothing has to be embedded. Plain Kotlin, so Android and iPhone
 * produce the same file.
 *
 * Positions are in points from the top-left corner of the page.
 */
internal class PdfDocument {
    private val pages = mutableListOf<StringBuilder>()

    val pageCount: Int get() = pages.size

    fun newPage() {
        pages += StringBuilder()
    }

    /**
     * Writes [value] with its baseline at [y]. With [alignRight], [x] is where
     * the text ends. [page] is 0-based and defaults to the newest page.
     */
    fun text(
        x: Float,
        y: Float,
        value: String,
        size: Float,
        bold: Boolean = false,
        color: PdfColor = PdfColor.Black,
        alignRight: Boolean = false,
        page: Int = pages.lastIndex,
    ) {
        val left = if (alignRight) x - width(value, size, bold) else x
        val escaped = value.map(::winAnsi).joinToString("") { c ->
            if (c == '(' || c == ')' || c == '\\') "\\$c" else c.toString()
        }
        pages[page].append(
            "BT /${if (bold) "F2" else "F1"} ${num(size)} Tf ${rgb(color)} rg " +
                "${num(left)} ${num(HEIGHT - y)} Td ($escaped) Tj ET\n",
        )
    }

    /** Fills a rectangle whose top edge is at [y]. */
    fun rect(x: Float, y: Float, width: Float, height: Float, color: PdfColor) {
        pages.last().append("${rgb(color)} rg ${num(x)} ${num(HEIGHT - y - height)} ${num(width)} ${num(height)} re f\n")
    }

    /** The finished file. Every character written is one byte, so offsets are string lengths. */
    fun toByteArray(): ByteArray {
        val objects = mutableListOf<String>()
        val pageIds = pages.indices.map { 5 + it * 2 }
        objects += "<< /Type /Catalog /Pages 2 0 R >>"
        objects += "<< /Type /Pages /Kids [${pageIds.joinToString(" ") { "$it 0 R" }}] /Count ${pages.size} >>"
        objects += font("Helvetica")
        objects += font("Helvetica-Bold")
        pages.forEachIndexed { i, content ->
            objects += "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${num(WIDTH)} ${num(HEIGHT)}] " +
                "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents ${pageIds[i] + 1} 0 R >>"
            objects += "<< /Length ${content.length} >>\nstream\n${content}endstream"
        }

        val out = StringBuilder("%PDF-1.4\n")
        val offsets = objects.mapIndexed { i, body ->
            val offset = out.length
            out.append("${i + 1} 0 obj\n$body\nendobj\n")
            offset
        }
        val xref = out.length
        out.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { out.append("${it.toString().padStart(10, '0')} 00000 n \n") }
        out.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
        return ByteArray(out.length) { out[it].code.toByte() }
    }

    private fun font(name: String) = "<< /Type /Font /Subtype /Type1 /BaseFont /$name /Encoding /WinAnsiEncoding >>"

    private fun rgb(c: PdfColor) = "${num(c.r)} ${num(c.g)} ${num(c.b)}"

    /** A number with at most two decimals, written the same on every platform. */
    private fun num(value: Float): String {
        val hundredths = kotlin.math.round(value * 100).toLong()
        val sign = if (hundredths < 0) "-" else ""
        val abs = kotlin.math.abs(hundredths)
        return "$sign${abs / 100}.${(abs % 100).toString().padStart(2, '0')}"
    }

    companion object {
        const val WIDTH = 595f
        const val HEIGHT = 842f

        /** Width in points of [value] in Helvetica. */
        fun width(value: String, size: Float, bold: Boolean = false): Float {
            val table = if (bold) BOLD_WIDTHS else WIDTHS
            return value.sumOf { c -> table.getOrElse(c.code - 32) { 556 } } * size / 1000f
        }

        /** The character's byte in the fonts' encoding; unsupported characters become "?". */
        private fun winAnsi(c: Char): Char = when (c) {
            '–' -> 0x96.toChar()
            '—' -> 0x97.toChar()
            '’' -> 0x92.toChar()
            '…' -> 0x85.toChar()
            else -> if (c.code in 32..126 || c.code in 160..255) c else '?'
        }

        // Adobe font metrics for characters 32 to 126, in thousandths of the font size.
        private val WIDTHS = intArrayOf(
            278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
            556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
            1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
            667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
            333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
            556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584,
        )
        private val BOLD_WIDTHS = intArrayOf(
            278, 333, 474, 556, 556, 889, 722, 238, 333, 333, 389, 584, 278, 333, 278, 278,
            556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 333, 333, 584, 584, 584, 611,
            975, 722, 722, 722, 722, 667, 611, 778, 722, 278, 556, 722, 611, 833, 722, 778,
            667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 333, 278, 333, 584, 556,
            333, 556, 611, 556, 611, 556, 333, 611, 611, 278, 278, 556, 278, 889, 611, 611,
            611, 611, 389, 556, 333, 611, 556, 778, 556, 556, 500, 389, 280, 389, 584,
        )
    }
}
