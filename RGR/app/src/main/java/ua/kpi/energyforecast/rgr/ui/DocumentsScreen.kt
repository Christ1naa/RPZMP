package ua.kpi.energyforecast.rgr.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.energyforecast.rgr.domain.*
import ua.kpi.energyforecast.rgr.data.*

@Composable
fun DocumentsScreen(obj:EnergyObject,rows:List<EnergyReading>,vm:EnergyViewModel) {
    val model:DocumentsViewModel=viewModel(key="documents-${obj.id}")
    val state by model.state.collectAsStateWithLifecycle()
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    var from by rememberSaveable { mutableStateOf("") }
    var to by rememberSaveable { mutableStateOf("") }
    var renaming by remember { mutableStateOf<Attachment?>(null) }
    var newName by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Attachment?>(null) }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if(uri!=null) model.attach(obj.id,uri) }
    val saver=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if(uri!=null) state.items.find { it.id==pending }?.let { model.export(it,uri) }
        pending=null
    }
    val pdfSaver=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri -> if(uri!=null) model.exportReport(uri) }
    Page {
        Text("Документи · ${obj.name}",style=MaterialTheme.typography.headlineSmall)
        Text("Фотографії лічильників, обладнання або будівлі; супровідні PDF/DOCX. Файли копіюються у приватне сховище цього об’єкта.")
        if(state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.message?.let { Text(it,color=MaterialTheme.colorScheme.primary) }
        if(state.unreadable>0) Text("Недоступні вкладення: ${state.unreadable}. Оригінали у сховищі не змінено.")
        Button({picker.launch(arrayOf("image/jpeg","image/png","image/webp","application/pdf","application/vnd.openxmlformats-officedocument.wordprocessingml.document"))},enabled=!state.busy){Text("Додати фото або документ")}
        Text("JPEG/PNG/WebP/PDF/DOCX · до 20 МіБ · до 200 вкладень")
        val visible=state.items.filter { it.building==obj.id }.sortedByDescending { it.addedAt }
        if(visible.isEmpty()) Text("Супровідних матеріалів ще немає.")
        visible.forEach { attachment ->
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                Text(attachment.name,style=MaterialTheme.typography.titleMedium)
                Text("${attachment.kind.label} · ${attachment.size} байт")
                TextButton({opened=attachment.id;page=0;model.preview(attachment,0)},enabled=!state.busy){Text("Переглянути ${attachment.name}")}
                TextButton({pending=attachment.id;saver.launch(attachment.name)},enabled=!state.busy){Text("Зберегти файл")}
                TextButton({renaming=attachment;newName=attachment.name},enabled=!state.busy){Text("Перейменувати")}
                TextButton({deleting=attachment},enabled=!state.busy){Text("Видалити вкладення")}
            } }
        }
        HorizontalDivider()
        Text("Аналітичний PDF",style=MaterialTheme.typography.titleLarge)
        DateFilter(from,to,{from=it},{to=it})
        Text("Таблиці, графік, сума, середнє та пік з поточної історії Room. Після зміни показників сформуйте звіт повторно.")
        Button({model.report(obj,rows.toList(),from,to)},enabled=!state.busy && rows.isNotEmpty()){Text("Сформувати PDF-звіт")}
        if(state.report!=null) {
            OutlinedButton({opened="report";page=0;model.previewReport(0)},enabled=!state.busy){Text("Переглянути PDF-звіт")}
            OutlinedButton({pdfSaver.launch("EnergyForecast-report.pdf")},enabled=!state.busy){Text("Зберегти PDF-звіт")}
        }
        state.preview?.let { preview ->
            HorizontalDivider()
            Text("Перегляд",style=MaterialTheme.typography.titleLarge)
            when(preview) {
                is AttachmentPreview.Image -> {
                    Image(preview.bitmap.asImageBitmap(),contentDescription="Перегляд документа або фото",modifier=Modifier.fillMaxWidth().heightIn(max=600.dp))
                    preview.pageCount?.let { count ->
                        Text("Сторінка ${page+1} із $count")
                        Row {
                            TextButton({ page--; if(opened=="report") model.previewReport(page) else visible.find { it.id==opened }?.let { model.preview(it,page) } },enabled=page>0 && !state.busy){Text("Попередня")}
                            TextButton({ page++; if(opened=="report") model.previewReport(page) else visible.find { it.id==opened }?.let { model.preview(it,page) } },enabled=page<count-1 && !state.busy){Text("Наступна")}
                        }
                    }
                }
                is AttachmentPreview.Text -> { Text(preview.value.ifBlank { "Документ не містить тексту." }); if(preview.shortened) Text("Текст скорочено до 24 000 символів. Повний DOCX можна зберегти.") }
            }
            TextButton(model::closePreview){Text("Закрити перегляд")}
        }
    }
    renaming?.let { attachment -> AlertDialog(onDismissRequest={renaming=null},title={Text("Назва вкладення")},text={OutlinedTextField(newName,{newName=it},label={Text("Нова назва")})},confirmButton={TextButton({model.rename(attachment,newName);renaming=null}){Text("Зберегти")}},dismissButton={TextButton({renaming=null}){Text("Скасувати")}}) }
    deleting?.let { attachment -> AlertDialog(onDismissRequest={deleting=null},title={Text("Видалити вкладення?")},text={Text(attachment.name)},confirmButton={TextButton({model.delete(attachment);deleting=null}){Text("Видалити")}},dismissButton={TextButton({deleting=null}){Text("Скасувати")}}) }
}
