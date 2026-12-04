package ua.kpi.energyforecast.rgr

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import java.io.File

class AppScenarioTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String) {
        ui.waitForIdle()
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val dir=File(instrumentation.targetContext.getExternalFilesDir(null),"evidence").apply {mkdirs()}
        instrumentation.uiAutomation.takeScreenshot().let { bitmap -> File(dir,"$name.png").outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle() }
    }
    @Test fun createObjectReadingsForecastAnalyticsAndDocuments() {
        ui.waitUntil(15000){ui.onAllNodesWithText("Додати об’єкт").fetchSemanticsNodes().isNotEmpty()}
        capture("01-catalog")
        ui.onNodeWithText("Додати об’єкт").performClick()
        ui.onNodeWithText("Назва об’єкта").performTextInput("Навчальний корпус RGR")
        ui.onNodeWithText("Адреса",useUnmergedTree=true).performTextInput("Київ, демонстраційний об’єкт")
        ui.onNodeWithText("Зберегти об’єкт").performClick()
        ui.waitUntil(15000){ui.onAllNodesWithText("Відкрити Навчальний корпус RGR").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Закрити повідомлення").performClick()
        ui.onNodeWithText("Відкрити Навчальний корпус RGR").performScrollTo().performClick()
        capture("02-object")
        ui.onNodeWithText("Показники").performClick()
        ui.onNodeWithText("Дата РРРР-ММ-ДД").performTextReplacement("2026-11-01")
        ui.onNodeWithText("Споживання, кВт·год",substring=false).performTextInput("20")
        ui.onNodeWithText("Зберегти показник").performScrollTo().performClick()
        ui.waitUntil(10000){ui.onAllNodesWithText("Показник збережено.").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Закрити повідомлення").performClick()
        ui.onNodeWithText("Дата РРРР-ММ-ДД").performScrollTo().performTextReplacement("2026-11-02")
        ui.onNodeWithText("Споживання, кВт·год",substring=false).performTextReplacement("30")
        ui.onNodeWithText("Зберегти показник").performScrollTo().performClick()
        ui.waitUntil(10000){ui.onAllNodesWithText("Показник збережено.").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Закрити повідомлення").performClick()
        capture("03-readings")
        ui.onNodeWithText("Назад").performClick()
        ui.onNodeWithText("Прогноз").performClick()
        ui.onNodeWithText("175,00 кВт·год").assertExists()
        capture("04-forecast")
        ui.onNodeWithText("Назад").performClick()
        ui.onNodeWithText("Аналітика").performClick()
        capture("05-analytics")
        ui.onNodeWithText("Наступне значення / підказка").performScrollTo().performClick()
        ui.onNodeWithText("Підказка:",substring=true).assertExists()
        ui.onNodeWithText("Назад").performClick()
        ui.onNodeWithText("Документи та звіт").performClick()
        ui.onNodeWithText("Сформувати PDF-звіт").performScrollTo().performClick()
        ui.waitUntil(15000){ui.onAllNodesWithText("PDF сформовано з 2 збережених записів.").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Переглянути PDF-звіт").performScrollTo().performClick()
        ui.waitUntil(15000){ui.onAllNodesWithContentDescription("Перегляд документа або фото").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Перегляд",substring=false).performScrollTo()
        capture("06-pdf-preview")
    }
}
