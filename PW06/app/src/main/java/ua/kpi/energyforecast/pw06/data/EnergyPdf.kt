package ua.kpi.energyforecast.pw06.data

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.text.NumberFormat
import java.util.Locale
import ua.kpi.energyforecast.pw06.domain.EnergyReport
import ua.kpi.energyforecast.pw06.domain.EnergyReading

class EnergyPdf {
    private val ink = Color.rgb(28, 40, 58)
    private val accent = Color.rgb(20, 104, 110)
    private val muted = Color.rgb(72, 91, 105)
    private val pale = Color.rgb(233, 244, 244)
    private val rule = Color.rgb(213, 224, 230)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val number = NumberFormat.getNumberInstance(Locale.forLanguageTag("uk-UA")).apply {
        maximumFractionDigits = 3
    }

    fun write(report: EnergyReport, destination: File) {
        val temporary = Files.createTempFile(destination.toPath().parent, "energy-report-", ".pdf")
        try {
            val pdf = PdfDocument()
            try {
                val count = 1 + report.tablePages.size
                pdf.drawPage(1) { canvas -> summary(canvas, report, count) }
                report.tablePages.forEachIndexed { index, rows ->
                    pdf.drawPage(index + 2) { canvas -> table(canvas, report, rows, index, count) }
                }
                Files.newOutputStream(temporary).use(pdf::writeTo)
            } finally {
                pdf.close()
            }
            Files.move(temporary, destination.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    private inline fun PdfDocument.drawPage(number: Int, draw: (Canvas) -> Unit) {
        val page = startPage(PdfDocument.PageInfo.Builder(595, 842, number).create())
        try { draw(page.canvas) } finally { finishPage(page) }
    }

    private fun summary(canvas: Canvas, report: EnergyReport, count: Int) {
        text(canvas, "EnergyForecast   /   Облік електроенергії", 42f, 58f, 11f, accent, true)
        text(canvas, "Звіт зі споживання", 42f, 96f, 28f, ink, true)
        var y = paragraph(canvas, report.building, 42f, 110f, 511, 16f, ink) + 116f
        text(canvas, "Період: ${report.from} — ${report.to}", 42f, y + 14, 12f, muted)
        y += 24
        if (report.author.isNotBlank()) {
            y += paragraph(canvas, "Автор: ${oneLine(report.author)}", 42f, y, 511, 11f, muted) + 8
        }
        rect(canvas, 42f, y + 10, 553f, y + 64, pale)
        text(canvas, "Разом: ${number.format(report.totalKwh)} кВт·год", 53f, y + 31, 13f, accent, true)
        text(canvas, "Середнє: ${number.format(report.meanKwh)} кВт·год/добу · Записів: ${report.rows.size}",
            53f, y + 51, 11f, ink)
        y += 86
        text(canvas, "Графік споживання", 42f, y, 16f, ink, true)
        text(canvas, "Середнє за наявними добовими записами в кожній групі, кВт·год", 42f, y + 19, 10f, muted)
        plot(canvas, report, y + 36)
        y += 226
        text(canvas, "Піковий запис: ${report.peak.date} · ${number.format(report.peak.kwh)} кВт·год",
            42f, y, 11f, ink, true)
        text(canvas, "Дні без записів не враховані в середньому і не прирівнюються до нуля.", 42f, y + 18, 10f, muted)
        y += 46
        text(canvas, "Примітка", 42f, y, 15f, ink, true)
        paragraph(canvas, oneLine(report.comment).ifBlank { "Примітку не додано." }, 42f, y + 12, 511, 11f, ink)
        footer(canvas, 1, count)
    }

    private fun plot(canvas: Canvas, report: EnergyReport, top: Float) {
        val bottom = top + 141
        val left = 121f
        val right = 551f
        val max = report.chartBars.maxOf { it.meanKwh }.coerceAtLeast(1.0)
        for (tick in 0..4) {
            val y = bottom - (bottom - top) * tick / 4f
            line(canvas, left, y, right, y, rule)
            text(canvas, number.format(max * tick / 4), 42f, y + 3, 9f, muted)
        }
        val width = (right - left) / report.chartBars.size
        report.chartBars.forEachIndexed { index, bar ->
            val x = left + index * width
            val height = (bottom - top) * (bar.meanKwh / max).toFloat()
            val padding = (width * 0.15f).coerceAtLeast(1f)
            rect(canvas, x + padding, bottom - height, x + width - padding, bottom, accent)
        }
        text(canvas, report.chartBars.first().from.toString(), left, bottom + 17, 10f, muted)
        if (report.chartBars.first().from != report.chartBars.last().to) {
            text(canvas, report.chartBars.last().to.toString(), right - 64, bottom + 17, 10f, muted)
        }
    }

    private fun table(canvas: Canvas, report: EnergyReport, rows: List<EnergyReading>, index: Int, count: Int) {
        text(canvas, "Добові показники", 42f, 58f, 23f, ink, true)
        paragraph(canvas, report.building, 42f, 69f, 511, 12f, muted)
        rect(canvas, 42f, 109f, 553f, 132f, pale)
        text(canvas, "№", 54f, 125f, 11f, accent, true)
        text(canvas, "Дата", 113f, 125f, 11f, accent, true)
        text(canvas, "Споживання, кВт·год", 357f, 125f, 11f, accent, true)
        rows.forEachIndexed { row, reading ->
            val top = 132f + row * 21f
            if (row % 2 == 1) rect(canvas, 42f, top, 553f, top + 21, pale)
            text(canvas, "${index * 30 + row + 1}", 54f, top + 14, 11f, muted)
            text(canvas, reading.date.toString(), 113f, top + 14, 11f, ink)
            text(canvas, number.format(reading.kwh), 357f, top + 14, 11f, ink)
        }
        footer(canvas, index + 2, count)
    }

    private fun footer(canvas: Canvas, page: Int, count: Int) {
        line(canvas, 42f, 783f, 553f, 783f, rule)
        text(canvas, "EnergyForecast · Практична робота №6", 42f, 805f, 10f, muted)
        text(canvas, "Сторінка $page із $count", 457f, 805f, 10f, muted)
    }

    private fun paragraph(canvas: Canvas, value: String, x: Float, y: Float, width: Int, size: Float, color: Int): Int {
        val style = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color }
        val layout = StaticLayout.Builder.obtain(value, 0, value.length, style, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height
    }

    private fun text(canvas: Canvas, value: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false) {
        paint.color = color
        paint.textSize = size
        paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        canvas.drawText(value, x, y, paint)
    }

    private fun rect(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, color: Int) {
        paint.color = color
        canvas.drawRect(left, top, right, bottom, paint)
    }

    private fun line(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, color: Int) {
        paint.color = color
        paint.strokeWidth = 1f
        canvas.drawLine(x1, y1, x2, y2, paint)
    }

    private fun oneLine(value: String): String = value.trim().replace(Regex("\\s+"), " ")
}
