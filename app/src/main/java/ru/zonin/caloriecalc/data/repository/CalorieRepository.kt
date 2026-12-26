package ru.zonin.caloriecalc.data.repository

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import ru.zonin.caloriecalc.data.export.ReportExporter
import ru.zonin.caloriecalc.data.local.CalorieDatabase
import ru.zonin.caloriecalc.data.local.PasswordHasher
import ru.zonin.caloriecalc.data.local.SeedData
import ru.zonin.caloriecalc.data.local.entity.BodyMeasurementEntity
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.DailyNutritionRow
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.ProductWithCategory
import ru.zonin.caloriecalc.data.local.entity.RecipeEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeFullDetails
import ru.zonin.caloriecalc.data.local.entity.RecipeIngredientEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeWithCategory
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.local.entity.WaterLogEntity
import ru.zonin.caloriecalc.data.preferences.AppPreferences
import ru.zonin.caloriecalc.data.preferences.AppSettings
import ru.zonin.caloriecalc.data.preferences.DiarySettings
import ru.zonin.caloriecalc.data.preferences.NotificationPreferences
import ru.zonin.caloriecalc.data.remote.OpenFoodFactsClient
import ru.zonin.caloriecalc.data.remote.OpenFoodFactsProduct
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.calculator.NutritionSummary
import ru.zonin.caloriecalc.domain.model.ActivityLevel
import ru.zonin.caloriecalc.domain.model.AppThemeMode
import ru.zonin.caloriecalc.domain.model.CategoryType
import ru.zonin.caloriecalc.domain.model.DiaryItemType
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.UserRole
import kotlin.math.roundToInt
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Сводка количества строк в таблицах базы данных SQLite для панели администратора.
 */
data class DatabaseStats(
    val usersCount: Int,
    val categoriesCount: Int,
    val productsCount: Int,
    val recipesCount: Int,
    val diaryEntriesCount: Int
)

/**
 * Результат выполнения безопасного SQL `SELECT`-запроса в инспекторе администратора.
 */
data class SqlQueryResult(
    val columns: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val error: String? = null
)

/**
 * Единый репозиторий данных приложения CalorieCalc.
 *
 * Инкапсулирует работу с локальной базой Room (SQLite), настройками DataStore,
 * поиском продуктов в Open Food Facts и экспортом локальных PDF/CSV-отчётов.
 */
class CalorieRepository(
    private val database: CalorieDatabase,
    private val preferences: AppPreferences,
    private val reportExporter: ReportExporter,
    private val appContext: Context? = null
) {
    private val userDao = database.userDao()
    private val categoryDao = database.categoryDao()
    private val productDao = database.productDao()
    private val recipeDao = database.recipeDao()
    private val diaryDao = database.diaryDao()
    private val trackingDao = database.healthTrackingDao()
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    val settingsFlow: Flow<AppSettings> = preferences.settingsFlow

    /** Инициализирует стартовые данные и дозагружает встроенный каталог продуктов. */
    suspend fun ensureSeeded() {
        SeedData.populateIfEmpty(database)
        SeedData.syncBundledCatalogFromAssets(database, appContext)
    }

    // --- Авторизация и профиль ---

    fun observeUser(userId: Long): Flow<UserEntity?> = userDao.observeUserById(userId)

    fun observeAllUsers(): Flow<List<UserEntity>> = userDao.observeAllUsers()

    suspend fun login(email: String, password: String): Result<UserEntity> {
        val user = userDao.findByEmail(email.trim())
            ?: return Result.failure(IllegalArgumentException("Пользователь с таким email не найден"))
        if (!user.isActive) {
            return Result.failure(IllegalStateException("Учётная запись заблокирована администратором"))
        }
        if (user.passwordHash != PasswordHasher.sha256(password)) {
            return Result.failure(IllegalArgumentException("Неверный пароль"))
        }
        preferences.setCurrentUserId(user.id)
        return Result.success(user)
    }

    suspend fun quickDemoLogin(role: UserRole): Result<UserEntity> {
        val email = if (role == UserRole.ADMIN) "admin@caloriecalc.ru" else "m.zonin@mail.ru"
        val user = userDao.findByEmail(email)
            ?: return Result.failure(IllegalStateException("Демо-пользователь не найден"))
        if (!user.isActive) {
            userDao.updateUserRoleAndStatus(user.id, user.role, isActive = true)
        }
        preferences.setCurrentUserId(user.id)
        return Result.success(user)
    }

    suspend fun register(email: String, password: String, fullName: String): Result<UserEntity> {
        val cleanEmail = email.trim()
        if (userDao.findByEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("Email уже зарегистрирован"))
        }
        val newUser = UserEntity(
            email = cleanEmail,
            passwordHash = PasswordHasher.sha256(password),
            fullName = fullName.trim(),
            role = UserRole.USER,
            onboardingCompleted = false,
            isActive = true,
            createdAtIso = LocalDate.now().toString()
        )
        val id = userDao.insertUser(newUser)
        val created = newUser.copy(id = id)
        preferences.setCurrentUserId(id)
        return Result.success(created)
    }

    suspend fun logout() {
        preferences.setCurrentUserId(null)
    }

    suspend fun deleteAccount(userId: Long) {
        userDao.deleteUserById(userId)
        preferences.setCurrentUserId(null)
    }

    suspend fun saveOnboardingAndCalculateTargets(
        userId: Long,
        gender: Gender,
        birthDateIso: String,
        heightCm: Int,
        weightKg: Double,
        targetWeightKg: Double,
        goal: FitnessGoal,
        activityLevel: ActivityLevel
    ): UserEntity? {
        val existing = userDao.findById(userId) ?: return null
        val ageYears = NutritionCalculator.calculateAgeYears(birthDateIso)
        val targets = NutritionCalculator.calculateDailyTargets(
            gender = gender,
            ageYears = ageYears,
            heightCm = heightCm,
            weightKg = weightKg,
            activityLevel = activityLevel,
            goal = goal
        )
        val updated = existing.copy(
            gender = gender,
            birthDateIso = birthDateIso,
            heightCm = heightCm,
            weightKg = weightKg,
            targetWeightKg = targetWeightKg,
            goal = goal,
            activityLevel = activityLevel,
            dailyCaloriesTarget = targets.caloriesTarget,
            proteinTargetG = targets.proteinTargetG,
            fatTargetG = targets.fatTargetG,
            carbsTargetG = targets.carbsTargetG,
            waterTargetMl = targets.waterTargetMl,
            onboardingCompleted = true
        )
        userDao.updateUser(updated)
        trackingDao.insertMeasurement(
            BodyMeasurementEntity(
                userId = userId,
                dateIso = LocalDate.now().toString(),
                weightKg = weightKg
            )
        )
        return updated
    }

    /**
     * Обновляет отдельные параметры профиля прямо из списка личного кабинета и при необходимости
     * автоматически пересчитывает норму ККБЖУ и воды.
     */
    suspend fun updateProfileParameters(
        userId: Long,
        fullName: String? = null,
        gender: Gender? = null,
        birthDateIso: String? = null,
        heightCm: Int? = null,
        weightKg: Double? = null,
        targetWeightKg: Double? = null,
        goal: FitnessGoal? = null,
        activityLevel: ActivityLevel? = null,
        recalculateTargets: Boolean = true
    ): UserEntity? {
        val existing = userDao.findById(userId) ?: return null
        val newGender = gender ?: existing.gender
        val newBirth = birthDateIso ?: existing.birthDateIso
        val newHeight = heightCm ?: existing.heightCm
        val newWeight = weightKg ?: existing.weightKg
        val newTargetWeight = targetWeightKg ?: existing.targetWeightKg
        val newGoal = goal ?: existing.goal
        val newActivity = activityLevel ?: existing.activityLevel

        val targets = if (recalculateTargets) {
            NutritionCalculator.calculateDailyTargets(
                gender = newGender,
                ageYears = NutritionCalculator.calculateAgeYears(newBirth),
                heightCm = newHeight,
                weightKg = newWeight,
                activityLevel = newActivity,
                goal = newGoal
            )
        } else null

        val updated = existing.copy(
            fullName = fullName?.trim()?.takeIf { it.isNotEmpty() } ?: existing.fullName,
            gender = newGender,
            birthDateIso = newBirth,
            heightCm = newHeight,
            weightKg = newWeight,
            targetWeightKg = newTargetWeight,
            goal = newGoal,
            activityLevel = newActivity,
            dailyCaloriesTarget = targets?.caloriesTarget ?: existing.dailyCaloriesTarget,
            proteinTargetG = targets?.proteinTargetG ?: existing.proteinTargetG,
            fatTargetG = targets?.fatTargetG ?: existing.fatTargetG,
            carbsTargetG = targets?.carbsTargetG ?: existing.carbsTargetG,
            waterTargetMl = targets?.waterTargetMl ?: existing.waterTargetMl
        )
        userDao.updateUser(updated)
        if (weightKg != null && weightKg != existing.weightKg) {
            trackingDao.insertMeasurement(
                BodyMeasurementEntity(
                    userId = userId,
                    dateIso = LocalDate.now().toString(),
                    weightKg = weightKg
                )
            )
        }
        return updated
    }

    suspend fun updateManualMacroTargets(
        userId: Long,
        caloriesTarget: Int,
        proteinTargetG: Int,
        fatTargetG: Int,
        carbsTargetG: Int,
        waterTargetMl: Int
    ) {
        val existing = userDao.findById(userId) ?: return
        userDao.updateUser(
            existing.copy(
                dailyCaloriesTarget = caloriesTarget,
                proteinTargetG = proteinTargetG,
                fatTargetG = fatTargetG,
                carbsTargetG = carbsTargetG,
                waterTargetMl = waterTargetMl
            )
        )
    }

    suspend fun updateMealDistribution(userId: Long, distribution: Map<MealType, Int>) {
        val existing = userDao.findById(userId) ?: return
        val spec = MealType.entries.joinToString(",") { "${it.name}:${distribution[it] ?: it.defaultPercent}" }
        userDao.updateUser(existing.copy(mealDistributionSpec = spec))
    }

    fun parseMealDistribution(spec: String): Map<MealType, Int> {
        val parsed = spec.split(",").mapNotNull { part ->
            val chunks = part.split(":")
            if (chunks.size == 2) {
                val type = runCatching { MealType.valueOf(chunks[0]) }.getOrNull()
                val pct = chunks[1].toIntOrNull()
                if (type != null && pct != null) type to pct else null
            } else null
        }.toMap()
        return MealType.entries.associateWith { parsed[it] ?: it.defaultPercent }
    }

    // --- Настройки ---

    suspend fun setThemeMode(mode: AppThemeMode) = preferences.setThemeMode(mode)

    suspend fun updateDiarySettings(diarySettings: DiarySettings) =
        preferences.updateDiarySettings(diarySettings)

    suspend fun updateNotifications(notifications: NotificationPreferences) {
        preferences.updateNotifications(notifications)
    }

    suspend fun toggleFavoriteProduct(productId: Long) =
        preferences.toggleFavoriteProduct(productId)

    suspend fun recordRecentProduct(productId: Long) =
        preferences.recordRecentIngredient(productId)

    // --- Категории и продукты ---

    fun observeCategories(type: CategoryType): Flow<List<CategoryEntity>> =
        categoryDao.observeByType(type)

    fun observeProducts(query: String, categoryId: Long?): Flow<List<ProductWithCategory>> =
        productDao.observeProducts(query, categoryId)

    suspend fun saveProduct(product: ProductEntity): Long {
        return productDao.insertProduct(product)
    }

    suspend fun updateProduct(product: ProductEntity) {
        productDao.updateProduct(product)
    }

    suspend fun deleteProduct(productId: Long) {
        productDao.deleteProductById(productId)
        val settings = preferences.settingsFlow.first()
        if (productId in settings.favoriteProductIds) {
            preferences.toggleFavoriteProduct(productId)
        }
    }

    suspend fun deleteUserProduct(userId: Long, isAdmin: Boolean, productId: Long): Result<String> {
        val existing = productDao.getById(productId)
            ?: return Result.failure(IllegalStateException("Продукт не найден"))
        if (!isAdmin && existing.createdByUserId != userId) {
            return Result.failure(IllegalStateException("Можно удалять только продукты, созданные вами"))
        }
        productDao.deleteProductById(productId)
        val settings = preferences.settingsFlow.first()
        if (productId in settings.favoriteProductIds) {
            preferences.toggleFavoriteProduct(productId)
        }
        return Result.success("Продукт «${existing.name}» удалён")
    }

    suspend fun saveQuickItemAsFavoriteProduct(
        userId: Long,
        itemName: String,
        weightGrams: Double,
        calories: Double,
        protein: Double,
        fat: Double,
        carbs: Double,
        fiber: Double
    ): ProductEntity {
        val cleanName = itemName.trim().ifEmpty { "Быстрые калории" }.take(120)
        val cleanW = weightGrams.coerceIn(1.0, 5000.0)
        val factor = 100.0 / cleanW
        val round1 = { v: Double -> ((v.coerceAtLeast(0.0) * 10.0).toInt() / 10.0) }
        val cal100 = round1(calories * factor).coerceIn(0.0, 5000.0)
        val prot100 = round1(protein * factor).coerceIn(0.0, 500.0)
        val fat100 = round1(fat * factor).coerceIn(0.0, 500.0)
        val carb100 = round1(carbs * factor).coerceIn(0.0, 500.0)
        val fib100 = round1(fiber * factor).coerceIn(0.0, 500.0)
        val servingG = cleanW.roundToInt().coerceIn(1, 5000)

        val existing = productDao.findByNameIgnoreCase(cleanName)
        val saved: ProductEntity = if (existing != null && existing.createdByUserId == userId) {
            val updated = existing.copy(
                caloriesPer100g = cal100,
                proteinPer100g = prot100,
                fatPer100g = fat100,
                carbsPer100g = carb100,
                fiberPer100g = fib100,
                defaultServingG = servingG
            )
            productDao.updateProduct(updated)
            updated
        } else if (existing != null) {
            existing
        } else {
            val catId = resolveOrCreateProductCategoryId("Готовые блюда")
            val candidate = ProductEntity(
                name = cleanName,
                categoryId = catId,
                caloriesPer100g = cal100,
                proteinPer100g = prot100,
                fatPer100g = fat100,
                carbsPer100g = carb100,
                fiberPer100g = fib100,
                defaultServingG = servingG,
                barcode = null,
                isVerified = false,
                createdByUserId = userId
            )
            val newId = productDao.insertProduct(candidate)
            candidate.copy(id = newId)
        }
        val settings = preferences.settingsFlow.first()
        if (saved.id !in settings.favoriteProductIds) {
            preferences.toggleFavoriteProduct(saved.id)
        }
        return saved
    }

    suspend fun addCategory(name: String, type: CategoryType): Long {
        return categoryDao.insertCategory(CategoryEntity(name = name.trim(), type = type))
    }

    /** Ищет продукты по названию во внешней базе Open Food Facts. */
    suspend fun searchOpenFoodFacts(query: String): Result<List<OpenFoodFactsProduct>> {
        val clean = query.trim()
        if (clean.length < 2) {
            return Result.failure(IllegalArgumentException("Введите минимум 2 символа для поиска"))
        }
        return try {
            Result.success(OpenFoodFactsClient.searchByName(clean))
        } catch (ce: kotlin.coroutines.cancellation.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /** Сохраняет найденный в Open Food Facts продукт в локальный справочник Room. */
    suspend fun importExternalProduct(ext: OpenFoodFactsProduct): Result<ProductEntity> {
        return runCatching { upsertImportedExternalProduct(ext) }
    }

    private suspend fun resolveOrCreateProductCategoryId(preferredName: String?): Long {
        val categories = categoryDao.getAllCategories()
        val prodCategories = categories.filter { it.type == CategoryType.PRODUCT }
        if (!preferredName.isNullOrBlank()) {
            prodCategories.firstOrNull { it.name.equals(preferredName.trim(), ignoreCase = true) }?.let {
                return it.id
            }
        }
        return prodCategories.firstOrNull()?.id
            ?: categories.firstOrNull()?.id
            ?: categoryDao.insertCategory(CategoryEntity(name = "Продукты", type = CategoryType.PRODUCT, iconKey = "category"))
    }

    private suspend fun upsertImportedExternalProduct(
        ext: OpenFoodFactsProduct
    ): ProductEntity {
        val cleanBarcode = ext.barcode.trim().takeIf { it.isNotEmpty() }
        if (cleanBarcode != null) {
            productDao.findByBarcode(cleanBarcode)?.let { return it }
        }
        val cleanName = ext.name.trim()
        productDao.findByNameIgnoreCase(cleanName)?.let { existing ->
            if (cleanBarcode != null && existing.barcode.isNullOrBlank()) {
                val updated = existing.copy(barcode = cleanBarcode)
                productDao.updateProduct(updated)
                return updated
            }
            return existing
        }

        val catId = resolveOrCreateProductCategoryId(ext.categoryName)
        val entity = ProductEntity(
            name = cleanName,
            categoryId = catId,
            caloriesPer100g = ext.caloriesPer100g,
            proteinPer100g = ext.proteinPer100g,
            fatPer100g = ext.fatPer100g,
            carbsPer100g = ext.carbsPer100g,
            fiberPer100g = ext.fiberPer100g,
            defaultServingG = ext.defaultServingG.coerceIn(1, 2000),
            barcode = cleanBarcode,
            isVerified = false
        )
        val insertedId = productDao.insertProduct(entity)
        return entity.copy(id = insertedId)
    }

    // --- Рецепты и конструктор блюд ---

    fun observeRecipes(
        query: String,
        categoryId: Long?,
        userId: Long,
        onlyFavorites: Boolean,
        onlyMine: Boolean,
        includeAllForAdmin: Boolean
    ): Flow<List<RecipeWithCategory>> = recipeDao.observeRecipes(
        query = query,
        categoryId = categoryId,
        userId = userId,
        onlyFavorites = onlyFavorites,
        onlyMine = onlyMine,
        includeAllForAdmin = includeAllForAdmin
    )

    fun observeRecipeDetails(recipeId: Long): Flow<RecipeFullDetails?> =
        recipeDao.observeRecipeFullDetails(recipeId)

    suspend fun toggleRecipeFavorite(recipeId: Long, currentFavorite: Boolean) {
        recipeDao.setFavorite(recipeId, !currentFavorite)
    }

    suspend fun deleteRecipe(recipeId: Long) {
        recipeDao.deleteRecipeById(recipeId)
    }

    /**
     * Сохраняет новый или редактируемый рецепт с автоматическим пересчётом КБЖУ.
     */
    suspend fun saveRecipeFromBuilder(
        existingRecipeId: Long?,
        name: String,
        description: String,
        categoryId: Long,
        authorUserId: Long,
        servingsCount: Int,
        cookingTimeMin: Int,
        isSystem: Boolean,
        ingredients: List<Pair<ProductEntity, Double>>
    ): Long {
        val previousName = existingRecipeId?.let { recipeDao.getRecipeFullDetails(it)?.recipe?.name }
        val calcPairs = ingredients.map { (product, grams) ->
            NutritionSummary(
                calories = product.caloriesPer100g,
                protein = product.proteinPer100g,
                fat = product.fatPer100g,
                carbs = product.carbsPer100g,
                fiber = product.fiberPer100g
            ) to grams
        }
        val nutrition = NutritionCalculator.calculateRecipeNutrition(calcPairs, servingsCount)

        val entity = RecipeEntity(
            id = existingRecipeId ?: 0L,
            name = name.trim(),
            description = description.trim(),
            categoryId = categoryId,
            authorUserId = authorUserId,
            isSystem = isSystem,
            isFavorite = false,
            servingsCount = servingsCount.coerceAtLeast(1),
            cookingTimeMin = cookingTimeMin.coerceAtLeast(1),
            totalWeightG = nutrition.total.weightGrams,
            totalCalories = nutrition.total.calories,
            totalProtein = nutrition.total.protein,
            totalFat = nutrition.total.fat,
            totalCarbs = nutrition.total.carbs,
            totalFiber = nutrition.total.fiber
        )
        val recipeId = recipeDao.insertRecipe(entity)
        recipeDao.deleteIngredientsForRecipe(recipeId)
        recipeDao.insertIngredients(
            ingredients.map { (product, grams) ->
                RecipeIngredientEntity(
                    recipeId = recipeId,
                    productId = product.id,
                    weightGrams = grams
                )
            }
        )
        return recipeId
    }

    // --- Дневник питания и история приёмов пищи ---

    fun observeDiaryForDate(userId: Long, dateIso: String): Flow<List<DiaryEntryEntity>> =
        diaryDao.observeEntriesForDate(userId, dateIso)

    fun observeDailySummaries(
        userId: Long,
        startDateIso: String,
        endDateIso: String
    ): Flow<List<DailyNutritionRow>> =
        diaryDao.observeDailySummariesInRange(userId, startDateIso, endDateIso)

    fun observeEntriesInRange(
        userId: Long,
        startDateIso: String,
        endDateIso: String
    ): Flow<List<DiaryEntryEntity>> =
        diaryDao.observeEntriesInRange(userId, startDateIso, endDateIso)

    suspend fun addProductToDiary(
        userId: Long,
        dateIso: String,
        mealType: MealType,
        product: ProductEntity,
        weightGrams: Double
    ) {
        val calc = NutritionCalculator.calculateFoodPortion(
            caloriesPer100g = product.caloriesPer100g,
            proteinPer100g = product.proteinPer100g,
            fatPer100g = product.fatPer100g,
            carbsPer100g = product.carbsPer100g,
            fiberPer100g = product.fiberPer100g,
            weightGrams = weightGrams
        )
        val timeHhMm = LocalTime.now().format(timeFormatter)
        diaryDao.insertEntry(
            DiaryEntryEntity(
                userId = userId,
                dateIso = dateIso,
                timeHhMm = timeHhMm,
                mealType = mealType,
                itemType = DiaryItemType.PRODUCT,
                productId = product.id,
                itemName = product.name,
                weightGrams = calc.weightGrams,
                calories = calc.calories,
                protein = calc.protein,
                fat = calc.fat,
                carbs = calc.carbs,
                fiber = calc.fiber
            )
        )
        preferences.recordRecentIngredient(product.id)
    }

    suspend fun addRecipeToDiary(
        userId: Long,
        dateIso: String,
        mealType: MealType,
        recipe: RecipeEntity,
        weightGrams: Double
    ) {
        val safeTotalWeight = recipe.totalWeightG.coerceAtLeast(1.0)
        val factor = weightGrams / safeTotalWeight
        val timeHhMm = LocalTime.now().format(timeFormatter)
        val cleanWeight = ((weightGrams * 10.0).toInt() / 10.0)
        diaryDao.insertEntry(
            DiaryEntryEntity(
                userId = userId,
                dateIso = dateIso,
                timeHhMm = timeHhMm,
                mealType = mealType,
                itemType = DiaryItemType.RECIPE,
                recipeId = recipe.id,
                itemName = recipe.name,
                weightGrams = cleanWeight,
                calories = ((recipe.totalCalories * factor * 10.0).toInt() / 10.0),
                protein = ((recipe.totalProtein * factor * 10.0).toInt() / 10.0),
                fat = ((recipe.totalFat * factor * 10.0).toInt() / 10.0),
                carbs = ((recipe.totalCarbs * factor * 10.0).toInt() / 10.0),
                fiber = ((recipe.totalFiber * factor * 10.0).toInt() / 10.0)
            )
        )
    }

    suspend fun addQuickCaloriesToDiary(
        userId: Long,
        dateIso: String,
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
        val cleanTitle = itemName.trim().ifEmpty { "Быстрые калории" }
        val cleanWeight = ((weightGrams.coerceIn(1.0, 5000.0) * 10.0).toInt() / 10.0)
        val cleanCal = ((calories.coerceIn(1.0, 5000.0) * 10.0).toInt() / 10.0)
        val cleanP = ((protein.coerceAtLeast(0.0) * 10.0).toInt() / 10.0)
        val cleanF = ((fat.coerceAtLeast(0.0) * 10.0).toInt() / 10.0)
        val cleanC = ((carbs.coerceAtLeast(0.0) * 10.0).toInt() / 10.0)
        val cleanFiber = ((fiber.coerceAtLeast(0.0) * 10.0).toInt() / 10.0)
        val timeHhMm = LocalTime.now().format(timeFormatter)
        if (saveAsFavoriteProduct) {
            val savedProd = saveQuickItemAsFavoriteProduct(
                userId = userId,
                itemName = cleanTitle,
                weightGrams = cleanWeight,
                calories = cleanCal,
                protein = cleanP,
                fat = cleanF,
                carbs = cleanC,
                fiber = cleanFiber
            )
            addProductToDiary(userId, dateIso, mealType, savedProd, cleanWeight)
            return
        }
        diaryDao.insertEntry(
            DiaryEntryEntity(
                userId = userId,
                dateIso = dateIso,
                timeHhMm = timeHhMm,
                mealType = mealType,
                itemType = DiaryItemType.QUICK,
                itemName = cleanTitle,
                weightGrams = cleanWeight,
                calories = cleanCal,
                protein = cleanP,
                fat = cleanF,
                carbs = cleanC,
                fiber = cleanFiber
            )
        )
    }

    suspend fun updateDiaryEntryWeight(entry: DiaryEntryEntity, newWeightGrams: Double) {
        if (entry.weightGrams <= 0.0) return
        val factor = newWeightGrams / entry.weightGrams
        val cleanWeight = ((newWeightGrams * 10.0).toInt() / 10.0)
        diaryDao.updateEntry(
            entry.copy(
                weightGrams = cleanWeight,
                calories = ((entry.calories * factor * 10.0).toInt() / 10.0),
                protein = ((entry.protein * factor * 10.0).toInt() / 10.0),
                fat = ((entry.fat * factor * 10.0).toInt() / 10.0),
                carbs = ((entry.carbs * factor * 10.0).toInt() / 10.0),
                fiber = ((entry.fiber * factor * 10.0).toInt() / 10.0)
            )
        )
    }

    suspend fun deleteDiaryEntry(entryId: Long) {
        diaryDao.deleteEntryById(entryId)
    }

    // --- Вода и замеры тела ---

    fun observeWaterTotal(userId: Long, dateIso: String): Flow<Int> =
        trackingDao.observeTotalWaterForDate(userId, dateIso)

    fun observeWaterLogs(userId: Long, dateIso: String): Flow<List<WaterLogEntity>> =
        trackingDao.observeWaterLogsForDate(userId, dateIso)

    suspend fun addWater(userId: Long, dateIso: String, amountMl: Int) {
        val cleanAmount = amountMl.coerceIn(50, 3000)
        trackingDao.insertWaterLog(
            WaterLogEntity(
                userId = userId,
                dateIso = dateIso,
                amountMl = cleanAmount,
                timeHhMm = LocalTime.now().format(timeFormatter)
            )
        )
    }

    suspend fun setWaterTotal(userId: Long, dateIso: String, amountMl: Int) {
        val cleanAmount = amountMl.coerceIn(0, 5000)
        trackingDao.deleteWaterLogsForDate(userId, dateIso)
        if (cleanAmount > 0) {
            trackingDao.insertWaterLog(
                WaterLogEntity(
                    userId = userId,
                    dateIso = dateIso,
                    amountMl = cleanAmount,
                    timeHhMm = LocalTime.now().format(timeFormatter)
                )
            )
        }
    }

    suspend fun deleteWaterLog(id: Long) {
        trackingDao.deleteWaterLogById(id)
    }

    fun observeMeasurements(userId: Long): Flow<List<BodyMeasurementEntity>> =
        trackingDao.observeMeasurements(userId)

    suspend fun addMeasurement(measurement: BodyMeasurementEntity) {
        val previousList = trackingDao.observeMeasurements(measurement.userId).first()
        var merged = measurement
        for (prev in previousList) {
            merged = merged.copy(
                shouldersCm = merged.shouldersCm ?: prev.shouldersCm,
                chestCm = merged.chestCm ?: prev.chestCm,
                armsCm = merged.armsCm ?: prev.armsCm,
                waistCm = merged.waistCm ?: prev.waistCm,
                abdomenCm = merged.abdomenCm ?: prev.abdomenCm,
                hipsCm = merged.hipsCm ?: prev.hipsCm,
                thighCm = merged.thighCm ?: prev.thighCm
            )
        }
        trackingDao.insertMeasurement(merged)
        userDao.findById(merged.userId)?.let { user ->
            userDao.updateUser(user.copy(weightKg = merged.weightKg))
        }
    }

    suspend fun deleteMeasurement(id: Long) {
        trackingDao.deleteMeasurementById(id)
    }

    // --- Отчёты PDF/CSV ---

    suspend fun generateLocalReport(
        user: UserEntity,
        startDateIso: String,
        endDateIso: String,
        isPdf: Boolean
    ): File {
        val summaries = diaryDao.observeDailySummariesInRange(user.id, startDateIso, endDateIso).first()
        val entries = diaryDao.observeEntriesInRange(user.id, startDateIso, endDateIso).first()
        return if (isPdf) {
            reportExporter.exportPdfReport(user, startDateIso, endDateIso, summaries, entries)
        } else {
            reportExporter.exportCsvReport(user, startDateIso, endDateIso, entries)
        }
    }

    // --- Кабинет администратора и SQL-инспектор ---

    suspend fun updateUserRoleAndStatus(userId: Long, role: UserRole, isActive: Boolean) {
        userDao.updateUserRoleAndStatus(userId, role, isActive)
    }

    suspend fun deleteUserByAdmin(userId: Long) {
        userDao.deleteUserById(userId)
    }

    suspend fun getDatabaseStats(): DatabaseStats = DatabaseStats(
        usersCount = userDao.countUsers(),
        categoriesCount = categoryDao.countCategories(),
        productsCount = productDao.countProducts(),
        recipesCount = recipeDao.countRecipes(),
        diaryEntriesCount = diaryDao.countAllEntries()
    )

    /**
     * Выполняет безопасный SQL `SELECT`-запрос для демонстрации работы с БД в кабинете администратора.
     *
     * Разрешены только одиночные запросы чтения (`SELECT`), без модифицирующих инструкций.
     */
    fun executeSafeAdminSqlQuery(rawSql: String): SqlQueryResult {
        val trimmed = rawSql.trim().trimEnd(';')
        val upper = trimmed.uppercase()
        if (!upper.startsWith("SELECT ")) {
            return SqlQueryResult(error = "Разрешены только SQL-запросы чтения (SELECT ...)")
        }
        val forbidden = listOf(";", "DROP ", "DELETE ", "UPDATE ", "INSERT ", "ALTER ", "ATTACH ", "PRAGMA ", "REPLACE ")
        if (forbidden.any { upper.contains(it) }) {
            return SqlQueryResult(error = "Запрос содержит запрещённые модифицирующие ключевые слова")
        }

        return runCatching {
            val db = database.openHelper.readableDatabase
            db.query(trimmed).use { cursor ->
                val cols = cursor.columnNames.toList()
                val rows = mutableListOf<List<String>>()
                var limit = 0
                while (cursor.moveToNext() && limit < 40) {
                    val row = (0 until cursor.columnCount).map { idx ->
                        cursor.getString(idx) ?: "NULL"
                    }
                    rows += row
                    limit++
                }
                SqlQueryResult(columns = cols, rows = rows)
            }
        }.getOrElse { ex ->
            SqlQueryResult(error = ex.localizedMessage ?: "Ошибка выполнения SQL-запроса")
        }
    }
}
