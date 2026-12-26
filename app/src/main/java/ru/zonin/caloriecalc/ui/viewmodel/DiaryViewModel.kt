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
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeEntity
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.local.entity.WaterLogEntity
import ru.zonin.caloriecalc.data.repository.CalorieRepository
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.calculator.NutritionSummary
import ru.zonin.caloriecalc.domain.model.MealType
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
    val waterLogs: List<WaterLogEntity> = emptyList()
)

/**
 * Состояние главного экрана «Дневник питания».
 */
data class DiaryUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val consumedTotal: NutritionSummary = NutritionSummary(),
    val waterTotalMl: Int = 0,
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val meals: List<MealSectionUi> = emptyList(),
    val recentHistory: List<DiaryEntryEntity> = emptyList(),
    val feedbackMessage: String? = null
)

/**
 * ViewModel ведения дневника питания, водного баланса и быстрого добавления блюд.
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

    private val dayDataFlow = combine(
        entriesFlow,
        waterTotalFlow,
        waterLogsFlow
    ) { entries, waterTotal, waterLogs ->
        DayLogsBundle(entries, waterTotal, waterLogs)
    }

    private val entries14dFlow = currentUserState.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else {
            val end = LocalDate.now()
            val start = end.minusDays(14)
            repository.observeEntriesInRange(user.id, start.toString(), end.toString())
        }
    }

    val uiState: StateFlow<DiaryUiState> = combine(
        currentUserState,
        selectedDateFlow,
        dayDataFlow,
        entries14dFlow,
        feedbackFlow
    ) { user, date, dayBundle, history14d, feedback ->
        val entries = dayBundle.entries

        val distinctHistory = history14d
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

        DiaryUiState(
            selectedDate = date,
            consumedTotal = total,
            waterTotalMl = dayBundle.waterTotal,
            waterLogs = dayBundle.waterLogs,
            meals = mealSections,
            recentHistory = distinctHistory,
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
