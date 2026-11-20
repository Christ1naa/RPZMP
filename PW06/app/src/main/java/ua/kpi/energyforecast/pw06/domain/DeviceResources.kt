package ua.kpi.energyforecast.pw06.domain

data class CpuTick(val processMs: Long, val uptimeMs: Long)

/** 100% means all logical cores available to the app were busy running this process. */
fun processCpuPercent(previous: CpuTick?, current: CpuTick, cores: Int): Float? {
    if (previous == null || cores < 1 || previous.processMs < 0 || previous.uptimeMs < 0 ||
        current.processMs < previous.processMs || current.uptimeMs <= previous.uptimeMs) return null
    val capacityMs = (current.uptimeMs - previous.uptimeMs).toDouble() * cores
    return ((current.processMs - previous.processMs) / capacityMs * 100).coerceIn(0.0, 100.0).toFloat()
}

@ConsistentCopyVisibility
data class RamReading private constructor(val total: Long, val available: Long, val lowMemory: Boolean) {
    val used: Long get() = total - available
    val usedPercent: Float get() = (used.toDouble() / total * 100).toFloat()

    companion object {
        fun from(total: Long, available: Long, lowMemory: Boolean): RamReading? =
            if (total > 0 && available in 0..total) RamReading(total, available, lowMemory) else null
    }
}

enum class ChargeState(val label: String) {
    CHARGING("Заряджається"), DISCHARGING("На батареї"), FULL("Заряджено"),
    NOT_CHARGING("Не заряджається"), UNKNOWN("Стан заряджання невідомий")
}

@ConsistentCopyVisibility
data class BatteryReading private constructor(val percent: Float, val state: ChargeState) {
    companion object {
        fun from(level: Int, scale: Int, state: ChargeState): BatteryReading? =
            if (scale > 0 && level in 0..scale) BatteryReading(level.toFloat() / scale * 100, state) else null
    }
}

data class ResourceSample(
    val uptimeMs: Long, val cpuPercent: Float?, val ram: RamReading?, val battery: BatteryReading?
)

const val RESOURCE_HISTORY_LIMIT = 60

fun List<ResourceSample>.appendSample(sample: ResourceSample): List<ResourceSample> =
    if (size < RESOURCE_HISTORY_LIMIT) this + sample else drop(size - RESOURCE_HISTORY_LIMIT + 1) + sample
