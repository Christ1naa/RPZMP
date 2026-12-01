package ua.kpi.energyforecast.pw06.ui

import org.junit.Assert.*
import org.junit.Test
import ua.kpi.energyforecast.pw06.domain.EnergyReading
import java.time.LocalDate

class ForecastViewModelTest {
    @Test fun changingHorizonUpdatesObservableForecast() {
        val model = ForecastViewModel()
        val daily = model.state.value
        assertEquals(24, daily.hours)
        model.setHorizon(168)
        assertEquals(168, model.state.value.hours)
        assertEquals(requireNotNull(daily.forecastKwh) * 7, requireNotNull(model.state.value.forecastKwh), 0.00001)
        model.setHorizon(24)
        assertEquals(daily, model.state.value)
    }
    @Test fun invalidHorizonPreservesPreviousState() {
        val model = ForecastViewModel()
        val before = model.state.value
        assertThrows(IllegalArgumentException::class.java) { model.setHorizon(0) }
        assertEquals(before, model.state.value)
    }

    @Test fun validHorizonPersistsAndCanBeRestoredWithoutPersistingInvalidInput() {
        var stored = 168
        val model = ForecastViewModel(stored) { stored = it }
        assertEquals(168, model.state.value.hours)
        model.setHorizon(24)
        assertEquals(24, stored)
        assertThrows(IllegalArgumentException::class.java) { model.setHorizon(0) }
        assertEquals(24, stored)
        assertEquals(model.state.value, ForecastViewModel(stored).state.value)
    }

    private fun row(building: String, day: Int, kwh: Double) =
        EnergyReading(building, LocalDate.of(2026, 11, day), kwh)

    @Test fun savedRecordsReplaceDemoAndUpdatesRecomputeSelectedObject() {
        val model = ForecastViewModel()
        model.updateReadings(listOf(row("A", 1, 10.0), row("A", 3, 30.0), row("B", 1, 50.0)), true)
        assertEquals(ForecastSource.RECORDS, model.state.value.source)
        assertEquals(20.0, requireNotNull(model.state.value.forecastKwh), 0.0)
        model.setHorizon(168)
        assertEquals(140.0, requireNotNull(model.state.value.forecastKwh), 0.0)
        model.selectBuilding("B")
        assertNull(model.state.value.forecastKwh)
        model.updateReadings(listOf(row("A", 1, 10.0), row("B", 1, 50.0), row("B", 2, 70.0)), true)
        assertEquals("B", model.state.value.building)
        assertEquals(420.0, requireNotNull(model.state.value.forecastKwh), 0.0)
    }

    @Test fun unreadableHistoryNeverSilentlyUsesDemoAndCanRecover() {
        val model = ForecastViewModel()
        model.updateReadings(emptyList(), false)
        model.useDemo()
        assertEquals(ForecastSource.UNAVAILABLE, model.state.value.source)
        assertNull(model.state.value.forecastKwh)
        model.updateReadings(listOf(row("A", 1, 1.0), row("A", 2, 3.0)), true)
        assertEquals(ForecastSource.DEMO, model.state.value.source)
        model.selectBuilding("A")
        assertEquals(2.0, requireNotNull(model.state.value.forecastKwh), 0.0)
    }

    @Test fun replacedHistoryDoesNotSilentlyForecastAnotherObject() {
        val model = ForecastViewModel()
        model.updateReadings(listOf(row("A", 1, 2.0), row("A", 2, 4.0)), true)
        model.updateReadings(listOf(row("B", 1, 20.0), row("B", 2, 40.0)), true)
        assertEquals("A", model.state.value.building)
        assertNull(model.state.value.forecastKwh)
        val before = model.state.value
        assertThrows(IllegalArgumentException::class.java) { model.selectBuilding("missing") }
        assertEquals(before, model.state.value)
    }
}
