package ua.kpi.doctrack.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ua.kpi.doctrack.data.RecordRepository
import ua.kpi.doctrack.model.DocumentRecord

sealed interface RecordsUiState {
    data object Loading : RecordsUiState
    data class Ready(val records: List<DocumentRecord>) : RecordsUiState
    data object Failed : RecordsUiState
}

internal sealed interface RecordSaveState {
    val formId: String

    data class Saving(override val formId: String) : RecordSaveState
    data class Saved(override val formId: String) : RecordSaveState
    data class Failed(override val formId: String) : RecordSaveState
}

class RecordsViewModel(private val repository: RecordRepository) : ViewModel() {
    private val mutableRecords = MutableStateFlow<RecordsUiState>(RecordsUiState.Loading)
    val records = mutableRecords.asStateFlow()
    private val mutableSave = MutableStateFlow<RecordSaveState?>(null)
    internal val saveState = mutableSave.asStateFlow()
    private var observation: Job? = null

    init {
        reload()
    }

    fun reload() {
        observation?.cancel()
        mutableRecords.value = RecordsUiState.Loading
        observation = viewModelScope.launch {
            try {
                repository.observeRecords().collect {
                    mutableRecords.value = RecordsUiState.Ready(it)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("RecordsViewModel", "Reading records failed", error)
                mutableRecords.value = RecordsUiState.Failed
            }
        }
    }

    internal fun save(formId: String, record: DocumentRecord, isNew: Boolean) {
        val previous = mutableSave.value
        if (previous is RecordSaveState.Saving ||
            (previous is RecordSaveState.Saved && previous.formId == formId)
        ) return
        mutableSave.value = RecordSaveState.Saving(formId)
        viewModelScope.launch {
            try {
                if (isNew) repository.create(record) else repository.update(record)
                mutableSave.value = RecordSaveState.Saved(formId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("RecordsViewModel", "Saving record failed", error)
                mutableSave.value = RecordSaveState.Failed(formId)
            }
        }
    }

    internal fun clearSaveState(formId: String) {
        val state = mutableSave.value
        if (state?.formId == formId && state !is RecordSaveState.Saving) {
            mutableSave.value = null
        }
    }
}
