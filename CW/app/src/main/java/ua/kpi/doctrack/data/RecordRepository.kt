package ua.kpi.doctrack.data

import kotlinx.coroutines.flow.Flow
import ua.kpi.doctrack.model.DocumentRecord

interface RecordRepository {
    fun observeRecords(): Flow<List<DocumentRecord>>
    suspend fun create(record: DocumentRecord)
    suspend fun update(record: DocumentRecord)
}
