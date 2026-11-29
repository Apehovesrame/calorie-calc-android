package ru.zonin.caloriecalc.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zonin.caloriecalc.data.remote.SpringSyncMappers.toLocalEntity
import ru.zonin.caloriecalc.data.remote.SpringSyncMappers.toLocalUserEntity
import ru.zonin.caloriecalc.domain.model.CategoryType
import ru.zonin.caloriecalc.domain.model.DiaryItemType
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.UserRole

/**
 * Модульные тесты для мапперов и утилит синхронизации с Spring Boot ([SpringSyncMappers]).
 */
class SpringSyncMappersTest {

    @Test
    fun `toBearerHeader adds prefix cleanly without duplication`() {
        assertEquals("Bearer abc.def", SpringSyncMappers.toBearerHeader("  abc.def "))
        assertEquals("Bearer xyz", SpringSyncMappers.toBearerHeader("Bearer xyz"))
    }

    @Test
    fun `parseSpringErrorMessage extracts message from ApiErrorResponse JSON`() {
        val json = """{"status":401,"error":"Ошибка авторизации","message":"Неверный email или пароль"}"""
        assertEquals("Неверный email или пароль", SpringSyncMappers.parseSpringErrorMessage(401, json))
        assertTrue(SpringSyncMappers.parseSpringErrorMessage(403, "not-json").contains("прав"))
    }

    @Test
    fun `computeMacroPercentages always sums to 100 within server 5-80 bounds`() {
        val cases = listOf(
            Triple(150, 70, 220),
            Triple(0, 0, 300),
            Triple(300, 300, 0),
            Triple(0, 0, 0)
        )
        cases.forEach { (p, f, c) ->
            val (pPct, fPct, cPct) = SpringSyncMappers.computeMacroPercentages(p, f, c)
            assertEquals(100, pPct + fPct + cPct)
            assertTrue(pPct in 5..80)
            assertTrue(fPct in 5..80)
            assertTrue(cPct in 5..80)
        }
    }

    @Test
    fun `DTO mappers convert UserProfile, Category, Product and DiaryEntry cleanly`() {
        val userDto = UserProfileDto(
            id = 5L,
            email = "test@mail.ru",
            fullName = "Тест Пользователь",
            role = "ADMIN",
            gender = "FEMALE",
            birthDateIso = "2000-01-10",
            heightCm = 170,
            weightKg = 62.5,
            targetWeightKg = 60.0,
            goal = "LOSE_WEIGHT",
            activityLevel = "ACTIVE",
            dailyCaloriesTarget = 2100,
            proteinTargetG = 140,
            fatTargetG = 65,
            carbsTargetG = 230,
            waterTargetMl = 2100,
            isActive = true
        )
        val localUser = userDto.toLocalUserEntity(localId = 1L, existingPasswordHash = "hash")
        assertEquals(UserRole.ADMIN, localUser.role)
        assertEquals(Gender.FEMALE, localUser.gender)
        assertEquals(FitnessGoal.LOSE_WEIGHT, localUser.goal)

        val catEntity = CategoryDto(3L, "Крупы", "PRODUCT", "grain").toLocalEntity(10L)
        assertEquals(10L, catEntity.id)
        assertEquals(CategoryType.PRODUCT, catEntity.type)

        val diaryEntity = DiaryEntryDto(
            id = 9L,
            dateIso = "2026-11-29",
            timeHhMm = "13:00",
            mealType = "LUNCH",
            itemType = "RECIPE",
            recipeId = 2L,
            itemName = "Суп",
            weightGrams = 300.0,
            calories = 180.0,
            protein = 12.0,
            fat = 5.0,
            carbs = 20.0
        ).toLocalEntity(localUserId = 1L, resolvedRecipeId = 2L)
        assertEquals(MealType.LUNCH, diaryEntity.mealType)
        assertEquals(DiaryItemType.RECIPE, diaryEntity.itemType)
        assertEquals(2L, diaryEntity.recipeId)
    }
}
