package ua.kpi.energyforecast.pw06

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Rule
import org.junit.Test
import ua.kpi.energyforecast.pw06.data.EnergyReadingStore
import ua.kpi.energyforecast.pw06.domain.EnergyReading
import ua.kpi.energyforecast.pw06.ui.*

/** Isolated 31-day fixture exercises generation and direct preview, with no user-file mutation. */
class ReportWorkflowDeviceTest {
    @get:Rule val ui = createComposeRule()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val app get() = instrumentation.targetContext.applicationContext as Application
    private val dir by lazy { Files.createTempDirectory(app.cacheDir.toPath(), "report-ui-").toFile() }

    @After fun clean() { dir.deleteRecursively() }

    @Test fun generateAndOpenAllThreePagesInsideTheApplication() {
        val store = EnergyReadingStore(File(dir, "history.json"))
        val start = LocalDate.of(2026, 11, 1)
        store.save((0L..30L).map { EnergyReading("Тестовий корпус", start.plusDays(it), 10.0 + it) })
        val readings = onMain { ReadingsViewModel(app, store) }
        val report = onMain { EnergyReportViewModel(app, File(dir, "report.pdf")) }
        runBlocking {
            withTimeout(5_000) { readings.state.first { it.ready && !it.busy } }
            withTimeout(5_000) { report.state.first { !it.busy } }
        }
        ui.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) { EnergyReportPanel(readings, report) }
            }
        }
        ui.onNode(hasSetTextAction() and hasText("Об’єкт споживання"))
            .performScrollTo().performTextReplacement("Тестовий корпус")
        ui.onNodeWithText("Сформувати PDF").performScrollTo().performClick()
        runBlocking { withTimeout(10_000) { report.state.first { it.ready && !it.busy } } }
        File(dir,"report.pdf").copyTo(File(app.filesDir,"stage3-generated-report.pdf"),overwrite=true)
        ui.onNodeWithText("Відкрити останній PDF").performScrollTo().performClick()
        for (page in 1..3) {
            ui.waitUntil(5_000) {
                ui.onAllNodesWithText("Сторінка $page з 3").fetchSemanticsNodes().isNotEmpty()
            }
            ui.waitForIdle()
            val bitmap=instrumentation.uiAutomation.takeScreenshot()
            try {
                File(app.filesDir,"stage3-report-page-$page.png").outputStream().use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)
                }
            } finally { bitmap.recycle() }
            if (page < 3) ui.onNodeWithText("Далі").performClick()
        }
        ui.onNodeWithText("Закрити").performClick()
    }

    private fun <T : Any> onMain(create: () -> T): T {
        lateinit var result: T
        instrumentation.runOnMainSync { result = create() }
        return result
    }
}
