package ua.kpi.energyforecast.pw06

import android.app.Application
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import ua.kpi.energyforecast.pw06.data.EnergyReadingStore
import ua.kpi.energyforecast.pw06.ui.ReadingsPanel
import ua.kpi.energyforecast.pw06.ui.ReadingsViewModel

class ReadingsWorkflowDeviceTest {
    @get:Rule val ui = createComposeRule()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val app get() = instrumentation.targetContext.applicationContext as Application
    private val dir by lazy { Files.createTempDirectory(app.cacheDir.toPath(), "history-test-").toFile() }

    @After fun clean() { dir.deleteRecursively() }

    @Test fun rejectedImportPreservesThePreviousSnapshotAndTheSavedFile() = runBlocking {
        val store = EnergyReadingStore(File(dir, "readings.json"))
        val viewModel = onMain { ReadingsViewModel(app, store) }
        withTimeout(5_000) { viewModel.state.first { it.ready && !it.busy } }
        val good = File(dir, "readings.csv").apply { writeText("building,date,kwh\nА,2026-11-20,15") }
        onMain { viewModel.importFile(Uri.fromFile(good)) }
        val saved = withTimeout(5_000) { viewModel.state.first { !it.busy && it.visible.size == 1 } }
        assertEquals(15.0, saved.chart.single().kwh, 0.0)

        val conflict = File(dir, "conflict.csv").apply {
            writeText("building,date,kwh\nА,2026-11-21,16\nА,2026-11-20,99")
        }
        onMain { viewModel.importFile(Uri.fromFile(conflict)) }
        val rejected = withTimeout(5_000) { viewModel.state.first { !it.busy && it.error != null } }
        assertEquals(saved.all, rejected.all)
        assertEquals(saved.all, store.load())
    }

    @Test fun composeAddsReadingAndShowsItInTheResultList() {
        val store = EnergyReadingStore(File(dir, "ui-readings.json"))
        val viewModel = onMain { ReadingsViewModel(app, store) }
        runBlocking { withTimeout(5_000) { viewModel.state.first { it.ready && !it.busy } } }
        ui.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) { ReadingsPanel(viewModel) }
            }
        }
        field("Назва об’єкта").performTextReplacement("Тестовий корпус")
        field("Дата (РРРР-ММ-ДД)").performTextReplacement("2026-11-20")
        field("Споживання (кВт·год)").performTextReplacement("12,5")
        ui.onNodeWithText("Додати показник").performScrollTo().performClick()
        runBlocking { withTimeout(5_000) { viewModel.state.first { !it.busy && it.all.size == 1 } } }
        ui.onNodeWithText("Записів у вибірці: 1 з 1").performScrollTo().assertIsDisplayed()
        assertEquals(12.5, store.load().single().kwh, 0.0)
    }

    private fun field(label: String) =
        ui.onNode(hasSetTextAction() and hasText(label)).performScrollTo()

    private fun <T : Any> onMain(create: () -> T): T {
        lateinit var result: T
        instrumentation.runOnMainSync { result = create() }
        return result
    }
}
