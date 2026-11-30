package ru.zonin.caloriecalc.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import ru.zonin.caloriecalc.domain.model.ActivityLevel
import ru.zonin.caloriecalc.domain.model.CategoryType
import ru.zonin.caloriecalc.domain.model.DiaryItemType
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.UserRole
import ru.zonin.caloriecalc.domain.model.WorkoutType

/**
 * Таблица пользователей (`users`), синхронизированная с таблицей пользователей PostgreSQL.
 */
@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val email: String,
    @ColumnInfo(name = "password_hash")
    val passwordHash: String,
    @ColumnInfo(name = "full_name")
    val fullName: String,
    val role: UserRole = UserRole.USER,
    val gender: Gender = Gender.MALE,
    @ColumnInfo(name = "birth_date_iso")
    val birthDateIso: String = "2003-02-05",
    @ColumnInfo(name = "height_cm")
    val heightCm: Int = 180,
    @ColumnInfo(name = "weight_kg")
    val weightKg: Double = 75.0,
    @ColumnInfo(name = "target_weight_kg")
    val targetWeightKg: Double = 72.0,
    val goal: FitnessGoal = FitnessGoal.MAINTAIN,
    @ColumnInfo(name = "activity_level")
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    @ColumnInfo(name = "daily_calories_target")
    val dailyCaloriesTarget: Int = 2200,
    @ColumnInfo(name = "protein_target_g")
    val proteinTargetG: Int = 148,
    @ColumnInfo(name = "fat_target_g")
    val fatTargetG: Int = 68,
    @ColumnInfo(name = "carbs_target_g")
    val carbsTargetG: Int = 248,
    @ColumnInfo(name = "water_target_ml")
    val waterTargetMl: Int = 2250,
    @ColumnInfo(name = "meal_distribution_spec")
    val mealDistributionSpec: String = "BREAKFAST:30,LUNCH:40,DINNER:20,SNACK:10",
    @ColumnInfo(name = "onboarding_completed")
    val onboardingCompleted: Boolean = false,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
    @ColumnInfo(name = "created_at_iso")
    val createdAtIso: String
)

/**
 * Таблица категорий продуктов и рецептов (`categories`).
 */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val type: CategoryType,
    @ColumnInfo(name = "icon_key")
    val iconKey: String = "category"
)

/**
 * Таблица справочника продуктов и ингредиентов (`products`).
 */
@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("category_id"), Index("name"), Index("barcode")]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    @ColumnInfo(name = "category_id")
    val categoryId: Long,
    @ColumnInfo(name = "calories_per_100g")
    val caloriesPer100g: Double,
    @ColumnInfo(name = "protein_per_100g")
    val proteinPer100g: Double,
    @ColumnInfo(name = "fat_per_100g")
    val fatPer100g: Double,
    @ColumnInfo(name = "carbs_per_100g")
    val carbsPer100g: Double,
    @ColumnInfo(name = "fiber_per_100g")
    val fiberPer100g: Double = 0.0,
    @ColumnInfo(name = "default_serving_g")
    val defaultServingG: Int = 100,
    @ColumnInfo(name = "barcode")
    val barcode: String? = null,
    @ColumnInfo(name = "is_verified")
    val isVerified: Boolean = true,
    @ColumnInfo(name = "created_by_user_id")
    val createdByUserId: Long? = null
)

/**
 * Таблица рецептов и блюд из конструктора (`recipes`).
 */
@Entity(
    tableName = "recipes",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["author_user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("category_id"), Index("author_user_id"), Index("name")]
)
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String,
    @ColumnInfo(name = "category_id")
    val categoryId: Long,
    @ColumnInfo(name = "author_user_id")
    val authorUserId: Long,
    @ColumnInfo(name = "is_system")
    val isSystem: Boolean = false,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,
    @ColumnInfo(name = "servings_count")
    val servingsCount: Int = 1,
    @ColumnInfo(name = "cooking_time_min")
    val cookingTimeMin: Int = 15,
    @ColumnInfo(name = "total_weight_g")
    val totalWeightG: Double,
    @ColumnInfo(name = "total_calories")
    val totalCalories: Double,
    @ColumnInfo(name = "total_protein")
    val totalProtein: Double,
    @ColumnInfo(name = "total_fat")
    val totalFat: Double,
    @ColumnInfo(name = "total_carbs")
    val totalCarbs: Double,
    @ColumnInfo(name = "total_fiber", defaultValue = "0.0")
    val totalFiber: Double = 0.0
)

/**
 * Связующая таблица ингредиентов рецепта (`recipe_ingredients`).
 */
@Entity(
    tableName = "recipe_ingredients",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipe_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipe_id"), Index("product_id")]
)
data class RecipeIngredientEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "recipe_id")
    val recipeId: Long,
    @ColumnInfo(name = "product_id")
    val productId: Long,
    @ColumnInfo(name = "weight_grams")
    val weightGrams: Double
)

/**
 * Таблица записей дневника питания и истории приёмов пищи (`diary_entries`).
 */
@Entity(
    tableName = "diary_entries",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id", "date_iso"]), Index("meal_type")]
)
data class DiaryEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "user_id")
    val userId: Long,
    @ColumnInfo(name = "date_iso")
    val dateIso: String,
    @ColumnInfo(name = "time_hh_mm")
    val timeHhMm: String,
    @ColumnInfo(name = "meal_type")
    val mealType: MealType,
    @ColumnInfo(name = "item_type")
    val itemType: DiaryItemType,
    @ColumnInfo(name = "product_id")
    val productId: Long? = null,
    @ColumnInfo(name = "recipe_id")
    val recipeId: Long? = null,
    @ColumnInfo(name = "item_name")
    val itemName: String,
    @ColumnInfo(name = "weight_grams")
    val weightGrams: Double,
    val calories: Double,
    val protein: Double,
    val fat: Double,
    val carbs: Double,
    @ColumnInfo(defaultValue = "0.0")
    val fiber: Double = 0.0
)

/**
 * Таблица записей трекера воды (`water_logs`).
 */
@Entity(
    tableName = "water_logs",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id", "date_iso"])]
)
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "user_id")
    val userId: Long,
    @ColumnInfo(name = "date_iso")
    val dateIso: String,
    @ColumnInfo(name = "amount_ml")
    val amountMl: Int,
    @ColumnInfo(name = "time_hh_mm")
    val timeHhMm: String
)

/**
 * Таблица замеров тела и динамики веса (`body_measurements`).
 */
@Entity(
    tableName = "body_measurements",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id", "date_iso"])]
)
data class BodyMeasurementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "user_id")
    val userId: Long,
    @ColumnInfo(name = "date_iso")
    val dateIso: String,
    @ColumnInfo(name = "weight_kg")
    val weightKg: Double,
    @ColumnInfo(name = "shoulders_cm")
    val shouldersCm: Double? = null,
    @ColumnInfo(name = "chest_cm")
    val chestCm: Double? = null,
    @ColumnInfo(name = "arms_cm")
    val armsCm: Double? = null,
    @ColumnInfo(name = "waist_cm")
    val waistCm: Double? = null,
    @ColumnInfo(name = "abdomen_cm")
    val abdomenCm: Double? = null,
    @ColumnInfo(name = "hips_cm")
    val hipsCm: Double? = null,
    @ColumnInfo(name = "thigh_cm")
    val thighCm: Double? = null
)

/**
 * Таблица тренировок и физической активности (`activity_logs`).
 */
@Entity(
    tableName = "activity_logs",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id", "date_iso"])]
)
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "user_id")
    val userId: Long,
    @ColumnInfo(name = "date_iso")
    val dateIso: String,
    @ColumnInfo(name = "time_hh_mm")
    val timeHhMm: String,
    @ColumnInfo(name = "activity_type")
    val activityType: WorkoutType,
    val title: String,
    @ColumnInfo(name = "duration_min")
    val durationMin: Int,
    @ColumnInfo(name = "calories_burned")
    val caloriesBurned: Double
)

/**
 * Таблица заметок, сна, энергии и настроения за день (`daily_notes`).
 */
@Entity(
    tableName = "daily_notes",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id", "date_iso"], unique = true)]
)
data class DailyNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "user_id")
    val userId: Long,
    @ColumnInfo(name = "date_iso")
    val dateIso: String,
    @ColumnInfo(name = "sleep_hours")
    val sleepHours: Double? = null,
    @ColumnInfo(name = "energy_level")
    val energyLevel: Int? = null,
    val mood: String? = null,
    @ColumnInfo(name = "note_text")
    val noteText: String = ""
)

/**
 * Проекция продукта с названием категории из SQL-запроса `JOIN`.
 */
data class ProductWithCategory(
    @Embedded val product: ProductEntity,
    @ColumnInfo(name = "category_name") val categoryName: String
)

/**
 * Проекция рецепта с названием категории и именем автора.
 */
data class RecipeWithCategory(
    @Embedded val recipe: RecipeEntity,
    @ColumnInfo(name = "category_name") val categoryName: String,
    @ColumnInfo(name = "author_name") val authorName: String
)

/**
 * Элемент ингредиента внутри рецепта с полными данными продукта.
 */
data class RecipeIngredientDetail(
    @Embedded val ingredient: RecipeIngredientEntity,
    @Relation(
        parentColumn = "product_id",
        entityColumn = "id"
    )
    val product: ProductEntity
)

/**
 * Полный рецепт со списком ингредиентов.
 */
data class RecipeFullDetails(
    @Embedded val recipe: RecipeEntity,
    @Relation(
        parentColumn = "category_id",
        entityColumn = "id"
    )
    val category: CategoryEntity,
    @Relation(
        entity = RecipeIngredientEntity::class,
        parentColumn = "id",
        entityColumn = "recipe_id"
    )
    val ingredients: List<RecipeIngredientDetail>
)

/**
 * Агрегированная строка дневного итога питания из SQL `GROUP BY`.
 */
data class DailyNutritionRow(
    @ColumnInfo(name = "date_iso") val dateIso: String,
    @ColumnInfo(name = "total_calories") val totalCalories: Double,
    @ColumnInfo(name = "total_protein") val totalProtein: Double,
    @ColumnInfo(name = "total_fat") val totalFat: Double,
    @ColumnInfo(name = "total_carbs") val totalCarbs: Double,
    @ColumnInfo(name = "total_fiber") val totalFiber: Double = 0.0,
    @ColumnInfo(name = "entries_count") val entriesCount: Int
)
