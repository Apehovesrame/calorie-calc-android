package ru.zonin.caloriecalc.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.zonin.caloriecalc.data.preferences.AppPreferences
import java.time.LocalDate

/**
 * Результат нормализации суточного счётчика шагов с учётом смены даты и перезагрузки устройства.
 */
data class StepComputeResult(
    val dateIso: String,
    val nextBaselineSteps: Float,
    val todaySteps: Int
)

/**
 * Чистые вычисления шагов и расхода калорий по данным аппаратного датчика {@code Sensor.TYPE_STEP_COUNTER}.
 */
object StepCounterCalculator {

    fun computeNormalizedSteps(
        cumulativeSinceBoot: Float,
        todayIso: String,
        savedDateIso: String,
        baselineSteps: Float,
        savedTodaySteps: Int
    ): StepComputeResult {
        val raw = cumulativeSinceBoot.coerceAtLeast(0f)
        if (savedDateIso != todayIso) {
            return StepComputeResult(
                dateIso = todayIso,
                nextBaselineSteps = raw,
                todaySteps = 0
            )
        }
        if (baselineSteps < 0f) {
            return StepComputeResult(
                dateIso = todayIso,
                nextBaselineSteps = raw - savedTodaySteps.toFloat(),
                todaySteps = savedTodaySteps.coerceAtLeast(0)
            )
        }
        if (raw < baselineSteps) {
            // Устройство перезагружалось в течение текущих суток: сохраняем уже пройденные шаги
            val adjustedBaseline = -savedTodaySteps.toFloat()
            val nextSteps = (raw - adjustedBaseline).toInt().coerceAtLeast(0)
            return StepComputeResult(
                dateIso = todayIso,
                nextBaselineSteps = adjustedBaseline,
                todaySteps = nextSteps
            )
        }
        val today = (raw - baselineSteps).toInt().coerceAtLeast(0)
        return StepComputeResult(
            dateIso = todayIso,
            nextBaselineSteps = baselineSteps,
            todaySteps = today
        )
    }

    /** Приблизительная дистанция в км (средняя длина шага ~0.74 м). */
    fun estimateDistanceKm(steps: Int): Double = (steps.coerceAtLeast(0) * 0.00074)

    /** Приблизительно потраченные ккал при ходьбе с учётом массы тела. */
    fun estimateCaloriesBurned(steps: Int, weightKg: Double): Int =
        ((steps.coerceAtLeast(0) * 0.00052) * weightKg.coerceIn(30.0, 250.0)).toInt()
}

/**
 * Менеджер аппаратного шагомера Android ({@link Sensor#TYPE_STEP_COUNTER}) в стиле Sit30.
 */
class StepCounterManager(
    context: Context,
    private val preferences: AppPreferences
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var registered = false

    val hasHardwareSensor: Boolean = stepSensor != null

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val cumulative = event?.values?.firstOrNull() ?: return
            scope.launch {
                mutex.withLock {
                    val settings = preferences.settingsFlow.first().stepCounter
                    val todayIso = LocalDate.now().toString()
                    val res = StepCounterCalculator.computeNormalizedSteps(
                        cumulativeSinceBoot = cumulative,
                        todayIso = todayIso,
                        savedDateIso = settings.dateIso,
                        baselineSteps = settings.baselineSteps,
                        savedTodaySteps = settings.todaySteps
                    )
                    if (res.dateIso != settings.dateIso ||
                        res.nextBaselineSteps != settings.baselineSteps ||
                        res.todaySteps != settings.todaySteps
                    ) {
                        preferences.updateStepCounterState(
                            dateIso = res.dateIso,
                            baselineSteps = res.nextBaselineSteps,
                            todaySteps = res.todaySteps
                        )
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun startListening() {
        if (registered || stepSensor == null || sensorManager == null) return
        registered = sensorManager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stopListening() {
        if (!registered || sensorManager == null) return
        sensorManager.unregisterListener(listener)
        registered = false
    }
}
