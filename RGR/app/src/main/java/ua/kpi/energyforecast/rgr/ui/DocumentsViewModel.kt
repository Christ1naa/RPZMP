package ua.kpi.energyforecast.rgr.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import ua.kpi.energyforecast.rgr.data.*
import ua.kpi.energyforecast.rgr.domain.*
import java.io.File

data class DocumentsState(val items: List<Attachment> = emptyList(), val busy:Boolean=false,
    val message:String?=null, val preview:AttachmentPreview?=null, val report:File?=null, val unreadable:Int=0)
class DocumentsViewModel(app:Application):AndroidViewModel(app) {
    private val store=AttachmentStore(File(app.filesDir,"attachments"),app.contentResolver)
    private val resolver=app.contentResolver
    private val mutable=MutableStateFlow(DocumentsState())
    val state=mutable.asStateFlow()
    init { reload() }
    fun reload()=operation { refresh() }
    private fun refresh() {
        val result=store.scan()
        mutable.update { it.copy(items=result.items, unreadable=result.unreadable) }
    }
    fun attach(id:String,uri:Uri)=operation { store.import(id,uri); refresh() }
    fun delete(value:Attachment)=operation { store.delete(value); refresh(); mutable.update { it.copy(preview=null) } }
    fun rename(value:Attachment,name:String)=operation { store.rename(value,name); refresh() }
    fun preview(value:Attachment,page:Int)=operation { val result=store.preview(value,page); mutable.update { it.copy(preview=result) } }
    fun closePreview() { mutable.update { it.copy(preview=null) } }
    fun export(value:Attachment,uri:Uri)=operation {
        requireNotNull(resolver.openOutputStream(uri,"wt")).use { store.export(value,it) }
        mutable.update { it.copy(message="Вкладення збережено у вибраний файл.") }
    }
    fun report(obj:EnergyObject,rows:List<EnergyReading>,from:String,to:String)=operation {
        val selected=filter(rows,from,to) ?: error("Некоректний період звіту.")
        require(selected.isNotEmpty()) { "За цей період немає показників." }
        val target=File(getApplication<Application>().filesDir,"report-${obj.id}.pdf")
        val report=EnergyReport(obj.name,selected.minOf { it.date },selected.maxOf { it.date },
            "Вахрушева Христина Костянтинівна","Звіт за збереженою історією Room. Пропущені дні не включено.",selected)
        EnergyPdf().write(report,target)
        mutable.update { it.copy(report=target,message="PDF сформовано з ${selected.size} збережених записів.") }
    }
    fun exportReport(uri:Uri)=operation {
        val file=requireNotNull(mutable.value.report) { "Спочатку сформуйте PDF." }
        requireNotNull(resolver.openOutputStream(uri,"wt")).use { output -> file.inputStream().use { it.copyTo(output) } }
        mutable.update { it.copy(message="PDF збережено.") }
    }
    fun previewReport(page:Int)=operation {
        val file=requireNotNull(mutable.value.report)
        val result=renderPdfPage(file,page)
        mutable.update { it.copy(preview=result) }
    }
    fun message(text:String) { mutable.update { it.copy(message=text) } }
    private fun operation(block:()->Unit) {
        if(mutable.value.busy) return
        mutable.update { it.copy(busy=true,message=null) }
        viewModelScope.launch {
            try { withContext(Dispatchers.IO) { block() } }
            catch(e:CancellationException) { throw e }
            catch(e:Exception) { mutable.update { it.copy(message=e.message ?: "Операцію з документом не виконано.") } }
            finally { mutable.update { it.copy(busy=false) } }
        }
    }
}
