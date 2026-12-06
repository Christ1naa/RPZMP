package ua.kpi.energyforecast.rgr

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import java.io.File
import android.net.Uri
import androidx.room.Room
import kotlinx.coroutines.runBlocking
import ua.kpi.energyforecast.rgr.data.*

class AppScenarioTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String) {
        ui.waitForIdle()
        // PixelCopy provides a render fence after programmatic scrolling before the full display capture.
        ui.onRoot().captureToImage()
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        val dir=File(instrumentation.targetContext.getExternalFilesDir(null),"evidence").apply {mkdirs()}
        instrumentation.uiAutomation.takeScreenshot().let { bitmap -> File(dir,"$name.png").outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle() }
    }
    @Test fun createObjectReadingsForecastAnalyticsAndDocuments() {
        ui.waitUntil(15000){ui.onAllNodesWithText("Додати об’єкт").fetchSemanticsNodes().isNotEmpty()}
        capture("01-catalog")
        ui.onNodeWithText("Додати об’єкт").performClick()
        ui.onNodeWithText("Назва об’єкта").performTextInput("Навчальний корпус RGR")
        ui.onNodeWithText("Адреса").performTextInput("Київ, демонстраційний об’єкт")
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
        ui.runOnIdle {
            androidx.core.view.ViewCompat.getWindowInsetsController(ui.activity.window.decorView)
                ?.hide(androidx.core.view.WindowInsetsCompat.Type.ime())
        }
        capture("03-readings")
        ui.onNodeWithText("Назад").performClick()
        ui.onNodeWithText("Прогноз").performClick()
        ui.onNodeWithText("175,00 кВт·год").assertExists()
        capture("04-forecast")
        ui.onNodeWithText("Назад").performClick()
        ui.onNodeWithText("Аналітика").performClick()
        ui.onNodeWithText("Наступне значення / підказка").performScrollTo()
        capture("05-analytics")
        ui.onNodeWithText("Наступне значення / підказка").performScrollTo().performClick()
        ui.onNodeWithText("Підказка:",substring=true).assertExists()
        ui.onNodeWithText("Назад").performClick()
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val database=Room.databaseBuilder(context,EnergyDatabase::class.java,"energy-rgr.db").build()
        val objectId=runBlocking {database.dao().objectSnapshot().single {it.name=="Навчальний корпус RGR"}.id}
        database.close()
        val photo=File(context.cacheDir,"meter-cc0.jpg")
        InstrumentationRegistry.getInstrumentation().context.assets.open("electricity-meter-cc0.jpg").use {input -> photo.outputStream().use {input.copyTo(it)} }
        val store=AttachmentStore(File(context.filesDir,"attachments"),context.contentResolver)
        store.rename(store.import(objectId,Uri.fromFile(photo)),"Лічильник CC0.jpg")
        ui.onNodeWithText("Документи та звіт").performClick()
        ui.waitUntil(15000){ui.onAllNodesWithText("Переглянути Лічильник CC0.jpg").fetchSemanticsNodes().isNotEmpty()}
        capture("06-documents")
        ui.onNodeWithText("Переглянути Лічильник CC0.jpg").performScrollTo().performClick()
        ui.waitUntil(15000){ui.onAllNodesWithContentDescription("Перегляд документа або фото").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithContentDescription("Перегляд документа або фото").performScrollTo()
        ui.onNodeWithContentDescription("Перегляд документа або фото").assertIsDisplayed()
        capture("07-meter-photo")
        ui.onNodeWithText("Закрити перегляд").performScrollTo().performClick()
        ui.onNodeWithText("Сформувати PDF-звіт").performScrollTo().performClick()
        ui.waitUntil(15000){ui.onAllNodesWithText("PDF сформовано з 2 збережених записів.").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Переглянути PDF-звіт").performScrollTo().performClick()
        ui.waitUntil(15000){ui.onAllNodesWithContentDescription("Перегляд документа або фото").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithContentDescription("Перегляд документа або фото").performScrollTo()
        capture("08-pdf-preview")
    }
}
