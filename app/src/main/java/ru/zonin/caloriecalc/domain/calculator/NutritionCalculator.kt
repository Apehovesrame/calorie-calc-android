package ru.zonin.caloriecalc.domain.calculator

import ru.zonin.caloriecalc.domain.model.ActivityLevel
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.WorkoutIntensity
import ru.zonin.caloriecalc.domain.model.WorkoutType
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Сводные показатели пищевой ценности (КБЖУ и клетчатка).
 *
 * @property calories Калорийность (ккал).
 * @property protein Белки (г).
 * @property fat Жиры (г).
 * @property carbs Углеводы (г).
 * @property fiber Пищевые волокна / клетчатка (г).
 * @property weightGrams Масса порции или продукта (г).
 */
data class NutritionSummary(
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val fat: Double = 0.0,
    val carbs: Double = 0.0,
    val fiber: Double = 0.0,
    val weightGrams: Double = 0.0
) {
    operator fun plus(other: NutritionSummary): NutritionSummary = NutritionSummary(
        calories = calories + other.calories,
        protein = protein + other.protein,
        fat = fat + other.fat,
        carbs = carbs + other.carbs,
        fiber = fiber + other.fiber,
        weightGrams = weightGrams + other.weightGrams
    )
}

/**
 * Результат расчёта индивидуальных суточных норм пользователя.
 *
 * @property caloriesTarget Целевая суточная калорийность (ккал).
 * @property proteinTargetG Суточная норма белков (г).
 * @property fatTargetG Суточная норма жиров (г).
 * @property carbsTargetG Суточная норма углеводов (г).
 * @property waterTargetMl Рекомендуемая норма воды (мл).
 * @property bmr Базовый уровень метаболизма (ккал/сут).
 * @property tdee Общий суточный расход энергии с учётом активности (ккал/сут).
 */
data class DailyTargetsResult(
    val caloriesTarget: Int,
    val proteinTargetG: Int,
    val fatTargetG: Int,
    val carbsTargetG: Int,
    val waterTargetMl: Int,
    val bmr: Int,
    val tdee: Int
)

/**
 * Категория индекса массы тела (ИМТ) по классификации ВОЗ.
 *
 * @property title Наименование категории на русском языке.
 * @property advice Краткая рекомендация по результату.
 * @property severityLevel Уровень отклонения от нормы (0 — норма, 1 — умеренное, 2 — выраженное).
 */
enum class BmiCategory(
    val title: String,
    val advice: String,
    val severityLevel: Int
) {
    SEVERE_DEFICIT("Выраженный дефицит массы", "Рекомендуется профицит калорий и консультация специалиста", 2),
    UNDERWEIGHT("Недостаточная масса тела", "Полезен мягкий профицит калорий и силовые тренировки", 1),
    NORMAL("Нормальная масса тела", "Отличный показатель! Поддерживайте сбалансированный рацион", 0),
    OVERWEIGHT("Избыточная масса тела", "Рекомендуется умеренный дефицит калорий и больше активности", 1),
    OBESE_1("Ожирение I степени", "Плавный дефицит −15% и регулярный учёт КБЖУ помогут снизить вес", 2),
    OBESE_2("Ожирение II степени", "Сфокусируйтесь на дефиците калорий и постепенной активности", 2),
    OBESE_3("Ожирение III степени", "Желательно наблюдение врача и мягкая коррекция рациона", 2)
}

/**
 * Результат расчёта индекса массы тела (ИМТ).
 *
 * @property bmi Числовое значение ИМТ (кг/м²).
 * @property category Категория ВОЗ.
 * @property minIdealWeightKg Нижняя граница нормального веса для указанного роста (кг).
 * @property maxIdealWeightKg Верхняя граница нормального веса для указанного роста (кг).
 */
data class BmiResult(
    val bmi: Double,
    val category: BmiCategory,
    val minIdealWeightKg: Double,
    val maxIdealWeightKg: Double
)

/**
 * Детализированная пищевая ценность рецепта из конструктора.
 *
 * @property total Суммарное КБЖУ всего приготовленного блюда.
 * @property per100g КБЖУ в пересчёте на 100 г блюда.
 * @property perServing КБЖУ в одной порции.
 */
data class RecipeNutritionResult(
    val total: NutritionSummary,
    val per100g: NutritionSummary,
    val perServing: NutritionSummary
)

/**
 * Автоматический индекс качества дня «Индекс питания» (0–100 баллов).
 */
data class DailyNutritionScore(
    val score: Int,
    val label: String,
    val calorieScore: Int,
    val macroScore: Int,
    val waterScore: Int,
    val fiberScore: Int
)

/**
 * Прогноз достижения целевого веса на основе среднего дефицита/профицита калорий.
 */
data class GoalForecastResult(
    val daysToGoal: Int? = null,
    val forecastDateIso: String? = null,
    val summary: String
)

/**
 * Модуль расчёта норм ККБЖУ, пищевой ценности продуктов, рецептов и ИМТ.
 */
object NutritionCalculator {

    /**
     * Вычисляет возраст полных лет по дате рождения в формате ISO (`yyyy-MM-dd`).
     */
    fun calculateAgeYears(
        birthDateIso: String,
        referenceDate: LocalDate = LocalDate.now()
    ): Int {
        return runCatching {
            val birthDate = LocalDate.parse(birthDateIso)
            Period.between(birthDate, referenceDate).years.coerceIn(12, 110)
        }.getOrDefault(23)
    }

    /**
     * Рассчитывает суточную норму калорий, КБЖУ и воды по формуле Миффлина — Сан Жеора.
     */
    fun calculateDailyTargets(
        gender: Gender,
        ageYears: Int,
        heightCm: Int,
        weightKg: Double,
        activityLevel: ActivityLevel,
        goal: FitnessGoal
    ): DailyTargetsResult {
        val safeWeight = weightKg.coerceIn(30.0, 300.0)
        val safeHeight = heightCm.coerceIn(100, 250)
        val safeAge = ageYears.coerceIn(12, 110)

        val genderOffset = if (gender == Gender.MALE) 5.0 else -161.0
        val bmr = (10.0 * safeWeight + 6.25 * safeHeight - 5.0 * safeAge + genderOffset).roundToInt()
        val tdee = (bmr * activityLevel.factor).roundToInt()

        val minSafeCalories = if (gender == Gender.MALE) 1400 else 1200
        val targetCalories = (tdee * goal.calorieMultiplier)
            .roundToInt()
            .coerceAtLeast(minSafeCalories)

        val (proteinPct, fatPct, carbsPct) = when (goal) {
            FitnessGoal.LOSE_WEIGHT -> Triple(30, 30, 40)
            FitnessGoal.MAINTAIN -> Triple(27, 28, 45)
            FitnessGoal.GAIN_MUSCLE -> Triple(28, 25, 47)
        }

        val (proteinG, fatG, carbsG) = calculateMacrosFromCaloriesAndPercent(
            calories = targetCalories,
            proteinPct = proteinPct,
            fatPct = fatPct,
            carbsPct = carbsPct
        )

        val waterTargetMl = (((safeWeight * 30.0) / 50.0).roundToInt() * 50).coerceIn(1500, 4000)

        return DailyTargetsResult(
            caloriesTarget = targetCalories,
            proteinTargetG = proteinG,
            fatTargetG = fatG,
            carbsTargetG = carbsG,
            waterTargetMl = waterTargetMl,
            bmr = bmr,
            tdee = tdee
        )
    }

    /**
     * Переводит процентное соотношение Б/Ж/У в граммы исходя из целевой калорийности.
     *
     * Белки = 4 ккал/г, Жиры = 9 ккал/г, Углеводы = 4 ккал/г.
     */
    fun calculateMacrosFromCaloriesAndPercent(
        calories: Int,
        proteinPct: Int,
        fatPct: Int,
        carbsPct: Int
    ): Triple<Int, Int, Int> {
        val proteinG = ((calories * (proteinPct / 100.0)) / 4.0).roundToInt()
        val fatG = ((calories * (fatPct / 100.0)) / 9.0).roundToInt()
        val carbsG = ((calories * (carbsPct / 100.0)) / 4.0).roundToInt()
        return Triple(proteinG, fatG, carbsG)
    }

    /**
     * Вычисляет индекс массы тела (ИМТ) и диапазон здорового веса для роста пользователя.
     */
    fun calculateBmi(weightKg: Double, heightCm: Int): BmiResult {
        val heightM = (heightCm.coerceIn(100, 250) / 100.0)
        val heightSq = heightM.pow(2)
        val rawBmi = weightKg.coerceIn(20.0, 350.0) / heightSq
        val roundedBmi = (rawBmi * 10.0).roundToInt() / 10.0

        val category = when {
            rawBmi < 16.0 -> BmiCategory.SEVERE_DEFICIT
            rawBmi < 18.5 -> BmiCategory.UNDERWEIGHT
            rawBmi < 25.0 -> BmiCategory.NORMAL
            rawBmi < 30.0 -> BmiCategory.OVERWEIGHT
            rawBmi < 35.0 -> BmiCategory.OBESE_1
            rawBmi < 40.0 -> BmiCategory.OBESE_2
            else -> BmiCategory.OBESE_3
        }

        val minIdeal = ((18.5 * heightSq) * 10.0).roundToInt() / 10.0
        val maxIdeal = ((24.9 * heightSq) * 10.0).roundToInt() / 10.0

        return BmiResult(
            bmi = roundedBmi,
            category = category,
            minIdealWeightKg = minIdeal,
            maxIdealWeightKg = maxIdeal
        )
    }

    /**
     * Вычисляет пищевую ценность заданной массы продукта (по КБЖУ на 100 г).
     */
    fun calculateFoodPortion(
        caloriesPer100g: Double,
        proteinPer100g: Double,
        fatPer100g: Double,
        carbsPer100g: Double,
        fiberPer100g: Double = 0.0,
        weightGrams: Double
    ): NutritionSummary {
        val factor = weightGrams.coerceAtLeast(0.0) / 100.0
        return NutritionSummary(
            calories = round1(caloriesPer100g * factor),
            protein = round1(proteinPer100g * factor),
            fat = round1(fatPer100g * factor),
            carbs = round1(carbsPer100g * factor),
            fiber = round1(fiberPer100g * factor),
            weightGrams = round1(weightGrams.coerceAtLeast(0.0))
        )
    }

    /**
     * Автоматически рассчитывает итоговую калорийность и КБЖУ блюда для конструктора рецептов.
     *
     * @param ingredients Список пар: `(КБЖУ ингредиента на 100 г, масса в граммах)`.
     * @param servingsCount Количество порций, на которое делится готовое блюдо.
     */
    fun calculateRecipeNutrition(
        ingredients: List<Pair<NutritionSummary, Double>>,
        servingsCount: Int
    ): RecipeNutritionResult {
        val safeServings = servingsCount.coerceAtLeast(1)
        var totalCal = 0.0
        var totalProt = 0.0
        var totalFat = 0.0
        var totalCarbs = 0.0
        var totalFiber = 0.0
        var totalWeight = 0.0

        ingredients.forEach { (per100, grams) ->
            val safeGrams = grams.coerceAtLeast(0.0)
            val factor = safeGrams / 100.0
            totalCal += per100.calories * factor
            totalProt += per100.protein * factor
            totalFat += per100.fat * factor
            totalCarbs += per100.carbs * factor
            totalFiber += per100.fiber * factor
            totalWeight += safeGrams
        }

        val total = NutritionSummary(
            calories = round1(totalCal),
            protein = round1(totalProt),
            fat = round1(totalFat),
            carbs = round1(totalCarbs),
            fiber = round1(totalFiber),
            weightGrams = round1(totalWeight)
        )

        val per100g = if (totalWeight > 0.0) {
            val scale = 100.0 / totalWeight
            NutritionSummary(
                calories = round1(totalCal * scale),
                protein = round1(totalProt * scale),
                fat = round1(totalFat * scale),
                carbs = round1(totalCarbs * scale),
                fiber = round1(totalFiber * scale),
                weightGrams = 100.0
            )
        } else {
            NutritionSummary(weightGrams = 100.0)
        }

        val perServing = NutritionSummary(
            calories = round1(totalCal / safeServings),
            protein = round1(totalProt / safeServings),
            fat = round1(totalFat / safeServings),
            carbs = round1(totalCarbs / safeServings),
            fiber = round1(totalFiber / safeServings),
            weightGrams = round1(totalWeight / safeServings)
        )

        return RecipeNutritionResult(
            total = total,
            per100g = per100g,
            perServing = perServing
        )
    }

    /**
     * Распределяет суточную норму калорий по приёмам пищи согласно процентным квотам.
     */
    fun distributeMealCalories(
        dailyCalories: Int,
        distribution: Map<MealType, Int>
    ): Map<MealType, Int> {
        return MealType.entries.associateWith { mealType ->
            val pct = distribution[mealType] ?: mealType.defaultPercent
            (dailyCalories * (pct / 100.0)).roundToInt()
        }
    }

    /** Возвращает стандартное распределение калорий по приёмам пищи (30 / 40 / 20 / 10). */
    fun defaultMealDistribution(): Map<MealType, Int> =
        MealType.entries.associateWith { it.defaultPercent }

    /**
     * Пропорционально перераспределяет проценты между включёнными приёмами пищи при переключении тумблера.
     */
    fun rebalanceOnMealToggle(
        enabledMeals: Set<MealType>,
        toggledMeal: MealType,
        enabled: Boolean,
        currentDistribution: Map<MealType, Int>
    ): Pair<Set<MealType>, Map<MealType, Int>> {
        if (!enabled && toggledMeal in enabledMeals && enabledMeals.size <= 1) {
            return enabledMeals to currentDistribution
        }
        val nextEnabled = if (enabled) enabledMeals + toggledMeal else enabledMeals - toggledMeal
        if (nextEnabled.size == 1) {
            val sole = nextEnabled.first()
            return nextEnabled to MealType.entries.associateWith { if (it == sole) 100 else 0 }
        }
        val seedWeight: (MealType) -> Double = { meal ->
            if (meal.defaultPercent > 0) meal.defaultPercent.toDouble() else 15.0
        }
        if (!enabled) {
            val weights = nextEnabled.associateWith { meal ->
                (currentDistribution[meal] ?: 0).takeIf { it > 0 }?.toDouble() ?: seedWeight(meal)
            }
            val scaled = allocateRoundedPercentages(weights, 100)
            val result = MealType.entries.associateWith { if (it in nextEnabled) (scaled[it] ?: 0) else 0 }
            return nextEnabled to result
        }
        val totalDef = nextEnabled.sumOf { seedWeight(it) }.coerceAtLeast(1.0)
        val desiredNew = ((seedWeight(toggledMeal) / totalDef) * 100.0)
            .roundToInt()
            .coerceIn(5, 95)
        val oldActive = enabledMeals - toggledMeal
        val oldWeights = oldActive.associateWith { meal ->
            (currentDistribution[meal] ?: 0).takeIf { it > 0 }?.toDouble() ?: seedWeight(meal)
        }
        val scaledOld = allocateRoundedPercentages(oldWeights, 100 - desiredNew)
        val result = MealType.entries.associateWith { meal ->
            when {
                meal == toggledMeal -> desiredNew
                meal in oldActive -> scaledOld[meal] ?: 0
                else -> 0
            }
        }
        return nextEnabled to result
    }

    /**
     * Пересчитывает проценты остальных активных приёмов пищи при ручном изменении доли одного приёма.
     */
    fun rebalanceOnMealPercentEdit(
        editedMeal: MealType,
        newPercent: Int,
        enabledMeals: Set<MealType>,
        currentDistribution: Map<MealType, Int>
    ): Pair<Set<MealType>, Map<MealType, Int>> {
        if (newPercent <= 0) {
            return rebalanceOnMealToggle(enabledMeals + editedMeal, editedMeal, false, currentDistribution)
        }
        val nextEnabled = enabledMeals + editedMeal
        val peers = nextEnabled - editedMeal
        if (peers.isEmpty()) {
            return nextEnabled to MealType.entries.associateWith { if (it == editedMeal) 100 else 0 }
        }
        val clamped = newPercent.coerceIn(1, (100 - peers.size).coerceAtLeast(1))
        val peerWeights = peers.associateWith { meal ->
            (currentDistribution[meal] ?: 0).takeIf { it > 0 }?.toDouble()
                ?: (if (meal.defaultPercent > 0) meal.defaultPercent.toDouble() else 15.0)
        }
        val scaledPeers = allocateRoundedPercentages(peerWeights, 100 - clamped)
        val result = MealType.entries.associateWith { meal ->
            when {
                meal == editedMeal -> clamped
                meal in peers -> scaledPeers[meal] ?: 0
                else -> 0
            }
        }
        return nextEnabled to result
    }

    private fun allocateRoundedPercentages(weights: Map<MealType, Double>, targetSum: Int): Map<MealType, Int> {
        if (weights.isEmpty() || targetSum <= 0) return weights.keys.associateWith { 0 }
        val totalWeight = weights.values.sum().takeIf { it > 0.0 } ?: weights.size.toDouble()
        val exact = weights.mapValues { (_, w) -> (w / totalWeight) * targetSum }
        val floored = exact.mapValues { (_, v) -> kotlin.math.floor(v).toInt() }.toMutableMap()
        var remainder = targetSum - floored.values.sum()
        val order = exact.entries.sortedByDescending { it.value - kotlin.math.floor(it.value) }.map { it.key }
        var idx = 0
        while (remainder > 0 && order.isNotEmpty()) {
            val key = order[idx % order.size]
            floored[key] = (floored[key] ?: 0) + 1
            remainder--
            idx++
        }
        return floored
    }

    /**
     * Вычисляет сожжённые калории для тренировки по формуле MET × масса × длительность(ч).
     */
    fun calculateActivityCalories(
        workoutType: WorkoutType,
        durationMin: Int,
        weightKg: Double,
        intensity: WorkoutIntensity = WorkoutIntensity.MODERATE
    ): Double {
        val safeWeight = weightKg.coerceIn(30.0, 300.0)
        val safeMin = durationMin.coerceIn(1, 600)
        val effectiveMet = if (workoutType == WorkoutType.OTHER) intensity.met else workoutType.met
        return round1(effectiveMet * safeWeight * (safeMin / 60.0))
    }

    /**
     * Вычисляет индекс питания (0–100): 40 баллов калории, 30 БЖУ, 15 вода, 15 клетчатка.
     */
    fun calculateDailyNutritionScore(
        consumedCalories: Double,
        targetCalories: Int,
        burnedCalories: Double,
        proteinG: Double,
        proteinTargetG: Int,
        fatG: Double,
        fatTargetG: Int,
        carbsG: Double,
        carbsTargetG: Int,
        fiberG: Double,
        waterMl: Int,
        waterTargetMl: Int,
        hasEntries: Boolean
    ): DailyNutritionScore {
        if (!hasEntries && waterMl <= 0) {
            return DailyNutritionScore(0, "Нет данных за день", 0, 0, 0, 0)
        }
        val effectiveTarget = (targetCalories + burnedCalories.coerceAtLeast(0.0)).coerceAtLeast(800.0)
        var calScore = 0
        var macroScore = 0
        if (hasEntries) {
            val calDiff = (abs((consumedCalories / effectiveTarget) - 1.0) - 0.10).coerceAtLeast(0.0)
            calScore = (40.0 * (1.0 - calDiff / 0.40).coerceAtLeast(0.0)).roundToInt()

            val pScore = macroPartScore(proteinG, proteinTargetG)
            val fScore = macroPartScore(fatG, fatTargetG)
            val cScore = macroPartScore(carbsG, carbsTargetG)
            macroScore = (pScore + fScore + cScore).roundToInt()
        }
        val waterScore = (15.0 * (waterMl / waterTargetMl.coerceAtLeast(500).toDouble()).coerceIn(0.0, 1.0)).roundToInt()
        val fiberScore = (15.0 * (fiberG / 30.0).coerceIn(0.0, 1.0)).roundToInt()
        val total = (calScore + macroScore + waterScore + fiberScore).coerceIn(0, 100)
        val label = when {
            total >= 85 -> "Отлично"
            total >= 65 -> "Хорошо"
            total >= 40 -> "Удовлетворительно"
            else -> "Коррекция"
        }
        return DailyNutritionScore(total, label, calScore, macroScore, waterScore, fiberScore)
    }

    private fun macroPartScore(actualG: Double, targetG: Int): Double {
        if (targetG <= 0) return 10.0
        val ratio = actualG / targetG.toDouble()
        val diff = (abs(ratio - 1.0) - 0.15).coerceAtLeast(0.0)
        return 10.0 * (1.0 - diff / 0.45).coerceAtLeast(0.0)
    }

    /**
     * Считает непрерывную серию дней ведения дневника (стрик).
     */
    fun calculateStreakDays(loggedDatesIso: Set<String>, today: LocalDate = LocalDate.now()): Int {
        var streak = 0
        var cursor = if (today.toString() in loggedDatesIso) today else today.minusDays(1)
        while (cursor.toString() in loggedDatesIso) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /**
     * Прогнозирует дату достижения целевого веса (7700 ккал ≈ 1 кг).
     */
    fun calculateGoalForecast(
        currentWeightKg: Double,
        targetWeightKg: Double,
        tdeeKcal: Int,
        loggedDayNetCalories: List<Double>,
        referenceDate: LocalDate = LocalDate.now()
    ): GoalForecastResult {
        val diff = currentWeightKg - targetWeightKg
        if (abs(diff) <= 0.2) {
            return GoalForecastResult(0, referenceDate.toString(), "Цель по весу достигнута")
        }
        if (loggedDayNetCalories.size < 2) {
            return GoalForecastResult(summary = "Ведите дневник от 2 дней для прогноза даты цели")
        }
        val avgNet = loggedDayNetCalories.average()
        val dailyDelta = avgNet - tdeeKcal
        val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("ru"))

        return if (diff > 0.2) {
            if (dailyDelta >= -50.0) {
                GoalForecastResult(summary = "По последним дням нет дефицита калорий")
            } else {
                val days = ceil((diff * 7700.0) / (-dailyDelta)).toInt().coerceIn(1, 730)
                val targetDate = referenceDate.plusDays(days.toLong())
                GoalForecastResult(
                    daysToGoal = days,
                    forecastDateIso = targetDate.toString(),
                    summary = "Прогноз цели (${String.format(Locale.US, "%.1f", targetWeightKg)} кг): ~${targetDate.format(fmt)} ($days дн.)"
                )
            }
        } else {
            val toGain = -diff
            if (dailyDelta <= 50.0) {
                GoalForecastResult(summary = "По последним дням нет профицита калорий")
            } else {
                val days = ceil((toGain * 7700.0) / dailyDelta).toInt().coerceIn(1, 730)
                val targetDate = referenceDate.plusDays(days.toLong())
                GoalForecastResult(
                    daysToGoal = days,
                    forecastDateIso = targetDate.toString(),
                    summary = "Прогноз цели (${String.format(Locale.US, "%.1f", targetWeightKg)} кг): ~${targetDate.format(fmt)} ($days дн.)"
                )
            }
        }
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
