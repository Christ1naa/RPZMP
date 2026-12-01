package ua.kpi.energyforecast.pw06.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import ua.kpi.energyforecast.pw06.domain.ChargeState
import ua.kpi.energyforecast.pw06.domain.ResourceSample

private enum class ResourceMetric(val label: String) {
    CPU("CPU"), RAM("Пам’ять"), BATTERY("Батарея");

    fun value(sample: ResourceSample): Float? = when (this) {
        CPU -> sample.cpuPercent
        RAM -> sample.ram?.usedPercent
        BATTERY -> sample.battery?.percent
    }
}

@Composable
fun ResourcesPanel(model: ResourceViewModel, theme: ThemeChoice) {
    // Sampling is subscribed only while this destination is visible and the Activity is started.
    val readings by model.history.collectAsStateWithLifecycle()
    var metric by rememberSaveable { mutableStateOf(ResourceMetric.CPU) }
    val sample = readings.lastOrNull()
    val palette = MaterialTheme.colorScheme
    Text("Ресурси пристрою", style = MaterialTheme.typography.titleLarge)
    Text("Тема застосунку", style = MaterialTheme.typography.titleMedium)
    ChoiceRow {
        ThemeChoice.entries.forEach { choice ->
            FilterChip(theme == choice, { model.chooseTheme(choice) }, { Text(choice.label) })
        }
    }
    if (sample == null) Text("Зчитуємо показники…")

    val cpu = sample?.cpuPercent
    val ram = sample?.ram
    val battery = sample?.battery
    val cards = listOf(
        MetricCardData("CPU застосунку", cpu,
            if (sample != null && readings.size == 1) "Очікуємо другий замір." else "Частка часу всіх доступних логічних ядер.",
            palette.primary),
        MetricCardData("Пам’ять пристрою", ram?.usedPercent,
            ram?.let {
                val state = if (it.lowMemory) " · системі бракує пам’яті" else ""
                "Доступно: ${gib(it.available)} із ${gib(it.total)} ГіБ$state"
            } ?: "Доступний обсяг не визначено.",
            if (ram?.lowMemory == true) palette.error else palette.tertiary),
        MetricCardData("Батарея", battery?.percent, battery?.state?.label ?: "Стан заряджання недоступний.",
            if (battery != null && battery.percent <= 20f && battery.state != ChargeState.CHARGING) palette.error else palette.secondary)
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 680.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                cards.forEach { card -> ResourceCard(card, Modifier.weight(1f)) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cards.forEach { card -> ResourceCard(card, Modifier.fillMaxWidth()) }
            }
        }
    }

    Text("Історія замірів", style = MaterialTheme.typography.titleMedium)
    ChoiceRow {
        ResourceMetric.entries.forEach { choice ->
            FilterChip(metric == choice, { metric = choice }, { Text(choice.label) })
        }
    }
    val history = remember(metric, readings) { readings.map { metric.value(it) } }
    if (history.none { it != null }) {
        Text("Для графіка поки немає даних.")
    } else {
        ResourceHistory(history, readings.map { it.uptimeMs }, metric.label)
        val seconds = (readings.last().uptimeMs - readings.first().uptimeMs) / 1_000
        Text("Останні $seconds с · шкала 0–100% · замір приблизно кожні 2 с",
            color = palette.onSurfaceVariant)
    }
}

@Composable
private fun ChoiceRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content)
}

private data class MetricCardData(val title: String, val value: Float?, val detail: String, val tint: Color)

@Composable
private fun ResourceCard(data: MetricCardData, modifier: Modifier) {
    val progress by animateFloatAsState((data.value ?: 0f) / 100f, tween(400), label = "resource progress")
    val tint by animateColorAsState(data.tint, tween(250), label = "resource color")
    OutlinedCard(modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(data.title, style = MaterialTheme.typography.titleMedium)
            Text(data.value?.let { "${it.roundToInt()}%" } ?: "Немає даних",
                color = tint, style = MaterialTheme.typography.headlineSmall)
            if (data.value != null) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = tint)
            }
            Text(data.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ResourceHistory(history: List<Float?>, sampleTimes: List<Long>, label: String) {
    // Keep the selected measurement's identity when the bounded window slides, not its old index.
    var selectedTime by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedIndex = selectedTime?.let(sampleTimes::indexOf)?.takeIf { it >= 0 }
    Text(selectedIndex?.let { index ->
        "$label · замір ${index + 1}: ${history[index]?.let { "${it.roundToInt()}%" } ?: "недоступний"}"
    } ?: "Натисніть на графік, щоб переглянути окремий замір.")
    Row {
        TextButton({ selectedTime = sampleTimes[(selectedIndex ?: 1).minus(1).coerceAtLeast(0)] }) { Text("Попередній замір") }
        TextButton({ selectedTime = sampleTimes[((selectedIndex ?: -1) + 1).coerceAtMost(sampleTimes.lastIndex)] }) { Text("Наступний замір") }
    }
    val grid = MaterialTheme.colorScheme.outlineVariant
    val line = MaterialTheme.colorScheme.primary
    val last = history.lastOrNull()
    val description = last?.let { "${it.roundToInt()}%" } ?: "недоступне"
    Canvas(Modifier.fillMaxWidth().height(132.dp).pointerInput(sampleTimes) {
        detectTapGestures { point ->
            val index = ((point.x / size.width) * history.lastIndex).roundToInt().coerceIn(history.indices)
            selectedTime = sampleTimes[index]
        }
    }.semantics {
        contentDescription = "$label, графік від 0 до 100%. Поточне значення: $description."
    }) {
        val padding = 4.dp.toPx()
        val width = size.width - 2 * padding
        val height = size.height - 2 * padding
        for (index in 0..4) {
            val y = padding + height * index / 4
            drawLine(grid, Offset(padding, y), Offset(size.width - padding, y))
        }
        var previous: Offset? = null
        history.forEachIndexed { index, value ->
            if (value == null) {
                previous = null
            } else {
                val x = if (history.size == 1) width else width * index / history.lastIndex
                val next = Offset(padding + x, padding + height * (1f - value / 100f))
                previous?.let { drawLine(line, it, next, strokeWidth = 2.dp.toPx()) }
                drawCircle(line, radius = 2.5.dp.toPx(), center = next)
                if (index == selectedIndex) drawCircle(line, radius = 5.dp.toPx(), center = next)
                previous = next
            }
        }
    }
}

private fun gib(bytes: Long): String = energy(bytes / 1_073_741_824.0)
