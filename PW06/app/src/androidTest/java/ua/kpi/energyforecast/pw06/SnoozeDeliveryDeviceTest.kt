package ua.kpi.energyforecast.pw06

import android.app.NotificationManager
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import ua.kpi.energyforecast.pw06.domain.*
import ua.kpi.energyforecast.pw06.notifications.AlertCenter
import java.util.UUID

/** Real five-minute cycle; a token pairs it with an immediate fresh-process verification. */
class SnoozeDeliveryDeviceTest {
    @Test fun snoozedSystemActionActuallyDeliversAgainAfterFiveMinutes() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val center = AlertCenter.get(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        val arguments = InstrumentationRegistry.getArguments()
        val verifying = arguments.getString("verifyPersistedResult") == "true"
        val suppliedToken = arguments.getString("scenarioToken")
        require(!verifying || suppliedToken != null) { "Run the paired cycle first with the same scenarioToken." }
        val token = UUID.fromString(suppliedToken ?: UUID.randomUUID().toString()).toString()
        val marker = context.getSharedPreferences("snooze_scenario_$token", 0)
        if (verifying) {
            assertTrue("The paired real-delivery cycle must have completed", marker.getBoolean("completed", false))
            assertNotEquals("Verification must use a fresh process", marker.getInt("pid", -1), android.os.Process.myPid())
            val id = marker.getInt("id", -1)
            val completed = requireNotNull(center.state.value.find { it.id == id }) { "Missing paired journal id=$id token=$token" }
            assertEquals("PW06 Відкладання $token", completed.title)
            assertEquals(AlertStatus.CANCELLED, completed.status)
            // SNOOZE: 0 -> 1; cleanup CANCEL: 1 -> 2. Stale revision 1 must not match.
            assertEquals(2, completed.revision)
            assertEquals(marker.getLong("due", -1), completed.due)
            assertTrue(marker.getLong("deliveredAt", -1) >= completed.due)
            assertFalse(manager.activeNotifications.any { it.id == id })
            check(marker.edit().putBoolean("verified", true).commit())
            return@runBlocking
        }
        require(!marker.contains("id")) { "Use a new scenarioToken for each cycle." }
        val globallyEnabled = center.globallyEnabled()
        val categoryEnabled = context.getSharedPreferences("alerts", 0).getBoolean(AlertCategory.REMINDER.name, true)
        center.enable(null, true); center.enable(AlertCategory.REMINDER, true)
        assertFalse(center.blocked(AlertCategory.REMINDER))
        val item = center.create(AlertCategory.REMINDER, "PW06 Відкладання $token", "Повторний показ через п'ять хвилин")!!
        try {
        val first = manager.activeNotifications.first { it.id == item.id }
        first.notification.actions[1].actionIntent.send()
        val actionDeadline = System.currentTimeMillis() + 5000
        while (System.currentTimeMillis() < actionDeadline && center.state.value.first { it.id == item.id }.revision == 0) delay(50)
        val scheduled = center.state.value.first { it.id == item.id }
        assertEquals(AlertStatus.SCHEDULED, scheduled.status)
        assertEquals(1, scheduled.revision)
        // NotificationManager скасовує показ асинхронно відносно оновлення журналу.
        val removalDeadline = System.currentTimeMillis() + 5000
        while (System.currentTimeMillis() < removalDeadline && manager.activeNotifications.any { it.id == item.id }) delay(50)
        assertFalse(manager.activeNotifications.any { it.id == item.id })
        // Android 12+ permits up to one hour for inexact alarms without power restrictions.
        // No synthetic broadcast, exact-alarm permission, clock change or forced delivery.
        val deadline = scheduled.due + 3_600_000L
        while (System.currentTimeMillis() < deadline && center.state.value.first { it.id == item.id }.status == AlertStatus.SCHEDULED) delay(500)
        val delivered = center.state.value.first { it.id == item.id }
        assertEquals(AlertStatus.SHOWN, delivered.status)
        assertEquals(1, delivered.revision)
        assertTrue(System.currentTimeMillis() >= scheduled.due)
        assertTrue(manager.activeNotifications.any { it.id == item.id })
        center.act(item.id, delivered.revision, AlertAction.CANCEL)
        val cancelled = center.state.value.single { it.id == item.id }
        assertEquals(AlertStatus.CANCELLED, cancelled.status)
        assertEquals(2, cancelled.revision)
        check(marker.edit().putInt("id", item.id).putLong("due", scheduled.due)
            .putLong("deliveredAt", System.currentTimeMillis()).putInt("pid", android.os.Process.myPid())
            .putBoolean("completed", true).commit())
        } finally {
            center.state.value.find { it.id == item.id }?.let { center.act(it.id, it.revision, AlertAction.CANCEL) }
            center.enable(AlertCategory.REMINDER, categoryEnabled)
            center.enable(null, globallyEnabled)
        }
    }
}
