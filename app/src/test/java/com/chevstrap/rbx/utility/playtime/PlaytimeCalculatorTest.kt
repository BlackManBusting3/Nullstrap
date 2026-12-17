package com.chevstrap.rbx.utility.playtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class PlaytimeCalculatorTest {

    @Test
    fun sessionCrossingMidnightCountsBothDays() {
        val zone = ZoneId.of("UTC")
        val start = Instant.parse("2024-01-01T23:30:00Z").toEpochMilli()
        val end = Instant.parse("2024-01-02T00:30:00Z").toEpochMilli()
        val summary = PlaytimeCalculator.summarize(listOf(PlaySession(1, 1, "", "", start, end)), end, zone = zone)
        assertEquals(2, summary.dailyStreak)
    }

    @Test
    fun streakUsesLocalCalendarDaysAcrossDaylightSaving() {
        val zone = ZoneId.of("America/New_York")
        val first = Instant.parse("2024-03-10T04:30:00Z").toEpochMilli()
        val second = Instant.parse("2024-03-11T03:30:00Z").toEpochMilli()
        val days = setOf(PlaytimeCalculator.dayKey(first, zone), PlaytimeCalculator.dayKey(second, zone))
        val streak = PlaytimeCalculator.dailyStreak(days, second, zone)
        assertEquals(2, streak.current)
    }

    private val hour = 60L * 60L * 1000L
    private val day = 24L * hour

    @Test
    fun totalsAndPerExperienceAggregation() {
        val now = 100 * day
        val sessions = listOf(
            PlaySession(1L, 10L, "Game A", "Dev", now - 3 * hour, now - 2 * hour),
            PlaySession(1L, 10L, "Game A", "Dev", now - 2 * hour, now - hour),
            PlaySession(2L, 20L, "Game B", "Dev", now - hour, now)
        )

        val summary = PlaytimeCalculator.summarize(sessions, now)
        assertEquals(3 * hour, summary.totalMillis)
        assertEquals(3, summary.sessionCount)
        assertEquals(2, summary.experiences.size)
        assertEquals("Game A", summary.experiences.first().name)
        assertEquals(2 * hour, summary.experiences.first().totalMillis)
        assertEquals(2, summary.experiences.first().sessionCount)
    }

    @Test
    fun ignoresActiveOrInvalidSessions() {
        val now = 10 * day
        val sessions = listOf(
            PlaySession(1L, 1L, "Active", "", now - hour, 0L),
            PlaySession(1L, 1L, "Backwards", "", now, now - hour)
        )
        val summary = PlaytimeCalculator.summarize(sessions, now)
        assertEquals(0, summary.sessionCount)
        assertEquals(0L, summary.totalMillis)
    }

    @Test
    fun streakCountsConsecutiveDaysIncludingTodayOrYesterday() {
        val today = 50 * day
        val days = setOf(
            PlaytimeCalculator.dayKey(today),
            PlaytimeCalculator.dayKey(today - day),
            PlaytimeCalculator.dayKey(today - 2 * day),
            PlaytimeCalculator.dayKey(today - 10 * day)
        )

        val streak = PlaytimeCalculator.dailyStreak(days, today + hour)
        assertEquals(3, streak.current)
        assertEquals(3, streak.longest)

        val stale = PlaytimeCalculator.dailyStreak(
            setOf(PlaytimeCalculator.dayKey(today - 5 * day)),
            today
        )
        assertEquals(0, stale.current)
        assertEquals(1, stale.longest)
    }

    @Test
    fun formatsDurations() {
        assertEquals("<1m", PlaytimeCalculator.formatDuration(30_000L))
        assertEquals("59m", PlaytimeCalculator.formatDuration(59 * 60_000L))
        assertEquals("2h 5m", PlaytimeCalculator.formatDuration(125 * 60_000L))
    }

    @Test
    fun recentSessionsAreNewestFirst() {
        val now = 20 * day
        val sessions = listOf(
            PlaySession(1L, 1L, "Old", "", now - 5 * hour, now - 4 * hour),
            PlaySession(2L, 2L, "New", "", now - hour, now)
        )
        val summary = PlaytimeCalculator.summarize(sessions, now)
        assertEquals("New", summary.recentSessions.first().name)
        assertTrue(summary.recentSessions.size == 2)
    }
}
