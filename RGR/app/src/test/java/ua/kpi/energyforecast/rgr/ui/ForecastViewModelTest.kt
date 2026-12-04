package ua.kpi.energyforecast.rgr.ui

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import ua.kpi.energyforecast.rgr.data.JoinedReading

@OptIn(ExperimentalCoroutinesApi::class)
class ForecastViewModelTest {
    private val dispatcher=StandardTestDispatcher()
    @Before fun init(){Dispatchers.setMain(dispatcher)}
    @After fun reset(){Dispatchers.resetMain()}
    @Test fun historyChangesAndHorizonReactivelyRecalculateOneObject()=runTest(dispatcher) {
        val source=MutableStateFlow(EnergyState(loading=false))
        val vm=ForecastViewModel(source,"a")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)){vm.state.collect()}
        runCurrent();assertNull(vm.state.value.forecast)
        source.value=source.value.copy(readings=listOf(JoinedReading("a","A","2026-11-01",10.0),JoinedReading("a","A","2026-11-02",30.0),JoinedReading("b","B","2026-11-01",999.0)))
        runCurrent();assertEquals(140.0,vm.state.value.forecast!!.totalKwh,0.0)
        vm.setDays("2");runCurrent();assertEquals(40.0,vm.state.value.forecast!!.totalKwh,0.0)
        vm.setDays("366");runCurrent();assertNotNull(vm.state.value.error);assertNull(vm.state.value.forecast)
        vm.setDays("1");source.value=source.value.copy(readings=source.value.readings.take(1))
        runCurrent();assertNull(vm.state.value.forecast)
    }
}
