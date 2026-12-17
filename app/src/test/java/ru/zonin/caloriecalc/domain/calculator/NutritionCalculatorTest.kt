package ru.zonin.caloriecalc.domain.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zonin.caloriecalc.domain.model.ActivityLevel
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.WorkoutType
import java.time.LocalDate

/**
 * Модульные тесты для [NutritionCalculator].
 *
 * Проверяют расчёты нормы калорий по формуле Миффлина — Сан Жеора, расчёт КБЖУ
 * для порций и конструктора рецептов, распределение приёмов пищи и вычисление ИМТ.
 */
class NutritionCalculatorTest {

    @Test
    fun `calculateAgeYears computes exact full years`() {
        val age = NutritionCalculator.calculateAgeYears(
            birthDateIso = "2003-02-05",
            referenceDate = LocalDate.of(2026, 11, 25)
        )
        assertEquals(23, age)
    }

    @Test
    fun `calculateDailyTargets applies goal multiplier and safe macro split`() {
        val maintain = NutritionCalculator.calculateDailyTargets(
            gender = Gender.MALE,
            ageYears = 23,
            heightCm = 181,
            weightKg = 78.0,
            activityLevel = ActivityLevel.MODERATE,
            goal = FitnessGoal.MAINTAIN
        )
        val lose = NutritionCalculator.calculateDailyTargets(
            gender = Gender.MALE,
            ageYears = 23,
            heightCm = 181,
            weightKg = 78.0,
            activityLevel = ActivityLevel.MODERATE,
            goal = FitnessGoal.LOSE_WEIGHT
        )
        val gain = NutritionCalculator.calculateDailyTargets(
            gender = Gender.MALE,
            ageYears = 23,
            heightCm = 181,
            weightKg = 78.0,
            activityLevel = ActivityLevel.MODERATE,
            goal = FitnessGoal.GAIN_MUSCLE
        )

        assertTrue(lose.caloriesTarget < maintain.caloriesTarget)
        assertTrue(maintain.caloriesTarget < gain.caloriesTarget)
        assertEquals(2350, maintain.waterTargetMl)
        assertTrue(lose.proteinTargetG > 0 && lose.fatTargetG > 0 && lose.carbsTargetG > 0)
    }

    @Test
    fun `calculateDailyTargets enforces minimum safe calories for female`() {
        val result = NutritionCalculator.calculateDailyTargets(
            gender = Gender.FEMALE,
            ageYears = 45,
            heightCm = 150,
            weightKg = 42.0,
            activityLevel = ActivityLevel.SEDENTARY,
            goal = FitnessGoal.LOSE_WEIGHT
        )
        assertTrue(result.caloriesTarget >= 1200)
    }

    @Test
    fun `calculateBmi classifies normal and overweight ranges correctly`() {
        val normal = NutritionCalculator.calculateBmi(weightKg = 72.0, heightCm = 181)
        assertEquals(22.0, normal.bmi, 0.2)
        assertEquals(BmiCategory.NORMAL, normal.category)
        assertTrue(normal.minIdealWeightKg < normal.maxIdealWeightKg)

        val overweight = NutritionCalculator.calculateBmi(weightKg = 90.0, heightCm = 175)
        assertEquals(BmiCategory.OVERWEIGHT, overweight.category)
    }

    @Test
    fun `calculateFoodPortion scales per-100g nutrition accurately`() {
        val portion = NutritionCalculator.calculateFoodPortion(
            caloriesPer100g = 116.0,
            proteinPer100g = 2.8,
            fatPer100g = 0.4,
            carbsPer100g = 24.6,
            fiberPer100g = 0.4,
            weightGrams = 250.0
        )
        assertEquals(290.0, portion.calories, 0.1)
        assertEquals(7.0, portion.protein, 0.1)
        assertEquals(1.0, portion.fat, 0.1)
        assertEquals(61.5, portion.carbs, 0.1)
        assertEquals(250.0, portion.weightGrams, 0.1)
    }

    @Test
    fun `calculateRecipeNutrition aggregates total per100g and perServing`() {
        val chicken = NutritionSummary(calories = 165.0, protein = 31.0, fat = 3.6, carbs = 0.0)
        val rice = NutritionSummary(calories = 344.0, protein = 6.7, fat = 0.7, carbs = 78.9)

        val result = NutritionCalculator.calculateRecipeNutrition(
            ingredients = listOf(chicken to 200.0, rice to 100.0),
            servingsCount = 2
        )

        assertEquals(300.0, result.total.weightGrams, 0.1)
        assertEquals(674.0, result.total.calories, 0.1)
        assertEquals(68.7, result.total.protein, 0.1)
        assertEquals(337.0, result.perServing.calories, 0.1)
        assertEquals(150.0, result.perServing.weightGrams, 0.1)
        assertEquals(224.7, result.per100g.calories, 0.2)
    }

    @Test
    fun `distributeMealCalories sums accurately around daily target`() {
        val distributed = NutritionCalculator.distributeMealCalories(
            dailyCalories = 2000,
            distribution = mapOf(
                MealType.BREAKFAST to 30,
                MealType.LUNCH to 40,
                MealType.DINNER to 20,
                MealType.SNACK to 10
            )
        )
        assertEquals(600, distributed[MealType.BREAKFAST])
        assertEquals(800, distributed[MealType.LUNCH])
        assertEquals(400, distributed[MealType.DINNER])
        assertEquals(200, distributed[MealType.SNACK])
    }

    @Test
    fun `activityCalories dailyNutritionScore streakDays and forecast compute accurately`() {
        val burned = NutritionCalculator.calculateActivityCalories(WorkoutType.RUNNING, 30, 80.0)
        assertEquals(340.0, burned, 0.5)

        val perfectScore = NutritionCalculator.calculateDailyNutritionScore(
            consumedCalories = 2000.0,
            targetCalories = 2000,
            burnedCalories = 0.0,
            proteinG = 140.0,
            proteinTargetG = 140,
            fatG = 65.0,
            fatTargetG = 65,
            carbsG = 220.0,
            carbsTargetG = 220,
            fiberG = 30.0,
            waterMl = 2000,
            waterTargetMl = 2000,
            hasEntries = true
        )
        assertEquals(100, perfectScore.score)
        assertEquals("Отлично", perfectScore.label)

        val today = LocalDate.of(2026, 11, 30)
        val streak = NutritionCalculator.calculateStreakDays(
            setOf(today.toString(), today.minusDays(1).toString(), today.minusDays(2).toString()),
            today
        )
        assertEquals(3, streak)

        val forecast = NutritionCalculator.calculateGoalForecast(
            currentWeightKg = 80.0,
            targetWeightKg = 75.0,
            tdeeKcal = 2400,
            loggedDayNetCalories = listOf(1700.0, 1800.0, 1750.0),
            referenceDate = today
        )
        assertTrue((forecast.daysToGoal ?: 0) > 0)
        assertTrue(forecast.forecastDateIso != null)
    }

    @Test
    fun `rebalanceOnMealToggle and manual edit always maintain sum of 100`() {
        val defaults = NutritionCalculator.defaultMealDistribution()
        assertEquals(100, defaults.values.sum())

        val (afterDisable, distAfterDisable) = NutritionCalculator.rebalanceOnMealToggle(
            enabledMeals = MealType.defaultEnabledSet,
            toggledMeal = MealType.SNACK,
            enabled = false,
            currentDistribution = defaults
        )
        assertEquals(setOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER), afterDisable)
        assertEquals(0, distAfterDisable[MealType.SNACK])
        assertEquals(100, distAfterDisable.values.sum())

        val (afterReenable, distAfterReenable) = NutritionCalculator.rebalanceOnMealToggle(
            enabledMeals = afterDisable,
            toggledMeal = MealType.SNACK,
            enabled = true,
            currentDistribution = distAfterDisable
        )
        assertEquals(MealType.defaultEnabledSet, afterReenable)
        assertEquals(100, distAfterReenable.values.sum())
        assertEquals(30, distAfterReenable[MealType.BREAKFAST])
        assertEquals(40, distAfterReenable[MealType.LUNCH])
        assertEquals(20, distAfterReenable[MealType.DINNER])
        assertEquals(10, distAfterReenable[MealType.SNACK])

        // Подключаем 5-й и 6-й приёмы пищи — сумма остаётся 100%
        val (fiveMeals, distFive) = NutritionCalculator.rebalanceOnMealToggle(
            enabledMeals = afterReenable,
            toggledMeal = MealType.SECOND_BREAKFAST,
            enabled = true,
            currentDistribution = distAfterReenable
        )
        assertEquals(5, fiveMeals.size)
        assertEquals(100, distFive.values.sum())

        val (sixMeals, distSix) = NutritionCalculator.rebalanceOnMealToggle(
            enabledMeals = fiveMeals,
            toggledMeal = MealType.AFTERNOON_SNACK,
            enabled = true,
            currentDistribution = distFive
        )
        assertEquals(6, sixMeals.size)
        assertEquals(100, distSix.values.sum())

        val (_, distManual) = NutritionCalculator.rebalanceOnMealPercentEdit(
            editedMeal = MealType.BREAKFAST,
            newPercent = 50,
            enabledMeals = MealType.defaultEnabledSet,
            currentDistribution = defaults
        )
        assertEquals(50, distManual[MealType.BREAKFAST])
        assertEquals(100, distManual.values.sum())
    }
}
