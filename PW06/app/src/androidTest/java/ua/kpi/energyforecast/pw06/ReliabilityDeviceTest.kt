package ua.kpi.energyforecast.pw06

import android.app.NotificationManager
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
import ua.kpi.energyforecast.pw06.notifications.AlertCenter
import ua.kpi.energyforecast.pw06.domain.*
import ua.kpi.energyforecast.pw06.data.SensorPreferences
import ua.kpi.energyforecast.pw06.ui.SensorSettings

/** Фази запускаються в різних процесах; між prepare/verify виконується справжній reboot. */
class ReliabilityDeviceTest {
    @RequiresScenarioArguments @Test fun persistedSettingsAndRebootDelivery() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val phase = InstrumentationRegistry.getArguments().getString("phase")
        org.junit.Assume.assumeTrue("Потрібен окремий двофазний запуск з reboot", phase in listOf("prepare", "verify"))
        val context = instrumentation.targetContext
        val center = AlertCenter.get(context)
        val marker = context.getSharedPreferences("reliability_test", 0)
        if (InstrumentationRegistry.getArguments().getString("phase") == "prepare") {
            assertFalse(center.blocked(AlertCategory.REMINDER))
            center.enable(null, true); center.enable(AlertCategory.REMINDER, true)
            val original = SensorPreferences(context).read()
            val appearance = context.getSharedPreferences("appearance",0)
            marker.edit().putString("oldTheme",appearance.getString("theme",null)).commit()
            appearance.edit().putString("theme","DARK").commit()
            val path = java.nio.file.Files.createTempFile(context.filesDir.toPath(),"reboot-history-",".json").toFile()
            val row = EnergyReading("Reboot fixture",java.time.LocalDate.of(2026,11,1),12.5)
            ua.kpi.energyforecast.pw06.data.EnergyReadingStore(path).save(listOf(row))
            marker.edit().putString("readingsPath",path.name).commit()
            marker.edit().putString("selected", original.selected.joinToString(",") { it.name }).commit()
            SensorPreferences(context).write(original.copy(selected = setOf(SensorKind.ACCELEROMETER)))
            val item = center.create(AlertCategory.REMINDER, "PW06 reboot reliability", "Перевірка відновлення після reboot", 120_000)!!
            marker.edit().putInt("id", item.id).commit()
            assertEquals(AlertStatus.SCHEDULED, center.state.value.first { it.id == item.id }.status)
        } else {
            assertEquals(setOf(SensorKind.ACCELEROMETER), SensorPreferences(context).read().selected)
            val appearance = context.getSharedPreferences("appearance",0)
            assertEquals("DARK",appearance.getString("theme",null))
            val path = java.io.File(context.filesDir,marker.getString("readingsPath","")!!)
            assertEquals(12.5,ua.kpi.energyforecast.pw06.data.EnergyReadingStore(path).load().single().kwh,0.0)
            val id = marker.getInt("id", -1)
            val deadline = System.currentTimeMillis() + 240_000
            while (System.currentTimeMillis() < deadline && center.state.value.first { it.id == id }.status == AlertStatus.SCHEDULED) Thread.sleep(500)
            val item = center.state.value.first { it.id == id }
            assertEquals(AlertStatus.SHOWN, item.status)
            assertTrue(context.getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == id })
            center.act(id, item.revision, AlertAction.CANCEL)
            val selected = marker.getString("selected", "")!!.split(",").filter { it.isNotEmpty() }.map { SensorKind.valueOf(it) }.toSet()
            val current = SensorPreferences(context).read()
            SensorPreferences(context).write(current.copy(selected = selected))
            appearance.edit().putString("theme",marker.getString("oldTheme",null)).commit()
            path.delete() // Only the uniquely named fixture created in prepare.
        }
    }
}
