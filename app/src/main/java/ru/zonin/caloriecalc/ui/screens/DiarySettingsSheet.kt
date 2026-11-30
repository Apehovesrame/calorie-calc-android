package ru.zonin.caloriecalc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import ru.zonin.caloriecalc.data.preferences.DiarySettings
import ru.zonin.caloriecalc.domain.model.AppThemeMode
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.MealType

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
    onUpdateDiarySettings: (DiarySettings) -> Unit,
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
                        valueText = if (diarySettings.showNutritionDashboard && diarySettings.showWeekStrip) "" else "Настроено",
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
                        title = "Сводка питания (КБЖУ)",
                        subtitle = "Дуговой индикатор калорий и прогресс-бары БЖУ",
                        checked = diarySettings.showNutritionDashboard,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showNutritionDashboard = it))
                        }
                    )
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
                        title = "Активность и тренировки",
                        subtitle = "Учёт тренировок и сожжённых калорий в балансе дня",
                        checked = diarySettings.showActivityTracker,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showActivityTracker = it))
                        }
                    )
                    SettingsTogglePillRow(
                        title = "Заметки и самочувствие",
                        subtitle = "Настроение, часы сна, энергия и комментарий к дню",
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
                        title = "Встроенный шагомер",
                        subtitle = "Чтение шагов с аппаратного датчика (TYPE_STEP_COUNTER)",
                        checked = diarySettings.showStepCounter,
                        onCheckedChange = {
                            onUpdateDiarySettings(diarySettings.copy(showStepCounter = it))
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
                    Text(
                        text = "Выберите приёмы пищи, которые отображаются в дневнике.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MealType.entries.forEach { meal ->
                        val enabled = meal in diarySettings.visibleMeals
                        val canTurnOff = !enabled || diarySettings.visibleMeals.size > 1
                        SettingsTogglePillRow(
                            title = meal.displayName,
                            subtitle = "Доля нормы по умолчанию: ${meal.defaultPercent}%",
                            checked = enabled,
                            enabled = canTurnOff,
                            onCheckedChange = { checked ->
                                val next = diarySettings.visibleMeals.toMutableSet()
                                if (checked) next.add(meal) else if (next.size > 1) next.remove(meal)
                                onUpdateDiarySettings(diarySettings.copy(visibleMeals = next))
                            }
                        )
                    }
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

private fun formatMealsCountLabel(count: Int): String = when (count) {
    1 -> "1 приём"
    in 2..4 -> "$count приёма"
    else -> "$count приёмов"
}
