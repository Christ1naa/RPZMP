package ua.kpi.energyforecast.pw06.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import ua.kpi.energyforecast.pw06.data.Attachment
import ua.kpi.energyforecast.pw06.data.AttachmentKind
import ua.kpi.energyforecast.pw06.data.AttachmentListing
import ua.kpi.energyforecast.pw06.data.AttachmentPreview
import ua.kpi.energyforecast.pw06.data.AttachmentStore

data class AttachmentsState(
    val items: List<Attachment> = emptyList(), val busy: Boolean = false, val error: String? = null,
    val unreadable: Int = 0
)

class AttachmentsViewModel(app: Application) : AndroidViewModel(app) {
    private val store = AttachmentStore(File(app.filesDir, "attachments"), app.contentResolver)
    private val mutable = MutableStateFlow(AttachmentsState())
    val state = mutable.asStateFlow()

    init { reload() }

    fun reload() = change("Не вдалося прочитати вкладення.") { store.scan() }

    fun attach(building: String, uri: Uri) = change("Не вдалося відкрити або зберегти вкладення.") {
        store.import(building, uri)
        store.scan()
    }

    fun rename(attachment: Attachment, name: String) = change("Не вдалося перейменувати файл.") {
        store.rename(attachment, name)
        store.scan()
    }

    suspend fun thumbnail(attachment: Attachment): Bitmap? = withContext(Dispatchers.IO) {
        try { store.thumbnail(attachment) } catch (_: IOException) { null } catch (_: IllegalArgumentException) { null }
        catch (_: SecurityException) { null }
    }

    suspend fun preview(attachment: Attachment, page: Int): AttachmentPreview =
        withContext(Dispatchers.IO) { store.preview(attachment, page) }

    private fun change(failure: String, operation: () -> AttachmentListing) {
        val previous = mutable.value
        if (previous.busy) return
        mutable.value = previous.copy(busy = true, error = null)
        viewModelScope.launch {
            mutable.value = try {
                val listing = withContext(Dispatchers.IO) { operation() }
                AttachmentsState(items = listing.items, unreadable = listing.unreadable)
            } catch (e: IllegalArgumentException) {
                previous.copy(error = e.message ?: failure)
            } catch (e: IOException) {
                previous.copy(error = errorForStorage(e, failure))
            } catch (_: SecurityException) {
                previous.copy(error = "Немає доступу до вибраного файлу.")
            } catch (_: JSONException) {
                previous.copy(error = failure)
            }
        }
    }
}

private fun errorForStorage(error: IOException, fallback: String): String =
    error.message?.takeIf { it.startsWith("PDF ") || it.startsWith("DOCX ") } ?: fallback

@Composable
fun AttachmentsPanel(readings: ReadingsViewModel, model: AttachmentsViewModel) {
    val history by readings.state.collectAsStateWithLifecycle()
    val state by model.state.collectAsStateWithLifecycle()
    var building by rememberSaveable { mutableStateOf("") }
    var pickFor by rememberSaveable { mutableStateOf<String?>(null) }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var filter by rememberSaveable { mutableStateOf<AttachmentKind?>(null) }
    var sortByType by rememberSaveable { mutableStateOf(false) }
    val selected = building.trim().takeIf { it in history.buildings }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = pickFor
        pickFor = null
        if (uri != null && target != null) model.attach(target, uri)
    }
    Text("Вкладення об’єкта", style = MaterialTheme.typography.titleLarge)
    BuildingField(history, building, { building = it }, !state.busy)
    Button({
        pickFor = selected
        importer.launch(arrayOf("*/*"))
    }, enabled = selected != null && !state.busy) { Text("Додати фото або документ") }
    Text("JPEG, PNG, WebP, PDF або DOCX · до 20 МіБ")
    if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (state.unreadable > 0) {
        Text("Не вдалося прочитати вкладення: ${state.unreadable}. Їхні файли залишилися у сховищі.")
    }
    state.error?.let {
        Text(it, color = MaterialTheme.colorScheme.error)
        OutlinedButton(model::reload) { Text("Оновити список") }
    }
    if (selected == null) return

    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(filter == null, { filter = null }, { Text("Усі") })
        AttachmentKind.entries.forEach { kind ->
            FilterChip(filter == kind, { filter = kind }, { Text(kind.label) })
        }
    }
    OutlinedButton({ sortByType = !sortByType }) { Text(if (sortByType) "Сортування: за типом" else "Сортування: найновіші") }
    val visible = remember(state.items, selected, sortByType, filter) {
        val latest = compareByDescending<Attachment> { it.addedAt }.thenBy { it.name }
        val ordering = if (sortByType) compareBy<Attachment> { it.kind.ordinal }.then(latest) else latest
        state.items.filter { it.building == selected && (filter == null || it.kind == filter) }.sortedWith(ordering)
    }
    if (visible.isEmpty() && !state.busy) Text("Немає вкладень за цим фільтром.")
    ReadingPages(visible, 8, "Вкладення") { page ->
        for (item in page) key(item.id) {
            AttachmentCard(item, model, !state.busy, { opened = item.id }, { renaming = item.id })
        }
    }
    state.items.firstOrNull { it.id == opened }?.let { item ->
        key(item.id) { FilePreviewDialog(item.name, item.id, { model.preview(item, it) }) { opened = null } }
    }
    state.items.firstOrNull { it.id == renaming }?.let { item ->
        key(item.id) {
            var name by rememberSaveable { mutableStateOf(item.name) }
            AlertDialog(onDismissRequest = { renaming = null }, title = { Text("Перейменувати вкладення") },
                text = { ReadingField(name, { name = it }, "Назва", !state.busy, 120) },
                confirmButton = {
                    TextButton({ model.rename(item, name); renaming = null },
                        enabled = !state.busy && name.trim().isNotEmpty()) { Text("Зберегти") }
                },
                dismissButton = { TextButton({ renaming = null }) { Text("Скасувати") } })
        }
    }
}

private val attachmentDate = DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm")

@Composable
private fun AttachmentCard(
    item: Attachment, model: AttachmentsViewModel, enabled: Boolean, open: () -> Unit, rename: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (item.kind == AttachmentKind.PHOTO) {
                val thumb by produceState<Bitmap?>(null, item.id) { value = model.thumbnail(item) }
                thumb?.let { Image(it.asImageBitmap(), "Мініатюра: ${item.name}", Modifier.height(100.dp)) }
            }
            Text(item.name, style = MaterialTheme.typography.titleMedium)
            val date = Instant.ofEpochMilli(item.addedAt).atZone(ZoneId.systemDefault()).format(attachmentDate)
            Text("${item.kind.label} · $date · ${(item.size + 1023) / 1024} КіБ")
            TextButton(open) { Text("Переглянути") }
            TextButton(rename, enabled = enabled) { Text("Перейменувати") }
        }
    }
}

@Composable
internal fun FilePreviewDialog(
    title: String, identity: String, load: suspend (Int) -> AttachmentPreview, close: () -> Unit
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val preview by produceState<Result<AttachmentPreview>?>(null, identity, page) {
        value = null
        value = try {
            Result.success(load(page))
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: SecurityException) {
            Result.failure(e)
        }
    }
    AlertDialog(onDismissRequest = close, title = { Text(title) }, text = {
        Column(Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState())) {
            val result = preview
            when (val shown = result?.getOrNull()) {
                null -> if (result == null) LinearProgressIndicator() else Text("Не вдалося відкрити вкладення.")
                is AttachmentPreview.Image -> {
                    Image(shown.bitmap.asImageBitmap(), "Перегляд: $title", Modifier.fillMaxWidth())
                    shown.pageCount?.let { count ->
                        Text("Сторінка ${page + 1} з $count")
                        Row {
                            TextButton({ page-- }, enabled = page > 0) { Text("Назад") }
                            TextButton({ page++ }, enabled = page + 1 < count) { Text("Далі") }
                        }
                    }
                }
                is AttachmentPreview.Text -> {
                    Text("Текстовий перегляд DOCX")
                    Text(shown.value.ifBlank { "У документі немає тексту для перегляду." })
                    if (shown.shortened) Text("Показано лише початок документа.")
                }
            }
        }
    }, confirmButton = { TextButton(close) { Text("Закрити") } })
}

@Composable
internal fun BuildingField(history: ReadingsState, building: String, change: (String) -> Unit, enabled: Boolean) {
    if (!history.ready) {
        Text(history.error ?: "Завантаження об’єктів…")
        return
    }
    if (history.buildings.isEmpty()) {
        Text("Спочатку додайте або імпортуйте показник на екрані «Історія та файли».")
        return
    }
    ReadingField(building, change, "Об’єкт споживання", enabled, 100)
    val suggestions = remember(history.buildings, building) {
        history.buildings.asSequence().filter { it.contains(building.trim(), ignoreCase = true) }.take(5).toList()
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        suggestions.forEach { name -> SuggestionChip({ change(name) }, { Text(name) }, enabled = enabled) }
    }
    if (building.isNotBlank() && building.trim() !in history.buildings) Text("Оберіть об’єкт або введіть його точну назву.")
}
