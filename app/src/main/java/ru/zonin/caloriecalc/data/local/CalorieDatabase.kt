package ru.zonin.caloriecalc.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
 * Реализует реляционную схему продуктов, рецептов, дневника питания, водного баланса, замеров тела
 * и пользователей с внешними ключами и индексами.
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
    version = 4,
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

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN total_fiber REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN fiber REAL NOT NULL DEFAULT 0.0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS activity_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        user_id INTEGER NOT NULL,
                        date_iso TEXT NOT NULL,
                        time_hh_mm TEXT NOT NULL,
                        activity_type TEXT NOT NULL,
                        title TEXT NOT NULL,
                        duration_min INTEGER NOT NULL,
                        calories_burned REAL NOT NULL,
                        FOREIGN KEY(user_id) REFERENCES users(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_activity_logs_user_id_date_iso ON activity_logs(user_id, date_iso)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_notes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        user_id INTEGER NOT NULL,
                        date_iso TEXT NOT NULL,
                        sleep_hours REAL,
                        energy_level INTEGER,
                        mood TEXT,
                        note_text TEXT NOT NULL,
                        FOREIGN KEY(user_id) REFERENCES users(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_daily_notes_user_id_date_iso ON daily_notes(user_id, date_iso)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN barcode TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_products_barcode ON products(barcode)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS activity_logs")
                db.execSQL("DROP TABLE IF EXISTS daily_notes")
            }
        }

        /** Возвращает потокобезопасный синглтон базы данных. */
        fun getInstance(context: Context): CalorieDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalorieDatabase::class.java,
                    "calorie_calc.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
