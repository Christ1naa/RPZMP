package ua.kpi.energyforecast.pw06.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Process
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import ua.kpi.energyforecast.pw06.domain.*

class AndroidResources(private val context: Context) {
    private val activity = context.getSystemService(ActivityManager::class.java)
    private val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)

    /** A new foreground subscription starts with fresh CPU counters and no stale history. */
    fun samples(): Flow<ResourceSample> = flow {
        var previous: CpuTick? = null
        while (currentCoroutineContext().isActive) {
            val tick = CpuTick(Process.getElapsedCpuTime(), SystemClock.uptimeMillis())
            val cpu = processCpuPercent(previous, tick, Runtime.getRuntime().availableProcessors())
            emit(ResourceSample(tick.uptimeMs, cpu, ram(), battery()))
            previous = tick
            delay(2_000)
        }
    }.flowOn(Dispatchers.IO)

    private fun ram(): RamReading? = try {
        activity?.let { manager ->
            val info = ActivityManager.MemoryInfo()
            manager.getMemoryInfo(info)
            RamReading.from(info.totalMem, info.availMem, info.lowMemory)
        }
    } catch (_: SecurityException) {
        null
    }

    private fun battery(): BatteryReading? = try {
        // A null receiver queries Android's latest sticky broadcast without registering a listener.
        context.registerReceiver(null, batteryFilter)?.takeIf {
            it.getBooleanExtra(BatteryManager.EXTRA_PRESENT, true)
        }?.let { reading ->
            val state = when (reading.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
                BatteryManager.BATTERY_STATUS_CHARGING -> ChargeState.CHARGING
                BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargeState.DISCHARGING
                BatteryManager.BATTERY_STATUS_FULL -> ChargeState.FULL
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargeState.NOT_CHARGING
                else -> ChargeState.UNKNOWN
            }
            BatteryReading.from(reading.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
                reading.getIntExtra(BatteryManager.EXTRA_SCALE, -1), state)
        }
    } catch (_: SecurityException) {
        null
    }
}
