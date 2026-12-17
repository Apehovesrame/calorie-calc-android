package ru.zonin.caloriecalc.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import ru.zonin.caloriecalc.data.preferences.NotificationPreferences
import ru.zonin.caloriecalc.domain.model.MealType
import java.util.concurrent.TimeUnit

/**
 * Планировщик системных push-уведомлений на базе [WorkManager].
 *
 * Синхронизирует расписание ежедневных напоминаний о приёмах пищи, воде, активности
 * и еженедельном взвешивании с настройками пользователя из DataStore.
 */
class ReminderScheduler(private val context: Context) {

    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    /**
     * Обновляет все задачи WorkManager в соответствии с [prefs] и включёнными приёмами пищи [visibleMeals].
     */
    fun syncSchedules(
        prefs: NotificationPreferences,
        visibleMeals: Set<MealType> = MealType.defaultEnabledSet
    ) {
        ReminderNotificationManager.ensureChannel(context)

        scheduleOrCancelDaily(
            enabled = MealType.BREAKFAST in visibleMeals && prefs.breakfastEnabled,
            type = "BREAKFAST",
            timeHhMm = prefs.breakfastTime,
            notifId = 2001,
            title = "Время завтрака",
            body = "Запишите утренний приём пищи в CalorieCalc, чтобы отслеживать норму КБЖУ."
        )
        scheduleOrCancelDaily(
            enabled = MealType.SECOND_BREAKFAST in visibleMeals && prefs.secondBreakfastEnabled,
            type = "SECOND_BREAKFAST",
            timeHhMm = prefs.secondBreakfastTime,
            notifId = 2008,
            title = "Время второго завтрака",
            body = "Не забудьте отметить второй завтрак в дневнике питания."
        )
        scheduleOrCancelDaily(
            enabled = MealType.LUNCH in visibleMeals && prefs.lunchEnabled,
            type = "LUNCH",
            timeHhMm = prefs.lunchTime,
            notifId = 2002,
            title = "Время обеда",
            body = "Не забудьте внести обед в дневник питания и проверить баланс макронутриентов."
        )
        scheduleOrCancelDaily(
            enabled = MealType.AFTERNOON_SNACK in visibleMeals && prefs.afternoonSnackEnabled,
            type = "AFTERNOON_SNACK",
            timeHhMm = prefs.afternoonSnackTime,
            notifId = 2009,
            title = "Время полдника",
            body = "Пора на полдник — запишите приём пищи в CalorieCalc."
        )
        scheduleOrCancelDaily(
            enabled = MealType.DINNER in visibleMeals && prefs.dinnerEnabled,
            type = "DINNER",
            timeHhMm = prefs.dinnerTime,
            notifId = 2003,
            title = "Время ужина",
            body = "Подведите итоги дня: запишите ужин и проверьте остаток калорий."
        )
        scheduleOrCancelDaily(
            enabled = MealType.SNACK in visibleMeals && prefs.snackEnabled,
            type = "SNACK",
            timeHhMm = prefs.snackTime,
            notifId = 2004,
            title = "Пора перекусить",
            body = "Сделайте полезный перекус и отметьте его в приложении."
        )
        scheduleOrCancelDaily(
            enabled = prefs.activityEnabled,
            type = "ACTIVITY",
            timeHhMm = prefs.activityTime,
            notifId = 2007,
            title = "Физическая активность",
            body = "Время тренировки или прогулки! Поддерживайте активность."
        )
        scheduleOrCancelWeekly(
            enabled = prefs.weighInEnabled,
            type = "WEIGH_IN",
            dayOfWeekIso = prefs.weighInDayOfWeek,
            timeHhMm = prefs.weighInTime,
            notifId = 2005,
            title = "Взвешивание и замеры",
            body = "Обновите вес и замеры тела, чтобы видеть динамику и актуальный ИМТ."
        )

        // Отменяем старую периодическую задачу WATER и планируем точные времена из списка
        workManager.cancelUniqueWork(MealReminderWorker.uniqueName("WATER"))
        val waterTimes = if (prefs.waterEnabled) prefs.waterTimesList else emptyList()
        for (i in 0 until 12) {
            val time = waterTimes.getOrNull(i)
            scheduleOrCancelDaily(
                enabled = time != null,
                type = "WATER_$i",
                timeHhMm = time ?: "12:00",
                notifId = 2100 + i,
                title = "Водный баланс",
                body = "Выпейте стакан воды (250 мл) и отметьте в трекере."
            )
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

    private fun scheduleOrCancelWeekly(
        enabled: Boolean,
        type: String,
        dayOfWeekIso: Int,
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
        val delayMs = ReminderTimeCalculator.computeDelayMillisUntilWeekly(dayOfWeekIso, timeHhMm)
        val request = OneTimeWorkRequestBuilder<MealReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                Data.Builder()
                    .putString(MealReminderWorker.KEY_TYPE, type)
                    .putString(MealReminderWorker.KEY_TITLE, title)
                    .putString(MealReminderWorker.KEY_BODY, body)
                    .putInt(MealReminderWorker.KEY_NOTIF_ID, notifId)
                    .putString(MealReminderWorker.KEY_TIME, timeHhMm)
                    .putBoolean(MealReminderWorker.KEY_IS_WEEKLY, true)
                    .putInt(MealReminderWorker.KEY_DAY_OF_WEEK, dayOfWeekIso)
                    .build()
            )
            .addTag(MealReminderWorker.TAG_ALL_REMINDERS)
            .build()

        workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
    }
}
