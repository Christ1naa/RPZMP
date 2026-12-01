package ua.kpi.energyforecast.pw06.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ua.kpi.energyforecast.pw06.data.DemoEnergyRepository
import ua.kpi.energyforecast.pw06.domain.*

class ForecastViewModel(initialHours: Int = 24, private val persist: (Int) -> Unit = {}) : ViewModel() {
    private var readings: List<EnergyReading> = emptyList()
    private var ready = true
    private var selected: String? = null
    private var demoRequested = false
    private val mutableState = MutableStateFlow(createState(initialHours))
    val state = mutableState.asStateFlow()
    /** Receives snapshots from the Activity's single readings model after file operations. */
    fun updateReadings(records: List<EnergyReading>, readable: Boolean) {
        readings = records.toList()
        ready = readable
        if (selected == null && records.isNotEmpty()) selected = records.minBy { it.building }.building
        mutableState.value = createState(mutableState.value.hours)
    }

    fun selectBuilding(building: String) {
        require(readings.any { it.building == building }) { "Оберіть наявний об’єкт." }
        selected = building
        demoRequested = false
        mutableState.value = createState(mutableState.value.hours)
    }

    fun useDemo() {
        demoRequested = true
        mutableState.value = createState(mutableState.value.hours)
    }

    fun setHorizon(hours: Int) {
        val next = createState(hours)
        mutableState.value = next
        persist(hours)
    }

    private fun createState(hours: Int): ForecastState {
        require(hours in 1..8760) { "Горизонт має бути від 1 до 8760 годин." }
        val buildings = readings.map { it.building }.distinct().sorted()
        if (!ready) return ForecastState(hours, null, ForecastSource.UNAVAILABLE, buildings, selected,
            message = "Історія ще не завантажена або недоступна. Відновіть її на екрані «Історія та файли».")
        if (demoRequested || (readings.isEmpty() && selected == null)) {
            return ForecastState(hours, EnergySeries.forecast(DemoEnergyRepository().dailyHistory(), hours),
                ForecastSource.DEMO, buildings,
                message = "Демонстраційні дані. Цей приклад не використовує ваші показники.")
        }
        val rows = readings.filter { it.building == selected }.sortedBy { it.date }
        val estimate = DailyEnergyForecast.calculate(rows, hours)
        return ForecastState(hours, estimate?.totalKwh, ForecastSource.RECORDS, buildings, selected,
            estimate, if (estimate == null) "Потрібно щонайменше два добові показники обраного об’єкта." else null)
    }
}

enum class ForecastSource { DEMO, RECORDS, UNAVAILABLE }

data class ForecastState(
    val hours: Int, val forecastKwh: Double?, val source: ForecastSource,
    val buildings: List<String> = emptyList(), val building: String? = null,
    val estimate: DailyForecast? = null, val message: String? = null
)
