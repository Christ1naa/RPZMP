package ua.kpi.doctrack.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
internal interface RecordDao {
    // Updates retain rowid, so the list keeps its original insertion order.
    @Query("SELECT * FROM records ORDER BY rowid")
    fun observeAll(): Flow<List<RecordEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(record: RecordEntity): Long

    @Query("SELECT * FROM records WHERE id = :id")
    suspend fun findById(id: String): RecordEntity?

    @Update
    suspend fun update(record: RecordEntity): Int
}
