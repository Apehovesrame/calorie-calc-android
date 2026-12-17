package ru.zonin.caloriecalc.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.zonin.caloriecalc.domain.model.AppThemeMode
import ru.zonin.caloriecalc.domain.model.DataSourceMode
import ru.zonin.caloriecalc.domain.model.MealType
import java.time.LocalDate

private val Context.dataStore by preferencesDataStore(name = "calorie_calc_prefs")

/**
 * Настройки уведомлений и напоминаний пользователя.
 */
data class NotificationPreferences(
    val breakfastEnabled: Boolean = true,
    val breakfastTime: String = "08:00",
    val secondBreakfastEnabled: Boolean = false,
    val secondBreakfastTime: String = "10:30",
    val snackEnabled: Boolean = false,
    val snackTime: String = "10:00",
    val lunchEnabled: Boolean = true,
    val lunchTime: String = "12:00",
    val afternoonSnackEnabled: Boolean = false,
    val afternoonSnackTime: String = "16:00",
    val dinnerEnabled: Boolean = true,
    val dinnerTime: String = "18:00",
    val waterEnabled: Boolean = true,
    val waterTimesCsv: String = "12:00",
    val waterIntervalHours: Int = 2,
    val activityEnabled: Boolean = false,
    val activityTime: String = "19:00",
    val weighInEnabled: Boolean = true,
    val weighInDayOfWeek: Int = 1,
    val weighInTime: String = "07:30",
    val emailDigestEnabled: Boolean = true
) {
    /** Возвращает, включено ли напоминание для конкретного [mealType]. */
    fun isMealEnabled(mealType: MealType): Boolean = when (mealType) {
        MealType.BREAKFAST -> breakfastEnabled
        MealType.SECOND_BREAKFAST -> secondBreakfastEnabled
        MealType.LUNCH -> lunchEnabled
        MealType.AFTERNOON_SNACK -> afternoonSnackEnabled
        MealType.DINNER -> dinnerEnabled
        MealType.SNACK -> snackEnabled
    }

    /** Возвращает время напоминания (`HH:mm`) для конкретного [mealType]. */
    fun mealTime(mealType: MealType): String = when (mealType) {
        MealType.BREAKFAST -> breakfastTime
        MealType.SECOND_BREAKFAST -> secondBreakfastTime
        MealType.LUNCH -> lunchTime
        MealType.AFTERNOON_SNACK -> afternoonSnackTime
        MealType.DINNER -> dinnerTime
        MealType.SNACK -> snackTime
    }

    /** Возвращает копию настроек с обновлённым напоминанием для [mealType]. */
    fun withMeal(mealType: MealType, enabled: Boolean, timeHhMm: String): NotificationPreferences = when (mealType) {
        MealType.BREAKFAST -> copy(breakfastEnabled = enabled, breakfastTime = timeHhMm)
        MealType.SECOND_BREAKFAST -> copy(secondBreakfastEnabled = enabled, secondBreakfastTime = timeHhMm)
        MealType.LUNCH -> copy(lunchEnabled = enabled, lunchTime = timeHhMm)
        MealType.AFTERNOON_SNACK -> copy(afternoonSnackEnabled = enabled, afternoonSnackTime = timeHhMm)
        MealType.DINNER -> copy(dinnerEnabled = enabled, dinnerTime = timeHhMm)
        MealType.SNACK -> copy(snackEnabled = enabled, snackTime = timeHhMm)
    }

    /** Разобранный список времён напоминаний о воде (`HH:mm`). */
    val waterTimesList: List<String>
        get() = waterTimesCsv.split(",")
            .map { it.trim() }
            .filter { it.matches(Regex("^([01]\\d|2[0-3]):[0-5]\\d$")) }
            .distinct()
            .ifEmpty { listOf("12:00") }
}

/**
 * Персональные настройки отображения разделов главного экрана «Дневник».
 */
data class DiarySettings(
    val showNutritionDashboard: Boolean = true,
    val showFiberBar: Boolean = true,
    val showInsightsBar: Boolean = true,
    val showWeekStrip: Boolean = true,
    val showWaterTracker: Boolean = true,
    val showActivityTracker: Boolean = true,
    val showActivityKcalRow: Boolean = true,
    val showSleepTracker: Boolean = true,
    val activityGoalKcal: Int = 600,
    val sleepGoalMinutes: Int = 480,
    val showDailyNote: Boolean = true,
    val showFastingTracker: Boolean = true,
    val showStepCounter: Boolean = true,
    val showQuickWeightTracker: Boolean = true,
    val visibleMeals: Set<MealType> = MealType.defaultEnabledSet
)

/**
 * Состояние таймера интервального голодания (16:8 / 14:10 / 20:4).
 */
data class FastingState(
    val protocol: String = "16:8",
    val fastingHours: Int = 16,
    val eatingHours: Int = 8,
    val active: Boolean = false,
    val startedAtEpochMs: Long? = null
)

/**
 * Состояние встроенного шагомера (TYPE_STEP_COUNTER).
 */
data class StepCounterState(
    val dateIso: String = LocalDate.now().toString(),
    val baselineSteps: Float = -1f,
    val todaySteps: Int = 0,
    val dailyGoalSteps: Int = 8000
)

/**
 * Состояние пользовательских настроек приложения из Jetpack DataStore.
 */
data class AppSettings(
    val currentUserId: Long? = null,
    val authToken: String? = null,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dataSourceMode: DataSourceMode = DataSourceMode.LOCAL_SQL,
    val springBaseUrl: String = "http://10.0.2.2:8080/",
    val notifications: NotificationPreferences = NotificationPreferences(),
    val diarySettings: DiarySettings = DiarySettings(),
    val fastingState: FastingState = FastingState(),
    val stepCounter: StepCounterState = StepCounterState(),
    val favoriteProductIds: Set<Long> = emptySet(),
    val recentIngredientIds: List<Long> = emptyList()
)

/**
 * Хранилище локальных настроек сессии, темы, уведомлений и адреса Spring-бэкенда.
 */
class AppPreferences(private val context: Context) {

    private object Keys {
        val USER_ID = longPreferencesKey("current_user_id")
        val JWT_TOKEN = stringPreferencesKey("spring_jwt_token")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DATA_SOURCE_MODE = stringPreferencesKey("data_source_mode")
        val SPRING_URL = stringPreferencesKey("spring_base_url")
        val NOTIF_BREAKFAST = booleanPreferencesKey("notif_breakfast")
        val NOTIF_BREAKFAST_TIME = stringPreferencesKey("notif_breakfast_time")
        val NOTIF_SECOND_BREAKFAST = booleanPreferencesKey("notif_second_breakfast")
        val NOTIF_SECOND_BREAKFAST_TIME = stringPreferencesKey("notif_second_breakfast_time")
        val NOTIF_LUNCH = booleanPreferencesKey("notif_lunch")
        val NOTIF_LUNCH_TIME = stringPreferencesKey("notif_lunch_time")
        val NOTIF_AFTERNOON_SNACK = booleanPreferencesKey("notif_afternoon_snack")
        val NOTIF_AFTERNOON_SNACK_TIME = stringPreferencesKey("notif_afternoon_snack_time")
        val NOTIF_DINNER = booleanPreferencesKey("notif_dinner")
        val NOTIF_DINNER_TIME = stringPreferencesKey("notif_dinner_time")
        val NOTIF_SNACK = booleanPreferencesKey("notif_snack")
        val NOTIF_SNACK_TIME = stringPreferencesKey("notif_snack_time")
        val NOTIF_WATER = booleanPreferencesKey("notif_water")
        val NOTIF_WATER_TIMES = stringPreferencesKey("notif_water_times")
        val NOTIF_WATER_INTERVAL = intPreferencesKey("notif_water_interval")
        val NOTIF_ACTIVITY = booleanPreferencesKey("notif_activity")
        val NOTIF_ACTIVITY_TIME = stringPreferencesKey("notif_activity_time")
        val NOTIF_WEIGH_IN = booleanPreferencesKey("notif_weigh_in")
        val NOTIF_WEIGH_IN_DAY = intPreferencesKey("notif_weigh_in_day")
        val NOTIF_WEIGH_IN_TIME = stringPreferencesKey("notif_weigh_in_time")
        val NOTIF_EMAIL = booleanPreferencesKey("notif_email")
        val FAVORITE_PRODUCTS = stringPreferencesKey("favorite_product_ids")
        val RECENT_INGREDIENTS = stringPreferencesKey("recent_ingredient_ids")
        val DIARY_SHOW_NUTRITION = booleanPreferencesKey("diary_show_nutrition")
        val DIARY_SHOW_FIBER = booleanPreferencesKey("diary_show_fiber")
        val DIARY_SHOW_INSIGHTS = booleanPreferencesKey("diary_show_insights")
        val DIARY_SHOW_WEEK_STRIP = booleanPreferencesKey("diary_show_week_strip")
        val DIARY_SHOW_WATER = booleanPreferencesKey("diary_show_water")
        val DIARY_SHOW_ACTIVITY = booleanPreferencesKey("diary_show_activity")
        val DIARY_SHOW_ACTIVITY_ROW = booleanPreferencesKey("diary_show_activity_row")
        val DIARY_SHOW_SLEEP = booleanPreferencesKey("diary_show_sleep")
        val ACTIVITY_GOAL_KCAL = intPreferencesKey("activity_goal_kcal")
        val SLEEP_GOAL_MINUTES = intPreferencesKey("sleep_goal_minutes")
        val DIARY_SHOW_NOTE = booleanPreferencesKey("diary_show_note")
        val DIARY_SHOW_FASTING = booleanPreferencesKey("diary_show_fasting")
        val DIARY_SHOW_STEPS = booleanPreferencesKey("diary_show_steps")
        val DIARY_SHOW_WEIGHT = booleanPreferencesKey("diary_show_weight")
        val DIARY_VISIBLE_MEALS = stringPreferencesKey("diary_visible_meals")
        val FASTING_PROTOCOL = stringPreferencesKey("fasting_protocol")
        val FASTING_HOURS = intPreferencesKey("fasting_hours")
        val EATING_HOURS = intPreferencesKey("eating_hours")
        val FASTING_ACTIVE = booleanPreferencesKey("fasting_active")
        val FASTING_STARTED_MS = longPreferencesKey("fasting_started_ms")
        val STEPS_DATE_ISO = stringPreferencesKey("steps_date_iso")
        val STEPS_BASELINE = floatPreferencesKey("steps_baseline")
        val STEPS_TODAY = intPreferencesKey("steps_today")
        val STEPS_GOAL = intPreferencesKey("steps_goal")
    }

    /** Поток актуальных настроек приложения. */
    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            currentUserId = prefs[Keys.USER_ID],
            authToken = prefs[Keys.JWT_TOKEN],
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.SYSTEM,
            dataSourceMode = prefs[Keys.DATA_SOURCE_MODE]?.let { runCatching { DataSourceMode.valueOf(it) }.getOrNull() }
                ?: DataSourceMode.LOCAL_SQL,
            springBaseUrl = prefs[Keys.SPRING_URL] ?: "http://10.0.2.2:8080/",
            notifications = NotificationPreferences(
                breakfastEnabled = prefs[Keys.NOTIF_BREAKFAST] ?: true,
                breakfastTime = prefs[Keys.NOTIF_BREAKFAST_TIME] ?: "08:00",
                secondBreakfastEnabled = prefs[Keys.NOTIF_SECOND_BREAKFAST] ?: false,
                secondBreakfastTime = prefs[Keys.NOTIF_SECOND_BREAKFAST_TIME] ?: "10:30",
                snackEnabled = prefs[Keys.NOTIF_SNACK] ?: false,
                snackTime = prefs[Keys.NOTIF_SNACK_TIME] ?: "10:00",
                lunchEnabled = prefs[Keys.NOTIF_LUNCH] ?: true,
                lunchTime = prefs[Keys.NOTIF_LUNCH_TIME] ?: "12:00",
                afternoonSnackEnabled = prefs[Keys.NOTIF_AFTERNOON_SNACK] ?: false,
                afternoonSnackTime = prefs[Keys.NOTIF_AFTERNOON_SNACK_TIME] ?: "16:00",
                dinnerEnabled = prefs[Keys.NOTIF_DINNER] ?: true,
                dinnerTime = prefs[Keys.NOTIF_DINNER_TIME] ?: "18:00",
                waterEnabled = prefs[Keys.NOTIF_WATER] ?: true,
                waterTimesCsv = prefs[Keys.NOTIF_WATER_TIMES] ?: "12:00",
                waterIntervalHours = (prefs[Keys.NOTIF_WATER_INTERVAL] ?: 2).coerceIn(1, 6),
                activityEnabled = prefs[Keys.NOTIF_ACTIVITY] ?: false,
                activityTime = prefs[Keys.NOTIF_ACTIVITY_TIME] ?: "19:00",
                weighInEnabled = prefs[Keys.NOTIF_WEIGH_IN] ?: true,
                weighInDayOfWeek = (prefs[Keys.NOTIF_WEIGH_IN_DAY] ?: 1).coerceIn(1, 7),
                weighInTime = prefs[Keys.NOTIF_WEIGH_IN_TIME] ?: "07:30",
                emailDigestEnabled = prefs[Keys.NOTIF_EMAIL] ?: true
            ),
            diarySettings = DiarySettings(
                showNutritionDashboard = prefs[Keys.DIARY_SHOW_NUTRITION] ?: true,
                showFiberBar = prefs[Keys.DIARY_SHOW_FIBER] ?: true,
                showInsightsBar = prefs[Keys.DIARY_SHOW_INSIGHTS] ?: true,
                showWeekStrip = prefs[Keys.DIARY_SHOW_WEEK_STRIP] ?: true,
                showWaterTracker = prefs[Keys.DIARY_SHOW_WATER] ?: true,
                showActivityTracker = prefs[Keys.DIARY_SHOW_ACTIVITY] ?: true,
                showActivityKcalRow = prefs[Keys.DIARY_SHOW_ACTIVITY_ROW] ?: true,
                showSleepTracker = prefs[Keys.DIARY_SHOW_SLEEP] ?: true,
                activityGoalKcal = (prefs[Keys.ACTIVITY_GOAL_KCAL] ?: 600).coerceIn(50, 5000),
                sleepGoalMinutes = (prefs[Keys.SLEEP_GOAL_MINUTES] ?: 480).coerceIn(60, 960),
                showDailyNote = prefs[Keys.DIARY_SHOW_NOTE] ?: true,
                showFastingTracker = prefs[Keys.DIARY_SHOW_FASTING] ?: true,
                showStepCounter = prefs[Keys.DIARY_SHOW_STEPS] ?: true,
                showQuickWeightTracker = prefs[Keys.DIARY_SHOW_WEIGHT] ?: true,
                visibleMeals = (prefs[Keys.DIARY_VISIBLE_MEALS] ?: "")
                    .split(",")
                    .mapNotNull { token -> runCatching { MealType.valueOf(token.trim()) }.getOrNull() }
                    .toSet()
                    .ifEmpty { MealType.defaultEnabledSet }
            ),
            fastingState = FastingState(
                protocol = prefs[Keys.FASTING_PROTOCOL] ?: "16:8",
                fastingHours = (prefs[Keys.FASTING_HOURS] ?: 16).coerceIn(1, 23),
                eatingHours = (prefs[Keys.EATING_HOURS] ?: 8).coerceIn(1, 23),
                active = prefs[Keys.FASTING_ACTIVE] ?: false,
                startedAtEpochMs = prefs[Keys.FASTING_STARTED_MS]?.takeIf { it > 0L }
            ),
            stepCounter = StepCounterState(
                dateIso = prefs[Keys.STEPS_DATE_ISO] ?: LocalDate.now().toString(),
                baselineSteps = prefs[Keys.STEPS_BASELINE] ?: -1f,
                todaySteps = if ((prefs[Keys.STEPS_DATE_ISO] ?: "") == LocalDate.now().toString()) {
                    (prefs[Keys.STEPS_TODAY] ?: 0).coerceAtLeast(0)
                } else {
                    0
                },
                dailyGoalSteps = (prefs[Keys.STEPS_GOAL] ?: 8000).coerceIn(1000, 50000)
            ),
            favoriteProductIds = (prefs[Keys.FAVORITE_PRODUCTS] ?: "")
                .split(",").mapNotNull { it.trim().toLongOrNull() }.toSet(),
            recentIngredientIds = (prefs[Keys.RECENT_INGREDIENTS] ?: "")
                .split(",").mapNotNull { it.trim().toLongOrNull() }.distinct()
        )
    }

    suspend fun setCurrentUserId(userId: Long?) {
        context.dataStore.edit { prefs ->
            if (userId == null) prefs.remove(Keys.USER_ID) else prefs[Keys.USER_ID] = userId
        }
    }

    suspend fun setAuthToken(token: String?) {
        context.dataStore.edit { prefs ->
            if (token.isNullOrBlank()) prefs.remove(Keys.JWT_TOKEN) else prefs[Keys.JWT_TOKEN] = token
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDataSourceConfig(mode: DataSourceMode, baseUrl: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DATA_SOURCE_MODE] = mode.name
            prefs[Keys.SPRING_URL] = baseUrl.trim().ifEmpty { "http://10.0.2.2:8080/" }
        }
    }

    suspend fun updateNotifications(notif: NotificationPreferences) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIF_BREAKFAST] = notif.breakfastEnabled
            prefs[Keys.NOTIF_BREAKFAST_TIME] = notif.breakfastTime
            prefs[Keys.NOTIF_SECOND_BREAKFAST] = notif.secondBreakfastEnabled
            prefs[Keys.NOTIF_SECOND_BREAKFAST_TIME] = notif.secondBreakfastTime
            prefs[Keys.NOTIF_LUNCH] = notif.lunchEnabled
            prefs[Keys.NOTIF_LUNCH_TIME] = notif.lunchTime
            prefs[Keys.NOTIF_AFTERNOON_SNACK] = notif.afternoonSnackEnabled
            prefs[Keys.NOTIF_AFTERNOON_SNACK_TIME] = notif.afternoonSnackTime
            prefs[Keys.NOTIF_DINNER] = notif.dinnerEnabled
            prefs[Keys.NOTIF_DINNER_TIME] = notif.dinnerTime
            prefs[Keys.NOTIF_SNACK] = notif.snackEnabled
            prefs[Keys.NOTIF_SNACK_TIME] = notif.snackTime
            prefs[Keys.NOTIF_WATER] = notif.waterEnabled
            prefs[Keys.NOTIF_WATER_TIMES] = notif.waterTimesList.joinToString(",")
            prefs[Keys.NOTIF_WATER_INTERVAL] = notif.waterIntervalHours.coerceIn(1, 6)
            prefs[Keys.NOTIF_ACTIVITY] = notif.activityEnabled
            prefs[Keys.NOTIF_ACTIVITY_TIME] = notif.activityTime
            prefs[Keys.NOTIF_WEIGH_IN] = notif.weighInEnabled
            prefs[Keys.NOTIF_WEIGH_IN_DAY] = notif.weighInDayOfWeek.coerceIn(1, 7)
            prefs[Keys.NOTIF_WEIGH_IN_TIME] = notif.weighInTime
            prefs[Keys.NOTIF_EMAIL] = notif.emailDigestEnabled
        }
    }

    suspend fun toggleFavoriteProduct(productId: Long) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_PRODUCTS] ?: "")
                .split(",").mapNotNull { it.trim().toLongOrNull() }.toMutableSet()
            if (!current.add(productId)) {
                current.remove(productId)
            }
            prefs[Keys.FAVORITE_PRODUCTS] = current.joinToString(",")
        }
    }

    suspend fun recordRecentIngredient(productId: Long) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.RECENT_INGREDIENTS] ?: "")
                .split(",").mapNotNull { it.trim().toLongOrNull() }
                .filter { it != productId }
            val next = (listOf(productId) + current).take(20)
            prefs[Keys.RECENT_INGREDIENTS] = next.joinToString(",")
        }
    }

    suspend fun updateDiarySettings(diarySettings: DiarySettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DIARY_SHOW_NUTRITION] = diarySettings.showNutritionDashboard
            prefs[Keys.DIARY_SHOW_FIBER] = diarySettings.showFiberBar
            prefs[Keys.DIARY_SHOW_INSIGHTS] = diarySettings.showInsightsBar
            prefs[Keys.DIARY_SHOW_WEEK_STRIP] = diarySettings.showWeekStrip
            prefs[Keys.DIARY_SHOW_WATER] = diarySettings.showWaterTracker
            prefs[Keys.DIARY_SHOW_ACTIVITY] = diarySettings.showActivityTracker
            prefs[Keys.DIARY_SHOW_ACTIVITY_ROW] = diarySettings.showActivityKcalRow
            prefs[Keys.DIARY_SHOW_SLEEP] = diarySettings.showSleepTracker
            prefs[Keys.ACTIVITY_GOAL_KCAL] = diarySettings.activityGoalKcal.coerceIn(50, 5000)
            prefs[Keys.SLEEP_GOAL_MINUTES] = diarySettings.sleepGoalMinutes.coerceIn(60, 960)
            prefs[Keys.DIARY_SHOW_NOTE] = diarySettings.showDailyNote
            prefs[Keys.DIARY_SHOW_FASTING] = diarySettings.showFastingTracker
            prefs[Keys.DIARY_SHOW_STEPS] = diarySettings.showStepCounter
            prefs[Keys.DIARY_SHOW_WEIGHT] = diarySettings.showQuickWeightTracker
            val safeMeals = diarySettings.visibleMeals.ifEmpty { setOf(MealType.BREAKFAST) }
            prefs[Keys.DIARY_VISIBLE_MEALS] = safeMeals.joinToString(",") { it.name }
        }
    }

    suspend fun setFastingState(state: FastingState) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FASTING_PROTOCOL] = state.protocol
            prefs[Keys.FASTING_HOURS] = state.fastingHours.coerceIn(1, 23)
            prefs[Keys.EATING_HOURS] = state.eatingHours.coerceIn(1, 23)
            prefs[Keys.FASTING_ACTIVE] = state.active
            if (state.startedAtEpochMs != null && state.active) {
                prefs[Keys.FASTING_STARTED_MS] = state.startedAtEpochMs
            } else {
                prefs.remove(Keys.FASTING_STARTED_MS)
            }
        }
    }

    suspend fun updateStepCounterState(dateIso: String, baselineSteps: Float, todaySteps: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STEPS_DATE_ISO] = dateIso
            prefs[Keys.STEPS_BASELINE] = baselineSteps
            prefs[Keys.STEPS_TODAY] = todaySteps.coerceAtLeast(0)
        }
    }

    suspend fun setDailyStepGoal(goalSteps: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STEPS_GOAL] = goalSteps.coerceIn(1000, 50000)
        }
    }
}
