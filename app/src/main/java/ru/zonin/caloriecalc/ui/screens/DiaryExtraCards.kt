package ru.zonin.caloriecalc.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import ru.zonin.caloriecalc.CalorieCalcApplication
import ru.zonin.caloriecalc.data.local.entity.ActivityLogEntity
import ru.zonin.caloriecalc.data.local.entity.DailyNoteEntity
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.preferences.AppPreferences
import ru.zonin.caloriecalc.data.preferences.FastingState
import ru.zonin.caloriecalc.data.preferences.StepCounterState
import ru.zonin.caloriecalc.data.sensor.StepCounterCalculator
import ru.zonin.caloriecalc.data.sensor.StepCounterManager
import ru.zonin.caloriecalc.domain.calculator.DailyNutritionScore
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.model.DiaryItemType
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.MoodLevel
import ru.zonin.caloriecalc.domain.model.WorkoutIntensity
import ru.zonin.caloriecalc.domain.model.WorkoutType
import ru.zonin.caloriecalc.ui.components.MacroPill
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors
import ru.zonin.caloriecalc.ui.viewmodel.MealSectionUi
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private fun formatSpacedIntRu(value: Int): String =
    value.coerceAtLeast(0).toString().reversed().chunked(3).joinToString(" ").reversed()

private fun formatMinutesAsHmRu(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return String.format(Locale.US, "%d ч. %02d мин.", h, m)
}

@Composable
private fun ActivityHubMetricRow(
    title: String,
    currentText: String,
    targetText: String,
    progress: Float,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    completedBadge: Boolean = false,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(48.dp)) {
                    val strokeWidth = 5.5.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)
                    drawArc(
                        color = accentColor.copy(alpha = 0.20f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    val clamped = progress.coerceIn(0f, 1f)
                    if (clamped > 0f) {
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * clamped,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (completedBadge) accentColor else accentColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (completedBadge) Color.White else accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row {
                    Text(
                        text = currentText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.alignByBaseline()
                    )
                    Text(
                        text = " / $targetText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Единая карточка «Активность»: активность (ккал), шаги (встроенный шагомер) и сон.
 */
@Composable
fun ActivityTrackerDiaryCard(
    activities: List<ActivityLogEntity>,
    stepCounter: StepCounterState,
    dailyNote: DailyNoteEntity?,
    weightKg: Double,
    showActivityRow: Boolean,
    showStepsRow: Boolean,
    showSleepRow: Boolean,
    activityGoalKcal: Int,
    sleepGoalMinutes: Int,
    onAddClick: () -> Unit,
    onDelete: (Long) -> Unit,
    onAddManualSteps: (Int) -> Unit,
    onSetDailyStepGoal: (Int) -> Unit,
    onSaveSleep: (Double?) -> Unit,
    onUpdateActivityGoalKcal: (Int) -> Unit,
    onUpdateSleepGoalMinutes: (Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val stepManager = remember(context) {
        (context.applicationContext as? CalorieCalcApplication)?.container?.stepCounterManager
            ?: StepCounterManager(context.applicationContext, AppPreferences(context.applicationContext))
    }

    val needsRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    var hasActivityPermission by remember {
        mutableStateOf(
            !needsRuntimePermission || ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasActivityPermission = granted }

    if (showStepsRow) {
        DisposableEffect(lifecycleOwner, hasActivityPermission, stepManager.hasHardwareSensor) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        if (hasActivityPermission && stepManager.hasHardwareSensor) {
                            stepManager.startListening()
                        }
                    }
                    Lifecycle.Event.ON_PAUSE -> stepManager.stopListening()
                    else -> Unit
                }
            }
            if (hasActivityPermission && stepManager.hasHardwareSensor) {
                stepManager.startListening()
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                stepManager.stopListening()
            }
        }
    }

    val totalBurned = activities.sumOf { it.caloriesBurned }.roundToInt()
    val safeActGoal = activityGoalKcal.coerceIn(50, 5000)
    val safeStepGoal = stepCounter.dailyGoalSteps.coerceAtLeast(1000)
    val sleepMinutes = ((dailyNote?.sleepHours ?: 0.0) * 60.0).roundToInt().coerceIn(0, 24 * 60)
    val safeSleepGoalMins = sleepGoalMinutes.coerceIn(60, 960)
    val sleepCompleted = sleepMinutes > 0 && sleepMinutes >= safeSleepGoalMins

    var showActivityDetailDialog by rememberSaveable { mutableStateOf(false) }
    var showStepsDialog by rememberSaveable { mutableStateOf(false) }
    var showSleepDialog by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Активность",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        if (showActivityRow) {
            ActivityHubMetricRow(
                title = "Активность",
                currentText = formatSpacedIntRu(totalBurned),
                targetText = "${formatSpacedIntRu(safeActGoal)} ккал",
                progress = totalBurned.toFloat() / safeActGoal.toFloat(),
                accentColor = Color(0xFFF43F5E),
                icon = Icons.Rounded.LocalFireDepartment,
                tag = "diary_activity_row",
                onClick = { showActivityDetailDialog = true }
            )
        }

        if (showStepsRow) {
            ActivityHubMetricRow(
                title = "Шаги",
                currentText = formatSpacedIntRu(stepCounter.todaySteps),
                targetText = formatSpacedIntRu(safeStepGoal),
                progress = stepCounter.todaySteps.toFloat() / safeStepGoal.toFloat(),
                accentColor = Color(0xFF22C55E),
                icon = Icons.Rounded.DirectionsWalk,
                tag = "diary_steps_card",
                onClick = { showStepsDialog = true }
            )
        }

        if (showSleepRow) {
            ActivityHubMetricRow(
                title = "Сон",
                currentText = formatMinutesAsHmRu(sleepMinutes),
                targetText = formatMinutesAsHmRu(safeSleepGoalMins),
                progress = sleepMinutes.toFloat() / safeSleepGoalMins.toFloat(),
                accentColor = Color(0xFFA855F7),
                icon = if (sleepCompleted) Icons.Rounded.Check else Icons.Rounded.DarkMode,
                completedBadge = sleepCompleted,
                tag = "diary_sleep_row",
                onClick = { showSleepDialog = true }
            )
        }
    }

    if (showActivityDetailDialog) {
        var goalText by remember(safeActGoal) { mutableStateOf(safeActGoal.toString()) }
        AlertDialog(
            onDismissRequest = { showActivityDetailDialog = false },
            title = { Text("Активность и тренировки") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Сожжено за день: $totalBurned ккал",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = goalText,
                            onValueChange = { goalText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Цель (ккал)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(onClick = {
                            val parsed = goalText.toIntOrNull()?.coerceIn(50, 5000) ?: 600
                            goalText = parsed.toString()
                            onUpdateActivityGoalKcal(parsed)
                        }) {
                            Text("Цель")
                        }
                    }
                    Button(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diary_add_activity_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Добавить тренировку")
                    }
                    if (activities.isEmpty()) {
                        Text(
                            text = "Тренировок за эту дату пока нет.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        activities.forEach { act ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(act.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = "${act.activityType.displayName} • ${act.durationMin} мин • −${act.caloriesBurned.roundToInt()} ккал",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDelete(act.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Удалить активность",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showActivityDetailDialog = false }) { Text("Закрыть") }
            }
        )
    }

    if (showStepsDialog) {
        val km = StepCounterCalculator.estimateDistanceKm(stepCounter.todaySteps)
        val kcalBurned = StepCounterCalculator.estimateCaloriesBurned(stepCounter.todaySteps, weightKg)
        var goalText by remember(safeStepGoal) { mutableStateOf(safeStepGoal.toString()) }
        AlertDialog(
            onDismissRequest = { showStepsDialog = false },
            title = { Text("Шаги") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${formatSpacedIntRu(stepCounter.todaySteps)} / ${formatSpacedIntRu(safeStepGoal)}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = String.format(Locale.US, "~%.2f км • ~%d ккал", km, kcalBurned),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = when {
                            !hasActivityPermission -> "Требуется разрешение активности"
                            stepManager.hasHardwareSensor -> "Датчик TYPE_STEP_COUNTER активен"
                            else -> "Датчик отсутствует на устройстве — используйте ручное добавление"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (needsRuntimePermission && !hasActivityPermission) {
                        FilledTonalButton(
                            onClick = { permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Разрешить датчик шагов") }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onAddManualSteps(500) },
                            modifier = Modifier.testTag("steps_add_500_btn")
                        ) { Text("+500") }
                        OutlinedButton(onClick = { onAddManualSteps(1000) }) { Text("+1 000") }
                        OutlinedButton(onClick = { onAddManualSteps(2500) }) { Text("+2 500") }
                    }
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Дневная цель (1000–50000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = goalText.toIntOrNull()?.coerceIn(1000, 50000) ?: 8000
                    onSetDailyStepGoal(parsed)
                    showStepsDialog = false
                }) { Text("Сохранить цель") }
            },
            dismissButton = { TextButton(onClick = { showStepsDialog = false }) { Text("Закрыть") } }
        )
    }

    if (showSleepDialog) {
        val initialMins = if (dailyNote?.sleepHours != null) sleepMinutes else safeSleepGoalMins
        var hoursText by remember(dailyNote?.sleepHours) { mutableStateOf((initialMins / 60).toString()) }
        var minsText by remember(dailyNote?.sleepHours) { mutableStateOf((initialMins % 60).toString()) }
        var goalHText by remember(safeSleepGoalMins) { mutableStateOf((safeSleepGoalMins / 60).toString()) }
        var goalMText by remember(safeSleepGoalMins) { mutableStateOf((safeSleepGoalMins % 60).toString()) }

        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Сон") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hoursText,
                            onValueChange = { hoursText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Часы") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minsText,
                            onValueChange = { minsText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Минуты") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(360 to "6 ч", 420 to "7 ч", 450 to "7 ч 30 м", 480 to "8 ч", 540 to "9 ч").forEach { (preset, label) ->
                            FilterChip(
                                selected = (hoursText.toIntOrNull() ?: -1) * 60 + (minsText.toIntOrNull() ?: 0) == preset,
                                onClick = {
                                    hoursText = (preset / 60).toString()
                                    minsText = (preset % 60).toString()
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text("Цель сна", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = goalHText,
                            onValueChange = { goalHText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Цель (ч)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = goalMText,
                            onValueChange = { goalMText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Цель (мин)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (dailyNote?.sleepHours != null) {
                        TextButton(
                            onClick = {
                                onSaveSleep(null)
                                showSleepDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Сбросить сон за дату", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val h = (hoursText.toIntOrNull() ?: 0).coerceIn(0, 24)
                    val m = (minsText.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val decimal = (((h * 60 + m) / 60.0) * 100.0).roundToInt() / 100.0
                    val gH = (goalHText.toIntOrNull() ?: 8).coerceIn(1, 16)
                    val gM = (goalMText.toIntOrNull() ?: 0).coerceIn(0, 59)
                    onUpdateSleepGoalMinutes((gH * 60 + gM).coerceIn(60, 960))
                    onSaveSleep(decimal.coerceIn(0.0, 24.0))
                    showSleepDialog = false
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Отмена") } }
        )
    }
}

/**
 * Кнопка открытия заметки и самочувствия за выбранный день (без поля сна).
 */
@Composable
fun DailyNoteDiaryCard(
    note: DailyNoteEntity?,
    onEditClick: () -> Unit
) {
    val colors = LocalNutritionColors.current
    val moodEnum = note?.mood?.let { code -> MoodLevel.entries.firstOrNull { it.name == code } }
    val comment = note?.noteText?.trim().orEmpty()
    val hasData = moodEnum != null || comment.isNotBlank()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Заметки",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Card(
            onClick = onEditClick,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp))
                .testTag("diary_edit_note_btn"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val moodCircleColor = when (moodEnum) {
                    MoodLevel.STRESSED -> Color(0xFF7F1D1D)
                    MoodLevel.TIRED -> Color(0xFF78350F)
                    MoodLevel.NEUTRAL -> Color(0xFF334155)
                    MoodLevel.GOOD -> Color(0xFF2E4E1E)
                    MoodLevel.GREAT -> Color(0xFF0F766E)
                    null -> MaterialTheme.colorScheme.surfaceContainerHighest
                }
                if (moodEnum != null) {
                    Surface(
                        shape = CircleShape,
                        color = moodCircleColor,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = moodEnum.emoji, fontSize = 20.sp)
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (hasData) {
                            if (moodEnum != null) "Самочувствие: ${moodEnum.displayName}" else "Заметка за день"
                        } else {
                            "Добавить заметку"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (comment.isNotBlank()) {
                        Text(
                            text = comment,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (hasData) {
                        Text(
                            text = "Комментарий не добавлен",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Отметьте самочувствие и комментарий к дню",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (hasData) {
                        Text(
                            text = "Нажмите, чтобы редактировать",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (hasData) Icons.Rounded.Edit else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = if (hasData) "Редактировать заметку" else "Открыть заметку",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Диалог добавления тренировки / физической активности с автоматическим расчётом MET,
 * выбором интенсивности для «Другая» и опциональным ручным вводом калорий.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddActivityDialog(
    userWeightKg: Double,
    onSave: (WorkoutType, String?, Int, WorkoutIntensity, Double?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by rememberSaveable { mutableStateOf(WorkoutType.WALKING) }
    var selectedIntensity by rememberSaveable { mutableStateOf(WorkoutIntensity.MODERATE) }
    var titleText by rememberSaveable { mutableStateOf("") }
    var durationText by rememberSaveable { mutableStateOf("30") }
    var caloriesText by rememberSaveable { mutableStateOf("") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    val parsedMin = durationText.trim().toIntOrNull()?.coerceIn(1, 600) ?: 0
    val effectiveMet = if (selectedType == WorkoutType.OTHER) selectedIntensity.met else selectedType.met
    val autoKcal = if (parsedMin > 0) {
        NutritionCalculator.calculateActivityCalories(selectedType, parsedMin, userWeightKg, selectedIntensity)
    } else 0.0
    val manualKcal = caloriesText.trim().replace(',', '.').toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить активность", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Вид нагрузки", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WorkoutType.entries.forEach { wt ->
                        FilterChip(
                            selected = selectedType == wt,
                            onClick = { selectedType = wt },
                            label = { Text(wt.displayName) }
                        )
                    }
                }
                if (selectedType == WorkoutType.OTHER) {
                    Text(
                        text = "Интенсивность (для авторасчёта MET)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WorkoutIntensity.entries.forEach { level ->
                            FilterChip(
                                selected = selectedIntensity == level,
                                onClick = { selectedIntensity = level },
                                label = { Text("${level.displayName} (${level.met})") }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Название (необязательно)") },
                    placeholder = { Text(selectedType.displayName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = {
                            durationText = it.filter { ch -> ch.isDigit() }.take(3)
                            errorText = null
                        },
                        label = { Text("Минуты") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activity_duration_input")
                    )
                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = {
                            caloriesText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(6)
                            errorText = null
                        },
                        label = { Text("Ккал (авто)") },
                        placeholder = { Text("~${autoKcal.roundToInt()}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activity_calories_input")
                    )
                }
                Text(
                    text = if (manualKcal != null && manualKcal in 1.0..5000.0) {
                        "Будет записано вручную: ${manualKcal.roundToInt()} ккал (авто MET $effectiveMet: ~${autoKcal.roundToInt()} ккал)"
                    } else {
                        "Авторасчёт (MET $effectiveMet): ~${autoKcal.roundToInt()} ккал"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = durationText.trim().toIntOrNull()
                    val calRaw = caloriesText.trim()
                    val parsedManual = if (calRaw.isEmpty()) null else calRaw.replace(',', '.').toDoubleOrNull()
                    if (mins == null || mins !in 1..600) {
                        errorText = "Укажите длительность от 1 до 600 минут"
                    } else if (calRaw.isNotEmpty() && (parsedManual == null || parsedManual !in 1.0..5000.0)) {
                        errorText = "Укажите калории от 1 до 5000 ккал или оставьте поле пустым"
                    } else {
                        onSave(selectedType, titleText.trim().ifEmpty { null }, mins, selectedIntensity, parsedManual)
                    }
                },
                modifier = Modifier.testTag("activity_save_btn")
            ) { Text("Добавить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

/**
 * Нижняя модальная панель добавления/редактирования заметки с интерактивным ползунком самочувствия (без поля сна).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyNoteDialog(
    initialNote: DailyNoteEntity?,
    dateLabel: String = "",
    onSave: (Double?, Int?, String?, String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isEditingExisting = initialNote != null && (!initialNote.mood.isNullOrBlank() || initialNote.noteText.isNotBlank())
    val orderedMoods = MoodLevel.entries
    val initialIndex = remember(initialNote?.mood) {
        orderedMoods.indexOfFirst { it.name == initialNote?.mood }.let { idx ->
            if (idx >= 0) idx else 3 // GOOD ("Неплохое") по умолчанию
        }
    }
    var sliderPos by rememberSaveable { mutableFloatStateOf(initialIndex.toFloat()) }
    var noteText by rememberSaveable { mutableStateOf(initialNote?.noteText ?: "") }

    val activeIndex = sliderPos.roundToInt().coerceIn(0, orderedMoods.lastIndex)
    val currentMood = orderedMoods[activeIndex]
    val targetCircleColor = when (currentMood) {
        MoodLevel.STRESSED -> Color(0xFF7F1D1D)
        MoodLevel.TIRED -> Color(0xFF78350F)
        MoodLevel.NEUTRAL -> Color(0xFF334155)
        MoodLevel.GOOD -> Color(0xFF2E4E1E)
        MoodLevel.GREAT -> Color(0xFF0F766E)
    }
    val circleColor by animateColorAsState(targetValue = targetCircleColor, label = "moodColor")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        if (isEditingExisting) "Редактировать заметку" else "Добавить заметку",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
            }

            if (dateLabel.isNotBlank()) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Запишите своё самочувствие",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(circleColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = currentMood.emoji, fontSize = 36.sp)
                }
                Text(
                    text = currentMood.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Slider(
                    value = sliderPos,
                    onValueChange = { sliderPos = it },
                    valueRange = 0f..orderedMoods.lastIndex.toFloat(),
                    steps = (orderedMoods.size - 2).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = circleColor,
                        activeTrackColor = circleColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_note_mood_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "очень плохое",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "очень хорошее",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 1000) noteText = it },
                label = { Text("Комментарий") },
                placeholder = { Text("Самочувствие, аппетит, впечатления от дня...") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_note_text_input")
            )

            Button(
                onClick = {
                    onSave(null, activeIndex + 1, currentMood.name, noteText)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_note_save_btn"),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text(if (isEditingExisting) "Сохранить изменения" else "Сохранить", style = MaterialTheme.typography.titleMedium)
            }

            if (isEditingExisting && onDelete != null) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_note_delete_btn"),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Удалить заметку", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/**
 * Диалог с подробной расшифровкой «Индекса питания дня» (0–100).
 */
@Composable
fun NutritionScoreDetailDialog(
    score: DailyNutritionScore,
    onDismiss: () -> Unit
) {
    val colors = LocalNutritionColors.current
    val items = listOf(
        Triple("Калории (±10% от нормы)", score.calorieScore, 40 to colors.positive),
        Triple("БЖУ (белки, жиры, углеводы)", score.macroScore, 30 to colors.fat),
        Triple("Водный баланс", score.waterScore, 15 to colors.water),
        Triple("Клетчатка (норма 30 г)", score.fiberScore, 15 to MaterialTheme.colorScheme.primary)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Индекс питания дня", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${score.score} / 100 — ${score.label}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Итоговый балл показывает, насколько близко рацион, вода и клетчатка за день подошли к вашим суточным нормам.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items.forEach { (title, value, pair) ->
                    val (maxVal, barColor) = pair
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("$value / $maxVal", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        LinearProgressIndicator(
                            progress = { (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = barColor
                        )
                    }
                }
                Text(
                    text = "Шкала: 85–100 Отлично • 65–84 Хорошо • 40–64 Удовлетворительно • 0–39 Коррекция.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Понятно") }
        }
    )
}

/**
 * Модальная карточка конкретного приёма пищи («Завтрак», «Обед», «Ужин», «Перекус»)
 * со сводкой БЖУ, списком «Добавлено», меню `⋮` на приём и каждую запись, и кнопкой «Добавить еду».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealDetailModalSheet(
    section: MealSectionUi,
    dateLabel: String,
    onAddFoodClick: () -> Unit,
    onCopyMealClick: () -> Unit,
    onCopyEntryClick: (DiaryEntryEntity) -> Unit,
    onMoveEntryClick: (DiaryEntryEntity) -> Unit,
    onEditEntry: (DiaryEntryEntity) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onSaveEntryToFavorites: ((DiaryEntryEntity) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalNutritionColors.current
    var showMealMenu by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("meal_detail_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(section.mealType.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(dateLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(
                        onClick = { showMealMenu = true },
                        modifier = Modifier.testTag("meal_detail_more_btn")
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Действия с приёмом пищи")
                    }
                    DropdownMenu(
                        expanded = showMealMenu,
                        onDismissRequest = { showMealMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Скопировать приём пищи") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                            onClick = {
                                showMealMenu = false
                                onCopyMealClick()
                            },
                            modifier = Modifier.testTag("meal_detail_copy_action")
                        )
                        DropdownMenuItem(
                            text = { Text("Добавить еду") },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            onClick = {
                                showMealMenu = false
                                onAddFoodClick()
                            }
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val eaten = section.consumedSummary.calories.roundToInt()
                    val target = section.targetCalories.coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text("$eaten ккал", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("из $target ккал", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LinearProgressIndicator(
                        progress = { (eaten.toFloat() / target.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MacroPill("Белки", "${section.consumedSummary.protein} г", colors.protein)
                        MacroPill("Жиры", "${section.consumedSummary.fat} г", colors.fat)
                        MacroPill("Углеводы", "${section.consumedSummary.carbs} г", colors.carbs)
                    }
                    val totalWeight = section.entries.sumOf { it.weightGrams }.roundToInt()
                    val fiberText = if (section.consumedSummary.fiber > 0.0) " • Клетчатка: ${section.consumedSummary.fiber} г" else ""
                    Text(
                        text = "Общий вес: $totalWeight г$fiberText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (section.entries.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Добавлено", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = section.entries.last().timeHhMm,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    section.entries.forEach { entry ->
                        var entryMenuOpen by remember { mutableStateOf(false) }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(entry.itemName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (entry.itemType == DiaryItemType.QUICK) {
                                            "${entry.calories.roundToInt()} ккал • Быстрая запись • ${entry.weightGrams.roundToInt()} г"
                                        } else {
                                            "${entry.calories.roundToInt()} ккал • ${entry.weightGrams.roundToInt()} г"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MacroPill("Б", "${entry.protein}", colors.protein)
                                        MacroPill("Ж", "${entry.fat}", colors.fat)
                                        MacroPill("У", "${entry.carbs}", colors.carbs)
                                    }
                                }
                                Box {
                                    IconButton(onClick = { entryMenuOpen = true }) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "Действия с блюдом")
                                    }
                                    DropdownMenu(
                                        expanded = entryMenuOpen,
                                        onDismissRequest = { entryMenuOpen = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Скопировать") },
                                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                            onClick = {
                                                entryMenuOpen = false
                                                onCopyEntryClick(entry)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Перенести") },
                                            leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                                            onClick = {
                                                entryMenuOpen = false
                                                onMoveEntryClick(entry)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Изменить массу") },
                                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                            onClick = {
                                                entryMenuOpen = false
                                                onEditEntry(entry)
                                            }
                                        )
                                        if (onSaveEntryToFavorites != null) {
                                            DropdownMenuItem(
                                                text = { Text("В избранное") },
                                                leadingIcon = { Icon(Icons.Rounded.FavoriteBorder, contentDescription = null) },
                                                onClick = {
                                                    entryMenuOpen = false
                                                    onSaveEntryToFavorites(entry)
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Удалить из списка", color = MaterialTheme.colorScheme.error) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                entryMenuOpen = false
                                                onDeleteEntry(entry.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onAddFoodClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_detail_add_food_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Добавить еду", modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}

/**
 * Панель копирования или переноса приёма пищи / отдельного блюда
 * с выбором целевого приёма пищи (Завтрак/Обед/Ужин/Перекус) и мультивыбором дат на календаре.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CopyMealCalendarSheet(
    selectedDate: LocalDate,
    initialMeal: MealType,
    itemTitle: String?,
    isMoveMode: Boolean,
    onConfirm: (targetMeal: MealType, targetDates: List<LocalDate>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var targetMeal by rememberSaveable { mutableStateOf(initialMeal) }
    var showMealDropdown by remember { mutableStateOf(false) }
    var currentMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }
    val defaultDate = if (isMoveMode) selectedDate else selectedDate.plusDays(1)
    var selectedDates by remember { mutableStateOf(setOf(defaultDate)) }

    val monthNamesUpper = listOf(
        "ЯНВАРЬ", "ФЕВРАЛЬ", "МАРТ", "АПРЕЛЬ", "МАЙ", "ИЮНЬ",
        "ИЮЛЬ", "АВГУСТ", "СЕНТЯБРЬ", "ОКТЯБРЬ", "НОЯБРЬ", "ДЕКАБРЬ"
    )
    val weekdays = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        isMoveMode -> "Перенести запись"
                        !itemTitle.isNullOrBlank() -> "Скопировать: $itemTitle"
                        else -> "Скопировать приём пищи"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
            }

            Box {
                FilledTonalButton(
                    onClick = { showMealDropdown = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("copy_target_meal_btn")
                ) {
                    Text(targetMeal.displayName)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(
                    expanded = showMealDropdown,
                    onDismissRequest = { showMealDropdown = false }
                ) {
                    MealType.entries.forEach { meal ->
                        DropdownMenuItem(
                            text = { Text(meal.displayName) },
                            onClick = {
                                targetMeal = meal
                                showMealDropdown = false
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (isMoveMode) "Выберите дату" else "Выберите дни", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = if (isMoveMode) "Запись будет перемещена в выбранный день и приём пищи" else "Можно выбрать несколько дат",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Предыдущий месяц")
                        }
                        Text(
                            text = "${monthNamesUpper[currentMonth.monthValue - 1]}, ${currentMonth.year}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Следующий месяц")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekdays.forEach { dayName ->
                            Text(
                                text = dayName,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val firstOfMonth = currentMonth.atDay(1)
                    val leadingEmpty = (firstOfMonth.dayOfWeek.value - 1).coerceIn(0, 6)
                    val daysInMonth = currentMonth.lengthOfMonth()
                    val cells: List<LocalDate?> = List(leadingEmpty) { null } + (1..daysInMonth).map { currentMonth.atDay(it) }
                    val today = LocalDate.now()

                    cells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (i in 0 until 7) {
                                val cellDate = week.getOrNull(i)
                                if (cellDate == null) {
                                    Spacer(modifier = Modifier.weight(1f).height(40.dp))
                                } else {
                                    val isSel = cellDate in selectedDates
                                    val isToday = cellDate == today
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(CircleShape)
                                            .then(
                                                if (isSel) Modifier.background(MaterialTheme.colorScheme.primary)
                                                else Modifier
                                            )
                                            .clickable {
                                                selectedDates = if (isMoveMode) {
                                                    setOf(cellDate)
                                                } else if (cellDate in selectedDates) {
                                                    selectedDates - cellDate
                                                } else {
                                                    selectedDates + cellDate
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cellDate.dayOfMonth.toString(),
                                            fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isSel -> MaterialTheme.colorScheme.onPrimary
                                                isToday -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onConfirm(targetMeal, selectedDates.sorted()) },
                enabled = selectedDates.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("copy_calendar_confirm_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                val base = if (isMoveMode) "Перенести" else "Скопировать"
                val suffix = if (!isMoveMode && selectedDates.size > 1) " (${selectedDates.size} дн.)" else ""
                Text("$base$suffix", modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}

/**
 * Карточка таймера интервального голодания (16:8 / 14:10 / 20:4) с кольцевым прогрессом
 * и расчётом времени окончания пищевого окна.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FastingTrackerDiaryCard(
    fastingState: FastingState,
    onUpdateFastingState: (FastingState) -> Unit
) {
    val colors = LocalNutritionColors.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(fastingState.active, fastingState.startedAtEpochMs) {
        nowMs = System.currentTimeMillis()
        while (fastingState.active && fastingState.startedAtEpochMs != null) {
            delay(1_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val protocols = listOf(
        Triple("16:8", 16, 8),
        Triple("14:10", 14, 10),
        Triple("20:4", 20, 4)
    )
    val startMs = fastingState.startedAtEpochMs
    val totalFastMs = fastingState.fastingHours * 3_600_000L
    val elapsedMs = if (fastingState.active && startMs != null) (nowMs - startMs).coerceAtLeast(0L) else 0L
    val remainingMs = if (fastingState.active && startMs != null) (startMs + totalFastMs - nowMs).coerceAtLeast(0L) else 0L
    val progress = if (fastingState.active && startMs != null) {
        (elapsedMs.toFloat() / totalFastMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    } else 0f

    fun fmtHms(ms: Long): String {
        val sec = (ms / 1000L).coerceAtLeast(0L)
        return String.format(Locale.US, "%02d:%02d:%02d", sec / 3600L, (sec % 3600L) / 60L, sec % 60L)
    }

    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("ru")) }
    val dayFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("ru")) }
    val statusText = when {
        !fastingState.active || startMs == null -> "Не запущен"
        remainingMs > 0L -> "Идёт голодание"
        else -> "Пищевое окно открыто"
    }
    val windowInfoText = if (!fastingState.active || startMs == null) {
        "Протокол ${fastingState.protocol}: ${fastingState.fastingHours} ч голодания / ${fastingState.eatingHours} ч окно питания."
    } else if (remainingMs > 0L) {
        val endZdt = Instant.ofEpochMilli(startMs + totalFastMs).atZone(ZoneId.systemDefault())
        val dayPrefix = if (endZdt.toLocalDate() == LocalDate.now()) "сегодня" else endZdt.toLocalDate().format(dayFmt)
        "Начало пищевого окна: $dayPrefix в ${endZdt.toLocalTime().format(timeFmt)} (ост. ${fmtHms(remainingMs)})"
    } else {
        val eatEndZdt = Instant.ofEpochMilli(startMs + (fastingState.fastingHours + fastingState.eatingHours) * 3_600_000L)
            .atZone(ZoneId.systemDefault())
        "Окончание пищевого окна (${fastingState.eatingHours} ч): в ${eatEndZdt.toLocalTime().format(timeFmt)}"
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = if (fastingState.active && remainingMs == 0L) colors.positive else MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Интервальное голодание", style = MaterialTheme.typography.titleMedium)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(90.dp)) {
                        val stroke = 9.dp.toPx()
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
                        drawArc(
                            color = activeColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (fastingState.active) fmtHms(elapsedMs) else "${fastingState.fastingHours}ч",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${(progress * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        protocols.forEach { (label, fH, eH) ->
                            FilterChip(
                                selected = fastingState.protocol == label,
                                onClick = {
                                    onUpdateFastingState(
                                        fastingState.copy(protocol = label, fastingHours = fH, eatingHours = eH)
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text(
                        text = windowInfoText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    val nextActive = !fastingState.active
                    onUpdateFastingState(
                        fastingState.copy(
                            active = nextActive,
                            startedAtEpochMs = if (nextActive) System.currentTimeMillis() else null
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fasting_toggle_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (fastingState.active) "Завершить голодание" else "Начать голодание")
            }
        }
    }
}
