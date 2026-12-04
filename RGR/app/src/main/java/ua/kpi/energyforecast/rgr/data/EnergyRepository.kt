package ua.kpi.energyforecast.rgr.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ua.kpi.energyforecast.rgr.domain.*

interface EnergyRepository {
    val objects: Flow<List<EnergyObject>>
    val readings: Flow<List<JoinedReading>>
    suspend fun saveObject(value: EnergyObject)
    suspend fun importReadings(values: List<EnergyReading>): Int
    suspend fun addReading(objectId: String, date: String, kwh: Double): Int
    suspend fun deleteReading(objectId: String, date: String)
    suspend fun sync(objectId: String): Int
}

class RoomEnergyRepository(private val db: EnergyDatabase, private val api: EnergyApi) : EnergyRepository {
    private val dao = db.dao()
    override val objects = dao.objects().map { rows -> rows.map { it.domain() } }
    override val readings = dao.readings()
    override suspend fun saveObject(value: EnergyObject) = db.withTransaction {
        val all = dao.objectSnapshot()
        require(all.none { it.name == value.name && it.id != value.id }) { "Об’єкт із такою назвою вже існує." }
        if (all.any { it.id == value.id }) dao.updateObject(value.entity()) else dao.insertObject(value.entity())
        Unit
    }
    override suspend fun importReadings(values: List<EnergyReading>): Int = db.withTransaction {
        val objects = dao.objectSnapshot().associateBy { it.name }
        val rows = values.map { value ->
            val obj = requireNotNull(objects[value.building]) { "Спочатку створіть об’єкт «${value.building}»." }
            ReadingEntity(obj.id, value.date.toString(), value.kwh)
        }
        merge(rows)
    }
    override suspend fun addReading(objectId: String, date: String, kwh: Double): Int = db.withTransaction {
        val obj = requireNotNull(dao.objectSnapshot().find { it.id == objectId }) { "Об’єкт відсутній." }
        val value = EnergyReading(obj.name, readingDate(date), kwh)
        merge(listOf(ReadingEntity(objectId, value.date.toString(), value.kwh)))
    }
    private suspend fun merge(rows: List<ReadingEntity>): Int {
        require(rows.size <= ReadingFiles.MAX_READINGS) { "Забагато записів." }
        require(rows.distinctBy { it.objectId to it.date }.size == rows.size) { "Пакет містить повторні дати об’єкта." }
        val old = dao.readingSnapshot().associateBy { it.objectId to it.date }
        val fresh = rows.filter { row ->
            val saved = old[row.objectId to row.date]
            require(saved == null || saved.kwh == row.kwh) { "Конфлікт за ${row.date}. Пакет скасовано; збережені дані не змінено." }
            saved == null
        }
        require(old.size + fresh.size <= ReadingFiles.MAX_READINGS) { "Ліміт історії: ${ReadingFiles.MAX_READINGS}." }
        dao.insertReadings(fresh)
        return fresh.size
    }
    override suspend fun deleteReading(objectId: String, date: String) = dao.deleteReading(objectId, date)
    override suspend fun sync(objectId: String): Int {
        val obj = requireNotNull(dao.objectSnapshot().find { it.id == objectId }) { "Об’єкт відсутній." }.domain()
        val values = api.readings(objectId).validated(obj)
        // Resolve by stable ID inside the transaction, even if a concurrent edit renamed the object.
        return db.withTransaction {
            require(dao.objectSnapshot().any { it.id == objectId }) { "Об’єкт відсутній." }
            merge(values.map { ReadingEntity(objectId, it.date.toString(), it.kwh) })
        }
    }
}
