package ru.zonin.caloriecalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.zonin.caloriecalc.ui.CalorieCalcApp

/**
 * Главная Activity приложения «Сервис расчёта калорийности блюд» (CalorieCalc).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as CalorieCalcApplication).container
        setContent {
            CalorieCalcApp(
                repository = appContainer.repository,
                reminderScheduler = appContainer.reminderScheduler
            )
        }
    }
}
