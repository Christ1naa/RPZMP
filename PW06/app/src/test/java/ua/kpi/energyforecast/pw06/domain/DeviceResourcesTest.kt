package ua.kpi.energyforecast.pw06.domain

import org.junit.Assert.*
import org.junit.Test

class DeviceResourcesTest {
    @Test fun cpuNormalizesUsageAcrossLogicalCores() {
        val previous = CpuTick(processMs = 10, uptimeMs = 1_000)
        val next = CpuTick(processMs = 1_010, uptimeMs = 2_000)
        assertEquals(25f, processCpuPercent(previous, next, 4)!!, 0.001f)
        assertEquals(100f, processCpuPercent(previous, next, 1)!!, 0.001f)
        assertEquals(0f, processCpuPercent(previous, next.copy(processMs = 10), 4)!!, 0.001f)
        assertEquals(100f, processCpuPercent(previous, next.copy(processMs = 9_000), 4)!!, 0.001f)
    }

    @Test fun cpuNeedsTwoValidMonotonicSamples() {
        val tick = CpuTick(40, 200)
        assertNull(processCpuPercent(null, tick, 4))
        assertNull(processCpuPercent(tick, tick, 4))
        assertNull(processCpuPercent(tick, CpuTick(30, 220), 4))
        assertNull(processCpuPercent(tick, CpuTick(50, 220), 0))
    }

    @Test fun deviceReadingsHandleScaleAndUnavailableValues() {
        val ram = RamReading.from(8_000, 3_000, true)!!
        assertEquals(5_000L, ram.used)
        assertEquals(62.5f, ram.usedPercent, 0.001f)
        assertTrue(ram.lowMemory)
        assertNull(RamReading.from(0, 0, false))
        assertNull(RamReading.from(8_000, 8_001, false))

        val battery = BatteryReading.from(2, 5, ChargeState.CHARGING)!!
        assertEquals(40f, battery.percent, 0.001f)
        assertEquals(ChargeState.CHARGING, battery.state)
        assertNull(BatteryReading.from(-1, 100, ChargeState.UNKNOWN))
        assertNull(BatteryReading.from(0, 0, ChargeState.UNKNOWN))
    }

    @Test fun historyRetainsOnlyLatestSamplesWithoutReplacingMissingMetrics() {
        val history = (0..64).fold(emptyList<ResourceSample>()) { readings, index ->
            readings.appendSample(ResourceSample(index * 2_000L, null, null, null))
        }
        assertEquals(RESOURCE_HISTORY_LIMIT, history.size)
        assertEquals(10_000L, history.first().uptimeMs)
        assertEquals(128_000L, history.last().uptimeMs)
        assertNull(history.last().cpuPercent)
    }
}
