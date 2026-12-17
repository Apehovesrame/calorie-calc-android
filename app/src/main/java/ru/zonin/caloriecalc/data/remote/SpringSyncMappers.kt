package ru.zonin.caloriecalc.data.remote

import com.google.gson.JsonParser
import ru.zonin.caloriecalc.data.local.entity.ActivityLogEntity
import ru.zonin.caloriecalc.data.local.entity.BodyMeasurementEntity
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.DailyNoteEntity
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.local.entity.WaterLogEntity
import ru.zonin.caloriecalc.domain.model.ActivityLevel
import ru.zonin.caloriecalc.domain.model.CategoryType
import ru.zonin.caloriecalc.domain.model.DiaryItemType
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.UserRole
import ru.zonin.caloriecalc.domain.model.WorkoutType
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Утилиты маппинга DTO серверного API `CourseProjectSPRING` в локальные Room-сущности,
 * разбора ошибок `ApiErrorResponse` и расчёта процентных долей КБЖУ.
 */
object SpringSyncMappers {

    /** Возвращает заголовок HTTP `Authorization` в формате `Bearer <jwt>`. */
    fun toBearerHeader(token: String): String {
        val clean = token.trim()
        return if (clean.startsWith("Bearer ", ignoreCase = true)) clean else "Bearer $clean"
    }

    /** Извлекает читаемое сообщение об ошибке из `ApiErrorResponse` сервера Spring Boot. */
    fun parseSpringErrorMessage(httpCode: Int, errorJson: String?): String {
        if (!errorJson.isNullOrBlank()) {
            runCatching {
                val obj = JsonParser.parseString(errorJson).asJsonObject
                val msg = obj.get("message")?.takeIf { !it.isJsonNull }?.asString?.trim()
                if (!msg.isNullOrEmpty()) return msg
            }
        }
        return when (httpCode) {
            401 -> "Неверный email или пароль (или истёк JWT-токен)"
            403 -> "Недостаточно прав или учётная запись заблокирована"
            404 -> "Запрошенный ресурс не найден на сервере"
            409 -> "Конфликт данных на сервере"
            422 -> "Сервер отклонил данные по правилам бизнес-валидации"
            else -> "Ошибка сервера Spring (HTTP $httpCode)"
        }
    }

    /**
     * Вычисляет целочисленные проценты калорийности Б/Ж/У, суммирующиеся ровно в 100%,
     * с учётом серверных ограничений `@Min(5) @Max(80)`.
     */
    fun computeMacroPercentages(proteinTargetG: Int, fatTargetG: Int, carbsTargetG: Int): Triple<Int, Int, Int> {
        val pKcal = (proteinTargetG.coerceAtLeast(0) * 4).toDouble()
        val fKcal = (fatTargetG.coerceAtLeast(0) * 9).toDouble()
        val cKcal = (carbsTargetG.coerceAtLeast(0) * 4).toDouble()
        val total = pKcal + fKcal + cKcal
        if (total <= 0.0) return Triple(30, 30, 40)

        var pPct = ((pKcal / total) * 100.0).roundToInt().coerceIn(5, 80)
        var fPct = ((fKcal / total) * 100.0).roundToInt().coerceIn(5, 80)
        if (pPct + fPct > 95) {
            fPct = (95 - pPct).coerceAtLeast(5)
        }
        var cPct = 100 - pPct - fPct
        if (cPct > 80) {
            val overflow = cPct - 80
            val pRoom = 80 - pPct
            val addP = minOf(overflow, pRoom)
            pPct += addP
            fPct += (overflow - addP)
            cPct = 80
        }
        return Triple(pPct, fPct, cPct)
    }

    fun UserProfileDto.toLocalUserEntity(
        localId: Long,
        existingPasswordHash: String,
        existingMealDistributionSpec: String = "BREAKFAST:30,LUNCH:40,DINNER:20,SNACK:10",
        onboardingCompleted: Boolean = true,
        existingCreatedAtIso: String = LocalDate.now().toString()
    ): UserEntity = UserEntity(
        id = localId,
        email = email.trim(),
        passwordHash = existingPasswordHash,
        fullName = fullName.trim(),
        role = runCatching { UserRole.valueOf(role.uppercase()) }.getOrDefault(UserRole.USER),
        gender = runCatching { Gender.valueOf(gender.uppercase()) }.getOrDefault(Gender.MALE),
        birthDateIso = birthDateIso,
        heightCm = heightCm,
        weightKg = weightKg,
        targetWeightKg = targetWeightKg,
        goal = runCatching { FitnessGoal.valueOf(goal.uppercase()) }.getOrDefault(FitnessGoal.MAINTAIN),
        activityLevel = runCatching { ActivityLevel.valueOf(activityLevel.uppercase()) }.getOrDefault(ActivityLevel.MODERATE),
        dailyCaloriesTarget = dailyCaloriesTarget,
        proteinTargetG = proteinTargetG,
        fatTargetG = fatTargetG,
        carbsTargetG = carbsTargetG,
        waterTargetMl = waterTargetMl,
        mealDistributionSpec = existingMealDistributionSpec,
        onboardingCompleted = onboardingCompleted,
        isActive = isActive,
        createdAtIso = existingCreatedAtIso
    )

    fun CategoryDto.toLocalEntity(localId: Long = 0L): CategoryEntity = CategoryEntity(
        id = localId,
        name = name,
        type = runCatching { CategoryType.valueOf(type.uppercase()) }.getOrDefault(CategoryType.PRODUCT),
        iconKey = iconKey.ifBlank { "category" }
    )

    fun ProductDto.toLocalEntity(
        localId: Long = 0L,
        resolvedCategoryId: Long,
        resolvedAuthorId: Long? = createdByUserId
    ): ProductEntity = ProductEntity(
        id = localId,
        name = name,
        categoryId = resolvedCategoryId,
        caloriesPer100g = caloriesPer100g,
        proteinPer100g = proteinPer100g,
        fatPer100g = fatPer100g,
        carbsPer100g = carbsPer100g,
        fiberPer100g = fiberPer100g,
        defaultServingG = defaultServingG.coerceIn(1, 5000),
        barcode = barcode?.trim()?.takeIf { it.isNotEmpty() },
        isVerified = verified ?: true,
        createdByUserId = resolvedAuthorId
    )

    fun DiaryEntryDto.toLocalEntity(
        localUserId: Long,
        resolvedProductId: Long? = null,
        resolvedRecipeId: Long? = null
    ): DiaryEntryEntity = DiaryEntryEntity(
        id = 0L,
        userId = localUserId,
        dateIso = dateIso,
        timeHhMm = timeHhMm,
        mealType = runCatching { MealType.valueOf(mealType.uppercase()) }.getOrDefault(MealType.BREAKFAST),
        itemType = runCatching { DiaryItemType.valueOf(itemType.uppercase()) }.getOrDefault(DiaryItemType.PRODUCT),
        productId = resolvedProductId,
        recipeId = resolvedRecipeId,
        itemName = itemName,
        weightGrams = weightGrams,
        calories = calories,
        protein = protein,
        fat = fat,
        carbs = carbs,
        fiber = fiber
    )

    fun ActivityLogDto.toLocalEntity(localUserId: Long): ActivityLogEntity = ActivityLogEntity(
        id = 0L,
        userId = localUserId,
        dateIso = dateIso,
        timeHhMm = timeHhMm,
        activityType = runCatching { WorkoutType.valueOf(activityType.uppercase()) }.getOrDefault(WorkoutType.OTHER),
        title = title,
        durationMin = durationMin,
        caloriesBurned = caloriesBurned
    )

    fun DailyNoteDto.toLocalEntity(localUserId: Long): DailyNoteEntity = DailyNoteEntity(
        id = 0L,
        userId = localUserId,
        dateIso = dateIso,
        sleepHours = sleepHours,
        energyLevel = energyLevel,
        mood = mood,
        noteText = noteText
    )

    fun WaterLogDto.toLocalEntity(localUserId: Long): WaterLogEntity = WaterLogEntity(
        id = 0L,
        userId = localUserId,
        dateIso = dateIso,
        amountMl = amountMl,
        timeHhMm = timeHhMm
    )

    fun BodyMeasurementDto.toLocalEntity(localUserId: Long): BodyMeasurementEntity = BodyMeasurementEntity(
        id = 0L,
        userId = localUserId,
        dateIso = dateIso,
        weightKg = weightKg,
        shouldersCm = shouldersCm,
        chestCm = chestCm,
        armsCm = armsCm,
        waistCm = waistCm,
        abdomenCm = abdomenCm,
        hipsCm = hipsCm,
        thighCm = thighCm
    )
}
