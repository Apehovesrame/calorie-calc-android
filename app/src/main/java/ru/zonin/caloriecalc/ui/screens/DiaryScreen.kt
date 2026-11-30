package ru.zonin.caloriecalc.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.ProductWithCategory
import ru.zonin.caloriecalc.data.local.entity.RecipeEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeWithCategory
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.preferences.DiarySettings
import ru.zonin.caloriecalc.domain.model.AppThemeMode
import ru.zonin.caloriecalc.domain.model.DiaryItemType
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.WorkoutType
import ru.zonin.caloriecalc.domain.validation.InputValidators
import ru.zonin.caloriecalc.ui.components.CalorieArcGauge
import ru.zonin.caloriecalc.ui.components.MacroPill
import ru.zonin.caloriecalc.ui.components.MacroProgressBar
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors
import ru.zonin.caloriecalc.ui.viewmodel.DiaryUiState
import ru.zonin.caloriecalc.ui.viewmodel.MealSectionUi
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Главный экран «Дневник питания».
 *
 * Отображает интерактивную ленту дней, дуговой индикатор КБЖУ, трекер воды,
 * карточки приёмов пищи с добавлением/редактированием позиций и быструю панель добавления.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    user: UserEntity,
    diaryState: DiaryUiState,
    products: List<ProductWithCategory>,
    productCategories: List<CategoryEntity>,
    recipes: List<RecipeWithCategory>,
    recipeCategories: List<CategoryEntity>,
    isWideLayout: Boolean,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    diarySettings: DiarySettings = DiarySettings(),
    onSetThemeMode: (AppThemeMode) -> Unit = {},
    onUpdateDiarySettings: (DiarySettings) -> Unit = {},
    onUpdateGoal: (FitnessGoal) -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onSelectDate: (LocalDate) -> Unit,
    onShiftDate: (Long) -> Unit,
    onAddProductToMeal: (MealType, ProductEntity, Double) -> Unit,
    onAddRecipeToMeal: (MealType, RecipeEntity, Double) -> Unit,
    onAddQuickCalories: (MealType, String, Double, Double, Double, Double, Double) -> Unit = { _, _, _, _, _, _, _ -> },
    onCopyFromYesterday: (MealType?) -> Unit = {},
    onCopyToDate: (LocalDate, MealType?) -> Unit = { _, _ -> },
    onAddActivity: (WorkoutType, String?, Int) -> Unit = { _, _, _ -> },
    onDeleteActivity: (Long) -> Unit = {},
    onSaveDailyNote: (Double?, Int?, String?, String) -> Unit = { _, _, _, _ -> },
    onUpdateEntryWeight: (DiaryEntryEntity, Double) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onAddWater: (Int) -> Unit,
    onSetWaterTotal: (Int) -> Unit = {},
    onUndoWater: () -> Unit = {},
    onOpenQuickWeightDialog: (Double) -> Unit,
    onOpenMeasurements: () -> Unit = {},
    onOpenGuide: () -> Unit = {}
) {
    val colors = LocalNutritionColors.current
    var pickerMeal by remember { mutableStateOf<MealType?>(null) }
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var showWeightQuickDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<DiaryEntryEntity?>(null) }
    var showDiarySettingsDialog by rememberSaveable { mutableStateOf(false) }
    var showAddActivityDialog by rememberSaveable { mutableStateOf(false) }
    var showDailyNoteDialog by rememberSaveable { mutableStateOf(false) }
    var showCopyDialog by rememberSaveable { mutableStateOf(false) }
    var copyMealScope by remember { mutableStateOf<MealType?>(null) }
    val expandedMeals = remember {
        mutableStateMapOf(
            MealType.BREAKFAST to true,
            MealType.LUNCH to true,
            MealType.DINNER to true,
            MealType.SNACK to true
        )
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru")) }
    val selectedDate = diaryState.selectedDate
    val today = LocalDate.now()
    val dateLabel = when (selectedDate) {
        today -> "Сегодня, ${selectedDate.format(dateFormatter)}"
        today.minusDays(1) -> "Вчера, ${selectedDate.format(dateFormatter)}"
        today.plusDays(1) -> "Завтра, ${selectedDate.format(dateFormatter)}"
        else -> selectedDate.format(dateFormatter)
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showQuickAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("diary_quick_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Быстрое добавление")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("diary_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Заголовок и переключатель настроек дневника
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onOpenGuide, modifier = Modifier.testTag("diary_guide_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "Подсказки и формулы")
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Дневник",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${user.fullName} • ${user.goal.displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showDiarySettingsDialog = true },
                            modifier = Modifier.testTag("diary_settings_btn")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Настройки дневника")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onShiftDate(-1) },
                            modifier = Modifier.testTag("diary_prev_day_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Предыдущий день")
                        }
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectDate(today) }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                        IconButton(
                            onClick = { onShiftDate(1) },
                            modifier = Modifier.testTag("diary_next_day_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Следующий день")
                        }
                    }
                }
            }

            // Горизонтальная лента недели
            if (diarySettings.showWeekStrip) {
                item {
                    WeekDateStrip(
                        selectedDate = selectedDate,
                        onSelectDate = onSelectDate
                    )
                }
            }

            // Главный дашборд: КБЖУ + Вода (адаптивно: рядом на планшете, друг под другом на телефоне)
            if (diarySettings.showNutritionDashboard || diarySettings.showWaterTracker) {
                item {
                    if (isWideLayout && diarySettings.showNutritionDashboard && diarySettings.showWaterTracker) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NutritionDashboardCard(
                                user = user,
                                diaryState = diaryState,
                                showFiberBar = diarySettings.showFiberBar,
                                showInsightsBar = diarySettings.showInsightsBar,
                                modifier = Modifier.weight(1.3f)
                            )
                            WaterTrackerCard(
                                waterTotalMl = diaryState.waterTotalMl,
                                waterTargetMl = user.waterTargetMl,
                                onSetWaterTotal = onSetWaterTotal,
                                onAdjustWater = { delta ->
                                    onSetWaterTotal((diaryState.waterTotalMl + delta).coerceIn(0, 5000))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (diarySettings.showNutritionDashboard) {
                                NutritionDashboardCard(
                                    user = user,
                                    diaryState = diaryState,
                                    showFiberBar = diarySettings.showFiberBar,
                                    showInsightsBar = diarySettings.showInsightsBar
                                )
                            }
                            if (diarySettings.showWaterTracker) {
                                WaterTrackerCard(
                                    waterTotalMl = diaryState.waterTotalMl,
                                    waterTargetMl = user.waterTargetMl,
                                    onSetWaterTotal = onSetWaterTotal,
                                    onAdjustWater = { delta ->
                                        onSetWaterTotal((diaryState.waterTotalMl + delta).coerceIn(0, 5000))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Заголовок приёмов пищи с быстрым копированием рациона
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Приёмы пищи",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = { onCopyFromYesterday(null) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("diary_copy_yesterday_btn")
                        ) {
                            Text("Со вчера")
                        }
                        TextButton(
                            onClick = {
                                copyMealScope = null
                                showCopyDialog = true
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("diary_copy_date_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("На дату")
                        }
                    }
                }
            }

            // Карточки приёмов пищи (учитывают фильтр видимых приёмов из настроек)
            val displayedMeals = diaryState.meals.filter {
                it.mealType in diarySettings.visibleMeals || it.entries.isNotEmpty()
            }
            items(displayedMeals, key = { it.mealType.name }) { mealSection ->
                val isExpanded = expandedMeals[mealSection.mealType] ?: true
                MealSectionCard(
                    section = mealSection,
                    expanded = isExpanded,
                    onToggleExpand = { expandedMeals[mealSection.mealType] = !isExpanded },
                    onAddClick = { pickerMeal = mealSection.mealType },
                    onCopyClick = {
                        copyMealScope = mealSection.mealType
                        showCopyDialog = true
                    },
                    onEditEntry = { editingEntry = it },
                    onDeleteEntry = onDeleteEntry
                )
            }

            if (diarySettings.showActivityTracker) {
                item {
                    ActivityTrackerDiaryCard(
                        activities = diaryState.activities,
                        onAddClick = { showAddActivityDialog = true },
                        onDelete = onDeleteActivity
                    )
                }
            }

            if (diarySettings.showDailyNote) {
                item {
                    DailyNoteDiaryCard(
                        note = diaryState.dailyNote,
                        onEditClick = { showDailyNoteDialog = true }
                    )
                }
            }

            if (diarySettings.showQuickWeightTracker) {
                item {
                    QuickWeightDiaryCard(
                        weightKg = user.weightKg,
                        targetWeightKg = user.targetWeightKg,
                        onRecordWeight = { showWeightQuickDialog = true },
                        onOpenMeasurements = onOpenMeasurements
                    )
                }
            }
        }
    }

    if (showQuickAddSheet) {
        ModalBottomSheet(onDismissRequest = { showQuickAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Быстрое добавление", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Выберите приём пищи, воду или фиксацию веса (ручной ввод без фото-ИИ).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MealType.entries.take(2).forEach { meal ->
                        FilledTonalButton(
                            onClick = {
                                showQuickAddSheet = false
                                pickerMeal = meal
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(meal.displayName)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MealType.entries.drop(2).forEach { meal ->
                        FilledTonalButton(
                            onClick = {
                                showQuickAddSheet = false
                                pickerMeal = meal
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(meal.displayName)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onAddWater(250)
                            showQuickAddSheet = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = colors.water)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Вода +250 мл")
                    }
                    OutlinedButton(
                        onClick = {
                            showQuickAddSheet = false
                            showWeightQuickDialog = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.MonitorWeight, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Записать вес")
                    }
                }

                OutlinedButton(
                    onClick = {
                        showQuickAddSheet = false
                        onOpenMeasurements()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_measurements_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Straighten, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Замеры тела (плечи, грудь, талия, бёдра...)")
                }

                OutlinedButton(
                    onClick = {
                        showQuickAddSheet = false
                        showAddActivityDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.FitnessCenter, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Тренировка / физическая активность")
                }
            }
        }
    }

    pickerMeal?.let { targetMeal ->
        AddFoodToMealSheet(
            targetMeal = targetMeal,
            products = products,
            productCategories = productCategories,
            recipes = recipes,
            recipeCategories = recipeCategories,
            recentHistory = diaryState.recentHistory,
            onAddProduct = onAddProductToMeal,
            onAddRecipe = onAddRecipeToMeal,
            onAddQuickCalories = onAddQuickCalories,
            onDismiss = { pickerMeal = null }
        )
    }

    if (showAddActivityDialog) {
        AddActivityDialog(
            userWeightKg = user.weightKg,
            onSave = { type, title, min ->
                onAddActivity(type, title, min)
                showAddActivityDialog = false
            },
            onDismiss = { showAddActivityDialog = false }
        )
    }

    if (showDailyNoteDialog) {
        DailyNoteDialog(
            initialNote = diaryState.dailyNote,
            onSave = { sleep, energy, mood, text ->
                onSaveDailyNote(sleep, energy, mood, text)
                showDailyNoteDialog = false
            },
            onDismiss = { showDailyNoteDialog = false }
        )
    }

    if (showCopyDialog) {
        CopyRationDialog(
            selectedDate = selectedDate,
            targetMeal = copyMealScope,
            onCopyYesterday = {
                onCopyFromYesterday(copyMealScope)
                showCopyDialog = false
            },
            onCopyToDate = { targetDate ->
                onCopyToDate(targetDate, copyMealScope)
                showCopyDialog = false
            },
            onDismiss = { showCopyDialog = false }
        )
    }

    editingEntry?.let { entry ->
        EditEntryWeightDialog(
            entry = entry,
            onSave = { newGrams ->
                onUpdateEntryWeight(entry, newGrams)
                editingEntry = null
            },
            onDismiss = { editingEntry = null }
        )
    }

    if (showWeightQuickDialog) {
        QuickWeightDialog(
            initialWeight = user.weightKg,
            onSave = { weight ->
                onOpenQuickWeightDialog(weight)
                showWeightQuickDialog = false
            },
            onDismiss = { showWeightQuickDialog = false }
        )
    }

    if (showDiarySettingsDialog) {
        DiarySettingsSheet(
            diarySettings = diarySettings,
            themeMode = themeMode,
            currentGoal = user.goal,
            onUpdateDiarySettings = onUpdateDiarySettings,
            onSetThemeMode = onSetThemeMode,
            onUpdateGoal = onUpdateGoal,
            onNavigateToProfile = onNavigateToProfile,
            onDismiss = { showDiarySettingsDialog = false }
        )
    }
}

@Composable
private fun WeekDateStrip(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit
) {
    val startOfWeek = selectedDate.with(DayOfWeek.MONDAY)
    val dayShortLabels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        (0..6).forEach { offset ->
            val date = startOfWeek.plusDays(offset.toLong())
            val isSelected = date == selectedDate
            val isToday = date == LocalDate.now()
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectDate(date) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = if (!isSelected && isToday) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else null
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = dayShortLabels[offset],
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun NutritionDashboardCard(
    user: UserEntity,
    diaryState: DiaryUiState,
    showFiberBar: Boolean = true,
    showInsightsBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalNutritionColors.current
    val burnedKcal = diaryState.burnedCaloriesTotal.roundToInt()
    val adjustedTargetKcal = user.dailyCaloriesTarget + burnedKcal

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CalorieArcGauge(
                        consumedKcal = diaryState.consumedTotal.calories.roundToInt(),
                        targetKcal = adjustedTargetKcal
                    )
                    if (burnedKcal > 0) {
                        Text(
                            text = "Спорт: +$burnedKcal ккал",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.positive,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MacroProgressBar(
                        label = "Белки",
                        consumedG = diaryState.consumedTotal.protein,
                        targetG = user.proteinTargetG,
                        barColor = colors.protein
                    )
                    MacroProgressBar(
                        label = "Жиры",
                        consumedG = diaryState.consumedTotal.fat,
                        targetG = user.fatTargetG,
                        barColor = colors.fat
                    )
                    MacroProgressBar(
                        label = "Углеводы",
                        consumedG = diaryState.consumedTotal.carbs,
                        targetG = user.carbsTargetG,
                        barColor = colors.carbs
                    )
                    if (showFiberBar) {
                        MacroProgressBar(
                            label = "Клетчатка",
                            consumedG = diaryState.consumedTotal.fiber,
                            targetG = 30,
                            barColor = colors.positive
                        )
                    }
                }
            }

            if (showInsightsBar) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🔥 Серия: ${diaryState.streakDays} дн.",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.warning
                            )
                            val score = diaryState.nutritionScore
                            Text(
                                text = if (score.score > 0) "Индекс дня: ${score.score}/100 • ${score.label}" else "Индекс дня: —",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (diaryState.goalForecast.summary.isNotBlank()) {
                            Text(
                                text = diaryState.goalForecast.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WaterTrackerCard(
    waterTotalMl: Int,
    waterTargetMl: Int,
    onSetWaterTotal: (Int) -> Unit,
    onAdjustWater: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNutritionColors.current
    val safeTarget = waterTargetMl.coerceAtLeast(500)
    val progress = (waterTotalMl.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    var showEditWaterModal by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = modifier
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = colors.water)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Водный баланс", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "$waterTotalMl / $safeTarget мл",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.water,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Компактная панель `−  0.00  +` (нажатие на центр открывает окно редактирования в мл)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { onAdjustWater(-250) },
                        enabled = waterTotalMl > 0,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("water_undo_btn")
                    ) {
                        Text(
                            text = "−",
                            fontSize = 26.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showEditWaterModal = true }
                            .padding(vertical = 4.dp)
                            .testTag("water_edit_center"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.2f", waterTotalMl / 1000.0),
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Вода, л",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TextButton(
                        onClick = { onAdjustWater(250) },
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("water_add_250")
                    ) {
                        Text(
                            text = "+",
                            fontSize = 26.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = colors.water
            )
        }
    }

    if (showEditWaterModal) {
        EditWaterDialog(
            initialMl = waterTotalMl,
            onSave = { exactMl ->
                onSetWaterTotal(exactMl)
                showEditWaterModal = false
            },
            onDismiss = { showEditWaterModal = false }
        )
    }
}

@Composable
private fun EditWaterDialog(
    initialMl: Int,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var mlText by rememberSaveable { mutableStateOf(initialMl.coerceIn(0, 5000).toString()) }
    val currentMl = mlText.trim().toIntOrNull()?.coerceIn(0, 5000) ?: 0
    val minusColor = Color(0xFFEF5350)
    val plusColor = Color(0xFF3B82F6)

    fun shift(delta: Int) {
        mlText = (currentMl + delta).coerceIn(0, 5000).toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Вода, мл",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(-50, -100, -200).forEach { delta ->
                            OutlinedButton(
                                onClick = { shift(delta) },
                                border = BorderStroke(1.dp, minusColor),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("$delta", color = minusColor, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = mlText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }.take(4)
                            mlText = filtered
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.headlineLarge.copy(textAlign = TextAlign.Center),
                        modifier = Modifier.weight(1f)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(50, 100, 200).forEach { delta ->
                            OutlinedButton(
                                onClick = { shift(delta) },
                                border = BorderStroke(1.dp, plusColor),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("+$delta", color = plusColor, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { mlText = "0" },
                        shape = CircleShape,
                        modifier = Modifier.size(52.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("0", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedButton(
                        onClick = { onSave(currentMl) },
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, plusColor),
                        modifier = Modifier.size(52.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = "Сохранить", tint = plusColor)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}

@Composable
private fun MealSectionCard(
    section: MealSectionUi,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAddClick: () -> Unit,
    onCopyClick: () -> Unit,
    onEditEntry: (DiaryEntryEntity) -> Unit,
    onDeleteEntry: (Long) -> Unit
) {
    val colors = LocalNutritionColors.current
    val mealIcon = when (section.mealType) {
        MealType.BREAKFAST -> Icons.Rounded.BakeryDining
        MealType.LUNCH -> Icons.Rounded.LunchDining
        MealType.DINNER -> Icons.Rounded.DinnerDining
        MealType.SNACK -> Icons.Rounded.LocalCafe
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(mealIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column {
                        Text(section.mealType.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${section.consumedSummary.calories.roundToInt()} / ${section.targetCalories} ккал",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onCopyClick,
                        modifier = Modifier.testTag("meal_copy_${section.mealType.name}")
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Копировать ${section.mealType.displayName}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onAddClick,
                        modifier = Modifier.testTag("meal_add_${section.mealType.name}")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Добавить в ${section.mealType.displayName}", tint = MaterialTheme.colorScheme.primary)
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (section.entries.isEmpty()) {
                        Text(
                            text = "Пока ничего не добавлено — нажмите «+»",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        section.entries.forEach { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.itemName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = if (entry.itemType == DiaryItemType.QUICK) {
                                                "${entry.calories.roundToInt()} ккал • Быстрая запись • ${entry.timeHhMm}"
                                            } else {
                                                "${entry.calories.roundToInt()} ккал • ${entry.weightGrams.roundToInt()} г • ${entry.timeHhMm}"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            MacroPill("Б", "${entry.protein}", colors.protein)
                                            MacroPill("Ж", "${entry.fat}", colors.fat)
                                            MacroPill("У", "${entry.carbs}", colors.carbs)
                                        }
                                    }
                                    Row {
                                        if (entry.itemType != DiaryItemType.QUICK) {
                                            IconButton(onClick = { onEditEntry(entry) }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Изменить массу", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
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
private fun EditEntryWeightDialog(
    entry: DiaryEntryEntity,
    onSave: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var gramsText by rememberSaveable { mutableStateOf(entry.weightGrams.roundToInt().toString()) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Изменить массу: ${entry.itemName}") },
        text = {
            Column {
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = {
                        gramsText = it
                        errorText = null
                    },
                    label = { Text("Новая масса (г)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val check = InputValidators.validateGrams(gramsText)
                if (!check.isValid) {
                    errorText = check.errorMessage
                } else {
                    onSave(gramsText.trim().replace(',', '.').toDouble())
                }
            }) {
                Text("Сохранить")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun QuickWeightDialog(
    initialWeight: Double,
    onSave: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var weightText by rememberSaveable { mutableStateOf(initialWeight.toString()) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Зафиксировать вес") },
        text = {
            Column {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = {
                        weightText = it
                        errorText = null
                    },
                    label = { Text("Текущий вес (кг)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val check = InputValidators.validateWeightKg(weightText)
                if (!check.isValid) {
                    errorText = check.errorMessage
                } else {
                    onSave(weightText.trim().replace(',', '.').toDouble())
                }
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun QuickWeightDiaryCard(
    weightKg: Double,
    targetWeightKg: Double,
    onRecordWeight: () -> Unit,
    onOpenMeasurements: () -> Unit
) {
    val colors = LocalNutritionColors.current
    Card(
        modifier = Modifier.testTag("diary_weight_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MonitorWeight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Трекер веса", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Сейчас: ${"%.1f".format(weightKg)} кг • Цель: ${"%.1f".format(targetWeightKg)} кг",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onRecordWeight,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Вес")
            }
            OutlinedButton(
                onClick = onOpenMeasurements,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Замеры")
            }
        }
    }
}
