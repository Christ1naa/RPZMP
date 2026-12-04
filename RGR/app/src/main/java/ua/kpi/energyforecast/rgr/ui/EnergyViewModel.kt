package ua.kpi.energyforecast.rgr.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ua.kpi.energyforecast.rgr.data.*
import ua.kpi.energyforecast.rgr.domain.*
import java.io.IOException
import retrofit2.HttpException

data class EnergyState(val loading: Boolean = true, val busy: Boolean = false,
    val objects: List<EnergyObject> = emptyList(), val readings: List<JoinedReading> = emptyList(),
    val message: String? = null, val fatal: String? = null)

class EnergyViewModel(private val repository: EnergyRepository) : ViewModel() {
    private val mutable = MutableStateFlow(EnergyState())
    val state = mutable.asStateFlow()
    init {
        viewModelScope.launch {
            combine(repository.objects, repository.readings) { objects, readings -> objects to readings }
                .catch { error -> mutable.update { it.copy(loading=false, fatal="Не вдалося прочитати локальну базу: ${error.message}") } }
                .collect { (objects, readings) -> mutable.update { it.copy(loading=false, objects=objects, readings=readings) } }
        }
    }
    fun dismiss() { mutable.update { it.copy(message=null) } }
    fun saveObject(value: EnergyObject) = action { repository.saveObject(value); "Об’єкт збережено." }
    fun addReading(id: String, date: String, kwh: Double) = action {
        val n=repository.addReading(id,date,kwh); if(n==0) "Тотожний запис уже збережено." else "Показник збережено."
    }
    fun importText(text: String) = action { "Додано ${repository.importReadings(ReadingFiles.decode(text))} записів." }
    fun sync(id: String) = action { "Демонстраційний API: додано ${repository.sync(id)} записів." }
    fun deleteReading(id: String, date: String) = action { repository.deleteReading(id,date); "Показник видалено." }
    fun error(text: String) { mutable.update { it.copy(message=text) } }
    private fun action(block: suspend () -> String) {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy=true, message=null) }
        viewModelScope.launch {
            try { val result = block(); mutable.update { it.copy(message=result) } }
            catch(e: CancellationException) { throw e }
            catch(e: Exception) {
                val message = when(e) {
                    is HttpException -> "Сервер повернув HTTP ${e.code()}. Збережена історія доступна."
                    is IOException -> "Мережа або файл недоступні. Збережена історія доступна."
                    else -> e.message ?: "Операцію не виконано."
                }
                mutable.update { it.copy(message=message) }
            } finally { mutable.update { it.copy(busy=false) } }
        }
    }
}
