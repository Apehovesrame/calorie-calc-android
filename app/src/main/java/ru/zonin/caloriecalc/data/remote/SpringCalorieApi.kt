package ru.zonin.caloriecalc.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Запрос авторизации на Spring Boot сервере (`POST /api/auth/login`). */
data class LoginRequestDto(
    val email: String,
    val password: String
)

/** Запрос регистрации нового пользователя (`POST /api/auth/register`). */
data class RegisterRequestDto(
    val email: String,
    val password: String,
    val fullName: String
)

/** Ответ авторизации с JWT Bearer токеном и профилем пользователя. */
data class AuthResponseDto(
    val token: String,
    val user: UserProfileDto
)

/** DTO профиля пользователя (соответствует `ProfileDtos.UserProfileDto`). */
data class UserProfileDto(
    val id: Long,
    val email: String,
    val fullName: String,
    val role: String,
    val gender: String,
    val birthDateIso: String,
    val heightCm: Int,
    val weightKg: Double,
    val targetWeightKg: Double,
    val goal: String,
    val activityLevel: String,
    val dailyCaloriesTarget: Int,
    val proteinTargetG: Int,
    val fatTargetG: Int,
    val carbsTargetG: Int,
    val waterTargetMl: Int,
    val isActive: Boolean
)

/** Запрос обновления антропометрии и целей профиля (`PUT /api/profile/me`). */
data class UpdateProfileRequestDto(
    val fullName: String,
    val gender: String,
    val birthDateIso: String,
    val heightCm: Int,
    val weightKg: Double,
    val targetWeightKg: Double,
    val goal: String,
    val activityLevel: String,
    val recalculateTargets: Boolean = true
)

/** Запрос ручной корректировки суточных норм КБЖУ (`PUT /api/profile/targets`). */
data class MacroTargetsUpdateRequestDto(
    val dailyCaloriesTarget: Int,
    val proteinPct: Int,
    val fatPct: Int,
    val carbsPct: Int,
    val waterTargetMl: Int
)

/** Запрос распределения калорий по приёмам пищи (`PUT /api/profile/meal-distribution`). */
data class MealDistributionRequestDto(
    val distribution: Map<String, Int>
)

/** Результат расчёта индекса массы тела (`GET /api/profile/bmi`). */
data class BmiResultDto(
    val bmi: Double,
    val categoryTitle: String,
    val advice: String,
    val minIdealWeightKg: Double,
    val maxIdealWeightKg: Double
)

/** Запрос администратора на изменение роли и активности пользователя (`PUT /api/admin/users/{id}`). */
data class AdminUserUpdateRequestDto(
    val role: String,
    val isActive: Boolean
)

/** DTO категории продуктов или рецептов. */
data class CategoryDto(
    val id: Long,
    val name: String,
    val type: String,
    val iconKey: String
)

/** Запрос создания категории (`POST /api/admin/categories`). */
data class CreateCategoryRequestDto(
    val name: String,
    val type: String
)

/** DTO продукта/ингредиента из справочника PostgreSQL. */
data class ProductDto(
    val id: Long? = null,
    val name: String,
    val categoryId: Long,
    val categoryName: String? = null,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val fatPer100g: Double,
    val carbsPer100g: Double,
    val fiberPer100g: Double,
    val defaultServingG: Int,
    val barcode: String? = null,
    val verified: Boolean? = null,
    val createdByUserId: Long? = null
)

/** Запрос создания пользовательского продукта (`POST /api/products`). */
data class CreateUserProductRequestDto(
    val name: String,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val fatPer100g: Double,
    val carbsPer100g: Double,
    val fiberPer100g: Double,
    val defaultServingG: Int? = 100,
    val barcode: String? = null
)

/** Запрос импорта продукта по штрихкоду или поиску (`POST /api/products/import-barcode`). */
data class ImportBarcodeProductRequestDto(
    val barcode: String? = null,
    val name: String,
    val categoryId: Long? = null,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val fatPer100g: Double,
    val carbsPer100g: Double,
    val fiberPer100g: Double,
    val defaultServingG: Int? = 100,
    val categoryName: String? = null
)

/** DTO ингредиента в составе рецепта. */
data class RecipeIngredientDto(
    val productId: Long,
    val productName: String? = null,
    val weightGrams: Double
)

/** DTO рецепта из конструктора блюд. */
data class RecipeDto(
    val id: Long? = null,
    val name: String,
    val description: String,
    val categoryId: Long,
    val categoryName: String? = null,
    val authorName: String? = null,
    val isSystem: Boolean = false,
    val isFavorite: Boolean = false,
    val servingsCount: Int,
    val cookingTimeMin: Int,
    val totalWeightG: Double,
    val totalCalories: Double,
    val totalProtein: Double,
    val totalFat: Double,
    val totalCarbs: Double,
    val totalFiber: Double = 0.0,
    val caloriesPerServing: Double = 0.0,
    val caloriesPer100g: Double = 0.0,
    val ingredients: List<RecipeIngredientDto> = emptyList()
)

/** Запрос создания/обновления рецепта (`POST/PUT /api/recipes`). */
data class CreateOrUpdateRecipeRequestDto(
    val name: String,
    val description: String,
    val categoryId: Long,
    val servingsCount: Int,
    val cookingTimeMin: Int,
    val ingredients: List<RecipeIngredientDto>
)

/** DTO записи дневника питания. */
data class DiaryEntryDto(
    val id: Long? = null,
    val dateIso: String,
    val timeHhMm: String,
    val mealType: String,
    val itemType: String,
    val productId: Long? = null,
    val recipeId: Long? = null,
    val itemName: String,
    val weightGrams: Double,
    val calories: Double,
    val protein: Double,
    val fat: Double,
    val carbs: Double,
    val fiber: Double = 0.0
)

/** Запрос создания записи дневника питания (`POST /api/diary`). */
data class CreateDiaryEntryRequestDto(
    val dateIso: String,
    val timeHhMm: String,
    val mealType: String,
    val itemType: String,
    val productId: Long? = null,
    val recipeId: Long? = null,
    val weightGrams: Double? = null,
    val itemName: String? = null,
    val calories: Double? = null,
    val protein: Double? = null,
    val fat: Double? = null,
    val carbs: Double? = null,
    val fiber: Double? = null
)

/** Запрос копирования дня, приёма пищи или записи на выбранные даты (`POST /api/diary/copy`). */
data class CopyDiaryRequestDto(
    val sourceDateIso: String,
    val targetDateIso: String? = null,
    val mealType: String? = null,
    val targetMealType: String? = null,
    val targetDateIsos: List<String>? = null,
    val entryId: Long? = null,
    val deleteSource: Boolean? = null
)

/** Запрос обновления массы порции записи дневника (`PATCH /api/diary/{id}`). */
data class UpdateDiaryWeightRequestDto(
    val weightGrams: Double
)

/** Агрегированная сводка питания за один день (`GET /api/diary/summary`). */
data class DailySummaryDto(
    val dateIso: String,
    val totalCalories: Double,
    val totalProtein: Double,
    val totalFat: Double,
    val totalCarbs: Double,
    val totalWaterMl: Int,
    val entriesCount: Int,
    val totalFiber: Double = 0.0,
    val burnedCalories: Double = 0.0
)

/** DTO тренировки / активности (`GET/POST /api/tracking/activities`). */
data class ActivityLogDto(
    val id: Long? = null,
    val dateIso: String,
    val timeHhMm: String,
    val activityType: String,
    val activityTypeName: String? = null,
    val title: String,
    val durationMin: Int,
    val caloriesBurned: Double
)

data class CreateActivityRequestDto(
    val dateIso: String,
    val timeHhMm: String? = null,
    val activityType: String,
    val title: String? = null,
    val durationMin: Int,
    val caloriesOverride: Double? = null,
    val intensity: String? = null
)

/** DTO заметки за день (`GET/PUT /api/tracking/notes`). */
data class DailyNoteDto(
    val id: Long? = null,
    val dateIso: String,
    val sleepHours: Double? = null,
    val energyLevel: Int? = null,
    val mood: String? = null,
    val noteText: String = ""
)

data class UpsertDailyNoteRequestDto(
    val dateIso: String,
    val sleepHours: Double? = null,
    val energyLevel: Int? = null,
    val mood: String? = null,
    val noteText: String = ""
)

/** DTO состояния таймера интервального голодания (`GET/PUT /api/tracking/fasting`). */
data class FastingStateDto(
    val protocol: String,
    val fastingHours: Int,
    val eatingHours: Int,
    val active: Boolean,
    val startedAtEpochMs: Long? = null
)

data class UpdateFastingStateRequestDto(
    val protocol: String,
    val fastingHours: Int,
    val eatingHours: Int,
    val active: Boolean,
    val startedAtEpochMs: Long? = null
)

/** DTO записи трекера воды (`GET/POST /api/tracking/water`). */
data class WaterLogDto(
    val id: Long? = null,
    val dateIso: String,
    val amountMl: Int,
    val timeHhMm: String
)

/** Запрос добавления воды (`POST /api/tracking/water`). */
data class AddWaterRequestDto(
    val dateIso: String,
    val amountMl: Int
)

/** Запрос установки суточного объёма воды (`PUT /api/tracking/water`). */
data class SetWaterRequestDto(
    val dateIso: String,
    val amountMl: Int
)

/** DTO замера тела и веса (`GET/POST /api/tracking/measurements`). */
data class BodyMeasurementDto(
    val id: Long? = null,
    val dateIso: String,
    val weightKg: Double,
    val shouldersCm: Double? = null,
    val chestCm: Double? = null,
    val armsCm: Double? = null,
    val waistCm: Double? = null,
    val abdomenCm: Double? = null,
    val hipsCm: Double? = null,
    val thighCm: Double? = null
)

/** Запрос сохранения замера тела (`POST /api/tracking/measurements`). */
data class AddMeasurementRequestDto(
    val dateIso: String,
    val weightKg: Double,
    val shouldersCm: Double? = null,
    val chestCm: Double? = null,
    val armsCm: Double? = null,
    val waistCm: Double? = null,
    val abdomenCm: Double? = null,
    val hipsCm: Double? = null,
    val thighCm: Double? = null
)

/** Статус отправки e-mail сводки (`POST /api/notifications/send-digest`). */
data class NotificationStatusDto(
    val recipientEmail: String,
    val subject: String,
    val deliveryMode: String,
    val message: String
)

/** Настройки уведомлений пользователя (`GET/PUT /api/notifications/preferences`). */
data class NotificationPreferencesDto(
    val breakfastEnabled: Boolean,
    val breakfastTime: String,
    val snackEnabled: Boolean,
    val snackTime: String,
    val lunchEnabled: Boolean,
    val lunchTime: String,
    val dinnerEnabled: Boolean,
    val dinnerTime: String,
    val waterEnabled: Boolean,
    val waterTimes: List<String>,
    val activityEnabled: Boolean,
    val activityTime: String,
    val weighInEnabled: Boolean,
    val weighInDayOfWeek: Int,
    val weighInTime: String,
    val emailDigestEnabled: Boolean,
    val secondBreakfastEnabled: Boolean? = false,
    val secondBreakfastTime: String? = "10:30",
    val afternoonSnackEnabled: Boolean? = false,
    val afternoonSnackTime: String? = "16:00"
)

/**
 * Retrofit-клиент REST API серверного приложения `CourseProjectSPRING` (PostgreSQL + Swagger + JWT).
 */
interface SpringCalorieApi {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<AuthResponseDto>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequestDto): Response<AuthResponseDto>

    @GET("api/profile/me")
    suspend fun getProfile(@Header("Authorization") bearerToken: String): Response<UserProfileDto>

    @PUT("api/profile/me")
    suspend fun updateProfile(
        @Header("Authorization") bearerToken: String,
        @Body request: UpdateProfileRequestDto
    ): Response<UserProfileDto>

    @PUT("api/profile/targets")
    suspend fun updateMacroTargets(
        @Header("Authorization") bearerToken: String,
        @Body request: MacroTargetsUpdateRequestDto
    ): Response<UserProfileDto>

    @PUT("api/profile/meal-distribution")
    suspend fun updateMealDistribution(
        @Header("Authorization") bearerToken: String,
        @Body request: MealDistributionRequestDto
    ): Response<UserProfileDto>

    @GET("api/profile/bmi")
    suspend fun calculateBmi(
        @Header("Authorization") bearerToken: String,
        @Query("weightKg") weightKg: Double? = null,
        @Query("heightCm") heightCm: Int? = null
    ): Response<BmiResultDto>

    @GET("api/categories")
    suspend fun getCategories(@Query("type") type: String? = null): Response<List<CategoryDto>>

    @GET("api/products")
    suspend fun getProducts(
        @Query("categoryId") categoryId: Long? = null,
        @Query("query") query: String? = null
    ): Response<List<ProductDto>>

    @GET("api/products/barcode/{barcode}")
    suspend fun getProductByBarcode(
        @Path("barcode") barcode: String
    ): Response<ProductDto>

    @POST("api/products")
    suspend fun createUserProduct(
        @Header("Authorization") bearerToken: String,
        @Body request: CreateUserProductRequestDto
    ): Response<ProductDto>

    @DELETE("api/products/{id}")
    suspend fun deleteUserProduct(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long
    ): Response<Unit>

    @POST("api/products/import-barcode")
    suspend fun importProductByBarcode(
        @Header("Authorization") bearerToken: String,
        @Body request: ImportBarcodeProductRequestDto
    ): Response<ProductDto>

    @GET("api/recipes")
    suspend fun getRecipes(
        @Header("Authorization") bearerToken: String,
        @Query("categoryId") categoryId: Long? = null,
        @Query("onlyFavorites") onlyFavorites: Boolean = false,
        @Query("onlyMine") onlyMine: Boolean = false,
        @Query("query") query: String? = null
    ): Response<List<RecipeDto>>

    @POST("api/recipes")
    suspend fun createRecipe(
        @Header("Authorization") bearerToken: String,
        @Body request: CreateOrUpdateRecipeRequestDto
    ): Response<RecipeDto>

    @PUT("api/recipes/{id}")
    suspend fun updateRecipe(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long,
        @Body request: CreateOrUpdateRecipeRequestDto
    ): Response<RecipeDto>

    @PATCH("api/recipes/{id}/favorite")
    suspend fun toggleRecipeFavorite(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long
    ): Response<RecipeDto>

    @DELETE("api/recipes/{id}")
    suspend fun deleteRecipe(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long
    ): Response<Unit>

    @GET("api/diary")
    suspend fun getDiaryByDate(
        @Header("Authorization") bearerToken: String,
        @Query("date") dateIso: String
    ): Response<List<DiaryEntryDto>>

    @GET("api/diary/summary")
    suspend fun getDailySummaries(
        @Header("Authorization") bearerToken: String,
        @Query("from") fromDateIso: String,
        @Query("to") toDateIso: String
    ): Response<List<DailySummaryDto>>

    @POST("api/diary")
    suspend fun addDiaryEntry(
        @Header("Authorization") bearerToken: String,
        @Body request: CreateDiaryEntryRequestDto
    ): Response<DiaryEntryDto>

    @POST("api/diary/copy")
    suspend fun copyDiaryEntries(
        @Header("Authorization") bearerToken: String,
        @Body request: CopyDiaryRequestDto
    ): Response<List<DiaryEntryDto>>

    @PATCH("api/diary/{id}")
    suspend fun updateDiaryWeight(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long,
        @Body request: UpdateDiaryWeightRequestDto
    ): Response<DiaryEntryDto>

    @DELETE("api/diary/{id}")
    suspend fun deleteDiaryEntry(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long
    ): Response<Unit>

    @GET("api/tracking/water")
    suspend fun getWaterLogs(
        @Header("Authorization") bearerToken: String,
        @Query("date") dateIso: String
    ): Response<List<WaterLogDto>>

    @POST("api/tracking/water")
    suspend fun addWater(
        @Header("Authorization") bearerToken: String,
        @Body request: AddWaterRequestDto
    ): Response<WaterLogDto>

    @PUT("api/tracking/water")
    suspend fun setWaterTotal(
        @Header("Authorization") bearerToken: String,
        @Body request: SetWaterRequestDto
    ): Response<List<WaterLogDto>>

    @DELETE("api/tracking/water/{id}")
    suspend fun deleteWaterLog(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long
    ): Response<Unit>

    @GET("api/tracking/measurements")
    suspend fun getMeasurements(
        @Header("Authorization") bearerToken: String
    ): Response<List<BodyMeasurementDto>>

    @POST("api/tracking/measurements")
    suspend fun addMeasurement(
        @Header("Authorization") bearerToken: String,
        @Body request: AddMeasurementRequestDto
    ): Response<BodyMeasurementDto>

    @DELETE("api/tracking/measurements/{id}")
    suspend fun deleteMeasurement(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long
    ): Response<Unit>

    @GET("api/tracking/activities")
    suspend fun getActivities(
        @Header("Authorization") bearerToken: String,
        @Query("date") dateIso: String
    ): Response<List<ActivityLogDto>>

    @POST("api/tracking/activities")
    suspend fun addActivity(
        @Header("Authorization") bearerToken: String,
        @Body request: CreateActivityRequestDto
    ): Response<ActivityLogDto>

    @DELETE("api/tracking/activities/{id}")
    suspend fun deleteActivity(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long
    ): Response<Unit>

    @GET("api/tracking/notes")
    suspend fun getDailyNote(
        @Header("Authorization") bearerToken: String,
        @Query("date") dateIso: String
    ): Response<DailyNoteDto>

    @PUT("api/tracking/notes")
    suspend fun upsertDailyNote(
        @Header("Authorization") bearerToken: String,
        @Body request: UpsertDailyNoteRequestDto
    ): Response<DailyNoteDto>

    @DELETE("api/tracking/notes")
    suspend fun deleteDailyNote(
        @Header("Authorization") bearerToken: String,
        @Query("date") dateIso: String
    ): Response<Unit>

    @GET("api/tracking/fasting")
    suspend fun getFastingState(
        @Header("Authorization") bearerToken: String
    ): Response<FastingStateDto>

    @PUT("api/tracking/fasting")
    suspend fun updateFastingState(
        @Header("Authorization") bearerToken: String,
        @Body request: UpdateFastingStateRequestDto
    ): Response<FastingStateDto>

    @GET("api/reports/export")
    suspend fun exportReport(
        @Header("Authorization") bearerToken: String,
        @Query("from") fromDateIso: String,
        @Query("to") toDateIso: String,
        @Query("format") format: String
    ): Response<ResponseBody>

    @GET("api/notifications/preferences")
    suspend fun getNotificationPreferences(
        @Header("Authorization") bearerToken: String
    ): Response<NotificationPreferencesDto>

    @PUT("api/notifications/preferences")
    suspend fun updateNotificationPreferences(
        @Header("Authorization") bearerToken: String,
        @Body request: NotificationPreferencesDto
    ): Response<NotificationPreferencesDto>

    @POST("api/notifications/send-digest")
    suspend fun sendDigestEmail(
        @Header("Authorization") bearerToken: String,
        @Query("date") dateIso: String? = null
    ): Response<NotificationStatusDto>

    @GET("api/admin/users")
    suspend fun getAllUsers(@Header("Authorization") bearerToken: String): Response<List<UserProfileDto>>

    @PUT("api/admin/users/{id}")
    suspend fun updateUserRoleAndStatus(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long,
        @Body request: AdminUserUpdateRequestDto
    ): Response<UserProfileDto>

    @DELETE("api/admin/users/{id}")
    suspend fun deleteUser(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long
    ): Response<Unit>

    @POST("api/admin/categories")
    suspend fun createCategory(
        @Header("Authorization") bearerToken: String,
        @Body request: CreateCategoryRequestDto
    ): Response<CategoryDto>

    @POST("api/admin/products")
    suspend fun createProduct(
        @Header("Authorization") bearerToken: String,
        @Body product: ProductDto
    ): Response<ProductDto>

    @PUT("api/admin/products/{id}")
    suspend fun updateProduct(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long,
        @Body product: ProductDto
    ): Response<ProductDto>

    @DELETE("api/admin/products/{id}")
    suspend fun deleteProduct(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long
    ): Response<Unit>
}
