package ua.kpi.energyforecast.pw06.domain

import java.time.LocalDate

data class ReportBar(val from: LocalDate, val to: LocalDate, val meanKwh: Double)

class EnergyReport(
    val building: String, val from: LocalDate, val to: LocalDate, val author: String, val comment: String,
    readings: List<EnergyReading>
) {
    val rows: List<EnergyReading>

    init {
        require(building.isNotBlank()) { "Виберіть об’єкт споживання." }
        require(author.length <= 80 && comment.length <= 400) { "Автор до 80, коментар до 400 символів." }
        rows = ReadingFilter(building, from, to).select(readings).asReversed()
        require(rows.isNotEmpty()) { "За вибраний період немає показників." }
    }

    val totalKwh = rows.sumOf { it.kwh }
    val meanKwh = totalKwh / rows.size
    val peak = rows.maxBy { it.kwh }
    val tablePages = rows.chunked(30)
    val chartBars = rows.chunked((rows.size + 23) / 24).map { group ->
        ReportBar(group.first().date, group.last().date, group.map { it.kwh }.average())
    }
}
