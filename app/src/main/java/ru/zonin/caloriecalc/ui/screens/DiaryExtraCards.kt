package ru.zonin.caloriecalc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.zonin.caloriecalc.data.local.entity.ActivityLogEntity
import ru.zonin.caloriecalc.data.local.entity.DailyNoteEntity
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.MoodLevel
import ru.zonin.caloriecalc.domain.model.WorkoutType
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Карточка трекера физической активности и сожжённых калорий за день.
 */
@Composable
fun ActivityTrackerDiaryCard(
    activities: List<ActivityLogEntity>,
    onAddClick: () -> Unit,
    onDelete: (Long) -> Unit
) {
    val colors = LocalNutritionColors.current
    val totalBurned = activities.sumOf { it.caloriesBurned }.roundToInt()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FitnessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Активность и тренировки", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (totalBurned > 0) "Сожжено: $totalBurned ккал" else "Добавьте прогулку или тренировку",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (totalBurned > 0) colors.positive else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onAddClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("diary_add_activity_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Добавить")
                }
            }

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
}

/**
 * Карточка заметки о самочувствии, сне, энергии и настроении за выбранный день.
 */
@Composable
fun DailyNoteDiaryCard(
    note: DailyNoteEntity?,
    onEditClick: () -> Unit
) {
    val colors = LocalNutritionColors.current
    val moodEnum = note?.mood?.let { code -> MoodLevel.entries.firstOrNull { it.name == code } }
    val hasData = note != null && (note.noteText.isNotBlank() || moodEnum != null || note.sleepHours != null || note.energyLevel != null)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mood,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Заметки и самочувствие", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(
                    onClick = onEditClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("diary_edit_note_btn")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (hasData) "Изм." else "Записать")
                }
            }

            if (!hasData) {
                Text(
                    text = "Отметьте настроение, часы сна, уровень энергии и заметку к рациону за день.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val stats = buildList {
                    moodEnum?.let { add("${it.emoji} ${it.displayName}") }
                    note?.sleepHours?.let { add("Сон: $it ч") }
                    note?.energyLevel?.let { add("Энергия: $it/5") }
                }
                if (stats.isNotEmpty()) {
                    Text(
                        text = stats.joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!note?.noteText.isNullOrBlank()) {
                    Text(
                        text = note!!.noteText,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}

/**
 * Диалог добавления тренировки / физической активности с автоматическим расчётом MET.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddActivityDialog(
    userWeightKg: Double,
    onSave: (WorkoutType, String?, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by rememberSaveable { mutableStateOf(WorkoutType.WALKING) }
    var titleText by rememberSaveable { mutableStateOf("") }
    var durationText by rememberSaveable { mutableStateOf("30") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    val parsedMin = durationText.trim().toIntOrNull()?.coerceIn(1, 600) ?: 0
    val previewKcal = if (parsedMin > 0) {
        NutritionCalculator.calculateActivityCalories(selectedType, parsedMin, userWeightKg)
    } else 0.0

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
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Название (необязательно)") },
                    placeholder = { Text(selectedType.displayName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = {
                        durationText = it.filter { ch -> ch.isDigit() }.take(3)
                        errorText = null
                    },
                    label = { Text("Длительность (минуты)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_duration_input")
                )
                Text(
                    text = "Расчёт расхода: ~${previewKcal.roundToInt()} ккал",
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
                    if (mins == null || mins !in 1..600) {
                        errorText = "Укажите длительность от 1 до 600 минут"
                    } else {
                        onSave(selectedType, titleText.trim().ifEmpty { null }, mins)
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
 * Диалог редактирования заметки и самочувствия за выбранный день.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyNoteDialog(
    initialNote: DailyNoteEntity?,
    onSave: (Double?, Int?, String?, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMood by rememberSaveable { mutableStateOf(initialNote?.mood ?: "") }
    var sleepText by rememberSaveable { mutableStateOf(initialNote?.sleepHours?.toString() ?: "") }
    var energyLevel by rememberSaveable { mutableStateOf(initialNote?.energyLevel) }
    var noteText by rememberSaveable { mutableStateOf(initialNote?.noteText ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Самочувствие и заметка", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Настроение", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MoodLevel.entries.forEach { m ->
                        val active = selectedMood == m.name
                        FilterChip(
                            selected = active,
                            onClick = { selectedMood = if (active) "" else m.name },
                            label = { Text("${m.emoji} ${m.displayName}") }
                        )
                    }
                }
                Text("Уровень энергии (1–5)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { lvl ->
                        FilterChip(
                            selected = energyLevel == lvl,
                            onClick = { energyLevel = if (energyLevel == lvl) null else lvl },
                            label = { Text("$lvl") }
                        )
                    }
                }
                OutlinedTextField(
                    value = sleepText,
                    onValueChange = { sleepText = it },
                    label = { Text("Сон (часы, напр. 7.5)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 1000) noteText = it },
                    label = { Text("Комментарий к дню") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_note_text_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sleep = sleepText.trim().replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 24.0)
                    onSave(sleep, energyLevel, selectedMood.ifBlank { null }, noteText)
                },
                modifier = Modifier.testTag("daily_note_save_btn")
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

/**
 * Диалог копирования рациона (весь день или выбранный приём пищи) со вчера либо на указанную дату.
 */
@Composable
fun CopyRationDialog(
    selectedDate: LocalDate,
    targetMeal: MealType?,
    onCopyYesterday: () -> Unit,
    onCopyToDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val formatter = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru"))
    var targetDateOffset by rememberSaveable { mutableStateOf(1L) }
    val targetDate = selectedDate.plusDays(targetDateOffset)
    val scopeTitle = targetMeal?.displayName ?: "Весь рацион дня"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Копировать: $scopeTitle", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(
                    onClick = onCopyYesterday,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("copy_from_yesterday_confirm"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Скопировать со вчера в ${selectedDate.format(formatter)}")
                }

                HorizontalDivider()

                Text(
                    text = "Или скопировать текущий (${selectedDate.format(formatter)}) на другую дату:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(1L to "+1 день", 2L to "+2 дня", 3L to "+3 дня").forEach { (off, label) ->
                        FilterChip(
                            selected = targetDateOffset == off,
                            onClick = { targetDateOffset = off },
                            label = { Text(label) }
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Целевая дата:", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = targetDate.format(formatter),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Button(
                    onClick = { onCopyToDate(targetDate) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Скопировать на ${targetDate.format(formatter)}")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}
