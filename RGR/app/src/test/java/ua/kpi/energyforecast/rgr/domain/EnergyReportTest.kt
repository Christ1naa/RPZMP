package ua.kpi.energyforecast.rgr.domain

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class EnergyReportTest {
    private val start = LocalDate.of(2026, 11, 1)

    @Test fun onlyRequestedBuildingAndInclusiveDatesContributeToTotalsAndPeak() {
        val rows = listOf(
            EnergyReading("A", start.minusDays(1), 100.0),
            EnergyReading("A", start.plusDays(2), 14.0),
            EnergyReading("B", start, 900.0),
            EnergyReading("A", start, 6.0)
        )
        val report = EnergyReport("A", start, start.plusDays(2), "Авторка", "Примітка", rows)
        assertEquals(listOf(start, start.plusDays(2)), report.rows.map { it.date })
        assertEquals(20.0, report.totalKwh, 0.0)
        assertEquals(10.0, report.meanKwh, 0.0)
        assertEquals(start.plusDays(2), report.peak.date)
    }

    @Test fun reportSpillsIntoPagesWithoutDroppingRowsAndBoundsChartBuckets() {
        val rows = (0L..61L).map { EnergyReading("A", start.plusDays(it), it.toDouble()) }
        val report = EnergyReport("A", start, start.plusDays(61), "", "", rows)
        assertEquals(listOf(30, 30, 2), report.tablePages.map { it.size })
        assertEquals(rows, report.tablePages.flatten())
        assertTrue(report.chartBars.size <= 24)
        assertEquals(1.0, report.chartBars.first().meanKwh, 0.0)
        assertEquals(start.plusDays(61), report.chartBars.last().to)
    }

    @Test fun emptyAndInvalidPeriodsAreRejectedBeforePdfGeneration() {
        val rows = listOf(EnergyReading("A", start, 1.0))
        assertThrows(IllegalArgumentException::class.java) {
            EnergyReport("B", start, start, "", "", rows)
        }
        assertThrows(IllegalArgumentException::class.java) {
            EnergyReport("A", start.plusDays(1), start, "", "", rows)
        }
    }
}

