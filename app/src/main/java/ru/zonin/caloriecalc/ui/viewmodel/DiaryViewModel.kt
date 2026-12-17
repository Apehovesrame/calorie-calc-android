package ru.zonin.caloriecalc.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.zonin.caloriecalc.data.local.entity.ActivityLogEntity
import ru.zonin.caloriecalc.data.local.entity.DailyNoteEntity
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeEntity
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.local.entity.WaterLogEntity
import ru.zonin.caloriecalc.data.repository.CalorieRepository
import ru.zonin.caloriecalc.domain.calculator.DailyNutritionScore
import ru.zonin.caloriecalc.domain.calculator.GoalForecastResult
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.calculator.NutritionSummary
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.WorkoutIntensity
import ru.zonin.caloriecalc.domain.model.WorkoutType
import java.time.LocalDate

/**
 * Сводка одного приёма пищи за выбранный день.
 */
data class MealSectionUi(
    val mealType: MealType,
    val targetCalories: Int,
    val consumedSummary: NutritionSummary,
    val entries: List<DiaryEntryEntity>
)

private data class DayLogsBundle(
    val entries: List<DiaryEntryEntity> = emptyList(),
    val waterTotal: Int = 0,
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val activities: List<ActivityLogEntity> = emptyList(),
    val dailyNote: DailyNoteEntity? = null
)

private data class InsightsHistoryBundle(
    val history90d: List<DiaryEntryEntity> = emptyList(),
    val activities14d: List<ActivityLogEntity> = emptyList()
)

/**
 * Состояние главного экрана «Дневник питания».
 */
data class DiaryUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val consumedTotal: NutritionSummary = NutritionSummary(),
    val waterTotalMl: Int = 0,
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val activities: List<ActivityLogEntity> = emptyList(),
    val burnedCaloriesTotal: Double = 0.0,
    val dailyNote: DailyNoteEntity? = null,
    val meals: List<MealSectionUi> = emptyList(),
    val recentHistory: List<DiaryEntryEntity> = emptyList(),
    val nutritionScore: DailyNutritionScore = DailyNutritionScore(0, "Нет данных за день", 0, 0, 0, 0),
    val streakDays: Int = 0,
    val goalForecast: GoalForecastResult = GoalForecastResult(summary = ""),
    val feedbackMessage: String? = null
)

/**
 * ViewModel ведения дневника питания, водного баланса, активности, заметок и быстрого добавления блюд.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModel(private val repository: CalorieRepository) : ViewModel() {

    private val currentUserState = MutableStateFlow<UserEntity?>(null)
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val feedbackFlow = MutableStateFlow<String?>(null)

    private val userDateFlow = combine(currentUserState, selectedDateFlow) { user, date ->
        user?.id to date.toString()
    }

    private val entriesFlow = userDateFlow.flatMapLatest { (userId, dateIso) ->
        if (userId == null) flowOf(emptyList()) else repository.observeDiaryForDate(userId, dateIso)
    }

    private val waterTotalFlow = userDateFlow.flatMapLatest { (userId, dateIso) ->
        if (userId == null) flowOf(0) else repository.observeWaterTotal(userId, dateIso)
    }

    private val waterLogsFlow = userDateFlow.flatMapLatest { (userId, dateIso) ->
        if (userId == null) flowOf(emptyList()) else repository.observeWaterLogs(userId, dateIso)
    }

    private val activitiesFlow = userDateFlow.flatMapLatest { (userId, dateIso) ->
        if (userId == null) flowOf(emptyList()) else repository.observeActivitiesForDate(userId, dateIso)
    }

    private val dailyNoteFlow = userDateFlow.flatMapLatest { (userId, dateIso) ->
        if (userId == null) flowOf(null) else repository.observeDailyNoteForDate(userId, dateIso)
    }

    private val dayDataFlow = combine(
        entriesFlow,
        waterTotalFlow,
        waterLogsFlow,
        activitiesFlow,
        dailyNoteFlow
    ) { entries, waterTotal, waterLogs, activities, dailyNote ->
        DayLogsBundle(entries, waterTotal, waterLogs, activities, dailyNote)
    }

    private val entries90dFlow = currentUserState.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else {
            val end = LocalDate.now()
            val start = end.minusDays(90)
            repository.observeEntriesInRange(user.id, start.toString(), end.toString())
        }
    }

    private val activities14dFlow = currentUserState.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else {
            val end = LocalDate.now()
            val start = end.minusDays(14)
            repository.observeActivitiesInRange(user.id, start.toString(), end.toString())
        }
    }

    private val insightsHistoryFlow = combine(entries90dFlow, activities14dFlow) { e90, a14 ->
        InsightsHistoryBundle(e90, a14)
    }

    val uiState: StateFlow<DiaryUiState> = combine(
        currentUserState,
        selectedDateFlow,
        dayDataFlow,
        insightsHistoryFlow,
        feedbackFlow
    ) { user, date, dayBundle, historyBundle, feedback ->
        val entries = dayBundle.entries
        val today = LocalDate.now()
        val cutoff14 = today.minusDays(14).toString()

        val distinctHistory = historyBundle.history90d
            .filter { it.dateIso >= cutoff14 }
            .distinctBy { "${it.itemType.name}_${it.productId ?: 0L}_${it.recipeId ?: 0L}_${it.itemName}" }
            .take(25)

        val distribution = user?.let { repository.parseMealDistribution(it.mealDistributionSpec) }
            ?: MealType.entries.associateWith { it.defaultPercent }
        val mealTargets = NutritionCalculator.distributeMealCalories(
            dailyCalories = user?.dailyCaloriesTarget ?: 2000,
            distribution = distribution
        )

        var total = NutritionSummary()
        entries.forEach { e ->
            total += NutritionSummary(
                calories = e.calories,
                protein = e.protein,
                fat = e.fat,
                carbs = e.carbs,
                fiber = e.fiber,
                weightGrams = e.weightGrams
            )
        }

        val mealSections = MealType.entries.map { mealType ->
            val mealEntries = entries.filter { it.mealType == mealType }
            var mealSummary = NutritionSummary()
            mealEntries.forEach { e ->
                mealSummary += NutritionSummary(
                    calories = e.calories,
                    protein = e.protein,
                    fat = e.fat,
                    carbs = e.carbs,
                    fiber = e.fiber,
                    weightGrams = e.weightGrams
                )
            }
            MealSectionUi(
                mealType = mealType,
                targetCalories = mealTargets[mealType] ?: 0,
                consumedSummary = mealSummary,
                entries = mealEntries
            )
        }

        val burnedTotal = dayBundle.activities.sumOf { it.caloriesBurned }
        val score = if (user != null) {
            NutritionCalculator.calculateDailyNutritionScore(
                consumedCalories = total.calories,
                targetCalories = user.dailyCaloriesTarget,
                burnedCalories = burnedTotal,
                proteinG = total.protein,
                proteinTargetG = user.proteinTargetG,
                fatG = total.fat,
                fatTargetG = user.fatTargetG,
                carbsG = total.carbs,
                carbsTargetG = user.carbsTargetG,
                fiberG = total.fiber,
                waterMl = dayBundle.waterTotal,
                waterTargetMl = user.waterTargetMl,
                hasEntries = entries.isNotEmpty()
            )
        } else {
            DailyNutritionScore(0, "Нет данных за день", 0, 0, 0, 0)
        }

        val loggedDates = historyBundle.history90d.map { it.dateIso }.toSet()
        val streakDays = NutritionCalculator.calculateStreakDays(loggedDates, today)

        val foodByDate14 = historyBundle.history90d
            .filter { it.dateIso >= cutoff14 }
            .groupBy { it.dateIso }
            .mapValues { (_, list) -> list.sumOf { it.calories } }
        val burnedByDate14 = historyBundle.activities14d
            .groupBy { it.dateIso }
            .mapValues { (_, list) -> list.sumOf { it.caloriesBurned } }
        val netDailyCalories = foodByDate14.map { (d, food) -> food - (burnedByDate14[d] ?: 0.0) }

        val forecast = if (user != null) {
            val age = NutritionCalculator.calculateAgeYears(user.birthDateIso, today)
            val tdee = NutritionCalculator.calculateDailyTargets(
                user.gender, age, user.heightCm, user.weightKg, user.activityLevel, user.goal
            ).tdee
            NutritionCalculator.calculateGoalForecast(
                currentWeightKg = user.weightKg,
                targetWeightKg = user.targetWeightKg,
                tdeeKcal = tdee,
                loggedDayNetCalories = netDailyCalories,
                referenceDate = today
            )
        } else {
            GoalForecastResult(summary = "")
        }

        DiaryUiState(
            selectedDate = date,
            consumedTotal = total,
            waterTotalMl = dayBundle.waterTotal,
            waterLogs = dayBundle.waterLogs,
            activities = dayBundle.activities,
            burnedCaloriesTotal = burnedTotal,
            dailyNote = dayBundle.dailyNote,
            meals = mealSections,
            recentHistory = distinctHistory,
            nutritionScore = score,
            streakDays = streakDays,
            goalForecast = forecast,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiaryUiState()
    )

    fun bindUser(user: UserEntity?) {
        currentUserState.value = user
    }

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun shiftDate(days: Long) {
        selectedDateFlow.value = selectedDateFlow.value.plusDays(days)
    }

    fun clearFeedback() {
        feedbackFlow.value = null
    }

    fun addProductToMeal(mealType: MealType, product: ProductEntity, grams: Double) {
        val userId = currentUserState.value?.id ?: return
        val dateIso = selectedDateFlow.value.toString()
        viewModelScope.launch {
            repository.addProductToDiary(userId, dateIso, mealType, product, grams)
            feedbackFlow.value = "Добавлено в ${mealType.displayName}: ${product.name}"
        }
    }

    fun addRecipeToMeal(mealType: MealType, recipe: RecipeEntity, grams: Double) {
        val userId = currentUserState.value?.id ?: return
        val dateIso = selectedDateFlow.value.toString()
        viewModelScope.launch {
            repository.addRecipeToDiary(userId, dateIso, mealType, recipe, grams)
            feedbackFlow.value = "Добавлено в ${mealType.displayName}: ${recipe.name}"
        }
    }

    fun addQuickCaloriesToMeal(
        mealType: MealType,
        itemName: String,
        calories: Double,
        protein: Double,
        fat: Double,
        carbs: Double,
        fiber: Double,
        weightGrams: Double = 100.0,
        saveAsFavoriteProduct: Boolean = false
    ) {
        val userId = currentUserState.value?.id ?: return
        val dateIso = selectedDateFlow.value.toString()
        viewModelScope.launch {
            repository.addQuickCaloriesToDiary(
                userId = userId,
                dateIso = dateIso,
                mealType = mealType,
                itemName = itemName,
                calories = calories,
                protein = protein,
                fat = fat,
                carbs = carbs,
                fiber = fiber,
                weightGrams = weightGrams,
                saveAsFavoriteProduct = saveAsFavoriteProduct
            )
            val title = itemName.trim().ifEmpty { "Быстрые калории" }
            feedbackFlow.value = if (saveAsFavoriteProduct) {
                "Добавлено и сохранено в «Избранное»: $title (${weightGrams.toInt()} г)"
            } else {
                "Добавлено в ${mealType.displayName}: $title (${calories.toInt()} ккал)"
            }
        }
    }

    fun saveEntryToFavorites(entry: DiaryEntryEntity) {
        val userId = currentUserState.value?.id ?: return
        viewModelScope.launch {
            when (entry.itemType) {
                ru.zonin.caloriecalc.domain.model.DiaryItemType.PRODUCT -> {
                    val prodId = entry.productId
                    if (prodId != null) {
                        repository.toggleFavoriteProduct(prodId)
                        feedbackFlow.value = "Обновлено избранное для «${entry.itemName}»"
                    }
                }
                ru.zonin.caloriecalc.domain.model.DiaryItemType.RECIPE -> {
                    val recId = entry.recipeId
                    if (recId != null) {
                        repository.toggleRecipeFavorite(recId, false)
                        feedbackFlow.value = "«${entry.itemName}» добавлен в избранное"
                    }
                }
                ru.zonin.caloriecalc.domain.model.DiaryItemType.QUICK -> {
                    repository.saveQuickItemAsFavoriteProduct(
                        userId = userId,
                        itemName = entry.itemName,
                        weightGrams = entry.weightGrams,
                        calories = entry.calories,
                        protein = entry.protein,
                        fat = entry.fat,
                        carbs = entry.carbs,
                        fiber = entry.fiber
                    )
                    feedbackFlow.value = "«${entry.itemName}» сохранён в «Мои продукты» и «Избранное»"
                }
            }
        }
    }

    fun copyMealOrEntryToTargets(
        sourceMeal: MealType?,
        targetMeal: MealType,
        targetDates: List<LocalDate>,
        singleEntry: DiaryEntryEntity? = null,
        deleteSource: Boolean = false
    ) {
        val userId = currentUserState.value?.id ?: return
        val sourceIso = selectedDateFlow.value.toString()
        val targetIsos = targetDates.map { it.toString() }.distinct()
        if (targetIsos.isEmpty()) {
            feedbackFlow.value = "Выберите хотя бы одну дату"
            return
        }
        viewModelScope.launch {
            val count = repository.copyMealOrEntryToTargets(
                userId = userId,
                sourceDateIso = sourceIso,
                sourceMeal = sourceMeal,
                targetMeal = targetMeal,
                targetDateIsos = targetIsos,
                singleEntry = singleEntry,
                deleteSource = deleteSource
            )
            feedbackFlow.value = when {
                count <= 0 -> "Выберите другую дату или другой приём пищи"
                deleteSource -> "Перенесено в «${targetMeal.displayName}»"
                else -> "Скопировано позиций: $count"
            }
        }
    }

    fun updateEntryWeight(entry: DiaryEntryEntity, newGrams: Double) {
        viewModelScope.launch {
            repository.updateDiaryEntryWeight(entry, newGrams)
            feedbackFlow.value = "Масса обновлена"
        }
    }

    fun deleteEntry(entryId: Long) {
        viewModelScope.launch {
            repository.deleteDiaryEntry(entryId)
            feedbackFlow.value = "Позиция удалена из дневника"
        }
    }

    fun addActivity(
        workoutType: WorkoutType,
        title: String?,
        durationMin: Int,
        caloriesOverride: Double? = null,
        intensity: WorkoutIntensity = WorkoutIntensity.MODERATE
    ) {
        val userId = currentUserState.value?.id ?: return
        val dateIso = selectedDateFlow.value.toString()
        viewModelScope.launch {
            repository.addActivity(userId, dateIso, workoutType, title, durationMin, caloriesOverride, intensity)
            feedbackFlow.value = "Тренировка добавлена: ${title?.trim()?.ifEmpty { null } ?: workoutType.displayName}"
        }
    }

    fun deleteActivity(activityId: Long) {
        viewModelScope.launch {
            repository.deleteActivity(activityId)
            feedbackFlow.value = "Запись активности удалена"
        }
    }

    fun saveDailyNote(sleepHours: Double?, energyLevel: Int?, mood: String?, noteText: String) {
        val userId = currentUserState.value?.id ?: return
        val dateIso = selectedDateFlow.value.toString()
        val resolvedSleep = sleepHours ?: uiState.value.dailyNote?.sleepHours
        viewModelScope.launch {
            repository.upsertDailyNote(userId, dateIso, resolvedSleep, energyLevel, mood, noteText)
            feedbackFlow.value = "Заметка за день сохранена"
        }
    }

    fun deleteDailyNote() {
        val userId = currentUserState.value?.id ?: return
        val dateIso = selectedDateFlow.value.toString()
        val existingSleep = uiState.value.dailyNote?.sleepHours
        viewModelScope.launch {
            if (existingSleep != null) {
                repository.upsertDailyNote(userId, dateIso, existingSleep, null, null, "")
            } else {
                repository.deleteDailyNote(userId, dateIso)
            }
            feedbackFlow.value = "Заметка удалена"
        }
    }

    fun saveSleep(sleepHours: Double?) {
        val userId = currentUserState.value?.id ?: return
        val dateIso = selectedDateFlow.value.toString()
        val cur = uiState.value.dailyNote
        viewModelScope.launch {
            if (sleepHours == null && cur != null && cur.mood.isNullOrBlank() && cur.energyLevel == null && cur.noteText.isBlank()) {
                repository.deleteDailyNote(userId, dateIso)
            } else {
                repository.upsertDailyNote(
                    userId = userId,
                    dateIso = dateIso,
                    sleepHours = sleepHours,
                    energyLevel = cur?.energyLevel,
                    mood = cur?.mood,
                    noteText = cur?.noteText.orEmpty()
                )
            }
            feedbackFlow.value = if (sleepHours != null) "Данные о сне сохранены" else "Запись сна сброшена"
        }
    }

    fun addWater(amountMl: Int) {
        val userId = currentUserState.value?.id ?: return
        val dateIso = selectedDateFlow.value.toString()
        viewModelScope.launch {
            repository.addWater(userId, dateIso, amountMl)
            feedbackFlow.value = "+$amountMl мл воды"
        }
    }

    fun setWaterTotal(amountMl: Int) {
        val userId = currentUserState.value?.id ?: return
        val dateIso = selectedDateFlow.value.toString()
        val safeMl = amountMl.coerceIn(0, 5000)
        viewModelScope.launch {
            repository.setWaterTotal(userId, dateIso, safeMl)
            feedbackFlow.value = "Вода: $safeMl мл"
        }
    }

    fun adjustWater(deltaMl: Int) {
        val next = (uiState.value.waterTotalMl + deltaMl).coerceIn(0, 5000)
        setWaterTotal(next)
    }

    fun undoLastWaterLog() {
        val lastLog = uiState.value.waterLogs.firstOrNull() ?: return
        viewModelScope.launch {
            repository.deleteWaterLog(lastLog.id)
            feedbackFlow.value = "Убрано ${lastLog.amountMl} мл воды"
        }
    }

    fun deleteWaterLog(id: Long) {
        viewModelScope.launch {
            repository.deleteWaterLog(id)
        }
    }
}
