package ua.kpi.energyforecast.pw06.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import ua.kpi.energyforecast.pw06.data.ReadingFormat
import ua.kpi.energyforecast.pw06.domain.ReadingSort

@Composable
fun ReadingsPanel(model: ReadingsViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(model::importFile)
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let { model.exportFile(it, ReadingFormat.CSV) }
    }
    val json = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { model.exportFile(it, ReadingFormat.JSON) }
    }
    Text("Історія споживання", style = MaterialTheme.typography.titleLarge)
    if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    state.notice?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
    if (!state.ready) {
        if (!state.busy) {
            Button(model::reload) { Text("Повторити читання") }
            if (state.canRecover) {
                Text("Виберіть резервний CSV або JSON. Пошкоджений файл буде збережено окремо.")
                OutlinedButton({ importer.launch(arrayOf("*/*")) }) { Text("Відновити з CSV або JSON") }
            }
        }
        return
    }

    ReadingForm(!state.busy, model::add)
    Text("JSON зберігається після кожного запису. Внутрішню CSV-копію можна зберегти та прочитати окремо.")
    OutlinedButton(model::saveInternalCsv, enabled = !state.busy && state.all.isNotEmpty()) { Text("Зберегти внутрішню CSV-копію") }
    OutlinedButton(model::loadInternalCsv, enabled = !state.busy) { Text("Прочитати внутрішню CSV-копію") }
    // Providers often classify CSV and JSON as generic text or binary. Contents are validated on import.
    Button({ importer.launch(arrayOf("*/*")) }, enabled = !state.busy) { Text("Імпортувати CSV або JSON") }
    HorizontalDivider()
    ReadingFilters(state, model::filter)
    val active = state.filter
    Text("Об’єкт: ${active.building ?: "усі"} · Період: ${active.from ?: "від початку"} — ${active.to ?: "до кінця"}")
    Text("Записів у вибірці: ${state.visible.size} з ${state.all.size}")
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ csv.launch("energy-readings.csv") }, enabled = !state.busy && state.visible.isNotEmpty()) {
            Text("Зберегти CSV")
        }
        OutlinedButton({ json.launch("energy-readings.json") }, enabled = !state.busy && state.visible.isNotEmpty()) {
            Text("Зберегти JSON")
        }
    }
    if (state.visible.isEmpty()) {
        Text(if (state.all.isEmpty()) "Додайте або імпортуйте перший показник." else "У вибраному періоді чи об’єкті немає записів.")
        return
    }

    Text("Добове споживання", style = MaterialTheme.typography.titleMedium)
    if (active.building == null) Text("Точки графіка підсумовують споживання всіх вибраних об’єктів за дату.")
    var mode by rememberSaveable { mutableIntStateOf(2) }
    OutlinedButton({ mode = (mode + 1) % 3 }) { Text("Вигляд: ${listOf("Лінія", "Стовпчики", "Комбінований")[mode]}") }
    ReadingPages(state.chart, 30, "Графік") { EnergyChart(it, mode, animated = true) }

    Text("Записи", style = MaterialTheme.typography.titleMedium)
    ReadingPages(state.visible, 15, "Таблиця") { page ->
        page.forEach { reading -> Text("${reading.date} · ${reading.building} · ${energy(reading.kwh)} кВт·год") }
    }
}

@Composable
private fun ReadingForm(enabled: Boolean, add: (String, String, String) -> Unit) {
    var building by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var kwh by rememberSaveable { mutableStateOf("") }
    Text("Новий добовий показник", style = MaterialTheme.typography.titleMedium)
    ReadingField(building, { building = it }, "Назва об’єкта", enabled, 100)
    ReadingField(date, { date = it }, "Дата (РРРР-ММ-ДД)", enabled, 10)
    ReadingField(kwh, { kwh = it }, "Споживання (кВт·год)", enabled, 32, KeyboardType.Decimal)
    Button({ add(building, date, kwh) }, enabled = enabled) { Text("Додати показник") }
}

@Composable
private fun ReadingFilters(state: ReadingsState, apply: (String?, String, String, ReadingSort) -> Unit) {
    val enabled = !state.busy && state.all.isNotEmpty()
    var building by rememberSaveable { mutableStateOf(state.filter.building.orEmpty()) }
    var from by rememberSaveable { mutableStateOf(state.filter.from?.toString().orEmpty()) }
    var to by rememberSaveable { mutableStateOf(state.filter.to?.toString().orEmpty()) }
    var sort by rememberSaveable { mutableStateOf(state.filter.sort) }
    val typed = building.trim()
    val exact = state.buildings.firstOrNull { it == typed }
    Text("Фільтр і сортування", style = MaterialTheme.typography.titleMedium)
    ReadingField(building, { building = it }, "Об’єкт (порожньо — усі)", enabled, 100)
    val suggestions = remember(state.buildings, typed) {
        state.buildings.asSequence().filter { it != typed && it.contains(typed, ignoreCase = true) }.take(5).toList()
    }
    if (suggestions.isNotEmpty()) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            suggestions.forEach { name ->
                SuggestionChip({ building = name }, { Text(name) }, enabled = enabled)
            }
        }
    }
    if (typed.isNotEmpty() && exact == null) Text("Оберіть об’єкт або введіть його точну назву.")
    ReadingField(from, { from = it }, "Від (РРРР-ММ-ДД)", enabled, 10)
    ReadingField(to, { to = it }, "До (РРРР-ММ-ДД)", enabled, 10)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReadingSort.entries.forEach { value ->
            FilterChip(sort == value, { sort = value }, { Text(value.label) }, enabled = enabled)
        }
    }
    Button({ apply(exact, from, to, sort) }, enabled = enabled && (typed.isEmpty() || exact != null)) {
        Text("Застосувати фільтр")
    }
}

@Composable
internal fun ReadingField(
    text: String, change: (String) -> Unit, label: String, enabled: Boolean, limit: Int,
    keyboard: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(text, { if (it.length <= limit) change(it) }, Modifier.fillMaxWidth(),
        enabled = enabled, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard))
}

@Composable
internal fun <T> ReadingPages(items: List<T>, size: Int, label: String, content: @Composable (List<T>) -> Unit) {
    if (items.isEmpty()) return
    var requestedPage by remember(items) { mutableIntStateOf(0) }
    val pages = (items.lastIndex / size) + 1
    val start = requestedPage * size
    if (pages > 1) {
        Text("$label · сторінка ${requestedPage + 1} з $pages")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ requestedPage-- }, enabled = requestedPage > 0) { Text("Назад") }
            OutlinedButton({ requestedPage++ }, enabled = requestedPage < pages - 1) { Text("Далі") }
        }
    }
    content(items.subList(start, minOf(start + size, items.size)))
}
