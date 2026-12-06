package ua.kpi.energyforecast.rgr

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import ua.kpi.energyforecast.rgr.data.*
import ua.kpi.energyforecast.rgr.domain.*
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class RepositoryTest {
    private lateinit var db:EnergyDatabase
    private lateinit var repo:RoomEnergyRepository
    private val obj=EnergyObject(name="Корпус A")
    private var networkFailure=false
    private var response:RemoteBatch?=null
    @Before fun init() {
        db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(),EnergyDatabase::class.java).build()
        repo=RoomEnergyRepository(db,object:EnergyApi {
            override suspend fun readings(objectId:String):RemoteBatch {
                if(networkFailure) throw IOException("offline")
                return response ?: RemoteBatch(objectId,true,listOf(RemoteReading("2026-11-01",20.0),RemoteReading("2026-11-02",30.0)))
            }
        })
    }
    @After fun close(){db.close()}
    @Test fun saveReadObserveRenameAndDelete()=runBlocking {
        repo.saveObject(obj); repo.addReading(obj.id,"2026-11-01",12.0)
        assertEquals(12.0,repo.readings.first().single().kwh,0.0)
        repo.saveObject(obj.copy(name="Нова назва"))
        assertEquals("Нова назва",repo.readings.first().single().building)
        assertEquals(obj.id,repo.readings.first().single().objectId)
        repo.deleteReading(obj.id,"2026-11-01")
        assertTrue(repo.readings.first().isEmpty())
    }
    @Test fun duplicateImportIsIdempotentAndConflictRollsBackWholeBatch()=runBlocking {
        repo.saveObject(obj)
        val first=EnergyReading(obj.name,readingDate("2026-11-01"),10.0)
        assertEquals(1,repo.importReadings(listOf(first)))
        assertEquals(0,repo.importReadings(listOf(first)))
        try { repo.importReadings(listOf(first.copy(date=first.date.plusDays(1)),first.copy(kwh=99.0))); fail("Expected conflict") }
        catch(_:IllegalArgumentException){}
        assertEquals(listOf(first),repo.readings.first().map { it.domain() })
    }
    @Test fun unknownObjectAndDuplicateBatchDoNotPartiallyWrite()=runBlocking {
        repo.saveObject(obj)
        val first=EnergyReading(obj.name,readingDate("2026-11-01"),10.0)
        for(rows in listOf(listOf(first,first.copy(building="Невідомий")),listOf(first,first))) {
            try { repo.importReadings(rows);fail("Expected validation") } catch(_:IllegalArgumentException){}
            assertTrue(repo.readings.first().isEmpty())
        }
    }
    @Test fun apiSyncPersistsAndOfflineKeepsData()=runBlocking {
        repo.saveObject(obj)
        assertEquals(2,repo.sync(obj.id)); assertEquals(0,repo.sync(obj.id))
        networkFailure=true
        try {repo.sync(obj.id);fail("Expected offline")}catch(_:IOException){}
        assertEquals(2,repo.readings.first().size)
        assertEquals(175.0,DailyEnergyForecast.calculate(repo.readings.first().map { it.domain() },168)!!.totalKwh,0.0)
    }
    @Test fun invalidServerPayloadDoesNotChangeLocalHistory()=runBlocking {
        repo.saveObject(obj);repo.addReading(obj.id,"2026-11-01",12.0)
        response=RemoteBatch(obj.id,true,listOf(RemoteReading("2026-02-29",12.0)))
        try {repo.sync(obj.id);fail("Expected invalid date")}catch(_:IllegalArgumentException){}
        assertEquals(12.0,repo.readings.first().single().kwh,0.0)
    }
    @Test fun foreignKeyAndUniqueNameAreEnforced()=runBlocking {
        try {db.dao().insertReadings(listOf(ReadingEntity(obj.id,"2026-11-01",1.0)));fail("Expected FK")}catch(_:android.database.sqlite.SQLiteConstraintException){}
        repo.saveObject(obj)
        try {repo.saveObject(EnergyObject(name=obj.name));fail("Expected name conflict")}catch(_:IllegalArgumentException){}
        assertEquals(1,repo.objects.first().size)
    }
    @Test fun persistedHistorySurvivesDatabaseCloseAndOfflineReopen()=runBlocking {
        val context=ApplicationProvider.getApplicationContext<android.content.Context>()
        val name="rgr-persistence-test.db"
        context.deleteDatabase(name)
        fun open()=Room.databaseBuilder(context,EnergyDatabase::class.java,name).build()
        var saved=open()
        try {
            var repository=RoomEnergyRepository(saved,energyApi())
            repository.saveObject(obj);repository.addReading(obj.id,"2026-11-01",42.0)
            saved.close();saved=open()
            repository=RoomEnergyRepository(saved,object:EnergyApi {override suspend fun readings(objectId:String):RemoteBatch=throw IOException("offline")})
            assertEquals(42.0,repository.readings.first().single().kwh,0.0)
            assertEquals(obj,repository.objects.first().single())
        } finally {saved.close();context.deleteDatabase(name)}
    }
}
