package ua.kpi.energyforecast.rgr.ui

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import ua.kpi.energyforecast.rgr.data.*
import ua.kpi.energyforecast.rgr.domain.*
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class EnergyViewModelTest {
    private val dispatcher=StandardTestDispatcher()
    @Before fun main(){Dispatchers.setMain(dispatcher)}
    @After fun reset(){Dispatchers.resetMain()}
    private class Fake:EnergyRepository {
        override val objects=MutableStateFlow<List<EnergyObject>>(emptyList())
        override val readings=MutableStateFlow<List<JoinedReading>>(emptyList())
        var fail=false
        override suspend fun saveObject(value:EnergyObject){objects.value=listOf(value)}
        override suspend fun importReadings(values:List<EnergyReading>):Int { if(fail) throw IOException("offline"); return values.size }
        override suspend fun addReading(objectId:String,date:String,kwh:Double):Int {
            EnergyReading("A",readingDate(date),kwh)
            readings.value=readings.value+JoinedReading(objectId,"A",date,kwh);return 1
        }
        override suspend fun deleteReading(objectId:String,date:String){readings.value=emptyList()}
        override suspend fun sync(objectId:String):Int { if(fail) throw IOException("offline"); return 2 }
    }
    @Test fun loadingThenSuccessAndReactiveUpdates()=runTest(dispatcher) {
        val repo=Fake();val vm=EnergyViewModel(repo)
        assertTrue(vm.state.value.loading)
        runCurrent();assertFalse(vm.state.value.loading)
        val obj=EnergyObject(name="A");vm.saveObject(obj);runCurrent()
        assertEquals(obj,vm.state.value.objects.single())
        vm.addReading(obj.id,"2026-11-01",10.0);runCurrent()
        vm.addReading(obj.id,"2026-11-02",30.0);runCurrent()
        assertEquals(140.0,DailyEnergyForecast.calculate(vm.state.value.readings.map { it.domain() },168)!!.totalKwh,0.0)
    }
    @Test fun networkFailureKeepsHistoryAndEndsBusyState()=runTest(dispatcher) {
        val repo=Fake();val vm=EnergyViewModel(repo);runCurrent()
        vm.addReading("id","2026-11-01",10.0);runCurrent();repo.fail=true
        vm.sync("id");assertTrue(vm.state.value.busy);runCurrent()
        assertEquals(1,vm.state.value.readings.size);assertFalse(vm.state.value.busy)
        assertTrue(vm.state.value.message!!.contains("Збережена історія"))
    }
    @Test fun validationErrorAndDismiss()=runTest(dispatcher) {
        val vm=EnergyViewModel(Fake());runCurrent()
        vm.importText("broken");runCurrent();assertNotNull(vm.state.value.message)
        vm.dismiss();assertNull(vm.state.value.message)
        vm.addReading("id","2026-02-29",10.0);runCurrent();assertTrue(vm.state.value.readings.isEmpty())
    }
    @Test fun changesToDateFilterAndForecastHorizonHaveDeterministicEffect() {
        val rows=listOf(EnergyReading("A",readingDate("2026-11-01"),10.0),EnergyReading("A",readingDate("2026-11-02"),30.0))
        assertEquals(1,filter(rows,"2026-11-02","")!!.size)
        assertNull(filter(rows,"2026-11-03","2026-11-01"))
        assertEquals(40.0,DailyEnergyForecast.calculate(rows,48)!!.totalKwh,0.0)
    }
}
