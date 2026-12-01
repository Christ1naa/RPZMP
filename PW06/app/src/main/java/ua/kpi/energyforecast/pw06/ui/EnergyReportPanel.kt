package ua.kpi.energyforecast.pw06.ui

import android.app.Application
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ua.kpi.energyforecast.pw06.data.EnergyPdf
import ua.kpi.energyforecast.pw06.data.renderPdfPage
import ua.kpi.energyforecast.pw06.domain.EnergyReading
import ua.kpi.energyforecast.pw06.domain.EnergyReport
import ua.kpi.energyforecast.pw06.domain.readingDate

data class EnergyReportState(val ready: Boolean = false, val busy: Boolean = false, val message: String? = null, val error: String? = null)

class EnergyReportViewModel internal constructor(app: Application, private val file: File) : AndroidViewModel(app) {
    constructor(app: Application) : this(app, File(app.filesDir, "energy-report.pdf"))
    private val resolver = app.contentResolver
    private val mutable = MutableStateFlow(EnergyReportState())
    val state = mutable.asStateFlow()

    init {
        execute("Не вдалося перевірити збережений звіт.") {
            EnergyReportState(ready = file.isFile)
        }
    }

    fun generate(
        readings: List<EnergyReading>, building: String, from: String, to: String, author: String, comment: String
    ) = execute("Не вдалося сформувати PDF.") {
        val report = EnergyReport(building, readingDate(from.trim()), readingDate(to.trim()), author, comment, readings)
        EnergyPdf().write(report, file)
        EnergyReportState(ready = true, message = "PDF сформовано. Сторінок: ${1 + report.tablePages.size}.")
    }

    fun export(uri: Uri) = execute("Не вдалося зберегти копію PDF.") {
        file.inputStream().use { input ->
            val destination = resolver.openOutputStream(uri, "wt") ?: throw IOException("Файл недоступний.")
            destination.use { output -> input.copyTo(output) }
        }
        EnergyReportState(ready = true, message = "Копію PDF збережено.")
    }

    suspend fun preview(page: Int) = withContext(Dispatchers.IO) { renderPdfPage(file, page) }

    private fun execute(failure: String, operation: () -> EnergyReportState) {
        val previous = mutable.value
        if (previous.busy) return
        mutable.value = previous.copy(busy = true, message = null, error = null)
        viewModelScope.launch {
            mutable.value = try {
                withContext(Dispatchers.IO) { operation() }
            } catch (e: IllegalArgumentException) {
                previous.copy(message = null, error = e.message ?: failure)
            } catch (_: IOException) {
                previous.copy(message = null, error = failure)
            } catch (_: SecurityException) {
                previous.copy(message = null, error = "Немає доступу до файлу.")
            }
        }
    }
}

@Composable
fun EnergyReportPanel(readings: ReadingsViewModel, model: EnergyReportViewModel) {
    val history by readings.state.collectAsStateWithLifecycle()
    val report by model.state.collectAsStateWithLifecycle()
    var preview by rememberSaveable { mutableStateOf(false) }
    var building by rememberSaveable { mutableStateOf("") }
    var dateBuilding by rememberSaveable { mutableStateOf<String?>(null) }
    var from by rememberSaveable { mutableStateOf("") }
    var to by rememberSaveable { mutableStateOf("") }
    var author by rememberSaveable { mutableStateOf("") }
    var comment by rememberSaveable { mutableStateOf("") }
    val selected = building.trim().takeIf { it in history.buildings }
    LaunchedEffect(selected, history.all) {
        if (selected != null && selected != dateBuilding) {
            val dates = history.all.filter { it.building == selected }.map { it.date }
            from = dates.minOrNull()?.toString().orEmpty()
            to = dates.maxOrNull()?.toString().orEmpty()
            dateBuilding = selected
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let(model::export)
    }
    Text("PDF-звіт зі споживання", style = MaterialTheme.typography.titleLarge)
    BuildingField(history, building, { building = it }, !report.busy)
    if (selected != null) {
        ReadingField(from, { from = it }, "Від (РРРР-ММ-ДД)", !report.busy, 10)
        ReadingField(to, { to = it }, "До (РРРР-ММ-ДД)", !report.busy, 10)
        ReadingField(author, { author = it }, "Автор (необов’язково)", !report.busy, 80)
        OutlinedTextField(comment, { if (it.length <= 400) comment = it }, Modifier.fillMaxWidth(),
            enabled = !report.busy, label = { Text("Примітка до звіту") }, minLines = 2, maxLines = 5)
        Button({ model.generate(history.all, selected, from, to, author, comment) },
            enabled = !report.busy && from.isNotBlank() && to.isNotBlank()) { Text("Сформувати PDF") }
    }
    if (report.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    report.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    report.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
    if (report.ready) OutlinedButton({ export.launch("energy-report.pdf") }, enabled = !report.busy) {
        Text("Зберегти копію останнього PDF")
    }
    if (report.ready) OutlinedButton({ preview = true }, enabled = !report.busy) { Text("Відкрити останній PDF") }
    if (preview) FilePreviewDialog("Останній PDF-звіт", "generated-report", model::preview) { preview = false }
}
