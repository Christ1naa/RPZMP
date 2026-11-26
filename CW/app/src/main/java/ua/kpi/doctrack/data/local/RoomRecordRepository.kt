package ua.kpi.doctrack.data.local

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ua.kpi.doctrack.data.RecordRepository
import ua.kpi.doctrack.model.DocumentRecord
import ua.kpi.doctrack.model.RecordValidator

internal class RoomRecordRepository(private val database: DocTrackDatabase) : RecordRepository {
    private val dao = database.records()

    override fun observeRecords(): Flow<List<DocumentRecord>> =
        dao.observeAll().map { records -> records.map(RecordEntity::toDomain) }

    override suspend fun create(record: DocumentRecord) {
        val entity = checkedEntity(record)
        database.withTransaction {
            val inserted = dao.insert(entity)
            // A restored form may retry an insert that already committed.
            check(inserted != -1L || dao.findById(entity.id) == entity) {
                "A different record already uses this ID"
            }
        }
    }

    override suspend fun update(record: DocumentRecord) {
        check(dao.update(checkedEntity(record)) == 1) { "Record does not exist" }
    }

    private fun checkedEntity(record: DocumentRecord): RecordEntity {
        require(record.id.isNotBlank())
        require(RecordValidator.validate(record).isEmpty()) { "Invalid record" }
        return record.toEntity()
    }
}
