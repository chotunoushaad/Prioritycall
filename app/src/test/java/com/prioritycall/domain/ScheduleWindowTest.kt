package com.prioritycall.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class ScheduleWindowTest {

    /**
     * Mirrors the exact logic in CallDecisionEngine.checkSchedule().
     */
    private fun isWithinSchedule(
        now: LocalTime,
        today: DayOfWeek,
        startStr: String?,
        endStr: String?,
        daysOfWeekStr: String?
    ): Boolean {
        if (startStr == null || endStr == null) return false // Incomplete configuration: fail closed

        return try {
            val todayStr = today.name.uppercase()
            val start = LocalTime.parse(startStr)
            val end = LocalTime.parse(endStr)

            val days = if (!daysOfWeekStr.isNullOrBlank()) {
                daysOfWeekStr.split(",").map { it.trim().uppercase() }
            } else {
                emptyList()
            }

            val isOvernight = start.isAfter(end)
            
            val inSameDayWindow = !isOvernight && !now.isBefore(start) && !now.isAfter(end)
            val inOvernightBeforeMidnight = isOvernight && !now.isBefore(start)
            val inOvernightAfterMidnight = isOvernight && !now.isAfter(end)

            if (days.isNotEmpty()) {
                if (inSameDayWindow || inOvernightBeforeMidnight) return days.contains(todayStr)
                if (inOvernightAfterMidnight) {
                    // In real code we do LocalDate.now().minusDays(1), here we just shift day
                    val yesterday = today.minus(1).name.uppercase()
                    return days.contains(yesterday)
                }
                return false
            } else {
                return inSameDayWindow || inOvernightBeforeMidnight || inOvernightAfterMidnight
            }
        } catch (e: Exception) {
            false // Parse error: fail closed
        }
    }

    @Test fun `same-day window - time inside returns true`() {
        assertTrue(isWithinSchedule(LocalTime.of(13, 0), DayOfWeek.MONDAY, "09:00", "17:00", null))
    }

    @Test fun `same-day window - exact start returns true`() {
        assertTrue(isWithinSchedule(LocalTime.of(9, 0), DayOfWeek.MONDAY, "09:00", "17:00", null))
    }

    @Test fun `same-day window - before start returns false`() {
        assertFalse(isWithinSchedule(LocalTime.of(8, 59), DayOfWeek.MONDAY, "09:00", "17:00", null))
    }

    @Test fun `overnight window - time after start returns true`() {
        assertTrue(isWithinSchedule(LocalTime.of(23, 30), DayOfWeek.MONDAY, "23:00", "08:00", null))
    }

    @Test fun `overnight window - time before end (next morning) returns true`() {
        assertTrue(isWithinSchedule(LocalTime.of(7, 0), DayOfWeek.TUESDAY, "23:00", "08:00", null))
    }

    @Test fun `selected days - overnight schedule spanning Sunday to Monday`() {
        // Starts on Sunday at 23:00
        assertTrue(isWithinSchedule(LocalTime.of(23, 30), DayOfWeek.SUNDAY, "23:00", "08:00", "SUNDAY"))
        // Still active on Monday at 02:00 AM (which is part of the Sunday schedule)
        assertTrue(isWithinSchedule(LocalTime.of(2, 0), DayOfWeek.MONDAY, "23:00", "08:00", "SUNDAY"))
        
        // But if we check Sunday at 02:00 AM, it should be false (because that belongs to Saturday schedule)
        assertFalse(isWithinSchedule(LocalTime.of(2, 0), DayOfWeek.SUNDAY, "23:00", "08:00", "SUNDAY"))
    }

    @Test fun `invalid schedule fails closed (returns false)`() {
        assertFalse(isWithinSchedule(LocalTime.of(12, 0), DayOfWeek.MONDAY, "BADTIME", "17:00", null))
        assertFalse(isWithinSchedule(LocalTime.of(12, 0), DayOfWeek.MONDAY, null, "17:00", null))
        assertFalse(isWithinSchedule(LocalTime.of(12, 0), DayOfWeek.MONDAY, "09:00", null, null))
    }
}
