package ru.zonin.caloriecalc.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.zonin.caloriecalc.domain.model.AppThemeMode
import ru.zonin.caloriecalc.domain.model.DataSourceMode

private val Context.dataStore by preferencesDataStore(name = "calorie_calc_prefs")

/**
 * Настройки уведомлений и напоминаний пользователя.
 */
data class NotificationPreferences(
    val breakfastEnabled: Boolean = true,
    val breakfastTime: String = "08:30",
    val lunchEnabled: Boolean = true,
    val lunchTime: String = "13:00",
    val dinnerEnabled: Boolean = true,
    val dinnerTime: String = "19:00",
    val snackEnabled: Boolean = false,
    val snackTime: String = "16:00",
    val waterEnabled: Boolean = true,
    val waterIntervalHours: Int = 2,
    val weighInEnabled: Boolean = true,
    val weighInTime: String = "09:00",
    val emailDigestEnabled: Boolean = true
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
    val notifications: NotificationPreferences = NotificationPreferences()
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
        val NOTIF_LUNCH = booleanPreferencesKey("notif_lunch")
        val NOTIF_LUNCH_TIME = stringPreferencesKey("notif_lunch_time")
        val NOTIF_DINNER = booleanPreferencesKey("notif_dinner")
        val NOTIF_DINNER_TIME = stringPreferencesKey("notif_dinner_time")
        val NOTIF_SNACK = booleanPreferencesKey("notif_snack")
        val NOTIF_SNACK_TIME = stringPreferencesKey("notif_snack_time")
        val NOTIF_WATER = booleanPreferencesKey("notif_water")
        val NOTIF_WATER_INTERVAL = intPreferencesKey("notif_water_interval")
        val NOTIF_WEIGH_IN = booleanPreferencesKey("notif_weigh_in")
        val NOTIF_WEIGH_IN_TIME = stringPreferencesKey("notif_weigh_in_time")
        val NOTIF_EMAIL = booleanPreferencesKey("notif_email")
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
                breakfastTime = prefs[Keys.NOTIF_BREAKFAST_TIME] ?: "08:30",
                lunchEnabled = prefs[Keys.NOTIF_LUNCH] ?: true,
                lunchTime = prefs[Keys.NOTIF_LUNCH_TIME] ?: "13:00",
                dinnerEnabled = prefs[Keys.NOTIF_DINNER] ?: true,
                dinnerTime = prefs[Keys.NOTIF_DINNER_TIME] ?: "19:00",
                snackEnabled = prefs[Keys.NOTIF_SNACK] ?: false,
                snackTime = prefs[Keys.NOTIF_SNACK_TIME] ?: "16:00",
                waterEnabled = prefs[Keys.NOTIF_WATER] ?: true,
                waterIntervalHours = (prefs[Keys.NOTIF_WATER_INTERVAL] ?: 2).coerceIn(1, 6),
                weighInEnabled = prefs[Keys.NOTIF_WEIGH_IN] ?: true,
                weighInTime = prefs[Keys.NOTIF_WEIGH_IN_TIME] ?: "09:00",
                emailDigestEnabled = prefs[Keys.NOTIF_EMAIL] ?: true
            )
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
            prefs[Keys.NOTIF_LUNCH] = notif.lunchEnabled
            prefs[Keys.NOTIF_LUNCH_TIME] = notif.lunchTime
            prefs[Keys.NOTIF_DINNER] = notif.dinnerEnabled
            prefs[Keys.NOTIF_DINNER_TIME] = notif.dinnerTime
            prefs[Keys.NOTIF_SNACK] = notif.snackEnabled
            prefs[Keys.NOTIF_SNACK_TIME] = notif.snackTime
            prefs[Keys.NOTIF_WATER] = notif.waterEnabled
            prefs[Keys.NOTIF_WATER_INTERVAL] = notif.waterIntervalHours.coerceIn(1, 6)
            prefs[Keys.NOTIF_WEIGH_IN] = notif.weighInEnabled
            prefs[Keys.NOTIF_WEIGH_IN_TIME] = notif.weighInTime
            prefs[Keys.NOTIF_EMAIL] = notif.emailDigestEnabled
        }
    }
}
