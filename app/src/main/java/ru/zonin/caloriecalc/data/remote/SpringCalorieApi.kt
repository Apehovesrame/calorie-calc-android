package ru.zonin.caloriecalc.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Запрос авторизации на Spring Boot сервере. */
data class LoginRequestDto(
    val email: String,
    val password: String
)

/** Запрос регистрации нового пользователя на Spring Boot сервере. */
data class RegisterRequestDto(
    val email: String,
    val password: String,
    val fullName: String
)

/** Ответ с JWT-токеном и данными пользователя от Spring Security. */
data class AuthResponseDto(
    val token: String,
    val user: UserProfileDto
)

/** DTO профиля пользователя (соответствует таблице `users` в PostgreSQL). */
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

/** DTO продукта/ингредиента из справочника PostgreSQL. */
data class ProductDto(
    val id: Long? = null,
    val name: String,
    val categoryId: Long,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val fatPer100g: Double,
    val carbsPer100g: Double,
    val fiberPer100g: Double,
    val defaultServingG: Int
)

/** DTO ингредиента рецепта для конструктора блюд. */
data class RecipeIngredientDto(
    val productId: Long,
    val weightGrams: Double
)

/** DTO рецепта из конструктора блюд. */
data class RecipeDto(
    val id: Long? = null,
    val name: String,
    val description: String,
    val categoryId: Long,
    val servingsCount: Int,
    val cookingTimeMin: Int,
    val totalWeightG: Double,
    val totalCalories: Double,
    val totalProtein: Double,
    val totalFat: Double,
    val totalCarbs: Double,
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
    val carbs: Double
)

/**
 * Retrofit-интерфейс REST API будущего Spring Boot бэкенда с PostgreSQL.
 *
 * Все эндпоинты согласованы с техническим заданием курсового проекта по корпоративным
 * приложениям (роли USER/ADMIN, справочник ингредиентов, конструктор рецептов,
 * дневник питания, выгрузка отчётов в Excel/PDF и настройки уведомлений).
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
        @Body profile: UserProfileDto
    ): Response<UserProfileDto>

    @GET("api/products")
    suspend fun getProducts(
        @Query("categoryId") categoryId: Long? = null,
        @Query("query") query: String? = null
    ): Response<List<ProductDto>>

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

    @GET("api/recipes")
    suspend fun getRecipes(@Header("Authorization") bearerToken: String): Response<List<RecipeDto>>

    @POST("api/recipes")
    suspend fun createRecipe(
        @Header("Authorization") bearerToken: String,
        @Body recipe: RecipeDto
    ): Response<RecipeDto>

    @GET("api/diary")
    suspend fun getDiaryByDate(
        @Header("Authorization") bearerToken: String,
        @Query("date") dateIso: String
    ): Response<List<DiaryEntryDto>>

    @POST("api/diary")
    suspend fun addDiaryEntry(
        @Header("Authorization") bearerToken: String,
        @Body entry: DiaryEntryDto
    ): Response<DiaryEntryDto>

    @GET("api/admin/users")
    suspend fun getAllUsers(@Header("Authorization") bearerToken: String): Response<List<UserProfileDto>>

    @GET("api/reports/export")
    suspend fun exportReport(
        @Header("Authorization") bearerToken: String,
        @Query("from") fromDateIso: String,
        @Query("to") toDateIso: String,
        @Query("format") format: String
    ): Response<ResponseBody>
}
