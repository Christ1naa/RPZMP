package ua.kpi.energyforecast.pw06.domain

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

/** Fixed daily records make units, missing-day policy and bounds deterministic. */
class DailyEnergyForecastTest {
    private val a = EnergyReading("A", LocalDate.of(2026, 11, 1), 12.0)
    private val b = a.copy(date = a.date.plusDays(3), kwh = 36.0)

    @Test fun unorderedGappedDaysUseObservedMeanAndScaleHours() {
        val forecast = requireNotNull(DailyEnergyForecast.calculate(listOf(b, a), 168))
        assertEquals(24.0, forecast.meanDailyKwh, 0.0)
        assertEquals(168.0, forecast.totalKwh, 0.0)
        assertEquals(a.date, forecast.historyFrom)
        assertEquals(b.date, forecast.historyTo)
        assertEquals(2, forecast.count)
        assertEquals(1.0, requireNotNull(DailyEnergyForecast.calculate(listOf(a, b), 1)).totalKwh, 0.0)
    }

    @Test fun missingAndSingleDayAreInsufficientButZeroReadingsAreValid() {
        assertNull(DailyEnergyForecast.calculate(emptyList(), 24))
        assertNull(DailyEnergyForecast.calculate(listOf(a), 24))
        assertEquals(0.0, requireNotNull(DailyEnergyForecast.calculate(listOf(a.copy(kwh=0.0), b.copy(kwh=0.0)), 24)).totalKwh, 0.0)
    }

    @Test fun mixedObjectsDuplicatesAndInvalidHorizonsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { DailyEnergyForecast.calculate(listOf(a, b.copy(building="B")), 24) }
        assertThrows(IllegalArgumentException::class.java) { DailyEnergyForecast.calculate(listOf(a, a), 24) }
        for (hours in listOf(0, -1, 8761)) {
            assertThrows(IllegalArgumentException::class.java) { DailyEnergyForecast.calculate(listOf(a, b), hours) }
        }
    }

    @Test fun maximumValuesAndHorizonRemainFinite() {
        val result = requireNotNull(DailyEnergyForecast.calculate(listOf(a.copy(kwh=1e12), b.copy(kwh=1e12)), 8760))
        assertEquals(365e12, result.totalKwh, 0.1)
        assertTrue(result.totalKwh.isFinite())
    }
}
