package ua.kpi.energyforecast.pw06

import android.content.Intent
import android.os.Bundle
import android.hardware.SensorManager
import androidx.lifecycle.ViewModelProvider
import ua.kpi.energyforecast.pw06.data.*
import ua.kpi.energyforecast.pw06.ui.*
import ua.kpi.energyforecast.pw06.notifications.AlertCenter
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    private var detailId by mutableStateOf<Int?>(null)
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        detailId = intent.getIntExtra("alert_id", -1).takeIf { it > 0 }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        detailId?.let { outState.putInt("detail_id", it) }
        super.onSaveInstanceState(outState)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        detailId = (savedInstanceState?.getInt("detail_id", -1) ?: intent.getIntExtra("alert_id", -1)).takeIf { it > 0 }
        val center = AlertCenter.get(this)
        center.restore()
        val preferences = SensorPreferences(applicationContext)
        // The sensor ViewModel survives rotation; its manager must not retain this Activity.
        val repository = SensorRepository(AndroidSensorBackend(applicationContext.getSystemService(SENSOR_SERVICE) as SensorManager))
        val sensors = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                SensorViewModel(repository, preferences.read(), preferences::write, center::sensor) as T
        })[SensorViewModel::class.java]
        val forecastPreferences = applicationContext.getSharedPreferences("forecast", 0)
        val forecast = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                ForecastViewModel(forecastPreferences.getInt("hours", 24).coerceIn(1, 8760)) {
                    forecastPreferences.edit().putInt("hours", it).apply()
                } as T
        })[ForecastViewModel::class.java]
        setContent {
            val resources: ResourceViewModel = viewModel()
            val theme by resources.theme.collectAsStateWithLifecycle()
            EnergyTheme(theme) { isDark ->
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !isDark
                        isAppearanceLightNavigationBars = !isDark
                    }
                }
                val model = forecast
                // All destinations share one Activity-scoped model and one persistent history.
                val readings: ReadingsViewModel = viewModel()
                val history by readings.state.collectAsStateWithLifecycle()
                LaunchedEffect(history.all, history.ready) { model.updateReadings(history.all, history.ready) }
                val dashboard: DashboardViewModel = viewModel()
                val state by model.state.collectAsStateWithLifecycle()
                val style by dashboard.state.collectAsStateWithLifecycle()
                // Один lifecycle-колектор для всіх панелей: компоненти не створюють дубльованих слухачів.
                val sensorState by sensors.state.collectAsStateWithLifecycle()
                // Сенсорні події не перебудовують незмінну 720-годинну енергетичну історію.
                val chartPoints = remember(style.period, style.generation) { dashboard.points(style) }
                var page by rememberSaveable { mutableIntStateOf(0) }
                LaunchedEffect(detailId) { if (detailId != null) page = 3 }
                Scaffold { padding ->
                    Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Прогноз споживання електроенергії", style = MaterialTheme.typography.headlineSmall)
                        Text("PW06 • Варіант 1")
                        listOf("Прогноз і графіки", "Сенсори", "Власні компоненти", "Сповіщення", "Історія та файли",
                            "Вкладення", "PDF-звіт", "Ресурси пристрою").forEachIndexed { index, name ->
                            OutlinedButton({ page = index }, Modifier.fillMaxWidth(), enabled = page != index) { Text(name) }
                        }
                        when (page) {
                            0 -> {
                                Text("Навчальний прогноз сталого середнього; точність не оцінювалася.")
                                state.buildings.forEach { building ->
                                    FilterChip(state.source == ForecastSource.RECORDS && state.building == building,
                                        { model.selectBuilding(building) }, { Text(building) })
                                }
                                OutlinedButton(model::useDemo, enabled = state.source != ForecastSource.UNAVAILABLE) { Text("Демонстраційний приклад") }
                                state.message?.let { Text(it) }
                                state.estimate?.let { estimate ->
                                    Text("Об’єкт: ${state.building}. Історія: ${estimate.historyFrom} — ${estimate.historyTo}; діб із записами: ${estimate.count}.")
                                    Text("Середнє: ${energy(estimate.meanDailyKwh)} кВт·год/добу. Прогноз на ${state.hours} год після останнього запису; пропуски не прирівнюються до нуля.")
                                }
                                Text("Горизонт: ${state.hours} год; прогноз: ${state.forecastKwh?.let(::energy) ?: "недостатньо даних"} кВт·год")
                                Button({ model.setHorizon(if (state.hours == 24) 168 else 24) }) { Text("Змінити горизонт: доба / тиждень") }
                                ChartPanel(style, chartPoints, dashboard::update)
                            }
                            1 -> SensorPanel(sensorState, sensors::select, sensors::threshold)
                            2 -> SensorVisuals(sensorState, style, dashboard::update)
                            3 -> {
                                Text("Актуальні сенсори: " + sensorState.snapshots.joinToString { "${it.kind.title}: ${it.status}, ${it.readings.lastOrNull()?.magnitude ?: "—"} ${it.kind.unit}" })
                                AlertPanel(center, detailId)
                            }
                            4 -> ReadingsPanel(readings)
                            5 -> AttachmentsPanel(readings, viewModel())
                            6 -> EnergyReportPanel(readings, viewModel())
                            7 -> ResourcesPanel(resources, theme)
                        }
                    }
                }
            }
        }
    }
}
