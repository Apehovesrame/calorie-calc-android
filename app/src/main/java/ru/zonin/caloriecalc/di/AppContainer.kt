package ru.zonin.caloriecalc.di

import android.content.Context
import ru.zonin.caloriecalc.data.export.ReportExporter
import ru.zonin.caloriecalc.data.local.CalorieDatabase
import ru.zonin.caloriecalc.data.preferences.AppPreferences
import ru.zonin.caloriecalc.data.repository.CalorieRepository
import ru.zonin.caloriecalc.data.sensor.StepCounterManager
import ru.zonin.caloriecalc.notifications.ReminderScheduler

/**
 * Контейнер зависимостей приложения (Service Locator) уровня процесса.
 */
class AppContainer(context: Context) {
    val database: CalorieDatabase = CalorieDatabase.getInstance(context)
    val preferences: AppPreferences = AppPreferences(context)
    val reportExporter: ReportExporter = ReportExporter(context)
    val reminderScheduler: ReminderScheduler = ReminderScheduler(context)
    val stepCounterManager: StepCounterManager = StepCounterManager(context, preferences)
    val repository: CalorieRepository = CalorieRepository(
        database = database,
        preferences = preferences,
        reportExporter = reportExporter,
        appContext = context.applicationContext
    )
}
