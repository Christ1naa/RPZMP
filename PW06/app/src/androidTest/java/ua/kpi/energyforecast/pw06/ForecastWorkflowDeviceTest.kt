package ua.kpi.energyforecast.pw06

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import ua.kpi.energyforecast.pw06.data.EnergyReadingStore
import ua.kpi.energyforecast.pw06.domain.EnergyReading

/** Restore original file bytes/preferences after Activity teardown; never clear package data. */
class ForecastWorkflowDeviceTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val file get() = File(context.filesDir, "energy-readings-v1.json")
    private val ui = createAndroidComposeRule<MainActivity>()
    private var original: ByteArray? = null
    private var oldHours: Int? = null
    private val fixture = object : ExternalResource() {
        override fun before() {
            original = file.takeIf { it.isFile }?.readBytes()
            val prefs = context.getSharedPreferences("forecast", 0)
            oldHours = if (prefs.contains("hours")) prefs.getInt("hours",24) else null
            prefs.edit().putInt("hours",24).commit()
            val date = LocalDate.of(2026,11,1)
            EnergyReadingStore(file).save(listOf(EnergyReading("Сценарій А",date,10.0),
                EnergyReading("Сценарій А",date.plusDays(1),30.0), EnergyReading("Сценарій Б",date,100.0)))
        }
        override fun after() {
            original?.let(file::writeBytes) ?: file.delete()
            val edit = context.getSharedPreferences("forecast",0).edit()
            oldHours?.let { edit.putInt("hours",it) } ?: edit.remove("hours")
            edit.commit()
        }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(fixture).around(ui)

    @Test fun objectSelectionManualEntryAndHorizonUpdateThePersistedForecast() {
        ui.waitUntil(5_000) { ui.onAllNodesWithText("Горизонт: 24 год; прогноз: 20,00 кВт·год").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Горизонт: 24 год; прогноз: 20,00 кВт·год").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Сценарій Б",substring=false).performScrollTo().performClick()
        ui.onNodeWithText("Потрібно щонайменше два добові показники обраного об’єкта.").assertExists()
        ui.onNodeWithText("Сценарій А",substring=false).performScrollTo().performClick()
        ui.onNodeWithText("Історія та файли").performScrollTo().performClick()
        ui.onNode(hasSetTextAction() and hasText("Назва об’єкта")).performScrollTo().performTextReplacement("Сценарій А")
        ui.onNode(hasSetTextAction() and hasText("Дата (РРРР-ММ-ДД)")).performScrollTo().performTextReplacement("2026-11-03")
        ui.onNode(hasSetTextAction() and hasText("Споживання (кВт·год)")).performScrollTo().performTextReplacement("50")
        ui.onNodeWithText("Додати показник").performScrollTo().performClick()
        ui.waitUntil(5_000) { ui.onAllNodesWithText("Записів у вибірці: 4 з 4").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Прогноз і графіки").performScrollTo().performClick()
        ui.onNodeWithText("Горизонт: 24 год; прогноз: 30,00 кВт·год").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Змінити горизонт: доба / тиждень").performScrollTo().performClick()
        ui.waitUntil(5_000) { ui.onAllNodesWithText("Горизонт: 168 год; прогноз: 210,00 кВт·год").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Горизонт: 168 год; прогноз: 210,00 кВт·год").assertExists()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Горизонт: 168 год; прогноз: 210,00 кВт·год").performScrollTo().assertIsDisplayed()
        assertEquals(3,EnergyReadingStore(file).load().count { it.building == "Сценарій А" })
    }
}
