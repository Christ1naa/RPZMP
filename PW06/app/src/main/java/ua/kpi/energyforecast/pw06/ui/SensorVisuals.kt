package ua.kpi.energyforecast.pw06.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ua.kpi.energyforecast.pw06.domain.*
import kotlin.math.hypot

private data class VectorDisplay(
    val accel: Pair<Float, Float>,
    val gyro: Pair<Float, Float>,
    val hasAccel: Boolean,
    val hasGyro: Boolean,
    val alternate: Boolean,
    val focus: Int,
    val dark: Boolean
)

@Composable
fun SensorVisuals(sensors: SensorPanelState, style: DashboardState, update: (DashboardState) -> Unit) {
    Text("Власні сенсорні компоненти", style = MaterialTheme.typography.titleLarge)
    Text("Проєкція XY у системі осей пристрою: X праворуч, Y вгору. Акселерометр включає гравітацію; це не калібрований кут. Z наведено текстом.")
    Text("Масштаб: ${style.scale}")
    Slider(style.scale, { update(style.copy(scale = it)) }, valueRange = 0.5f..2f)
    Button({ update(style.copy(alternate = !style.alternate)) }) { Text("Змінити кольори") }
    Button({ update(style.copy(large = !style.large)) }) { Text("Розмір: ${if (style.large) "великий" else "звичайний"}") }
    var focus by rememberSaveable { mutableIntStateOf(0) }
    Text("Підсвічування вектора")
    listOf("Обидва", "Акселерометр", "Гіроскоп").forEachIndexed { index, name ->
        FilterChip(focus == index, { focus = index }, { Text(name) })
    }
    val accel = sensors.snapshots.find { it.kind == SensorKind.ACCELEROMETER && it.status == SensorStatus.LIVE }?.readings?.lastOrNull()
    val gyro = sensors.snapshots.find { it.kind == SensorKind.GYROSCOPE && it.status == SensorStatus.LIVE }?.readings?.lastOrNull()
    Text("Акселерометр: ${accel?.values?.joinToString { energy(it.toDouble()) } ?: "немає актуальних даних"} м/с²")
    Text("Гіроскоп: ${gyro?.values?.joinToString { energy(it.toDouble()) } ?: "немає актуальних даних"} рад/с")
    val av = accel?.let { normalizedVector(it.values[0], it.values[1], 9.81f, style.scale) } ?: (0f to 0f)
    val gv = gyro?.let { normalizedVector(it.values[0], it.values[1], 2f, style.scale) } ?: (0f to 0f)
    // Усі вектори й акценти мають спільний перехід. Дуга бере модуль уже анімованого вектора.
    val palette = MaterialTheme.colorScheme
    val dark = palette.surface.luminance() < 0.5f
    val motion = updateTransition(VectorDisplay(av, gv, accel != null, gyro != null, style.alternate, focus, dark), label = "sensor dashboard")
    val ax = motion.animateFloat({ tween(150) }, label = "accelX") { it.accel.first }
    val ay = motion.animateFloat({ tween(150) }, label = "accelY") { it.accel.second }
    val gx = motion.animateFloat({ tween(150) }, label = "gyroX") { it.gyro.first }
    val gy = motion.animateFloat({ tween(150) }, label = "gyroY") { it.gyro.second }
    val firstColor = motion.animateColor({ tween(150) }, label = "accel color") {
        val color = if (it.alternate) {
            if (it.dark) Color(0xFFE4ACFF) else Color(0xFF793F99)
        } else if (it.dark) Color(0xFFA9C7FF) else Color(0xFF235FC1)
        color.copy(alpha = if (!it.hasAccel) 0f else if (it.focus == 2) 0.32f else 1f)
    }
    val secondColor = motion.animateColor({ tween(150) }, label = "gyro color") {
        val color = if (it.alternate) {
            if (it.dark) Color(0xFF7CD8B6) else Color(0xFF257243)
        } else if (it.dark) Color(0xFFFFB284) else Color(0xFFB34A18)
        color.copy(alpha = if (!it.hasGyro) 0f else if (it.focus == 1) 0.32f else 1f)
    }
    Text("Коло — нахил / XY-прискорення; дуга 0–100% шкали XY; лінії — два нормовані вектори.")
    Canvas(Modifier.fillMaxWidth().height(if (style.large) 320.dp else 240.dp).semantics {
        contentDescription = "Індикатор нахилу, дуга та вектори. Точні компоненти наведено текстом вище."
    }) {
        val r = minOf(size.width, size.height) * 0.36f
        val c = center
        drawCircle(palette.outline, r, c, style = Stroke(2.dp.toPx()))
        drawLine(palette.outlineVariant, c - Offset(r, 0f), c + Offset(r, 0f))
        drawLine(palette.outlineVariant, c - Offset(0f, r), c + Offset(0f, r))
        val accent = firstColor.value
        val second = secondColor.value
        if (accent.alpha > 0f) {
            val arcRadius = r + 10.dp.toPx()
            val sweep = hypot(ax.value, ay.value).coerceIn(0f, 1f) * 360
            drawArc(accent, -90f, sweep, false, c - Offset(arcRadius, arcRadius),
                Size(arcRadius * 2, arcRadius * 2), style = Stroke(5.dp.toPx()))
            val end = c + Offset(ax.value * r, -ay.value * r)
            drawLine(accent, c, end, 4.dp.toPx())
            drawCircle(accent, 8.dp.toPx(), end)
        }
        if (second.alpha > 0f) {
            val end = c + Offset(gx.value * r, -gy.value * r)
            drawLine(second, c, end, 7.dp.toPx())
            drawCircle(second, 5.dp.toPx(), end)
        }
    }
    Text("Легенда: ${if(style.alternate) "фіолетовий" else "синій"} — акселерометр (9,81 м/с² = повна шкала); ${if(style.alternate) "зелений" else "помаранчевий"} — гіроскоп (2 рад/с = повна шкала). Вектори обмежені колом.")
}
