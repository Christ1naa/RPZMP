package ua.kpi.energyforecast.rgr

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Test
import org.junit.Assert.*
import ua.kpi.energyforecast.rgr.data.*
import ua.kpi.energyforecast.rgr.domain.*

/** Requires the documented local FastAPI on host port8000, no response mocking. */
class LiveApiTest {
    @Test fun localFastApiThroughRetrofitRoomAndForecast()=runBlocking {
        val db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(),EnergyDatabase::class.java).build()
        try {
            val repo=RoomEnergyRepository(db,energyApi())
            val obj=EnergyObject(id="00000000-0000-0000-0000-000000000001",name="API демонстрація")
            repo.saveObject(obj)
            assertEquals(14,repo.sync(obj.id));assertEquals(0,repo.sync(obj.id))
            val rows=repo.readings.first().map {it.domain()}
            assertEquals(14,rows.size)
            assertEquals(159.25,DailyEnergyForecast.calculate(rows,168)!!.totalKwh,0.001)
        } finally {db.close()}
    }
}
