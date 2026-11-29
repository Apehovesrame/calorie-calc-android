package ru.zonin.caloriecalc.notifications

import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Утилита расчёта времени и задержек до следующего срабатывания системных напоминаний.
 */
object ReminderTimeCalculator {

    private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")
    private val TIME_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    /** Проверяет корректность строки времени в формате `HH:mm`. */
    fun isValidTimeHhMm(value: String): Boolean = TIME_REGEX.matches(value.trim())

    /**
     * Вычисляет задержку в миллисекундах от [now] до ближайшего наступления [timeHhMm].
     *
     * Если указанное время сегодня уже наступило (или до него меньше 30 секунд),
     * планирование переносится на те же часы на следующий день.
     */
    fun computeDelayMillisUntil(
        timeHhMm: String,
        now: LocalDateTime = LocalDateTime.now()
    ): Long {
        val targetTime = runCatching {
            LocalTime.parse(timeHhMm.trim(), TIME_FORMATTER)
        }.getOrElse { LocalTime.of(9, 0) }

        var candidate = now.toLocalDate().atTime(targetTime)
        if (Duration.between(now, candidate).seconds < 30L) {
            candidate = candidate.plusDays(1)
        }
        return Duration.between(now, candidate).toMillis().coerceAtLeast(30_000L)
    }
}
