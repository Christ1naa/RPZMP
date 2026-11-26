package ua.kpi.doctrack.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import ua.kpi.doctrack.data.demo.createDemoRecords

@Database(entities = [RecordEntity::class], version = 1, exportSchema = true)
internal abstract class DocTrackDatabase : RoomDatabase() {
    abstract fun records(): RecordDao

    companion object {
        @Volatile
        private var instance: DocTrackDatabase? = null

        fun getInstance(context: Context): DocTrackDatabase = instance ?: synchronized(this) {
            instance ?: open(context.applicationContext, "doctrack.db").also { instance = it }
        }

        fun open(context: Context, name: String): DocTrackDatabase =
            Room.databaseBuilder(context, DocTrackDatabase::class.java, name)
                .addCallback(SeedDemoRecords)
                .build()
    }
}

// Runs inside the initial schema transaction, once per database.
private object SeedDemoRecords : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        createDemoRecords().map { it.toEntity() }.forEach { record ->
            val values = ContentValues().apply {
                put("id", record.id)
                put("title", record.title)
                put("type", record.type)
                put("deadlineEpochDay", record.deadlineEpochDay)
                put("issuer", record.issuer)
                put("issuedOnEpochDay", record.issuedOnEpochDay)
                put("amountMinor", record.amountMinor)
                put("currency", record.currency)
                put("isPaid", record.isPaid)
                put("note", record.note)
                put("imagePath", record.imagePath)
                put("recognizedText", record.recognizedText)
            }
            db.insert("records", SQLiteDatabase.CONFLICT_ABORT, values)
        }
    }
}
