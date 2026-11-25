package ru.zonin.caloriecalc.domain.validation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zonin.caloriecalc.domain.model.MealType

/**
 * Модульные тесты для клиентских валидаторов [InputValidators].
 */
class InputValidatorsTest {

    @Test
    fun `validateEmail accepts valid address and rejects invalid`() {
        assertTrue(InputValidators.validateEmail("m.zonin@mail.ru").isValid)
        assertFalse(InputValidators.validateEmail("invalid-email").isValid)
        assertFalse(InputValidators.validateEmail("").isValid)
    }

    @Test
    fun `validatePassword enforces length and alphanumeric characters`() {
        assertTrue(InputValidators.validatePassword("User123").isValid)
        assertFalse(InputValidators.validatePassword("12345").isValid)
        assertFalse(InputValidators.validatePassword("abcdef").isValid)
        assertFalse(InputValidators.validatePassword("123456").isValid)
    }

    @Test
    fun `validateHeightCm and validateWeightKg enforce physiological bounds`() {
        assertTrue(InputValidators.validateHeightCm("181").isValid)
        assertFalse(InputValidators.validateHeightCm("80").isValid)
        assertFalse(InputValidators.validateHeightCm("270").isValid)

        assertTrue(InputValidators.validateWeightKg("76,5").isValid)
        assertFalse(InputValidators.validateWeightKg("20").isValid)
        assertFalse(InputValidators.validateWeightKg("350").isValid)
    }

    @Test
    fun `validateMacroPercentages requires exact sum of 100`() {
        assertTrue(InputValidators.validateMacroPercentages(30, 30, 40).isValid)
        assertFalse(InputValidators.validateMacroPercentages(30, 30, 30).isValid)
        assertFalse(InputValidators.validateMacroPercentages(-10, 60, 50).isValid)
    }

    @Test
    fun `validateMealDistribution requires exact sum of 100`() {
        val valid = mapOf(
            MealType.BREAKFAST to 30,
            MealType.LUNCH to 40,
            MealType.DINNER to 20,
            MealType.SNACK to 10
        )
        val invalid = mapOf(
            MealType.BREAKFAST to 30,
            MealType.LUNCH to 30,
            MealType.DINNER to 20,
            MealType.SNACK to 10
        )
        assertTrue(InputValidators.validateMealDistribution(valid).isValid)
        assertFalse(InputValidators.validateMealDistribution(invalid).isValid)
    }
}
