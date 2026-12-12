package com.lumina.clock

import com.lumina.clock.model.AlarmItem
import com.lumina.clock.model.StopwatchState
import com.lumina.clock.model.TimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ClockModelsTest {

    @Test
    fun oneShotAlarmLaterTodayTriggersSameDay() {
        val now = ZonedDateTime.of(2026, 12, 12, 8, 0, 0, 0, ZoneId.of("UTC"))
        val alarm = AlarmItem(id = 1, hour = 9, minute = 30, enabled = true)
        val trigger = alarm.nextTriggerMillis(now)
        val expected = ZonedDateTime.of(2026, 12, 12, 9, 30, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertEquals(expected, trigger)
    }

    @Test
    fun oneShotAlarmInPastTriggersNextDay() {
        val now = ZonedDateTime.of(2026, 12, 12, 10, 0, 0, 0, ZoneId.of("UTC"))
        val alarm = AlarmItem(id = 2, hour = 7, minute = 15, enabled = true)
        val trigger = alarm.nextTriggerMillis(now)
        val expected = ZonedDateTime.of(2026, 12, 13, 7, 15, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertEquals(expected, trigger)
    }

    @Test
    fun repeatingWeekdayAlarmSkipsWeekend() {
        // 2026-12-12 is Saturday (ISO day 6)
        val saturday = ZonedDateTime.of(2026, 12, 12, 9, 0, 0, 0, ZoneId.of("UTC"))
        val weekdayAlarm = AlarmItem(
            id = 3,
            hour = 7,
            minute = 0,
            enabled = true,
            repeatDays = setOf(1, 2, 3, 4, 5)
        )
        val trigger = weekdayAlarm.nextTriggerMillis(saturday)
        // Next Monday is 2026-12-14
        val expectedMonday = ZonedDateTime.of(2026, 12, 14, 7, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertEquals(expectedMonday, trigger)
        assertEquals("Seg a Sex", weekdayAlarm.repeatSummary())
    }

    @Test
    fun stopwatchElapsedCalculationIsDriftFree() {
        val running = StopwatchState(
            isRunning = true,
            accumulatedMillis = 5_000L,
            startedElapsedRealtimeMillis = 10_000L
        )
        assertEquals(7_500L, running.currentElapsedMillis(12_500L))
    }

    @Test
    fun timeFormattersProduceExpectedOutput() {
        assertEquals("05:00", TimeFormatter.formatCountdown(300_000L))
        assertEquals("01:02:03", TimeFormatter.formatCountdown(3_723_000L))
        assertEquals("01:05.23", TimeFormatter.formatStopwatch(65_230L))
        assertTrue(TimeFormatter.formatStopwatch(0L) == "00:00.00")
    }
}
