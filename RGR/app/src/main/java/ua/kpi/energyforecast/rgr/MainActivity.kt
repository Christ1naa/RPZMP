package ua.kpi.energyforecast.rgr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import ua.kpi.energyforecast.rgr.data.*
import ua.kpi.energyforecast.rgr.ui.*

class MainActivity : ComponentActivity() {
    private val database by lazy { Room.databaseBuilder(applicationContext, EnergyDatabase::class.java, "energy-rgr.db").build() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary=Color(0xFF14686E), background=Color(0xFFF5F8FA), onSurface=Color(0xFF1C283A))) {
                val vm: EnergyViewModel = viewModel(factory=object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T: ViewModel> create(modelClass: Class<T>): T =
                        EnergyViewModel(RoomEnergyRepository(database, energyApi())) as T
                })
                EnergyApp(vm)
            }
        }
    }
}
