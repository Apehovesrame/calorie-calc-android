package ru.zonin.caloriecalc.data.remote

import ru.zonin.caloriecalc.data.local.CalorieDatabase
import ru.zonin.caloriecalc.data.local.PasswordHasher
import ru.zonin.caloriecalc.data.local.entity.ActivityLogEntity
import ru.zonin.caloriecalc.data.local.entity.BodyMeasurementEntity
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.DailyNoteEntity
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeIngredientEntity
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.local.entity.WaterLogEntity
import ru.zonin.caloriecalc.data.preferences.AppPreferences
import ru.zonin.caloriecalc.data.preferences.FastingState
import ru.zonin.caloriecalc.data.preferences.NotificationPreferences
import ru.zonin.caloriecalc.data.remote.SpringSyncMappers.toLocalEntity
import ru.zonin.caloriecalc.data.remote.SpringSyncMappers.toLocalUserEntity
import ru.zonin.caloriecalc.domain.model.ActivityLevel
import ru.zonin.caloriecalc.domain.model.CategoryType
import ru.zonin.caloriecalc.domain.model.DataSourceMode
import ru.zonin.caloriecalc.domain.model.DiaryItemType
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.UserRole
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/**
 * Клиент синхронизации локального кэша Room (SQLite) с серверным REST API `CourseProjectSPRING`.
 *
 * Инкапсулирует JWT-аутентификацию, двусторонний обмен сущностями (категории, продукты,
 * рецепты, дневник питания, вода, замеры тела), выгрузку серверных отчётов `.xlsx`/`.pdf`
 * и отправку e-mail дайджеста.
 */
class SpringBackendSyncClient(
    private val database: CalorieDatabase,
    private val preferences: AppPreferences
) {
    private val userDao = database.userDao()
    private val categoryDao = database.categoryDao()
    private val productDao = database.productDao()
    private val recipeDao = database.recipeDao()
    private val diaryDao = database.diaryDao()
    private val trackingDao = database.healthTrackingDao()

    /**
     * Возвращает пару `(SpringCalorieApi, BearerHeader)` если активен режим [DataSourceMode.REMOTE_SPRING]
     * и в DataStore сохранён непустой JWT-токен.
     */
    suspend fun activeContext(): Pair<SpringCalorieApi, String>? {
        val settings = preferences.settingsFlow.first()
        if (settings.dataSourceMode != DataSourceMode.REMOTE_SPRING) return null
        val token = settings.authToken?.takeIf { it.isNotBlank() } ?: return null
        return RetrofitProvider.createApi(settings.springBaseUrl) to SpringSyncMappers.toBearerHeader(token)
    }

    /** Выполняет вход через `POST /api/auth/login`, сохраняет JWT и синхронизирует данные. */
    suspend fun loginRemote(email: String, password: String): Result<UserEntity> {
        val settings = preferences.settingsFlow.first()
        val api = RetrofitProvider.createApi(settings.springBaseUrl)
        val response = runCatching {
            api.login(LoginRequestDto(email = email.trim(), password = password))
        }.getOrElse { ex ->
            return Result.failure(
                IllegalStateException("Сервер Spring Boot недоступен (${ex.localizedMessage ?: "нет связи"})")
            )
        }

        if (!response.isSuccessful || response.body() == null) {
            return Result.failure(
                IllegalStateException(SpringSyncMappers.parseSpringErrorMessage(response.code(), response.errorBody()?.string()))
            )
        }

        val auth = response.body()!!
        preferences.setAuthToken(auth.token)
        val localUser = upsertUserFromSpring(auth.user, rawPassword = password, isFreshRegister = false)
        preferences.setCurrentUserId(localUser.id)
        runCatching {
            syncAllInternal(api, SpringSyncMappers.toBearerHeader(auth.token), localUser)
        }
        return Result.success(localUser)
    }

    /** Регистрирует пользователя через `POST /api/auth/register`, сохраняет JWT и локальный профиль. */
    suspend fun registerRemote(email: String, password: String, fullName: String): Result<UserEntity> {
        val settings = preferences.settingsFlow.first()
        val api = RetrofitProvider.createApi(settings.springBaseUrl)
        val response = runCatching {
            api.register(
                RegisterRequestDto(
                    email = email.trim(),
                    password = password,
                    fullName = fullName.trim()
                )
            )
        }.getOrElse { ex ->
            return Result.failure(
                IllegalStateException("Сервер Spring Boot недоступен (${ex.localizedMessage ?: "нет связи"})")
            )
        }

        if (!response.isSuccessful || response.body() == null) {
            return Result.failure(
                IllegalStateException(SpringSyncMappers.parseSpringErrorMessage(response.code(), response.errorBody()?.string()))
            )
        }

        val auth = response.body()!!
        preferences.setAuthToken(auth.token)
        val localUser = upsertUserFromSpring(auth.user, rawPassword = password, isFreshRegister = true)
        preferences.setCurrentUserId(localUser.id)
        runCatching {
            syncAllInternal(api, SpringSyncMappers.toBearerHeader(auth.token), localUser)
        }
        return Result.success(localUser)
    }

    /** Принудительно загружает справочники, рецепты и данные текущего пользователя с сервера Spring Boot. */
    suspend fun syncAllFromServer(): Result<String> {
        val settings = preferences.settingsFlow.first()
        if (settings.dataSourceMode != DataSourceMode.REMOTE_SPRING) {
            return Result.failure(IllegalStateException("Сначала выберите режим работы Spring API"))
        }
        val token = settings.authToken?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Отсутствует JWT-токен. Выполните повторный вход в режиме Spring API"))
        val userId = settings.currentUserId
            ?: return Result.failure(IllegalStateException("Пользователь не авторизован"))
        val localUser = userDao.findById(userId)
            ?: return Result.failure(IllegalStateException("Локальный профиль не найден"))

        return runCatching {
            val api = RetrofitProvider.createApi(settings.springBaseUrl)
            val bearer = SpringSyncMappers.toBearerHeader(token)
            val profileResp = api.getProfile(bearer)
            val updatedUser = if (profileResp.isSuccessful && profileResp.body() != null) {
                upsertUserFromSpring(profileResp.body()!!, rawPassword = null, isFreshRegister = false)
            } else {
                localUser
            }
            val (productsCount, recipesCount, entriesCount) = syncAllInternal(api, bearer, updatedUser)
            "Синхронизация с Spring завершена: продуктов $productsCount, рецептов $recipesCount, записей дневника $entriesCount"
        }
    }

    /** Отправляет обновлённый профиль пользователя на `PUT /api/profile/me` и синхронизирует ответ. */
    suspend fun pushProfileUpdate(localUser: UserEntity, recalculateTargets: Boolean) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val resp = api.updateProfile(
                bearer,
                UpdateProfileRequestDto(
                    fullName = localUser.fullName,
                    gender = localUser.gender.name,
                    birthDateIso = localUser.birthDateIso,
                    heightCm = localUser.heightCm,
                    weightKg = localUser.weightKg,
                    targetWeightKg = localUser.targetWeightKg,
                    goal = localUser.goal.name,
                    activityLevel = localUser.activityLevel.name,
                    recalculateTargets = recalculateTargets
                )
            )
            if (resp.isSuccessful && resp.body() != null) {
                upsertUserFromSpring(resp.body()!!, rawPassword = null, isFreshRegister = false)
            }
        }
    }

    /** Отправляет ручные нормы КБЖУ и воды на `PUT /api/profile/targets`. */
    suspend fun pushMacroTargets(
        caloriesTarget: Int,
        proteinTargetG: Int,
        fatTargetG: Int,
        carbsTargetG: Int,
        waterTargetMl: Int
    ) {
        val (api, bearer) = activeContext() ?: return
        val (pPct, fPct, cPct) = SpringSyncMappers.computeMacroPercentages(proteinTargetG, fatTargetG, carbsTargetG)
        runCatching {
            api.updateMacroTargets(
                bearer,
                MacroTargetsUpdateRequestDto(
                    dailyCaloriesTarget = caloriesTarget,
                    proteinPct = pPct,
                    fatPct = fPct,
                    carbsPct = cPct,
                    waterTargetMl = waterTargetMl
                )
            )
        }
    }

    /** Отправляет распределение приёмов пищи на `PUT /api/profile/meal-distribution`. */
    suspend fun pushMealDistribution(distribution: Map<MealType, Int>) {
        val (api, bearer) = activeContext() ?: return
        val map = MealType.entries.associate { it.name to (distribution[it] ?: it.defaultPercent) }
        runCatching {
            api.updateMealDistribution(bearer, MealDistributionRequestDto(map))
        }
    }

    /** Отправляет создание или обновление рецепта на `POST/PUT /api/recipes`. */
    suspend fun pushRecipe(
        previousName: String?,
        name: String,
        description: String,
        localCategoryId: Long,
        servingsCount: Int,
        cookingTimeMin: Int,
        ingredients: List<Pair<ProductEntity, Double>>
    ) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val remoteCatId = resolveRemoteCategoryId(api, localCategoryId) ?: return
            val remoteProducts = api.getProducts().body().orEmpty()
            val remoteIngredients = ingredients.mapNotNull { (prod, grams) ->
                val matched = remoteProducts.firstOrNull { it.name.equals(prod.name, ignoreCase = true) }
                matched?.id?.let { RecipeIngredientDto(productId = it, weightGrams = grams) }
            }
            if (remoteIngredients.isEmpty()) return

            val request = CreateOrUpdateRecipeRequestDto(
                name = name.trim(),
                description = description.trim(),
                categoryId = remoteCatId,
                servingsCount = servingsCount.coerceAtLeast(1),
                cookingTimeMin = cookingTimeMin.coerceAtLeast(1),
                ingredients = remoteIngredients
            )
            val existingRemoteId = previousName?.let { resolveRemoteRecipeId(api, bearer, it) }
            if (existingRemoteId != null) {
                api.updateRecipe(bearer, existingRemoteId, request)
            } else {
                api.createRecipe(bearer, request)
            }
        }
    }

    suspend fun pushToggleRecipeFavorite(recipeName: String) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            resolveRemoteRecipeId(api, bearer, recipeName)?.let { remoteId ->
                api.toggleRecipeFavorite(bearer, remoteId)
            }
        }
    }

    suspend fun pushDeleteRecipe(recipeName: String) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            resolveRemoteRecipeId(api, bearer, recipeName)?.let { remoteId ->
                api.deleteRecipe(bearer, remoteId)
            }
        }
    }

    suspend fun pushDiaryProductEntry(dateIso: String, timeHhMm: String, mealType: MealType, productName: String, weightGrams: Double) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val prodId = api.getProducts(query = productName).body()
                ?.firstOrNull { it.name.equals(productName, ignoreCase = true) }?.id ?: return
            api.addDiaryEntry(
                bearer,
                CreateDiaryEntryRequestDto(
                    dateIso = dateIso,
                    timeHhMm = timeHhMm,
                    mealType = mealType.name,
                    itemType = "PRODUCT",
                    productId = prodId,
                    weightGrams = weightGrams
                )
            )
        }
    }

    suspend fun pushDiaryRecipeEntry(dateIso: String, timeHhMm: String, mealType: MealType, recipeName: String, weightGrams: Double) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val recId = resolveRemoteRecipeId(api, bearer, recipeName) ?: return
            api.addDiaryEntry(
                bearer,
                CreateDiaryEntryRequestDto(
                    dateIso = dateIso,
                    timeHhMm = timeHhMm,
                    mealType = mealType.name,
                    itemType = "RECIPE",
                    recipeId = recId,
                    weightGrams = weightGrams
                )
            )
        }
    }

    suspend fun pushUpdateDiaryWeight(entry: DiaryEntryEntity, newWeightGrams: Double) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val remoteId = findRemoteDiaryEntryId(api, bearer, entry) ?: return
            api.updateDiaryWeight(bearer, remoteId, UpdateDiaryWeightRequestDto(newWeightGrams))
        }
    }

    suspend fun pushDeleteDiaryEntry(entry: DiaryEntryEntity) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val remoteId = findRemoteDiaryEntryId(api, bearer, entry) ?: return
            api.deleteDiaryEntry(bearer, remoteId)
        }
    }

    suspend fun pushDiaryQuickCalories(
        dateIso: String,
        timeHhMm: String,
        mealType: MealType,
        itemName: String,
        weightGrams: Double,
        calories: Double,
        protein: Double,
        fat: Double,
        carbs: Double,
        fiber: Double
    ) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            api.addDiaryEntry(
                bearer,
                CreateDiaryEntryRequestDto(
                    dateIso = dateIso,
                    timeHhMm = timeHhMm,
                    mealType = mealType.name,
                    itemType = "QUICK",
                    weightGrams = weightGrams.coerceIn(1.0, 5000.0),
                    itemName = itemName,
                    calories = calories,
                    protein = protein,
                    fat = fat,
                    carbs = carbs,
                    fiber = fiber
                )
            )
        }
    }

    suspend fun pushCopyDiary(
        sourceDateIso: String,
        targetDateIsos: List<String>,
        sourceMeal: MealType?,
        targetMeal: MealType?,
        singleEntry: DiaryEntryEntity? = null,
        deleteSource: Boolean = false
    ) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            if (singleEntry != null) {
                val remoteEntryId = findRemoteDiaryEntryId(api, bearer, singleEntry)
                if (remoteEntryId != null) {
                    api.copyDiaryEntries(
                        bearer,
                        CopyDiaryRequestDto(
                            sourceDateIso = sourceDateIso,
                            targetDateIso = targetDateIsos.firstOrNull(),
                            mealType = sourceMeal?.name,
                            targetMealType = targetMeal?.name,
                            targetDateIsos = targetDateIsos,
                            entryId = remoteEntryId,
                            deleteSource = deleteSource
                        )
                    )
                    return@runCatching
                }
                val effectiveMeal = targetMeal ?: singleEntry.mealType
                for (targetIso in targetDateIsos) {
                    when (singleEntry.itemType) {
                        DiaryItemType.PRODUCT -> pushDiaryProductEntry(targetIso, singleEntry.timeHhMm, effectiveMeal, singleEntry.itemName, singleEntry.weightGrams)
                        DiaryItemType.RECIPE -> pushDiaryRecipeEntry(targetIso, singleEntry.timeHhMm, effectiveMeal, singleEntry.itemName, singleEntry.weightGrams)
                        DiaryItemType.QUICK -> pushDiaryQuickCalories(
                            targetIso, singleEntry.timeHhMm, effectiveMeal, singleEntry.itemName,
                            singleEntry.weightGrams, singleEntry.calories, singleEntry.protein, singleEntry.fat, singleEntry.carbs, singleEntry.fiber
                        )
                    }
                }
                if (deleteSource) {
                    pushDeleteDiaryEntry(singleEntry)
                }
            } else {
                api.copyDiaryEntries(
                    bearer,
                    CopyDiaryRequestDto(
                        sourceDateIso = sourceDateIso,
                        targetDateIso = targetDateIsos.firstOrNull(),
                        mealType = sourceMeal?.name,
                        targetMealType = targetMeal?.name,
                        targetDateIsos = targetDateIsos
                    )
                )
            }
        }
    }

    suspend fun pushAddActivity(activity: ActivityLogEntity) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            api.addActivity(
                bearer,
                CreateActivityRequestDto(
                    dateIso = activity.dateIso,
                    timeHhMm = activity.timeHhMm,
                    activityType = activity.activityType.name,
                    title = activity.title,
                    durationMin = activity.durationMin,
                    caloriesOverride = activity.caloriesBurned
                )
            )
        }
    }

    suspend fun pushDeleteActivity(activity: ActivityLogEntity) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val remoteList = api.getActivities(bearer, activity.dateIso).body().orEmpty()
            val match = remoteList.firstOrNull {
                it.title.equals(activity.title, ignoreCase = true) && it.durationMin == activity.durationMin
            }
            match?.id?.let { api.deleteActivity(bearer, it) }
        }
    }

    suspend fun pushDailyNote(note: DailyNoteEntity) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            api.upsertDailyNote(
                bearer,
                UpsertDailyNoteRequestDto(
                    dateIso = note.dateIso,
                    sleepHours = note.sleepHours,
                    energyLevel = note.energyLevel,
                    mood = note.mood,
                    noteText = note.noteText
                )
            )
        }
    }

    suspend fun pushDeleteDailyNote(dateIso: String) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            api.deleteDailyNote(bearer, dateIso)
        }
    }

    suspend fun pushAddWater(dateIso: String, amountMl: Int) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            api.addWater(bearer, AddWaterRequestDto(dateIso = dateIso, amountMl = amountMl.coerceIn(50, 3000)))
        }
    }

    suspend fun pushSetWaterTotal(dateIso: String, amountMl: Int) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            api.setWaterTotal(bearer, SetWaterRequestDto(dateIso = dateIso, amountMl = amountMl.coerceIn(0, 5000)))
        }
    }

    suspend fun pushNotifications(prefs: NotificationPreferences) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            api.updateNotificationPreferences(
                bearer,
                NotificationPreferencesDto(
                    breakfastEnabled = prefs.breakfastEnabled,
                    breakfastTime = prefs.breakfastTime,
                    snackEnabled = prefs.snackEnabled,
                    snackTime = prefs.snackTime,
                    lunchEnabled = prefs.lunchEnabled,
                    lunchTime = prefs.lunchTime,
                    dinnerEnabled = prefs.dinnerEnabled,
                    dinnerTime = prefs.dinnerTime,
                    waterEnabled = prefs.waterEnabled,
                    waterTimes = prefs.waterTimesList,
                    activityEnabled = prefs.activityEnabled,
                    activityTime = prefs.activityTime,
                    weighInEnabled = prefs.weighInEnabled,
                    weighInDayOfWeek = prefs.weighInDayOfWeek,
                    weighInTime = prefs.weighInTime,
                    emailDigestEnabled = prefs.emailDigestEnabled,
                    secondBreakfastEnabled = prefs.secondBreakfastEnabled,
                    secondBreakfastTime = prefs.secondBreakfastTime,
                    afternoonSnackEnabled = prefs.afternoonSnackEnabled,
                    afternoonSnackTime = prefs.afternoonSnackTime
                )
            )
        }
    }

    suspend fun pushDeleteWaterLog(localLog: WaterLogEntity) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val remoteLogs = api.getWaterLogs(bearer, localLog.dateIso).body().orEmpty()
            val match = remoteLogs.firstOrNull {
                it.amountMl == localLog.amountMl && it.timeHhMm == localLog.timeHhMm
            } ?: remoteLogs.firstOrNull { it.amountMl == localLog.amountMl }
            match?.id?.let { api.deleteWaterLog(bearer, it) }
        }
    }

    suspend fun pushAddMeasurement(m: BodyMeasurementEntity) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            api.addMeasurement(
                bearer,
                AddMeasurementRequestDto(
                    dateIso = m.dateIso,
                    weightKg = m.weightKg,
                    shouldersCm = m.shouldersCm,
                    chestCm = m.chestCm,
                    armsCm = m.armsCm,
                    waistCm = m.waistCm,
                    abdomenCm = m.abdomenCm,
                    hipsCm = m.hipsCm,
                    thighCm = m.thighCm
                )
            )
        }
    }

    suspend fun pushDeleteMeasurement(localM: BodyMeasurementEntity) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val remoteList = api.getMeasurements(bearer).body().orEmpty()
            val match = remoteList.firstOrNull {
                it.dateIso == localM.dateIso && kotlin.math.abs(it.weightKg - localM.weightKg) < 0.05
            } ?: remoteList.firstOrNull { it.dateIso == localM.dateIso }
            match?.id?.let { api.deleteMeasurement(bearer, it) }
        }
    }

    suspend fun pushAdminSaveProduct(previousName: String?, product: ProductEntity) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val remoteCatId = resolveRemoteCategoryId(api, product.categoryId) ?: return
            val dto = ProductDto(
                name = product.name,
                categoryId = remoteCatId,
                caloriesPer100g = product.caloriesPer100g,
                proteinPer100g = product.proteinPer100g,
                fatPer100g = product.fatPer100g,
                carbsPer100g = product.carbsPer100g,
                fiberPer100g = product.fiberPer100g,
                defaultServingG = product.defaultServingG,
                barcode = product.barcode
            )
            val existingRemoteId = previousName?.let { prev ->
                api.getProducts(query = prev).body()
                    ?.firstOrNull { it.name.equals(prev, ignoreCase = true) }?.id
            }
            if (existingRemoteId != null) {
                api.updateProduct(bearer, existingRemoteId, dto.copy(id = existingRemoteId))
            } else {
                api.createProduct(bearer, dto)
            }
        }
    }

    suspend fun pushCreateUserProduct(product: ProductEntity): ProductDto? {
        val (api, bearer) = activeContext() ?: return null
        return runCatching {
            val localCat = categoryDao.getAllCategories().firstOrNull { it.id == product.categoryId }
            val remoteCatId = resolveRemoteCategoryId(api, product.categoryId)
            val resp = api.createUserProduct(
                bearer,
                CreateUserProductRequestDto(
                    name = product.name,
                    categoryId = remoteCatId,
                    categoryName = localCat?.name,
                    caloriesPer100g = product.caloriesPer100g,
                    proteinPer100g = product.proteinPer100g,
                    fatPer100g = product.fatPer100g,
                    carbsPer100g = product.carbsPer100g,
                    fiberPer100g = product.fiberPer100g,
                    defaultServingG = product.defaultServingG.coerceIn(1, 5000),
                    barcode = product.barcode
                )
            )
            if (resp.isSuccessful) resp.body() else null
        }.getOrNull()
    }

    suspend fun pushDeleteUserProduct(productName: String, isAdmin: Boolean) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val remoteId = api.getProducts(query = productName).body()
                ?.firstOrNull { it.name.equals(productName, ignoreCase = true) }?.id ?: return
            if (isAdmin) {
                api.deleteProduct(bearer, remoteId)
            } else {
                api.deleteUserProduct(bearer, remoteId)
            }
        }
    }

    suspend fun pushAdminDeleteProduct(productName: String) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val remoteId = api.getProducts(query = productName).body()
                ?.firstOrNull { it.name.equals(productName, ignoreCase = true) }?.id ?: return
            api.deleteProduct(bearer, remoteId)
        }
    }

    suspend fun pushAdminCategory(name: String, type: CategoryType) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            api.createCategory(bearer, CreateCategoryRequestDto(name = name.trim(), type = type.name))
        }
    }

    suspend fun pushAdminUserUpdate(userEmail: String, role: UserRole, isActive: Boolean) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val remoteId = api.getAllUsers(bearer).body()
                ?.firstOrNull { it.email.equals(userEmail, ignoreCase = true) }?.id ?: return
            api.updateUserRoleAndStatus(bearer, remoteId, AdminUserUpdateRequestDto(role.name, isActive))
        }
    }

    suspend fun pushAdminDeleteUser(userEmail: String) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            val remoteId = api.getAllUsers(bearer).body()
                ?.firstOrNull { it.email.equals(userEmail, ignoreCase = true) }?.id ?: return
            api.deleteUser(bearer, remoteId)
        }
    }

    /** Скачивает отчёт `.xlsx` или `.pdf` с сервера Spring (`GET /api/reports/export`). */
    suspend fun fetchServerReportBytes(
        startDateIso: String,
        endDateIso: String,
        format: String
    ): Result<ByteArray> {
        val settings = preferences.settingsFlow.first()
        val token = settings.authToken?.takeIf { it.isNotBlank() }
            ?: return Result.failure(
                IllegalStateException("Переключитесь на Spring API и выполните вход для получения JWT-токена")
            )
        val api = RetrofitProvider.createApi(settings.springBaseUrl)
        val response = runCatching {
            api.exportReport(SpringSyncMappers.toBearerHeader(token), startDateIso, endDateIso, format)
        }.getOrElse { ex ->
            return Result.failure(IllegalStateException("Сервер Spring недоступен (${ex.localizedMessage ?: "нет связи"})"))
        }

        if (!response.isSuccessful || response.body() == null) {
            return Result.failure(
                IllegalStateException(SpringSyncMappers.parseSpringErrorMessage(response.code(), response.errorBody()?.string()))
            )
        }
        return Result.success(response.body()!!.bytes())
    }

    /** Отправляет сводку рациона на e-mail через `POST /api/notifications/send-digest`. */
    suspend fun sendServerEmailDigest(dateIso: String): Result<NotificationStatusDto> {
        val settings = preferences.settingsFlow.first()
        val token = settings.authToken?.takeIf { it.isNotBlank() }
            ?: return Result.failure(
                IllegalStateException("Переключитесь на Spring API и выполните вход для получения JWT-токена")
            )
        val api = RetrofitProvider.createApi(settings.springBaseUrl)
        val response = runCatching {
            api.sendDigestEmail(SpringSyncMappers.toBearerHeader(token), dateIso)
        }.getOrElse { ex ->
            return Result.failure(IllegalStateException("Сервер Spring недоступен (${ex.localizedMessage ?: "нет связи"})"))
        }

        if (!response.isSuccessful || response.body() == null) {
            return Result.failure(
                IllegalStateException(SpringSyncMappers.parseSpringErrorMessage(response.code(), response.errorBody()?.string()))
            )
        }
        return Result.success(response.body()!!)
    }

    // --- Приватные методы синхронизации ---

    private suspend fun upsertUserFromSpring(
        dto: UserProfileDto,
        rawPassword: String?,
        isFreshRegister: Boolean
    ): UserEntity {
        val existing = userDao.findByEmail(dto.email.trim())
        val passHash = when {
            !rawPassword.isNullOrEmpty() -> PasswordHasher.sha256(rawPassword)
            existing != null -> existing.passwordHash
            else -> PasswordHasher.sha256("SpringAuth123")
        }
        return if (existing != null) {
            val updated = dto.toLocalUserEntity(
                localId = existing.id,
                existingPasswordHash = passHash,
                existingMealDistributionSpec = existing.mealDistributionSpec,
                onboardingCompleted = if (isFreshRegister) false else true,
                existingCreatedAtIso = existing.createdAtIso
            )
            userDao.updateUser(updated)
            updated
        } else {
            val idTaken = userDao.findById(dto.id) != null
            val candidate = dto.toLocalUserEntity(
                localId = if (idTaken) 0L else dto.id,
                existingPasswordHash = passHash,
                onboardingCompleted = !isFreshRegister
            )
            val newId = userDao.insertUser(candidate)
            candidate.copy(id = newId)
        }
    }

    private suspend fun syncAllInternal(
        api: SpringCalorieApi,
        bearer: String,
        localUser: UserEntity
    ): Triple<Int, Int, Int> {
        val remoteCats = api.getCategories().body().orEmpty()
        val remoteCatToLocalCat = syncCategories(remoteCats)

        val remoteProds = api.getProducts().body().orEmpty()
        val fallbackProdCatId = remoteCatToLocalCat.values.firstOrNull()
            ?: categoryDao.getAllCategories().firstOrNull()?.id ?: 1L
        val remoteSelfId = runCatching { api.getProfile(bearer).body()?.id }.getOrNull()
        val remoteProdToLocalProd = syncProducts(remoteProds, remoteCatToLocalCat, fallbackProdCatId, remoteSelfId, localUser.id)

        val remoteRecipes = api.getRecipes(bearer).body().orEmpty()
        val fallbackRecCatId = categoryDao.getAllCategories()
            .firstOrNull { it.type == CategoryType.RECIPE }?.id ?: fallbackProdCatId
        syncRecipes(remoteRecipes, remoteCatToLocalCat, remoteProdToLocalProd, fallbackRecCatId, localUser.id)

        if (localUser.role == UserRole.ADMIN) {
            api.getAllUsers(bearer).body()?.forEach { remoteUser ->
                if (!remoteUser.email.equals(localUser.email, ignoreCase = true)) {
                    upsertUserFromSpring(remoteUser, rawPassword = null, isFreshRegister = false)
                }
            }
        }

        val measurementsResp = api.getMeasurements(bearer)
        if (measurementsResp.isSuccessful && measurementsResp.body() != null) {
            trackingDao.deleteMeasurementsForUser(localUser.id)
            val mapped = measurementsResp.body()!!.map { it.toLocalEntity(localUser.id) }
            if (mapped.isNotEmpty()) trackingDao.insertMeasurements(mapped)
        }

        val todayIso = LocalDate.now().toString()
        val fromIso = LocalDate.now().minusDays(14).toString()
        val summaryDates = api.getDailySummaries(bearer, fromIso, todayIso).body()
            ?.filter { it.entriesCount > 0 }?.map { it.dateIso }?.toSet().orEmpty()
        val datesToPull = (summaryDates + todayIso).distinct()

        var syncedEntriesCount = 0
        for (dateIso in datesToPull) {
            val diaryResp = api.getDiaryByDate(bearer, dateIso)
            if (diaryResp.isSuccessful && diaryResp.body() != null) {
                diaryDao.deleteEntriesForDate(localUser.id, dateIso)
                val entries = diaryResp.body()!!.map { dto ->
                    dto.toLocalEntity(
                        localUserId = localUser.id,
                        resolvedProductId = dto.productId?.let { remoteProdToLocalProd[it] },
                        resolvedRecipeId = dto.recipeId
                    )
                }
                if (entries.isNotEmpty()) {
                    diaryDao.insertEntries(entries)
                    syncedEntriesCount += entries.size
                }
            }
        }

        val waterResp = api.getWaterLogs(bearer, todayIso)
        if (waterResp.isSuccessful && waterResp.body() != null) {
            trackingDao.deleteWaterLogsForDate(localUser.id, todayIso)
            val logs = waterResp.body()!!.map { it.toLocalEntity(localUser.id) }
            if (logs.isNotEmpty()) trackingDao.insertWaterLogs(logs)
        }

        val actResp = runCatching { api.getActivities(bearer, todayIso) }.getOrNull()
        if (actResp != null && actResp.isSuccessful && actResp.body() != null) {
            trackingDao.deleteActivitiesForDate(localUser.id, todayIso)
            val acts = actResp.body()!!.map { it.toLocalEntity(localUser.id) }
            if (acts.isNotEmpty()) trackingDao.insertActivities(acts)
        }

        val noteResp = runCatching { api.getDailyNote(bearer, todayIso) }.getOrNull()
        if (noteResp != null && noteResp.isSuccessful && noteResp.body() != null) {
            val dto = noteResp.body()!!
            if (dto.id != null || dto.noteText.isNotBlank() || !dto.mood.isNullOrBlank() || dto.sleepHours != null || dto.energyLevel != null) {
                val existingNote = trackingDao.getDailyNoteForDate(localUser.id, dto.dateIso)
                trackingDao.upsertDailyNote(dto.toLocalEntity(localUser.id).copy(id = existingNote?.id ?: 0L))
            }
        }

        val notifResp = runCatching { api.getNotificationPreferences(bearer) }.getOrNull()
        if (notifResp != null && notifResp.isSuccessful && notifResp.body() != null) {
            val n = notifResp.body()!!
            preferences.updateNotifications(
                NotificationPreferences(
                    breakfastEnabled = n.breakfastEnabled,
                    breakfastTime = n.breakfastTime,
                    snackEnabled = n.snackEnabled,
                    snackTime = n.snackTime,
                    lunchEnabled = n.lunchEnabled,
                    lunchTime = n.lunchTime,
                    dinnerEnabled = n.dinnerEnabled,
                    dinnerTime = n.dinnerTime,
                    waterEnabled = n.waterEnabled,
                    waterTimesCsv = n.waterTimes.joinToString(",").ifBlank { "12:00" },
                    activityEnabled = n.activityEnabled,
                    activityTime = n.activityTime,
                    weighInEnabled = n.weighInEnabled,
                    weighInDayOfWeek = n.weighInDayOfWeek.coerceIn(1, 7),
                    weighInTime = n.weighInTime,
                    emailDigestEnabled = n.emailDigestEnabled,
                    secondBreakfastEnabled = n.secondBreakfastEnabled == true,
                    secondBreakfastTime = n.secondBreakfastTime ?: "10:30",
                    afternoonSnackEnabled = n.afternoonSnackEnabled == true,
                    afternoonSnackTime = n.afternoonSnackTime ?: "16:00"
                )
            )
        }

        val fastResp = runCatching { api.getFastingState(bearer) }.getOrNull()
        if (fastResp != null && fastResp.isSuccessful && fastResp.body() != null) {
            val f = fastResp.body()!!
            preferences.setFastingState(
                FastingState(
                    protocol = f.protocol,
                    fastingHours = f.fastingHours,
                    eatingHours = f.eatingHours,
                    active = f.active,
                    startedAtEpochMs = f.startedAtEpochMs
                )
            )
        }

        return Triple(remoteProds.size, remoteRecipes.size, syncedEntriesCount)
    }

    suspend fun pushFastingState(state: FastingState) {
        val (api, bearer) = activeContext() ?: return
        runCatching {
            api.updateFastingState(
                bearer,
                UpdateFastingStateRequestDto(
                    protocol = state.protocol,
                    fastingHours = state.fastingHours,
                    eatingHours = state.eatingHours,
                    active = state.active,
                    startedAtEpochMs = state.startedAtEpochMs
                )
            )
        }
    }

    suspend fun fetchRemoteBarcodeProduct(barcode: String): ProductDto? {
        val settings = preferences.settingsFlow.first()
        if (settings.dataSourceMode != DataSourceMode.REMOTE_SPRING) return null
        return runCatching {
            val api = RetrofitProvider.createApi(settings.springBaseUrl)
            val resp = api.getProductByBarcode(barcode)
            if (resp.isSuccessful) resp.body() else null
        }.getOrNull()
    }

    suspend fun pushImportBarcodeProduct(product: ProductEntity): ProductDto? {
        val (api, bearer) = activeContext() ?: return null
        return runCatching {
            val localCat = categoryDao.getAllCategories().firstOrNull { it.id == product.categoryId }
            val remoteCatId = resolveRemoteCategoryId(api, product.categoryId)
            val resp = api.importProductByBarcode(
                bearer,
                ImportBarcodeProductRequestDto(
                    barcode = product.barcode,
                    name = product.name,
                    categoryId = remoteCatId,
                    caloriesPer100g = product.caloriesPer100g,
                    proteinPer100g = product.proteinPer100g,
                    fatPer100g = product.fatPer100g,
                    carbsPer100g = product.carbsPer100g,
                    fiberPer100g = product.fiberPer100g,
                    defaultServingG = product.defaultServingG,
                    categoryName = localCat?.name
                )
            )
            if (resp.isSuccessful) resp.body() else null
        }.getOrNull()
    }

    private suspend fun syncCategories(remoteCats: List<CategoryDto>): Map<Long, Long> {
        val localCats = categoryDao.getAllCategories().toMutableList()
        val idMap = mutableMapOf<Long, Long>()
        for (rc in remoteCats) {
            val rType = runCatching { CategoryType.valueOf(rc.type.uppercase()) }.getOrDefault(CategoryType.PRODUCT)
            val existing = localCats.firstOrNull {
                it.name.equals(rc.name, ignoreCase = true) && it.type == rType
            }
            if (existing != null) {
                idMap[rc.id] = existing.id
            } else {
                val idBusy = localCats.any { it.id == rc.id }
                val insertedId = categoryDao.insertCategory(rc.toLocalEntity(localId = if (idBusy) 0L else rc.id))
                val created = rc.toLocalEntity(localId = insertedId)
                localCats += created
                idMap[rc.id] = insertedId
            }
        }
        return idMap
    }

    private suspend fun syncProducts(
        remoteProds: List<ProductDto>,
        catMap: Map<Long, Long>,
        fallbackCatId: Long,
        remoteCurrentUserId: Long? = null,
        localCurrentUserId: Long? = null
    ): Map<Long, Long> {
        val localProds = productDao.getAllProducts().toMutableList()
        val idMap = mutableMapOf<Long, Long>()
        for (rp in remoteProds) {
            val remoteId = rp.id ?: continue
            val localCatId = catMap[rp.categoryId] ?: fallbackCatId
            val resolvedAuthorId = if (rp.createdByUserId != null && remoteCurrentUserId != null && rp.createdByUserId == remoteCurrentUserId) {
                localCurrentUserId ?: rp.createdByUserId
            } else {
                rp.createdByUserId
            }
            val existing = localProds.firstOrNull { it.name.equals(rp.name, ignoreCase = true) }
            if (existing != null) {
                val updated = rp.toLocalEntity(localId = existing.id, resolvedCategoryId = localCatId, resolvedAuthorId = resolvedAuthorId)
                productDao.updateProduct(updated)
                idMap[remoteId] = existing.id
            } else {
                val idBusy = localProds.any { it.id == remoteId }
                val candidate = rp.toLocalEntity(localId = if (idBusy) 0L else remoteId, resolvedCategoryId = localCatId, resolvedAuthorId = resolvedAuthorId)
                val insertedId = productDao.insertProduct(candidate)
                localProds += candidate.copy(id = insertedId)
                idMap[remoteId] = insertedId
            }
        }
        return idMap
    }

    private suspend fun syncRecipes(
        remoteRecipes: List<RecipeDto>,
        catMap: Map<Long, Long>,
        prodMap: Map<Long, Long>,
        fallbackCatId: Long,
        fallbackAuthorId: Long
    ) {
        val localRecipes = recipeDao.getAllRecipes().toMutableList()
        for (rr in remoteRecipes) {
            val localCatId = catMap[rr.categoryId] ?: fallbackCatId
            val existing = localRecipes.firstOrNull { it.name.equals(rr.name, ignoreCase = true) }
            val entity = RecipeEntity(
                id = existing?.id ?: 0L,
                name = rr.name,
                description = rr.description,
                categoryId = localCatId,
                authorUserId = existing?.authorUserId ?: fallbackAuthorId,
                isSystem = rr.isSystem,
                isFavorite = rr.isFavorite,
                servingsCount = rr.servingsCount.coerceAtLeast(1),
                cookingTimeMin = rr.cookingTimeMin.coerceAtLeast(1),
                totalWeightG = rr.totalWeightG,
                totalCalories = rr.totalCalories,
                totalProtein = rr.totalProtein,
                totalFat = rr.totalFat,
                totalCarbs = rr.totalCarbs,
                totalFiber = rr.totalFiber
            )
            val localRecipeId = if (existing != null) {
                recipeDao.updateRecipe(entity)
                existing.id
            } else {
                val newId = recipeDao.insertRecipe(entity)
                localRecipes += entity.copy(id = newId)
                newId
            }

            val mappedIngredients = rr.ingredients.mapNotNull { ing ->
                val localProdId = prodMap[ing.productId] ?: return@mapNotNull null
                RecipeIngredientEntity(
                    recipeId = localRecipeId,
                    productId = localProdId,
                    weightGrams = ing.weightGrams
                )
            }
            if (mappedIngredients.isNotEmpty()) {
                recipeDao.deleteIngredientsForRecipe(localRecipeId)
                recipeDao.insertIngredients(mappedIngredients)
            }
        }
    }

    private suspend fun resolveRemoteCategoryId(api: SpringCalorieApi, localCategoryId: Long): Long? {
        val localCat = categoryDao.getAllCategories().firstOrNull { it.id == localCategoryId } ?: return null
        val remoteCats = api.getCategories(localCat.type.name).body().orEmpty()
        return remoteCats.firstOrNull { it.name.equals(localCat.name, ignoreCase = true) }?.id
            ?: remoteCats.firstOrNull()?.id
    }

    private suspend fun resolveRemoteRecipeId(api: SpringCalorieApi, bearer: String, recipeName: String): Long? {
        return api.getRecipes(bearer, query = recipeName).body()
            ?.firstOrNull { it.name.equals(recipeName, ignoreCase = true) }?.id
    }

    private suspend fun findRemoteDiaryEntryId(
        api: SpringCalorieApi,
        bearer: String,
        localEntry: DiaryEntryEntity
    ): Long? {
        val entries = api.getDiaryByDate(bearer, localEntry.dateIso).body().orEmpty()
        return entries.firstOrNull {
            it.itemName.equals(localEntry.itemName, ignoreCase = true) &&
                it.mealType.equals(localEntry.mealType.name, ignoreCase = true) &&
                kotlin.math.abs(it.weightGrams - localEntry.weightGrams) < 0.2
        }?.id ?: entries.firstOrNull {
            it.itemName.equals(localEntry.itemName, ignoreCase = true) &&
                it.mealType.equals(localEntry.mealType.name, ignoreCase = true)
        }?.id
    }
}
