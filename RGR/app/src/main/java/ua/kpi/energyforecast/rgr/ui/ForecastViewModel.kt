package ua.kpi.energyforecast.rgr.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import ua.kpi.energyforecast.rgr.domain.*

data class ForecastState(val days:String="7",val forecast:DailyForecast?=null,val error:String?=null)
class ForecastViewModel(source:StateFlow<EnergyState>,objectId:String):ViewModel() {
    private val horizon=MutableStateFlow("7")
    val state=combine(source,horizon) { history,days ->
        val count=days.toIntOrNull()?.takeIf { it in 1..365 }
        val rows=history.readings.filter { it.objectId==objectId }.map { it.domain() }
        when {
            count==null -> ForecastState(days,error="Вкажіть ціле число від 1 до 365.")
            else -> ForecastState(days,DailyEnergyForecast.calculate(rows,count*24))
        }
    }.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),ForecastState())
    fun setDays(value:String){horizon.value=value}
}
