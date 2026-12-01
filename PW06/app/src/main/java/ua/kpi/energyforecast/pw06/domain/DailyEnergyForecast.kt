package ua.kpi.energyforecast.pw06.domain

import java.time.LocalDate

data class DailyForecast(
    val count: Int, val historyFrom: LocalDate, val historyTo: LocalDate,
    val meanDailyKwh: Double, val totalKwh: Double
)

object DailyEnergyForecast {
    /** Observed daily kWh for exactly one object, scaled by hours / 24.
     * Gaps are unknown, not zero. The horizon begins after the last recorded day.
     */
    fun calculate(readings: List<EnergyReading>, hours: Int): DailyForecast? {
        require(hours in 1..8760)
        require(readings.map { it.building }.distinct().size <= 1) { "Прогноз потребує одного об’єкта." }
        require(readings.distinctBy { it.key }.size == readings.size) { "Повторна дата показника." }
        if (readings.size < 2) return null
        val mean = readings.sumOf { it.kwh / readings.size }
        return DailyForecast(readings.size, readings.minOf { it.date }, readings.maxOf { it.date },
            mean, mean * (hours / 24.0))
    }
}
