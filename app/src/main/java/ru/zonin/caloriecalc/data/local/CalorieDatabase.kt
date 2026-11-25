package ru.zonin.caloriecalc.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import ru.zonin.caloriecalc.data.local.converter.RoomConverters
import ru.zonin.caloriecalc.data.local.dao.AdminSqlDao
import ru.zonin.caloriecalc.data.local.dao.CategoryDao
import ru.zonin.caloriecalc.data.local.dao.DiaryDao
import ru.zonin.caloriecalc.data.local.dao.HealthTrackingDao
import ru.zonin.caloriecalc.data.local.dao.ProductDao
import ru.zonin.caloriecalc.data.local.dao.RecipeDao
import ru.zonin.caloriecalc.data.local.dao.UserDao
import ru.zonin.caloriecalc.data.local.entity.BodyMeasurementEntity
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeIngredientEntity
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.local.entity.WaterLogEntity

/**
 * Локальная база данных Room (SQLite) приложения CalorieCalc.
 *
 * Реализует реляционную схему продуктов, рецептов, дневника питания, замеров
 * и пользователей с внешними ключами и индексами, зеркальную PostgreSQL-схеме Spring-сервера.
 */
@Database(
    entities = [
        UserEntity::class,
        CategoryEntity::class,
        ProductEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        DiaryEntryEntity::class,
        WaterLogEntity::class,
        BodyMeasurementEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class CalorieDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun recipeDao(): RecipeDao
    abstract fun diaryDao(): DiaryDao
    abstract fun healthTrackingDao(): HealthTrackingDao
    abstract fun adminSqlDao(): AdminSqlDao

    companion object {
        @Volatile
        private var INSTANCE: CalorieDatabase? = null

        /** Возвращает потокобезопасный синглтон базы данных. */
        fun getInstance(context: Context): CalorieDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalorieDatabase::class.java,
                    "calorie_calc.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
