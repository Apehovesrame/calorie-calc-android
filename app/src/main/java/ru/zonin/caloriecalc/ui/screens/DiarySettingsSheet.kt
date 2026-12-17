package ru.zonin.caloriecalc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.zonin.caloriecalc.data.preferences.DiarySettings
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.model.AppThemeMode
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.MealType
import kotlin.math.roundToInt

private enum class DiarySettingsPage(val title: String) {
    MAIN("Настройки дневника"),
    DASHBOARD("Дашборд"),
    TRACKERS("Трекеры"),
    MEALS("Приёмы пищи"),
    GOAL("Изменить цель"),
    THEME("Тема оформления")
}

/**
 * Модальная панель настроек дневника питания со структурой разделов и подменю.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiarySettingsSheet(
    diarySettings: DiarySettings,
    themeMode: AppThemeMode,
    currentGoal: FitnessGoal,
    dailyCaloriesTarget: Int = 2200,
    currentMealDistribution: Map<MealType, Int> = NutritionCalculator.defaultMealDistribution(),
    onUpdateDiarySettings: (DiarySettings) -> Unit,
    onUpdateMealDistribution: (Map<MealType, Int>) -> Unit = {},
    onSetThemeMode: (AppThemeMode) -> Unit,
    onUpdateGoal: (FitnessGoal) -> Unit,
    onNavigateToProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    var page by remember { mutableStateOf(DiarySettingsPage.MAIN) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (page != DiarySettingsPage.MAIN) {
                    IconButton(
                        onClick = { page = DiarySettingsPage.MAIN },
                        modifier = Modifier.testTag("diary_settings_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Назад"
                        )
                    }
                }
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("diary_settings_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
            }

            when (page) {
                DiarySettingsPage.MAIN -> {
                    SettingsSectionTitle("Главный экран")
                    SettingsNavPillRow(
                        icon = Icons.Rounded.PieChart,
                        title = "Дашборд",
                        valueText = if (diarySettings.showWeekStrip) "" else "Настроено",
                        tag = "diary_settings_dashboard_row",
                        onClick = { page = DiarySettingsPage.DASHBOARD }
                    )
                    SettingsNavPillRow(
                        icon = Icons.Rounded.CheckCircleOutline,
                        title = "Трекеры",
                        tag = "diary_settings_trackers_row",
                        onClick = { page = DiarySettingsPage.TRACKERS }
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                    SettingsSectionTitle("Персонализация")
                    SettingsNavPillRow(
                        icon = Icons.Rounded.Restaurant,
                        title = "Приёмы пищи",
                        valueText = formatMealsCountLabel(diarySettings.visibleMeals.size),
                        tag = "diary_settings_meals_row",
                        onClick = { page = DiarySettingsPage.MEALS }
                    )
                    SettingsNavPillRow(
                        icon = Icons.Rounded.TrackChanges,
                        title = "Изменить цель",
                        valueText = currentGoal.displayName,
                        tag = "diary_settings_goal_row",
                        onClick = { page = DiarySettingsPage.GOAL }
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                    SettingsSectionTitle("Оформление")
                    SettingsNavPillRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Тема оформления",
                        valueText = themeMode.displayName,
                        tag = "diary_settings_theme_row",
                        onClick = { page = DiarySettingsPage.THEME }
                    )
                }

                DiarySettingsPage.DASHBOARD -> {
                    SettingsTogglePillRow(
                        title = "Шкала клетчатки (г / 30 г)",
                        subtitle = "Пищевые волокна под прогрессом БЖУ",
                        checked = diarySettings.showFiberBar,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showFiberBar = it))
                        }
                    )
                    SettingsTogglePillRow(
                        title = "Стрик, индекс дня и прогноз цели",
                        subtitle = "Серия дней без пропусков, балл 0–100 и прогноз веса",
                        checked = diarySettings.showInsightsBar,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showInsightsBar = it))
                        }
                    )
                    SettingsTogglePillRow(
                        title = "Лента дней недели",
                        subtitle = "Быстрый календарь из 7 дней под датой",
                        checked = diarySettings.showWeekStrip,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showWeekStrip = it))
                        }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    SettingsSectionTitle("Карточка «Активность»")
                    SettingsTogglePillRow(
                        title = "Активность (ккал)",
                        subtitle = "Строка сожжённых калорий и тренировок",
                        checked = diarySettings.showActivityKcalRow,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showActivityKcalRow = it))
                        }
                    )
                    SettingsTogglePillRow(
                        title = "Шаги",
                        subtitle = "Встроенный шагомер (TYPE_STEP_COUNTER) и цель шагов",
                        checked = diarySettings.showStepCounter,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showStepCounter = it))
                        }
                    )
                    SettingsTogglePillRow(
                        title = "Сон",
                        subtitle = "Продолжительность сна за выбранный день",
                        checked = diarySettings.showSleepTracker,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showSleepTracker = it))
                        }
                    )
                }

                DiarySettingsPage.TRACKERS -> {
                    SettingsTogglePillRow(
                        title = "Водный баланс",
                        subtitle = "Карточка с кнопками − / + 250 мл и точным вводом",
                        checked = diarySettings.showWaterTracker,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showWaterTracker = it))
                        }
                    )
                    SettingsTogglePillRow(
                        title = "Активность",
                        subtitle = "Учёт тренировок, шагов и продолжительности сна",
                        checked = diarySettings.showActivityTracker,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showActivityTracker = it))
                        }
                    )
                    SettingsTogglePillRow(
                        title = "Заметки и самочувствие",
                        subtitle = "Настроение, самочувствие и комментарий к дню",
                        checked = diarySettings.showDailyNote,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showDailyNote = it))
                        }
                    )
                    SettingsTogglePillRow(
                        title = "Интервальное голодание",
                        subtitle = "Таймер 16:8 / 14:10 / 20:4 с прогресс-кольцом и окном питания",
                        checked = diarySettings.showFastingTracker,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showFastingTracker = it))
                        }
                    )
                    SettingsTogglePillRow(
                        title = "Трекер веса в дневнике",
                        subtitle = "Карточка текущей массы тела и быстрых замеров",
                        checked = diarySettings.showQuickWeightTracker,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showQuickWeightTracker = it))
                        }
                    )
                }

                DiarySettingsPage.MEALS -> {
                    MealDistributionEditorContent(
                        dailyCaloriesTarget = dailyCaloriesTarget,
                        initialEnabledMeals = diarySettings.visibleMeals,
                        initialDistribution = currentMealDistribution,
                        showSaveButton = true,
                        onSave = { nextMeals, nextDistribution ->
                            onUpdateDiarySettings(diarySettings.copy(visibleMeals = nextMeals))
                            onUpdateMealDistribution(nextDistribution)
                            page = DiarySettingsPage.MAIN
                        }
                    )
                }

                DiarySettingsPage.GOAL -> {
                    Text(
                        text = "При смене цели суточная норма КБЖУ пересчитывается по формуле Миффлина — Сан Жеора.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FitnessGoal.entries.forEach { goal ->
                        val selected = currentGoal == goal
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onUpdateGoal(goal)
                                    page = DiarySettingsPage.MAIN
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = if (selected) {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            } else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(selected = selected, onClick = null)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(goal.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        goal.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onNavigateToProfile()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Открыть параметры тела в Профиле")
                    }
                }

                DiarySettingsPage.THEME -> {
                    AppThemeMode.entries.forEach { mode ->
                        val selected = themeMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSetThemeMode(mode) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = if (selected) {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            } else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = mode.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun SettingsNavPillRow(
    icon: ImageVector,
    title: String,
    valueText: String = "",
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            if (valueText.isNotEmpty()) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsTogglePillRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    }
}

/**
 * Интерактивный редактор видимости и долей калорий по приёмам пищи
 * с автоматическим перераспределением процентов до 100% и сбросом «По умолчанию».
 */
@Composable
internal fun MealDistributionEditorContent(
    dailyCaloriesTarget: Int,
    initialEnabledMeals: Set<MealType>,
    initialDistribution: Map<MealType, Int>,
    showSaveButton: Boolean = true,
    onStateChanged: (Set<MealType>, Map<MealType, Int>) -> Unit = { _, _ -> },
    onSave: (Set<MealType>, Map<MealType, Int>) -> Unit = { _, _ -> }
) {
    var enabledMeals by remember(initialEnabledMeals) {
        mutableStateOf(initialEnabledMeals.ifEmpty { MealType.defaultEnabledSet })
    }
    var distribution by remember(initialDistribution) {
        mutableStateOf(
            MealType.entries.associateWith { meal ->
                initialDistribution[meal] ?: meal.defaultPercent
            }
        )
    }
    var customEditMeal by remember { mutableStateOf<MealType?>(null) }
    var customPctText by remember { mutableStateOf("") }

    val totalPct = MealType.entries.sumOf { if (it in enabledMeals) (distribution[it] ?: 0) else 0 }

    fun applyState(nextMeals: Set<MealType>, nextDist: Map<MealType, Int>) {
        enabledMeals = nextMeals
        distribution = nextDist
        onStateChanged(nextMeals, nextDist)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "$totalPct% • $dailyCaloriesTarget ккал",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Распределить калории по приёмам пищи",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = {
                    applyState(MealType.defaultEnabledSet, NutritionCalculator.defaultMealDistribution())
                },
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("meals_default_btn")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("По умолчанию")
            }
            Text(
                text = "Автобаланс 100%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MealType.entries.forEachIndexed { index, meal ->
                    val isEnabled = meal in enabledMeals
                    val pct = if (isEnabled) (distribution[meal] ?: 0) else 0
                    val kcal = (dailyCaloriesTarget * (pct / 100.0)).roundToInt()
                    val canTurnOff = !isEnabled || enabledMeals.size > 1

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Switch(
                            checked = isEnabled,
                            enabled = canTurnOff,
                            onCheckedChange = { checked ->
                                val (nextMeals, nextDist) = NutritionCalculator.rebalanceOnMealToggle(
                                    enabledMeals = enabledMeals,
                                    toggledMeal = meal,
                                    enabled = checked,
                                    currentDistribution = distribution
                                )
                                applyState(nextMeals, nextDist)
                            },
                            modifier = Modifier.testTag("meal_switch_${meal.name}")
                        )
                        Text(
                            text = meal.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isEnabled) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )

                        if (isEnabled && enabledMeals.size > 1) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = {
                                        val (nextMeals, nextDist) = NutritionCalculator.rebalanceOnMealPercentEdit(
                                            editedMeal = meal,
                                            newPercent = (pct - 5).coerceAtLeast(1),
                                            enabledMeals = enabledMeals,
                                            currentDistribution = distribution
                                        )
                                        applyState(nextMeals, nextDist)
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Уменьшить %", modifier = Modifier.size(16.dp))
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            customEditMeal = meal
                                            customPctText = pct.toString()
                                        }
                                ) {
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val (nextMeals, nextDist) = NutritionCalculator.rebalanceOnMealPercentEdit(
                                            editedMeal = meal,
                                            newPercent = (pct + 5).coerceAtMost(99),
                                            enabledMeals = enabledMeals,
                                            currentDistribution = distribution
                                        )
                                        applyState(nextMeals, nextDist)
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Увеличить %", modifier = Modifier.size(16.dp))
                                }
                            }
                        } else {
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = "$kcal ккал",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (index < MealType.entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                }
            }
        }

        if (showSaveButton) {
            Button(
                onClick = { onSave(enabledMeals, distribution) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meals_save_btn"),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text("Сохранить", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    customEditMeal?.let { meal ->
        AlertDialog(
            onDismissRequest = { customEditMeal = null },
            title = { Text("${meal.displayName} (%)") },
            text = {
                OutlinedTextField(
                    value = customPctText,
                    onValueChange = { customPctText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Процент от суточной нормы") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val v = (customPctText.toIntOrNull() ?: 0).coerceIn(0, 100)
                    val (nextMeals, nextDist) = NutritionCalculator.rebalanceOnMealPercentEdit(
                        editedMeal = meal,
                        newPercent = v,
                        enabledMeals = enabledMeals,
                        currentDistribution = distribution
                    )
                    applyState(nextMeals, nextDist)
                    customEditMeal = null
                }) { Text("Применить") }
            },
            dismissButton = {
                TextButton(onClick = { customEditMeal = null }) { Text("Отмена") }
            }
        )
    }
}

private fun formatMealsCountLabel(count: Int): String = when (count) {
    1 -> "1 приём"
    in 2..4 -> "$count приёма"
    else -> "$count приёмов"
}
