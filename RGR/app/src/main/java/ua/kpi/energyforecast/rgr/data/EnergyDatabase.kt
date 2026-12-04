package ua.kpi.energyforecast.rgr.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ua.kpi.energyforecast.rgr.domain.*

@Entity(tableName = "objects", indices = [Index(value = ["name"], unique = true)])
data class ObjectEntity(@PrimaryKey val id: String, val name: String, val type: String, val address: String) {
    fun domain() = EnergyObject(id, name, type, address)
}
fun EnergyObject.entity() = ObjectEntity(id, name, type, address)

@Entity(tableName = "readings", primaryKeys = ["objectId", "date"],
    foreignKeys = [ForeignKey(entity = ObjectEntity::class, parentColumns = ["id"], childColumns = ["objectId"], onDelete = ForeignKey.RESTRICT)])
data class ReadingEntity(val objectId: String, val date: String, val kwh: Double)
data class JoinedReading(val objectId: String, val building: String, val date: String, val kwh: Double) {
    fun domain() = EnergyReading(building, readingDate(date), kwh)
}

@Dao
interface EnergyDao {
    @Query("SELECT * FROM objects ORDER BY name") fun objects(): Flow<List<ObjectEntity>>
    @Query("SELECT readings.objectId, objects.name AS building, readings.date, readings.kwh FROM readings JOIN objects ON objects.id=readings.objectId ORDER BY date DESC")
    fun readings(): Flow<List<JoinedReading>>
    @Query("SELECT * FROM objects") suspend fun objectSnapshot(): List<ObjectEntity>
    @Query("SELECT * FROM readings") suspend fun readingSnapshot(): List<ReadingEntity>
    @Insert suspend fun insertObject(value: ObjectEntity)
    @Update suspend fun updateObject(value: ObjectEntity): Int
    @Insert suspend fun insertReadings(values: List<ReadingEntity>)
    @Query("DELETE FROM readings WHERE objectId=:objectId AND date=:date") suspend fun deleteReading(objectId: String, date: String)
}

@Database(entities = [ObjectEntity::class, ReadingEntity::class], version = 1, exportSchema = true)
abstract class EnergyDatabase : RoomDatabase() { abstract fun dao(): EnergyDao }
