package ua.kpi.energyforecast.pw06.domain

import org.junit.Assert.*
import org.junit.Test

class ReadingFilterTest {
    private val first = readingDate("2026-11-01")
    private val middle = readingDate("2026-11-02")
    private val end = readingDate("2026-11-03")
    private val readings = listOf(
        EnergyReading("A", first, 6.0),
        EnergyReading("A", middle, 11.0),
        EnergyReading("A", end, 8.0),
        EnergyReading("B", middle, 20.0)
    )

    @Test fun filtersBothBoundaryDatesAndOneBuildingAndSortsTable() {
        val selected = ReadingFilter("A", middle, end, ReadingSort.HIGHEST).select(readings)
        assertEquals(listOf(11.0, 8.0), selected.map { it.kwh })
        assertEquals(listOf(8.0, 11.0), ReadingFilter("A", middle, end).select(readings).map { it.kwh })
    }

    @Test fun chartAggregatesOnlySelectedRowsInChronologicalOrder() {
        val selected = ReadingFilter(from = first, to = middle, sort = ReadingSort.HIGHEST).select(readings)
        assertEquals(listOf(ChartPoint(first.toString(), 6.0), ChartPoint(middle.toString(), 31.0)), dailyChart(selected))
        assertTrue(dailyChart(ReadingFilter(building = "C").select(readings)).isEmpty())
    }

    @Test fun invalidPeriodsAreRejectedAndOpenEndsWork() {
        assertThrows(IllegalArgumentException::class.java) { ReadingFilter(from = end, to = first) }
        assertEquals(1, ReadingFilter(from = end).select(readings).size)
        assertEquals(1, ReadingFilter(to = first).select(readings).size)
    }
}
