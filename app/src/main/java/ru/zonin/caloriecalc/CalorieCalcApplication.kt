package ru.zonin.caloriecalc

import android.app.Application
import ru.zonin.caloriecalc.di.AppContainer

/**
 * Основной класс [Application] для приложения CalorieCalc.
 *
 * Инициализирует [AppContainer] при запуске процесса.
 */
class CalorieCalcApplication : Application() {
    /** Граф зависимостей приложения. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
