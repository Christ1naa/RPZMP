package ua.kpi.energyforecast.pw06.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ua.kpi.energyforecast.pw06.data.EnergyReadingStore
import ua.kpi.energyforecast.pw06.data.ReadingFiles
import ua.kpi.energyforecast.pw06.data.ReadingFormat
import ua.kpi.energyforecast.pw06.domain.*

data class ReadingsState(
    val all: List<EnergyReading> = emptyList(),
    val visible: List<EnergyReading> = emptyList(),
    val chart: List<ChartPoint> = emptyList(),
    val buildings: List<String> = emptyList(),
    val filter: ReadingFilter = ReadingFilter(),
    val ready: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val canRecover: Boolean = false
)

class ReadingsViewModel internal constructor(app: Application, private val store: EnergyReadingStore) : AndroidViewModel(app) {
    constructor(app: Application) : this(app, EnergyReadingStore(File(app.filesDir, "energy-readings-v1.json")))
    private val resolver = app.contentResolver
    private val mutable = MutableStateFlow(ReadingsState())
    val state = mutable.asStateFlow()

    init { reload() }

    fun reload() = perform("Не вдалося прочитати локальну історію.", requiresReady = false) { previous ->
        try {
            val all = withContext(Dispatchers.IO) { store.load() }
            project(previous, all = all).copy(ready = true, canRecover = false)
        } catch (_: IllegalArgumentException) {
            previous.copy(ready = false, canRecover = true, error = "Локальна історія пошкоджена.")
        }
    }

    fun add(building: String, date: String, kwh: String) = perform("Не вдалося зберегти показник.") { previous ->
        val value = kwh.trim().replace(',', '.').toDoubleOrNull()
        require(value != null) { "Введіть числове споживання у кВт·год." }
        val entry = EnergyReading(building.trim(), readingDate(date.trim()), if (value == 0.0) 0.0 else value)
        require(previous.all.none { it.key == entry.key }) { "Для цього об’єкта й дати вже є показник." }
        require(previous.all.size < ReadingFiles.MAX_READINGS) { "Досягнуто ліміту записів." }
        val updated = previous.all + entry
        withContext(Dispatchers.IO) { store.save(updated) }
        project(previous, all = updated).copy(notice = "Показник збережено.")
    }

    fun filter(building: String?, from: String, to: String, sort: ReadingSort) =
        perform("Не вдалося застосувати фільтр.") { previous ->
            val filter = ReadingFilter(
                building,
                from.trim().takeIf(String::isNotEmpty)?.let(::readingDate),
                to.trim().takeIf(String::isNotEmpty)?.let(::readingDate),
                sort
            )
            project(previous, filter = filter)
        }

    fun importFile(uri: Uri) = perform("Не вдалося прочитати або зберегти імпортований файл.", requiresReady = false) { previous ->
        if (!previous.ready) {
            if (!previous.canRecover) return@perform previous
            val recovered = withContext(Dispatchers.IO) {
                val input = resolver.openInputStream(uri) ?: throw IOException("Файл недоступний.")
                input.use(store::recover)
            }
            return@perform project(previous, all = recovered, filter = ReadingFilter()).copy(
                ready = true, canRecover = false, notice = "Історію відновлено. Пошкоджений файл збережено окремо."
            )
        }
        val updated = withContext(Dispatchers.IO) {
            val input = resolver.openInputStream(uri) ?: throw IOException("Файл недоступний.")
            val incoming = input.use(ReadingFiles::read)
            val merged = ReadingFiles.merge(previous.all, incoming)
            if (merged.size != previous.all.size) store.save(merged)
            merged
        }
        project(previous, all = updated).copy(notice = "Додано записів: ${updated.size - previous.all.size}.")
    }

    fun exportFile(uri: Uri, format: ReadingFormat) = perform("Не вдалося записати файл.") { previous ->
        withContext(Dispatchers.IO) {
            val output = resolver.openOutputStream(uri, "wt") ?: throw IOException("Файл недоступний.")
            output.bufferedWriter(Charsets.UTF_8).use { it.write(ReadingFiles.encode(previous.visible, format)) }
        }
        previous.copy(notice = "Експортовано записів у ${format.name}: ${previous.visible.size}.")
    }

    fun saveInternalCsv() = perform("Не вдалося зберегти внутрішню CSV-копію.") { previous ->
        withContext(Dispatchers.IO) { store.saveCsvSnapshot(previous.all) }
        previous.copy(notice = "CSV-копію всіх показників збережено у внутрішньому сховищі.")
    }

    fun loadInternalCsv() = perform("Не вдалося прочитати внутрішню CSV-копію.") { previous ->
        val merged = withContext(Dispatchers.IO) {
            ReadingFiles.merge(previous.all, store.loadCsvSnapshot()).also { store.save(it) }
        }
        project(previous, all = merged).copy(notice = "Внутрішню CSV-копію перевірено й об’єднано без дублікатів.")
    }

    private suspend fun project(
        previous: ReadingsState,
        all: List<EnergyReading> = previous.all,
        filter: ReadingFilter = previous.filter
    ): ReadingsState = withContext(Dispatchers.Default) {
        val visible = filter.select(all)
        previous.copy(all = all, filter = filter, visible = visible, chart = dailyChart(visible),
            buildings = all.map { it.building }.distinct().sorted())
    }

    private fun perform(
        failure: String,
        requiresReady: Boolean = true,
        action: suspend (ReadingsState) -> ReadingsState
    ) {
        val current = mutable.value
        if (current.busy || (requiresReady && !current.ready)) return
        val previous = current.copy(error = null, notice = null)
        mutable.value = previous.copy(busy = true)
        viewModelScope.launch {
            mutable.value = try {
                action(previous).copy(busy = false)
            } catch (e: IllegalArgumentException) {
                previous.copy(error = e.message ?: failure)
            } catch (_: IOException) {
                previous.copy(error = failure)
            } catch (_: SecurityException) {
                previous.copy(error = "Немає доступу до файлу.")
            }
        }
    }
}
