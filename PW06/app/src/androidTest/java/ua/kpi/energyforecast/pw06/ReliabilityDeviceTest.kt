package ua.kpi.energyforecast.pw06

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
import ua.kpi.energyforecast.pw06.notifications.AlertCenter
import ua.kpi.energyforecast.pw06.domain.*
import ua.kpi.energyforecast.pw06.data.SensorPreferences
import java.util.UUID

/** Host launches the normal app after prepare, reboots, observes delivery, THEN verifies.
 * Target instrumentation force-stops the app; it must never be the boot/delivery observer. */
class ReliabilityDeviceTest {
    @RequiresScenarioArguments @Test fun persistedSettingsAndRebootDelivery() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val phase = InstrumentationRegistry.getArguments().getString("phase")
        org.junit.Assume.assumeTrue("Потрібен окремий двофазний запуск з reboot", phase in listOf("prepare", "verify"))
        val token = UUID.fromString(requireNotNull(InstrumentationRegistry.getArguments().getString("scenarioToken")) {
            "Use the reboot orchestrator with a unique scenarioToken."
        }).toString()
        val context = instrumentation.targetContext
        val center = AlertCenter.get(context)
        val marker = context.getSharedPreferences("reboot_scenario_$token", 0)
        if (InstrumentationRegistry.getArguments().getString("phase") == "prepare") {
            require(!marker.contains("id")) { "Use a new scenarioToken for each reboot." }
            assertFalse(center.blocked(AlertCategory.REMINDER))
            marker.edit().putBoolean("oldGlobal", center.globallyEnabled())
                .putBoolean("oldCategory", context.getSharedPreferences("alerts", 0).getBoolean(AlertCategory.REMINDER.name, true)).commit()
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
            val item = center.create(AlertCategory.REMINDER, "PW06 reboot $token", "Перевірка відновлення після reboot", 120_000)!!
            check(marker.edit().putInt("id", item.id).putLong("due", item.due)
                .putInt("bootCount", android.provider.Settings.Global.getInt(context.contentResolver, "boot_count", -1)).commit())
            assertEquals(AlertStatus.SCHEDULED, center.state.value.first { it.id == item.id }.status)
        } else {
            assertTrue("A matching prepare phase is required", marker.contains("id"))
            assertTrue(marker.getInt("bootCount", -1) >= 0)
            assertNotEquals("A real reboot is required", marker.getInt("bootCount", -1),
                android.provider.Settings.Global.getInt(context.contentResolver, "boot_count", -1))
            assertTrue("Host must observe boot-receiver delivery before launching target instrumentation",
                InstrumentationRegistry.getArguments().getString("hostObservedDelivery") == "true")
            assertEquals(setOf(SensorKind.ACCELEROMETER), SensorPreferences(context).read().selected)
            val appearance = context.getSharedPreferences("appearance",0)
            assertEquals("DARK",appearance.getString("theme",null))
            val path = java.io.File(context.filesDir,marker.getString("readingsPath","")!!)
            assertEquals(12.5,ua.kpi.energyforecast.pw06.data.EnergyReadingStore(path).load().single().kwh,0.0)
            val id = marker.getInt("id", -1)
            val item = center.state.value.first { it.id == id }
            assertEquals("PW06 reboot $token", item.title)
            assertEquals(marker.getLong("due", -1), item.due)
            assertEquals(AlertStatus.SHOWN, item.status)
            // Starting this instrumentation can remove the active notification. The host
            // asserts its actual presence before this process and records the observation.
            assertTrue(requireNotNull(InstrumentationRegistry.getArguments().getString("hostObservedAt")).toLong() >= item.due)
            center.act(id, item.revision, AlertAction.CANCEL)
            val selected = marker.getString("selected", "")!!.split(",").filter { it.isNotEmpty() }.map { SensorKind.valueOf(it) }.toSet()
            val current = SensorPreferences(context).read()
            SensorPreferences(context).write(current.copy(selected = selected))
            appearance.edit().putString("theme",marker.getString("oldTheme",null)).commit()
            path.delete() // Only the uniquely named fixture created in prepare.
            center.enable(AlertCategory.REMINDER, marker.getBoolean("oldCategory", true))
            center.enable(null, marker.getBoolean("oldGlobal", true))
            check(marker.edit().putBoolean("verified", true).commit())
        }
    }
}
