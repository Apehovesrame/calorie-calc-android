package ru.zonin.caloriecalc.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.zonin.caloriecalc.data.local.entity.BodyMeasurementEntity
import ru.zonin.caloriecalc.data.local.entity.DailyNutritionRow
import ru.zonin.caloriecalc.domain.calculator.BmiCategory
import ru.zonin.caloriecalc.domain.calculator.BmiResult
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Дуговой индикатор прогресса суточной калорийности на базе Compose Canvas.
 */
@Composable
fun CalorieArcGauge(
    consumedKcal: Int,
    targetKcal: Int,
    modifier: Modifier = Modifier
) {
    val nutritionColors = LocalNutritionColors.current
    val safeTarget = targetKcal.coerceAtLeast(1)
    val rawRatio = (consumedKcal.toFloat() / safeTarget.toFloat()).coerceAtLeast(0f)
    val baseRatio = rawRatio.coerceIn(0f, 1f)
    val overflowRatio = (rawRatio - 1f).coerceIn(0f, 1f)

    val animatedBaseSweep by animateFloatAsState(
        targetValue = baseRatio * 360f,
        animationSpec = tween(durationMillis = 600),
        label = "calorie_arc"
    )
    val animatedOverflowSweep by animateFloatAsState(
        targetValue = overflowRatio * 360f,
        animationSpec = tween(durationMillis = 600),
        label = "calorie_arc_overflow"
    )

    val warningColor = Color(0xFFF59E0B)
    val overflowColor = Color(0xFFF43F5E)
    val nearLimit = rawRatio in 0.90f..1.0f
    val overLimit = consumedKcal > safeTarget
    val baseArcColor = when {
        overLimit -> nutritionColors.calories
        nearLimit -> warningColor
        else -> nutritionColors.calories
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val remaining = safeTarget - consumedKcal

    Box(
        modifier = modifier.size(168.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(156.dp)) {
            val stroke = 13.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (animatedBaseSweep > 0.5f) {
                drawArc(
                    color = baseArcColor,
                    startAngle = -90f,
                    sweepAngle = animatedBaseSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            if (animatedOverflowSweep > 0.5f) {
                drawArc(
                    color = overflowColor,
                    startAngle = -90f,
                    sweepAngle = animatedOverflowSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$consumedKcal",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "из $safeTarget ккал",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    remaining < 0 -> "Избыток +${-remaining}"
                    nearLimit && remaining > 0 -> "Осталось $remaining"
                    remaining == 0 -> "Норма"
                    else -> "Осталось $remaining"
                },
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    remaining < 0 -> overflowColor
                    nearLimit -> warningColor
                    else -> nutritionColors.positive
                },
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Компактная полоса прогресса макронутриента (Белки / Жиры / Углеводы) с подсветкой избытка.
 */
@Composable
fun MacroProgressBar(
    label: String,
    consumedG: Double,
    targetG: Int,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val safeTarget = targetG.coerceAtLeast(1)
    val rawRatio = (consumedG.toFloat() / safeTarget.toFloat()).coerceAtLeast(0f)
    val fraction by animateFloatAsState(
        targetValue = rawRatio.coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "macro_$label"
    )
    val overflowFraction by animateFloatAsState(
        targetValue = (rawRatio - 1f).coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "macro_overflow_$label"
    )
    val overflowColor = Color(0xFFF43F5E)
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${consumedG.roundToInt()}/$safeTarget г",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (rawRatio > 1f) overflowColor else MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
            if (overflowFraction > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(overflowFraction)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(overflowColor)
                )
            }
        }
    }
}

/**
 * Тепловая 5-сегментная шкала ИМТ с треугольным указателем и диапазоном нормального веса.
 */
@Composable
fun BmiScaleCard(
    bmiResult: BmiResult,
    modifier: Modifier = Modifier
) {
    val colors = LocalNutritionColors.current
    val badgeColor = when (bmiResult.category) {
        BmiCategory.NORMAL -> colors.positive
        BmiCategory.UNDERWEIGHT, BmiCategory.OVERWEIGHT -> colors.warning
        else -> colors.danger
    }
    val markerFraction = bmiPointerFraction(bmiResult.bmi)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Индекс массы тела (ИМТ)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${bmiResult.category.title} • ${String.format(Locale.US, "%.1f", bmiResult.bmi)} кг/м²",
                        style = MaterialTheme.typography.bodyMedium,
                        color = badgeColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f", bmiResult.bmi),
                        style = MaterialTheme.typography.titleLarge,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Треугольный указатель над тепловой шкалой
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val pointerWidth = 46.dp
                val offsetX = ((maxWidth * markerFraction) - (pointerWidth / 2))
                    .coerceIn(0.dp, (maxWidth - pointerWidth).coerceAtLeast(0.dp))
                Column(
                    modifier = Modifier
                        .width(pointerWidth)
                        .offset(x = offsetX),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f", bmiResult.bmi),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "▼",
                        fontSize = 10.sp,
                        lineHeight = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // 5-сегментная тепловая шкала с подписями границ внутри
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .clip(RoundedCornerShape(6.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                BmiThermalSegment(
                    label = "< 16",
                    brush = Brush.horizontalGradient(listOf(Color(0xFFDC2626), Color(0xFFEE6048))),
                    modifier = Modifier.weight(1.35f)
                )
                BmiThermalSegment(
                    label = "16–18,5",
                    color = Color(0xFFFBBF24),
                    modifier = Modifier.weight(1.15f)
                )
                BmiThermalSegment(
                    label = "18,5–25",
                    color = Color(0xFF84BD32),
                    modifier = Modifier.weight(1.65f)
                )
                BmiThermalSegment(
                    label = "25–30",
                    color = Color(0xFFFBBF24),
                    modifier = Modifier.weight(1.30f)
                )
                BmiThermalSegment(
                    label = "> 30",
                    brush = Brush.horizontalGradient(listOf(Color(0xFFEE6048), Color(0xFFDC2626))),
                    modifier = Modifier.weight(2.05f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                BmiZoneCaption("Дефицит", Modifier.weight(2.50f))
                BmiZoneCaption("Норма", Modifier.weight(1.65f))
                BmiZoneCaption("Избыток", Modifier.weight(1.30f))
                BmiZoneCaption("Ожирение", Modifier.weight(2.05f))
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Диапазон нормального веса: ${bmiResult.minIdealWeightKg} … ${bmiResult.maxIdealWeightKg} кг",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = bmiResult.category.advice,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun BmiThermalSegment(
    label: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    brush: Brush? = null
) {
    val bgModifier = when {
        brush != null -> modifier.background(brush)
        color != null -> modifier.background(color)
        else -> modifier
    }
    Box(
        modifier = bgModifier.height(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun BmiZoneCaption(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 11.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
    )
}

private fun bmiPointerFraction(bmi: Double): Float {
    val c = bmi.coerceIn(12.0, 40.0)
    return when {
        c < 16.0 -> ((c - 12.0) / 4.0) * (1.35 / 7.50)
        c < 18.5 -> (1.35 / 7.50) + ((c - 16.0) / 2.5) * (1.15 / 7.50)
        c < 25.0 -> (2.50 / 7.50) + ((c - 18.5) / 6.5) * (1.65 / 7.50)
        c < 30.0 -> (4.15 / 7.50) + ((c - 25.0) / 5.0) * (1.30 / 7.50)
        else -> (5.45 / 7.50) + ((c - 30.0) / 10.0) * (2.05 / 7.50)
    }.toFloat().coerceIn(0.02f, 0.98f)
}

/**
 * Столбчатый график дневной калорийности за период с пунктирной линией нормы.
 */
@Composable
fun CalorieHistoryBarChart(
    rows: List<DailyNutritionRow>,
    targetCalories: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalNutritionColors.current
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val ordered = rows.sortedBy { it.dateIso }
    val maxVal = max(
        targetCalories.toFloat() * 1.15f,
        (ordered.maxOfOrNull { it.totalCalories.toFloat() } ?: 2000f) * 1.1f
    ).coerceAtLeast(1000f)

    Column(modifier = modifier.fillMaxWidth()) {
        if (ordered.isEmpty()) {
            Text(
                text = "Нет данных за выбранный период",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(vertical = 8.dp)
        ) {
            val targetY = size.height * (1f - (targetCalories.toFloat() / maxVal))
            drawLine(
                color = colors.warning,
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
            )

            val slotWidth = size.width / ordered.size.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.55f).coerceAtMost(28.dp.toPx())

            ordered.forEachIndexed { index, row ->
                val barHeight = (row.totalCalories.toFloat() / maxVal) * size.height
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val top = size.height - barHeight
                val barColor = if (row.totalCalories > targetCalories * 1.05) {
                    colors.danger
                } else {
                    colors.calories
                }
                drawRoundRect(
                    color = surfaceVariant,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight.coerceAtLeast(4f)),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val displayed = if (ordered.size <= 7) ordered else listOf(ordered.first(), ordered[ordered.size / 2], ordered.last())
            displayed.forEach { row ->
                Text(
                    text = row.dateIso.takeLast(5),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Линейный график динамики веса на основе замеров тела.
 */
@Composable
fun WeightTrendChart(
    measurements: List<BodyMeasurementEntity>,
    modifier: Modifier = Modifier
) {
    val colors = LocalNutritionColors.current
    val ordered = measurements.sortedBy { it.dateIso }
    if (ordered.size < 2) {
        Text(
            text = "Добавьте не менее двух замеров веса для построения графика динамики.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }

    val minW = (ordered.minOf { it.weightKg } - 1.5).toFloat()
    val maxW = (ordered.maxOf { it.weightKg } + 1.5).toFloat()
    val range = (maxW - minW).coerceAtLeast(1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            val path = Path()
            val stepX = size.width / (ordered.size - 1).coerceAtLeast(1)
            val points = ordered.mapIndexed { idx, item ->
                val x = idx * stepX
                val y = size.height * (1f - ((item.weightKg.toFloat() - minW) / range))
                Offset(x, y)
            }
            points.forEachIndexed { idx, pt ->
                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            drawPath(
                path = path,
                color = colors.protein,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            points.forEach { pt ->
                drawCircle(color = colors.protein, radius = 5.dp.toPx(), center = pt)
                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${ordered.first().dateIso.takeLast(5)} (${ordered.first().weightKg} кг)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${ordered.last().dateIso.takeLast(5)} (${ordered.last().weightKg} кг)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.protein
            )
        }
    }
}

/**
 * Компактная плашка с одним числом КБЖУ.
 */
@Composable
fun MacroPill(
    prefix: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = accentColor.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "$prefix: $value",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
