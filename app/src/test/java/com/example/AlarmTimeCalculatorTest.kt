package com.example

import com.example.alarm.AlarmTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AlarmTimeCalculatorTest {

    private fun calAt(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun oneTimeAlarm_schedulesTomorrowWhenTimeHasPassed() {
        val now = calAt(2026, Calendar.DECEMBER, 28, 14, 32)
        val trigger = AlarmTimeCalculator.computeNextTriggerMillis(6, 55, 0, now)
        val expected = calAt(2026, Calendar.DECEMBER, 29, 6, 55)
        assertEquals(expected, trigger)
    }

    @Test
    fun oneTimeAlarm_schedulesTodayWhenInFuture() {
        val now = calAt(2026, Calendar.DECEMBER, 28, 6, 0)
        val trigger = AlarmTimeCalculator.computeNextTriggerMillis(6, 55, 0, now)
        val expected = calAt(2026, Calendar.DECEMBER, 28, 6, 55)
        assertEquals(expected, trigger)
    }

    @Test
    fun repeatingWeekdays_skipsWeekend() {
        // 2026-12-26 is Saturday
        val saturdayMorning = calAt(2026, Calendar.DECEMBER, 26, 9, 0)
        val trigger = AlarmTimeCalculator.computeNextTriggerMillis(
            hour = 7,
            minute = 0,
            repeatDaysMask = AlarmTimeCalculator.MASK_WEEKDAYS,
            nowMillis = saturdayMorning
        )
        // Next Monday is 2026-12-28
        val expected = calAt(2026, Calendar.DECEMBER, 28, 7, 0)
        assertEquals(expected, trigger)
    }

    @Test
    fun repeatSummary_formatsExpectedTraditionalChinese() {
        assertEquals("僅一次", AlarmTimeCalculator.formatRepeatSummary(0))
        assertEquals("每天", AlarmTimeCalculator.formatRepeatSummary(AlarmTimeCalculator.MASK_EVERY_DAY))
        assertEquals("工作日", AlarmTimeCalculator.formatRepeatSummary(AlarmTimeCalculator.MASK_WEEKDAYS))
        assertEquals("週末", AlarmTimeCalculator.formatRepeatSummary(AlarmTimeCalculator.MASK_WEEKENDS))
    }

    @Test
    fun fadeInVolume_rampsMonotonicallyToTarget() {
        val start = AlarmTimeCalculator.computeFadeInVolume(0.8f, 30, 0L)
        val mid = AlarmTimeCalculator.computeFadeInVolume(0.8f, 30, 15_000L)
        val end = AlarmTimeCalculator.computeFadeInVolume(0.8f, 30, 30_000L)
        assertTrue(start < mid)
        assertTrue(mid < end)
        assertEquals(0.8f, end, 0.001f)
        assertEquals(0.8f, AlarmTimeCalculator.computeFadeInVolume(0.8f, 0, 0L), 0.001f)
    }

    @Test
    fun displayTime_handles24hAnd12h() {
        assertEquals("06:55", AlarmTimeCalculator.formatDisplayTime(6, 55, true))
        assertEquals("上午 6:55", AlarmTimeCalculator.formatDisplayTime(6, 55, false))
        assertEquals("下午 12:30", AlarmTimeCalculator.formatDisplayTime(12, 30, false))
        assertEquals("上午 12:05", AlarmTimeCalculator.formatDisplayTime(0, 5, false))
    }
}
