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
import ua.kpi.energyforecast.pw06.data.ReadingFormat
import ua.kpi.energyforecast.pw06.data.ReadingFiles
import ua.kpi.energyforecast.pw06.ui.ReadingsPanel
import ua.kpi.energyforecast.pw06.ui.ReadingsViewModel

class ReadingsWorkflowDeviceTest {
    @get:Rule val ui = createComposeRule()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val app get() = instrumentation.targetContext.applicationContext as Application
    private val dir by lazy { Files.createTempDirectory(app.cacheDir.toPath(), "history-test-").toFile() }

    @After fun clean() { dir.deleteRecursively() }

    @Test fun csvJsonExportAndInternalSnapshotRoundTripThroughTheResolver() = runBlocking {
        val store = EnergyReadingStore(File(dir, "roundtrip.json"))
        val model = onMain { ReadingsViewModel(app, store) }
        withTimeout(5_000) { model.state.first { it.ready && !it.busy } }
        onMain { model.add("Корпус А", "2026-11-20", "12,5") }
        val saved = withTimeout(5_000) { model.state.first { !it.busy && it.all.size == 1 } }
        for (format in ReadingFormat.entries) {
            val output = File(dir, "export.${format.name.lowercase()}")
            onMain { model.exportFile(Uri.fromFile(output), format) }
            withTimeout(5_000) { model.state.first { !it.busy } }
            assertEquals(saved.all, output.inputStream().use(ReadingFiles::read))
            onMain { model.importFile(Uri.fromFile(output)) }
            withTimeout(5_000) { model.state.first { !it.busy } }
            assertEquals(saved.all, model.state.value.all)
        }
        onMain { model.saveInternalCsv() }
        withTimeout(5_000) { model.state.first { !it.busy } }
        onMain { model.loadInternalCsv() }
        withTimeout(5_000) { model.state.first { !it.busy } }
        assertNull(model.state.value.error)
        assertEquals(saved.all, EnergyReadingStore(File(dir, "roundtrip.json")).load())
    }

    @Test fun damagedHistoryRejectsInvalidRecoveryAndPreservesOriginalBytesOnSuccess() = runBlocking {
        val file = File(dir, "damaged.json")
        val broken = byteArrayOf(123, 0, 0xff.toByte())
        file.writeBytes(broken)
        val model = onMain { ReadingsViewModel(app, EnergyReadingStore(file)) }
        withTimeout(5_000) { model.state.first { !it.busy && it.canRecover } }
        val invalid = File(dir, "bad.csv").apply { writeText("invalid") }
        onMain { model.importFile(Uri.fromFile(invalid)) }
        withTimeout(5_000) { model.state.first { !it.busy } }
        assertArrayEquals(broken, file.readBytes())
        val valid = File(dir, "good.csv").apply { writeText("building,date,kwh\nА,2026-11-20,15") }
        onMain { model.importFile(Uri.fromFile(valid)) }
        val restored = withTimeout(5_000) { model.state.first { !it.busy && it.ready } }
        assertEquals(15.0, restored.all.single().kwh, 0.0)
        val backup = dir.listFiles()!!.single { it.name.startsWith("energy-readings-corrupt-") }
        assertArrayEquals(broken, backup.readBytes())
    }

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
        ui.onNodeWithText("Наступне значення / підказка").performScrollTo().performClick()
        ui.onNodeWithText("Підказка: 2026-11-20 — 12,50 кВт·год").assertExists()
        onMain { viewModel.add("Інший корпус","2026-11-21","30") }
        runBlocking { withTimeout(5_000) { viewModel.state.first { !it.busy && it.all.size == 2 } } }
        field("Об’єкт (порожньо — усі)").performTextReplacement("Тестовий корпус")
        field("Від (РРРР-ММ-ДД)").performTextReplacement("2026-11-20")
        field("До (РРРР-ММ-ДД)").performTextReplacement("2026-11-20")
        ui.onNodeWithText("Застосувати фільтр").performScrollTo().performClick()
        runBlocking { withTimeout(5_000) { viewModel.state.first { !it.busy && it.filter.building == "Тестовий корпус" } } }
        ui.onNodeWithText("Записів у вибірці: 1 з 2").performScrollTo().assertIsDisplayed()
    }

    private fun field(label: String) =
        ui.onNode(hasSetTextAction() and hasText(label)).performScrollTo()

    private fun <T : Any> onMain(create: () -> T): T {
        lateinit var result: T
        instrumentation.runOnMainSync { result = create() }
        return result
    }
}
