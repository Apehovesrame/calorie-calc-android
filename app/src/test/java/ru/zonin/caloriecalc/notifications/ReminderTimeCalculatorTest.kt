package ru.zonin.caloriecalc.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/**
 * Модульные тесты расчёта времени и валидации для планировщика уведомлений [ReminderTimeCalculator].
 */
class ReminderTimeCalculatorTest {

    @Test
    fun `isValidTimeHhMm validates 24-hour clock strings`() {
        assertTrue(ReminderTimeCalculator.isValidTimeHhMm("08:30"))
        assertTrue(ReminderTimeCalculator.isValidTimeHhMm("00:00"))
        assertTrue(ReminderTimeCalculator.isValidTimeHhMm("23:59"))
        assertFalse(ReminderTimeCalculator.isValidTimeHhMm("24:00"))
        assertFalse(ReminderTimeCalculator.isValidTimeHhMm("8:30"))
        assertFalse(ReminderTimeCalculator.isValidTimeHhMm("12:75"))
    }

    @Test
    fun `computeDelayMillisUntil schedules same day when time is in future`() {
        val now = LocalDateTime.of(2026, 11, 29, 10, 0)
        val delayMs = ReminderTimeCalculator.computeDelayMillisUntil("13:00", now)
        assertEquals(3L * 3600L * 1000L, delayMs)
    }

    @Test
    fun `computeDelayMillisUntil rolls over to next day when time has passed`() {
        val now = LocalDateTime.of(2026, 11, 29, 15, 0)
        val delayMs = ReminderTimeCalculator.computeDelayMillisUntil("08:30", now)
        assertEquals((17L * 60L + 30L) * 60L * 1000L, delayMs)
    }

    @Test
    fun `computeDelayMillisUntilWeekly schedules next matching weekday`() {
        // 2026-11-30 is Monday (1). Next Monday 07:30 after 10:00 -> +7 days - 2.5h.
        val now = LocalDateTime.of(2026, 11, 30, 10, 0)
        val delayMs = ReminderTimeCalculator.computeDelayMillisUntilWeekly(1, "07:30", now)
        val expectedMs = ((7L * 24L * 60L) - (2L * 60L + 30L)) * 60L * 1000L
        assertEquals(expectedMs, delayMs)
    }
}
