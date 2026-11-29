package ru.zonin.caloriecalc.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import ru.zonin.caloriecalc.data.preferences.NotificationPreferences
import java.util.concurrent.TimeUnit

/**
 * Планировщик системных push-уведомлений на базе [WorkManager].
 *
 * Синхронизирует расписание ежедневных напоминаний о приёмах пищи и взвешивании,
 * а также периодического трекера воды с настройками пользователя из DataStore.
 */
class ReminderScheduler(private val context: Context) {

    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    /**
     * Обновляет все задачи WorkManager в соответствии с [prefs].
     */
    fun syncSchedules(prefs: NotificationPreferences) {
        ReminderNotificationManager.ensureChannel(context)

        scheduleOrCancelDaily(
            enabled = prefs.breakfastEnabled,
            type = "BREAKFAST",
            timeHhMm = prefs.breakfastTime,
            notifId = 2001,
            title = "Время завтрака",
            body = "Запишите утренний приём пищи в CalorieCalc, чтобы отслеживать норму КБЖУ."
        )
        scheduleOrCancelDaily(
            enabled = prefs.lunchEnabled,
            type = "LUNCH",
            timeHhMm = prefs.lunchTime,
            notifId = 2002,
            title = "Время обеда",
            body = "Не забудьте внести обед в дневник питания и проверить баланс макронутриентов."
        )
        scheduleOrCancelDaily(
            enabled = prefs.dinnerEnabled,
            type = "DINNER",
            timeHhMm = prefs.dinnerTime,
            notifId = 2003,
            title = "Время ужина",
            body = "Подведите итоги дня: запишите ужин и проверьте остаток калорий."
        )
        scheduleOrCancelDaily(
            enabled = prefs.snackEnabled,
            type = "SNACK",
            timeHhMm = prefs.snackTime,
            notifId = 2004,
            title = "Пора перекусить",
            body = "Сделайте полезный перекус и отметьте его в приложении."
        )
        scheduleOrCancelDaily(
            enabled = prefs.weighInEnabled,
            type = "WEIGH_IN",
            timeHhMm = prefs.weighInTime,
            notifId = 2005,
            title = "Утреннее взвешивание",
            body = "Обновите вес и замеры тела, чтобы видеть динамику и актуальный ИМТ."
        )

        if (prefs.waterEnabled) {
            val interval = prefs.waterIntervalHours.coerceIn(1, 6).toLong()
            val waterWork = PeriodicWorkRequestBuilder<MealReminderWorker>(interval, TimeUnit.HOURS)
                .setInitialDelay(interval, TimeUnit.HOURS)
                .setInputData(
                    Data.Builder()
                        .putString(MealReminderWorker.KEY_TYPE, "WATER")
                        .putString(MealReminderWorker.KEY_TITLE, "Водный баланс")
                        .putString(MealReminderWorker.KEY_BODY, "Выпейте стакан воды (250 мл) и отметьте в трекере.")
                        .putInt(MealReminderWorker.KEY_NOTIF_ID, 2006)
                        .putBoolean(MealReminderWorker.KEY_IS_DAILY, false)
                        .build()
                )
                .addTag(MealReminderWorker.TAG_ALL_REMINDERS)
                .build()

            workManager.enqueueUniquePeriodicWork(
                MealReminderWorker.uniqueName("WATER"),
                ExistingPeriodicWorkPolicy.UPDATE,
                waterWork
            )
        } else {
            workManager.cancelUniqueWork(MealReminderWorker.uniqueName("WATER"))
        }
    }

    /**
     * Отправляет мгновенное тестовое системное уведомление для проверки работы канала и прав.
     */
    fun sendTestNotificationNow(): Boolean {
        return ReminderNotificationManager.showNotification(
            context = context,
            notificationId = 2999,
            title = "CalorieCalc: напоминания активны",
            body = "Системные уведомления по расписанию (WorkManager) настроены и работают."
        )
    }

    private fun scheduleOrCancelDaily(
        enabled: Boolean,
        type: String,
        timeHhMm: String,
        notifId: Int,
        title: String,
        body: String
    ) {
        val uniqueName = MealReminderWorker.uniqueName(type)
        if (!enabled) {
            workManager.cancelUniqueWork(uniqueName)
            return
        }
        val delayMs = ReminderTimeCalculator.computeDelayMillisUntil(timeHhMm)
        val request = OneTimeWorkRequestBuilder<MealReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                Data.Builder()
                    .putString(MealReminderWorker.KEY_TYPE, type)
                    .putString(MealReminderWorker.KEY_TITLE, title)
                    .putString(MealReminderWorker.KEY_BODY, body)
                    .putInt(MealReminderWorker.KEY_NOTIF_ID, notifId)
                    .putString(MealReminderWorker.KEY_TIME, timeHhMm)
                    .putBoolean(MealReminderWorker.KEY_IS_DAILY, true)
                    .build()
            )
            .addTag(MealReminderWorker.TAG_ALL_REMINDERS)
            .build()

        workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
    }
}
