package ua.kpi.energyforecast.rgr.domain

import java.time.LocalDate

data class EnergyReading(val building: String, val date: LocalDate, val kwh: Double) {
    init {
        require(building.length in 1..100 && building == building.trim() && building.none { it.isISOControl() }) {
            "Назва об’єкта має містити від 1 до 100 символів без керівних символів."
        }
        require(date.year in 1..9999) { "Рік має бути в межах 0001–9999." }
        require(kwh.isFinite() && kwh in 0.0..1_000_000_000_000.0) {
            "Споживання має бути числом від 0 до 1 000 000 000 000 кВт·год."
        }
    }

    val key: Pair<String, LocalDate> get() = building to date
}

enum class ReadingSort(val label: String) {
    RECENT("Найновіші"), HIGHEST("Найбільше споживання")
}

data class ReadingFilter(
    val building: String? = null,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val sort: ReadingSort = ReadingSort.RECENT
) {
    init {
        require(from == null || to == null || from <= to) { "Початок періоду має передувати кінцю або збігатися з ним." }
    }

    fun select(readings: List<EnergyReading>): List<EnergyReading> {
        val recent = compareByDescending<EnergyReading> { it.date }.thenBy { it.building }
        val order = when (sort) {
            ReadingSort.RECENT -> recent
            ReadingSort.HIGHEST -> compareByDescending<EnergyReading> { it.kwh }.then(recent)
        }
        return readings.filter {
            (building == null || it.building == building) &&
                (from == null || it.date >= from) && (to == null || it.date <= to)
        }.sortedWith(order)
    }
}

/** Date buckets stay chronological even when the table is sorted by consumption. */
fun dailyChart(readings: List<EnergyReading>): List<ChartPoint> =
    readings.groupBy { it.date }.toSortedMap().map { (date, day) ->
        ChartPoint(date.toString(), day.sumOf { it.kwh })
    }

private val isoDate = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")

fun readingDate(text: String): LocalDate {
    require(text.matches(isoDate)) { "Введіть дату у форматі РРРР-ММ-ДД." }
    val date = runCatching { LocalDate.parse(text) }.getOrNull()
    require(date != null && date.year > 0) { "Вкажіть дійсну дату у форматі РРРР-ММ-ДД." }
    return date
}

