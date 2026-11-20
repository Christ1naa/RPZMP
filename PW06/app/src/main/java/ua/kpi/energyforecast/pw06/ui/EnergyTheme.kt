package ua.kpi.energyforecast.pw06.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val light = lightColorScheme(
    primary = Color(0xFF2159AD), onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E5FF), onPrimaryContainer = Color(0xFF092D67),
    secondary = Color(0xFF525D77), tertiary = Color(0xFF176B54),
    background = Color(0xFFF8FAFF), surface = Color(0xFFF8FAFF)
)

private val dark = darkColorScheme(
    primary = Color(0xFFA9C7FF), onPrimary = Color(0xFF0C305F),
    primaryContainer = Color(0xFF244777), onPrimaryContainer = Color(0xFFD9E5FF),
    secondary = Color(0xFFBBC7E3), tertiary = Color(0xFF7CD8B6),
    background = Color(0xFF10141D), surface = Color(0xFF10141D)
)

@Composable
fun EnergyTheme(choice: ThemeChoice, content: @Composable (isDark: Boolean) -> Unit) {
    val useDark = when (choice) {
        ThemeChoice.SYSTEM -> isSystemInDarkTheme()
        ThemeChoice.DARK -> true
        ThemeChoice.LIGHT -> false
    }
    MaterialTheme(colorScheme = if (useDark) dark else light) { content(useDark) }
}
