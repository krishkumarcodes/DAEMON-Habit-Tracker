package com.example

import com.example.data.db.AchievementEntity
import com.example.data.db.CategoryEntity
import com.example.data.db.HabitEntity
import com.example.data.db.HabitLogEntity
import com.example.data.db.HabitType
import com.example.data.db.ScheduleType
import com.example.data.db.UserStatsEntity
import com.example.data.prefs.DaemonPreferences
import com.example.data.prefs.WeekStartDay
import com.example.domain.BackupManager
import com.example.domain.CommandParser
import com.example.domain.CoreStage
import com.example.domain.CoreState
import com.example.domain.DaemonBackupPayload
import com.example.domain.DateCalculator
import com.example.domain.ParsedCommand
import com.example.domain.StreakCalculator
import com.example.domain.XpAndLevelCalculator
import com.example.ui.theme.DaemonThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class StreakAndDomainTest {

    private fun dailyHabit(startDay: Long, isPaused: Boolean = false): HabitEntity = HabitEntity(
        id = 1L,
        name = "Drink water",
        type = HabitType.CHECK,
        scheduleType = ScheduleType.DAILY,
        startDateEpochDay = startDay,
        isPaused = isPaused
    )

    private fun log(day: Long, completed: Boolean = true, skipped: Boolean = false): HabitLogEntity =
        HabitLogEntity(
            habitId = 1L,
            epochDay = day,
            value = if (completed) 1.0 else 0.0,
            isCompleted = completed,
            isSkipped = skipped
        )

    @Test
    fun `custom day reset hour assigns pre-reset hours to previous day`() {
        val zone = ZoneId.of("UTC")
        val beforeReset = LocalDateTime.of(2026, 6, 10, 3, 45).atZone(zone).toInstant().toEpochMilli()
        val afterReset = LocalDateTime.of(2026, 6, 10, 4, 15).atZone(zone).toInstant().toEpochMilli()

        val dayBefore = DateCalculator.effectiveEpochDay(beforeReset, zone, dayResetHour = 4)
        val dayAfter = DateCalculator.effectiveEpochDay(afterReset, zone, dayResetHour = 4)

        assertEquals(LocalDate.of(2026, 6, 9).toEpochDay(), dayBefore)
        assertEquals(LocalDate.of(2026, 6, 10).toEpochDay(), dayAfter)
    }

    @Test
    fun `midnight and timezone changes map instant accurately`() {
        // 2026-06-10 23:30 UTC -> 2026-06-11 08:30 in Tokyo, 2026-06-10 16:30 in Los Angeles
        val instant = LocalDateTime.of(2026, 6, 10, 23, 30).atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val utcDay = DateCalculator.effectiveEpochDay(instant, ZoneId.of("UTC"), 0)
        val tokyoDay = DateCalculator.effectiveEpochDay(instant, ZoneId.of("Asia/Tokyo"), 0)
        val laDay = DateCalculator.effectiveEpochDay(instant, ZoneId.of("America/Los_Angeles"), 0)

        assertEquals(LocalDate.of(2026, 6, 10).toEpochDay(), utcDay)
        assertEquals(LocalDate.of(2026, 6, 11).toEpochDay(), tokyoDay)
        assertEquals(LocalDate.of(2026, 6, 10).toEpochDay(), laDay)
    }

    @Test
    fun `skip preserves streak without incrementing or breaking`() {
        val start = 20000L
        val habit = dailyHabit(start)
        val logs = listOf(
            log(start, completed = true),
            log(start + 1, completed = false, skipped = true),
            log(start + 2, completed = true)
        )
        val res = StreakCalculator.calculate(habit, logs, todayEpochDay = start + 2)
        assertEquals(2, res.currentUptime)
        assertEquals(2, res.bestUptime)
    }

    @Test
    fun `paused habit freezes streak across unlogged days`() {
        val start = 20000L
        val habit = dailyHabit(start, isPaused = true)
        val logs = listOf(
            log(start, completed = true),
            log(start + 1, completed = true)
            // start + 2 and start + 3 unlogged while paused
        )
        val res = StreakCalculator.calculate(habit, logs, todayEpochDay = start + 4)
        assertEquals(2, res.currentUptime)
        assertEquals(2, res.bestUptime)
    }

    @Test
    fun `shield protected day prevents streak break`() {
        val start = 20000L
        val habit = dailyHabit(start)
        val logs = listOf(
            log(start, completed = true),
            // start + 1 missed, protected by shield
            log(start + 2, completed = true)
        )
        val res = StreakCalculator.calculate(
            habit = habit,
            logs = logs,
            todayEpochDay = start + 2,
            shieldProtectedDays = setOf(start + 1)
        )
        assertEquals(2, res.currentUptime)
    }

    @Test
    fun `editing past log recalculates streak accurately`() {
        val start = 20000L
        val habit = dailyHabit(start)
        val brokenLogs = listOf(log(start), log(start + 2))
        val broken = StreakCalculator.calculate(habit, brokenLogs, todayEpochDay = start + 2)
        assertEquals(1, broken.currentUptime)

        // User edits start + 1 to mark complete
        val fixedLogs = listOf(log(start), log(start + 1), log(start + 2))
        val fixed = StreakCalculator.calculate(habit, fixedLogs, todayEpochDay = start + 2)
        assertEquals(3, fixed.currentUptime)
        assertEquals(3, fixed.bestUptime)
    }

    @Test
    fun `weekly quota schedule tracks consecutive met weeks`() {
        val start = LocalDate.of(2026, 6, 1).toEpochDay() // Monday
        val habit = HabitEntity(
            id = 2L,
            name = "Gym",
            scheduleType = ScheduleType.TIMES_PER_WEEK,
            scheduleValue = 3,
            startDateEpochDay = start
        )
        val logs = listOf(
            log(start), log(start + 2), log(start + 4), // Week 1: 3/3
            log(start + 7), log(start + 9) // Week 2 (current): 2 so far
        )
        val res = StreakCalculator.calculate(
            habit = habit,
            logs = logs,
            todayEpochDay = start + 10,
            weekStartDay = WeekStartDay.MONDAY
        )
        assertEquals(5, res.currentUptime)
    }

    @Test
    fun `xp level curve and core evolution match specification`() {
        assertEquals(30, XpAndLevelCalculator.xpRequiredForLevel(1))
        assertEquals(50, XpAndLevelCalculator.xpRequiredForLevel(2))
        assertEquals(70, XpAndLevelCalculator.xpRequiredForLevel(3))

        val lv1 = XpAndLevelCalculator.calculateLevelProgress(29)
        assertEquals(1, lv1.level)
        val lv2 = XpAndLevelCalculator.calculateLevelProgress(30)
        assertEquals(2, lv2.level)
        assertEquals(0, lv2.currentLevelXp)

        assertEquals(CoreStage.SPARK, CoreStage.forLevel(1))
        assertEquals(CoreStage.ORB, CoreStage.forLevel(5))
        assertEquals(CoreStage.DRONE, CoreStage.forLevel(10))
        assertEquals(CoreStage.SENTINEL, CoreStage.forLevel(20))
        assertEquals(CoreStage.TITAN, CoreStage.forLevel(35))
        assertEquals(CoreStage.MYTHIC, CoreStage.forLevel(50))

        assertEquals(CoreState.OFFLINE, CoreState.forCompletionPercent(0))
        assertEquals(CoreState.BOOTING, CoreState.forCompletionPercent(25))
        assertEquals(CoreState.RUNNING, CoreState.forCompletionPercent(64))
        assertEquals(CoreState.OVERCLOCKED, CoreState.forCompletionPercent(90))
        assertEquals(CoreState.ASCENDED, CoreState.forCompletionPercent(100))
    }

    @Test
    fun `command parser handles valid commands and suggests closest for typos`() {
        val addCmd = CommandParser.parse("add \"read\" 20 pages daily")
        assertTrue(addCmd is ParsedCommand.AddHabit)
        addCmd as ParsedCommand.AddHabit
        assertEquals("Read", addCmd.name)
        assertEquals(20.0, addCmd.target, 0.01)
        assertEquals("pages", addCmd.unit)

        val themeCmd = CommandParser.parse("theme light")
        assertEquals(ParsedCommand.SetTheme(DaemonThemeId.LIGHT), themeCmd)

        val unknown = CommandParser.parse("themme amber")
        assertTrue(unknown is ParsedCommand.Unknown)
        assertTrue((unknown as ParsedCommand.Unknown).suggestion.contains("theme"))
    }

    @Test
    fun `backup manager validates and round-trips payload`() {
        val payload = DaemonBackupPayload(
            preferences = DaemonPreferences(username = "neo"),
            stats = UserStatsEntity(totalXp = 120, shields = 2),
            categories = listOf(CategoryEntity("Health")),
            habits = listOf(dailyHabit(20000L)),
            logs = listOf(log(20000L)),
            routines = emptyList(),
            achievements = listOf(AchievementEntity("first_boot", 1, 1, 1000L))
        )
        val encoded = BackupManager.encodeBackup(payload)
        val decoded = BackupManager.decodeAndValidate(encoded)
        assertTrue(decoded.isSuccess)
        assertEquals("neo", decoded.getOrThrow().preferences.username)
        assertEquals(120, decoded.getOrThrow().stats.totalXp)

        val invalid = BackupManager.decodeAndValidate("{not valid json")
        assertTrue(invalid.isFailure)
    }
}
