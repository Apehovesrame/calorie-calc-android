package ru.zonin.caloriecalc.domain.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zonin.caloriecalc.domain.validation.InputValidators

/**
 * Дополнительные модульные тесты граничных случаев калькулятора и валидаторов.
 */
class NutritionCalculatorEdgeTest {

    @Test
    fun `calculateMacrosFromCaloriesAndPercent converts kcal to grams accurately`() {
        val (protein, fat, carbs) = NutritionCalculator.calculateMacrosFromCaloriesAndPercent(
            calories = 2000,
            proteinPct = 30,
            fatPct = 27,
            carbsPct = 43
        )
        assertEquals(150, protein) // 600 / 4
        assertEquals(60, fat)      // 540 / 9
        assertEquals(215, carbs)   // 860 / 4
    }

    @Test
    fun `calculateBmi handles underweight and obesity categories`() {
        val underweight = NutritionCalculator.calculateBmi(weightKg = 48.0, heightCm = 172)
        assertEquals(BmiCategory.UNDERWEIGHT, underweight.category)

        val obese = NutritionCalculator.calculateBmi(weightKg = 115.0, heightCm = 175)
        assertEquals(BmiCategory.OBESE_2, obese.category)
    }

    @Test
    fun `calculateRecipeNutrition with empty ingredients returns zeros safely`() {
        val empty = NutritionCalculator.calculateRecipeNutrition(emptyList(), servingsCount = 2)
        assertEquals(0.0, empty.total.calories, 0.01)
        assertEquals(0.0, empty.perServing.calories, 0.01)
        assertEquals(0.0, empty.per100g.calories, 0.01)
    }

    @Test
    fun `validators verify product nutrient ranges and birth dates`() {
        assertTrue(InputValidators.validateCaloriesPer100g("350").isValid)
        assertTrue(!InputValidators.validateCaloriesPer100g("1100").isValid)
        assertTrue(InputValidators.validateMacroPer100g("23.5", "Белки").isValid)
        assertTrue(!InputValidators.validateMacroPer100g("120", "Белки").isValid)
        assertTrue(InputValidators.validateBirthDateIso("2003-02-05").isValid)
        assertTrue(!InputValidators.validateBirthDateIso("2024-01-01").isValid)
    }
}
