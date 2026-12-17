package ru.zonin.caloriecalc.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow
import ru.zonin.caloriecalc.data.local.entity.ActivityLogEntity
import ru.zonin.caloriecalc.data.local.entity.BodyMeasurementEntity
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.DailyNoteEntity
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
import ru.zonin.caloriecalc.domain.model.CategoryType
import ru.zonin.caloriecalc.domain.model.UserRole

/**
 * DAO для работы с таблицей пользователей (`users`).
 */
@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY id ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUserById(userId: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun findById(userId: Long): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET role = :role, is_active = :isActive WHERE id = :userId")
    suspend fun updateUserRoleAndStatus(userId: Long, role: UserRole, isActive: Boolean)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: Long)

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int
}

/**
 * DAO для работы с категориями продуктов и рецептов (`categories`).
 */
@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE type = :type ORDER BY name ASC")
    fun observeByType(type: CategoryType): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY type ASC, name ASC")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>): List<Long>

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun countCategories(): Int
}

/**
 * DAO для справочника продуктов и ингредиентов (`products`) с SQL-фильтрацией по категориям.
 */
@Dao
interface ProductDao {
    @Query(
        """
        SELECT p.*, c.name AS category_name
        FROM products p
        INNER JOIN categories c ON c.id = p.category_id
        WHERE (:categoryId IS NULL OR p.category_id = :categoryId)
          AND (
              :query = ''
              OR LOWER(p.name) LIKE '%' || LOWER(:query) || '%'
              OR LOWER(COALESCE(p.barcode, '')) LIKE '%' || LOWER(:query) || '%'
          )
        ORDER BY p.is_verified DESC, p.name ASC
        """
    )
    fun observeProducts(query: String, categoryId: Long?): Flow<List<ProductWithCategory>>

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): ProductEntity?

    @Query("SELECT * FROM products WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): ProductEntity?

    @Query("SELECT * FROM products ORDER BY name ASC")
    suspend fun getAllProducts(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>): List<Long>

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: Long)

    @Query("SELECT COUNT(*) FROM products")
    suspend fun countProducts(): Int
}

/**
 * DAO для рецептов и конструктора блюд (`recipes` и `recipe_ingredients`).
 */
@Dao
interface RecipeDao {
    @Query(
        """
        SELECT r.*, c.name AS category_name, u.full_name AS author_name
        FROM recipes r
        INNER JOIN categories c ON c.id = r.category_id
        INNER JOIN users u ON u.id = r.author_user_id
        WHERE (r.is_system = 1 OR r.author_user_id = :userId OR :includeAllForAdmin = 1)
          AND (:categoryId IS NULL OR r.category_id = :categoryId)
          AND (:onlyFavorites = 0 OR r.is_favorite = 1)
          AND (:onlyMine = 0 OR r.author_user_id = :userId)
          AND (:query = '' OR LOWER(r.name) LIKE '%' || LOWER(:query) || '%')
        ORDER BY r.is_favorite DESC, r.id DESC
        """
    )
    fun observeRecipes(
        query: String,
        categoryId: Long?,
        userId: Long,
        onlyFavorites: Boolean,
        onlyMine: Boolean,
        includeAllForAdmin: Boolean
    ): Flow<List<RecipeWithCategory>>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :recipeId LIMIT 1")
    fun observeRecipeFullDetails(recipeId: Long): Flow<RecipeFullDetails?>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :recipeId LIMIT 1")
    suspend fun getRecipeFullDetails(recipeId: Long): RecipeFullDetails?

    @Query("SELECT * FROM recipes ORDER BY id ASC")
    suspend fun getAllRecipes(): List<RecipeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredients(ingredients: List<RecipeIngredientEntity>)

    @Query("DELETE FROM recipe_ingredients WHERE recipe_id = :recipeId")
    suspend fun deleteIngredientsForRecipe(recipeId: Long)

    @Query("UPDATE recipes SET is_favorite = :isFavorite WHERE id = :recipeId")
    suspend fun setFavorite(recipeId: Long, isFavorite: Boolean)

    @Query("DELETE FROM recipes WHERE id = :recipeId")
    suspend fun deleteRecipeById(recipeId: Long)

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun countRecipes(): Int
}

/**
 * DAO для дневника питания и истории приёмов пищи (`diary_entries`).
 */
@Dao
interface DiaryDao {
    @Query(
        """
        SELECT * FROM diary_entries
        WHERE user_id = :userId AND date_iso = :dateIso
        ORDER BY meal_type ASC, time_hh_mm ASC, id ASC
        """
    )
    fun observeEntriesForDate(userId: Long, dateIso: String): Flow<List<DiaryEntryEntity>>

    @Query(
        """
        SELECT * FROM diary_entries
        WHERE user_id = :userId AND date_iso = :dateIso
        ORDER BY meal_type ASC, time_hh_mm ASC, id ASC
        """
    )
    suspend fun getEntriesForDate(userId: Long, dateIso: String): List<DiaryEntryEntity>

    @Query(
        """
        SELECT * FROM diary_entries
        WHERE user_id = :userId AND date_iso BETWEEN :startDateIso AND :endDateIso
        ORDER BY date_iso DESC, time_hh_mm DESC, id DESC
        """
    )
    fun observeEntriesInRange(
        userId: Long,
        startDateIso: String,
        endDateIso: String
    ): Flow<List<DiaryEntryEntity>>

    @Query(
        """
        SELECT * FROM diary_entries
        WHERE user_id = :userId AND date_iso BETWEEN :startDateIso AND :endDateIso
        ORDER BY date_iso DESC, time_hh_mm DESC, id DESC
        """
    )
    suspend fun getEntriesInRange(
        userId: Long,
        startDateIso: String,
        endDateIso: String
    ): List<DiaryEntryEntity>

    @Query(
        """
        SELECT date_iso,
               SUM(calories) AS total_calories,
               SUM(protein) AS total_protein,
               SUM(fat) AS total_fat,
               SUM(carbs) AS total_carbs,
               SUM(fiber) AS total_fiber,
               COUNT(*) AS entries_count
        FROM diary_entries
        WHERE user_id = :userId AND date_iso BETWEEN :startDateIso AND :endDateIso
        GROUP BY date_iso
        ORDER BY date_iso DESC
        """
    )
    fun observeDailySummariesInRange(
        userId: Long,
        startDateIso: String,
        endDateIso: String
    ): Flow<List<DailyNutritionRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: DiaryEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<DiaryEntryEntity>)

    @Query("SELECT * FROM diary_entries WHERE id = :entryId LIMIT 1")
    suspend fun getById(entryId: Long): DiaryEntryEntity?

    @Update
    suspend fun updateEntry(entry: DiaryEntryEntity)

    @Query("DELETE FROM diary_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: Long)

    @Query("DELETE FROM diary_entries WHERE user_id = :userId AND date_iso = :dateIso")
    suspend fun deleteEntriesForDate(userId: Long, dateIso: String)

    @Query("SELECT COUNT(*) FROM diary_entries")
    suspend fun countAllEntries(): Int
}

/**
 * DAO для трекера воды (`water_logs`) и замеров тела (`body_measurements`).
 */
@Dao
interface HealthTrackingDao {
    @Query("SELECT * FROM water_logs WHERE user_id = :userId AND date_iso = :dateIso ORDER BY id DESC")
    fun observeWaterLogsForDate(userId: Long, dateIso: String): Flow<List<WaterLogEntity>>

    @Query("SELECT COALESCE(SUM(amount_ml), 0) FROM water_logs WHERE user_id = :userId AND date_iso = :dateIso")
    fun observeTotalWaterForDate(userId: Long, dateIso: String): Flow<Int>

    @Query("SELECT * FROM water_logs WHERE id = :id LIMIT 1")
    suspend fun getWaterLogById(id: Long): WaterLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLog(log: WaterLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLogs(logs: List<WaterLogEntity>)

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteWaterLogById(id: Long)

    @Query("DELETE FROM water_logs WHERE user_id = :userId AND date_iso = :dateIso")
    suspend fun deleteWaterLogsForDate(userId: Long, dateIso: String)

    @Query("SELECT * FROM body_measurements WHERE user_id = :userId ORDER BY date_iso DESC, id DESC")
    fun observeMeasurements(userId: Long): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements WHERE user_id = :userId ORDER BY date_iso DESC, id DESC LIMIT 1")
    fun observeLatestMeasurement(userId: Long): Flow<BodyMeasurementEntity?>

    @Query("SELECT * FROM body_measurements WHERE id = :id LIMIT 1")
    suspend fun getMeasurementById(id: Long): BodyMeasurementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: BodyMeasurementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurements(measurements: List<BodyMeasurementEntity>)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteMeasurementById(id: Long)

    @Query("DELETE FROM body_measurements WHERE user_id = :userId")
    suspend fun deleteMeasurementsForUser(userId: Long)

    // --- Активность ---

    @Query("SELECT * FROM activity_logs WHERE user_id = :userId AND date_iso = :dateIso ORDER BY id DESC")
    fun observeActivitiesForDate(userId: Long, dateIso: String): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs WHERE user_id = :userId AND date_iso BETWEEN :startDateIso AND :endDateIso ORDER BY date_iso DESC, id DESC")
    fun observeActivitiesInRange(userId: Long, startDateIso: String, endDateIso: String): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs WHERE id = :id LIMIT 1")
    suspend fun getActivityById(id: Long): ActivityLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(activities: List<ActivityLogEntity>)

    @Query("DELETE FROM activity_logs WHERE id = :id")
    suspend fun deleteActivityById(id: Long)

    @Query("DELETE FROM activity_logs WHERE user_id = :userId AND date_iso = :dateIso")
    suspend fun deleteActivitiesForDate(userId: Long, dateIso: String)

    // --- Заметки за день ---

    @Query("SELECT * FROM daily_notes WHERE user_id = :userId AND date_iso = :dateIso LIMIT 1")
    fun observeDailyNoteForDate(userId: Long, dateIso: String): Flow<DailyNoteEntity?>

    @Query("SELECT * FROM daily_notes WHERE user_id = :userId AND date_iso = :dateIso LIMIT 1")
    suspend fun getDailyNoteForDate(userId: Long, dateIso: String): DailyNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyNote(note: DailyNoteEntity): Long

    @Query("DELETE FROM daily_notes WHERE user_id = :userId AND date_iso = :dateIso")
    suspend fun deleteDailyNoteForDate(userId: Long, dateIso: String)
}

/**
 * Административный DAO для выполнения произвольных безопасных SQL `SELECT`-запросов.
 */
@Dao
interface AdminSqlDao {
    @RawQuery
    suspend fun runRawSelect(query: SupportSQLiteQuery): List<Int>
}
