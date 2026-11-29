package ru.zonin.caloriecalc.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Фоновый [CoroutineWorker], выполняющий показ запланированного уведомления
 * и автоматическое перепланирование ежедневного напоминания на следующие сутки.
 */
class MealReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(KEY_TYPE) ?: return Result.success()
        val title = inputData.getString(KEY_TITLE) ?: "CalorieCalc"
        val body = inputData.getString(KEY_BODY) ?: "Время обновить дневник питания"
        val notificationId = inputData.getInt(KEY_NOTIF_ID, 1001)
        val timeHhMm = inputData.getString(KEY_TIME)
        val isDaily = inputData.getBoolean(KEY_IS_DAILY, false)
        val isWeekly = inputData.getBoolean(KEY_IS_WEEKLY, false)
        val dayOfWeek = inputData.getInt(KEY_DAY_OF_WEEK, 1)

        ReminderNotificationManager.showNotification(
            context = applicationContext,
            notificationId = notificationId,
            title = title,
            body = body
        )

        // Ежедневные или еженедельные напоминания перепланируются на следующий цикл
        if ((isDaily || isWeekly) && !timeHhMm.isNullOrBlank()) {
            val nextDelay = if (isWeekly) {
                ReminderTimeCalculator.computeDelayMillisUntilWeekly(dayOfWeek, timeHhMm)
            } else {
                ReminderTimeCalculator.computeDelayMillisUntil(timeHhMm)
            }
            val nextRequest = OneTimeWorkRequestBuilder<MealReminderWorker>()
                .setInitialDelay(nextDelay, TimeUnit.MILLISECONDS)
                .setInputData(
                    Data.Builder()
                        .putString(KEY_TYPE, type)
                        .putString(KEY_TITLE, title)
                        .putString(KEY_BODY, body)
                        .putInt(KEY_NOTIF_ID, notificationId)
                        .putString(KEY_TIME, timeHhMm)
                        .putBoolean(KEY_IS_DAILY, isDaily)
                        .putBoolean(KEY_IS_WEEKLY, isWeekly)
                        .putInt(KEY_DAY_OF_WEEK, dayOfWeek)
                        .build()
                )
                .addTag(TAG_ALL_REMINDERS)
                .build()

            WorkManager.getInstance(applicationContext).enqueueUniqueWork(
                uniqueName(type),
                ExistingWorkPolicy.REPLACE,
                nextRequest
            )
        }

        return Result.success()
    }

    companion object {
        const val KEY_TYPE = "reminder_type"
        const val KEY_TITLE = "reminder_title"
        const val KEY_BODY = "reminder_body"
        const val KEY_NOTIF_ID = "reminder_notif_id"
        const val KEY_TIME = "reminder_time"
        const val KEY_IS_DAILY = "reminder_is_daily"
        const val KEY_IS_WEEKLY = "reminder_is_weekly"
        const val KEY_DAY_OF_WEEK = "reminder_day_of_week"
        const val TAG_ALL_REMINDERS = "calorie_calc_reminders_tag"

        fun uniqueName(type: String): String = "calorie_reminder_$type"
    }
}
