package ua.kpi.energyforecast.rgr.data

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.*
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import ua.kpi.energyforecast.rgr.domain.*

class EnergyApiTest {
    private val obj=EnergyObject(name="Корпус")
    @Test fun realRetrofitRequestMapsAndValidatesResponse()=runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""{"objectId":"${obj.id}","simulated":true,"readings":[{"date":"2026-11-01","kwh":12.5}]}"""))
            val rows=energyApi(server.url("/").toString()).readings(obj.id).validated(obj)
            assertEquals(12.5,rows.single().kwh,0.0)
            assertEquals("/v1/readings?object_id=${obj.id}",server.takeRequest().path)
        }
    }
    @Test fun httpFailureIsNotAnEmptySuccess()=runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(503))
            try { energyApi(server.url("/").toString()).readings(obj.id); fail("Expected HTTP failure") }
            catch(e:HttpException){assertEquals(503,e.code())}
        }
    }
    @Test fun wrongObjectMissingFieldsAndNonFiniteValuesAreRejected() {
        val valid=RemoteBatch(obj.id,true,listOf(RemoteReading("2026-11-01",2.0)))
        for(batch in listOf(valid.copy(objectId="other"),valid.copy(simulated=null),valid.copy(readings=null),valid.copy(readings=listOf(null)),valid.copy(readings=listOf(RemoteReading("2026-02-29",2.0))),valid.copy(readings=listOf(RemoteReading("2026-11-01",Double.NaN))),valid.copy(readings=valid.readings!!+valid.readings!!)))
            assertThrows(IllegalArgumentException::class.java){batch.validated(obj)}
    }
    @Test fun malformedJsonDoesNotProduceDomainRows()=runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("{"))
            try { energyApi(server.url("/").toString()).readings(obj.id); fail("Expected parsing failure") }
            catch(_:Exception){ /* parsing must fail before any domain rows exist */ }
        }
    }
}
