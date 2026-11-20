package ua.kpi.energyforecast.pw06.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ua.kpi.energyforecast.pw06.data.AndroidResources
import ua.kpi.energyforecast.pw06.data.shareResourceHistory

enum class ThemeChoice(val label: String) {
    SYSTEM("Системна"), LIGHT("Світла"), DARK("Темна")
}

class ResourceViewModel(app: Application) : AndroidViewModel(app) {
    private val preferences = app.getSharedPreferences("appearance", 0)
    private val chosen = MutableStateFlow(
        ThemeChoice.entries.firstOrNull { it.name == preferences.getString("theme", null) } ?: ThemeChoice.SYSTEM
    )
    val theme = chosen.asStateFlow()

    val history = AndroidResources(app).samples().shareResourceHistory(viewModelScope)

    fun chooseTheme(theme: ThemeChoice) {
        chosen.value = theme
        preferences.edit().putString("theme", theme.name).apply()
    }
}
