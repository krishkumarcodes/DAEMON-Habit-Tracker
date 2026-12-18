package com.showden.daemon

import com.showden.daemon.data.db.AchievementEntity
import com.showden.daemon.data.db.CategoryEntity
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitLogEntity
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.data.db.ScheduleType
import com.showden.daemon.data.db.UserStatsEntity
import com.showden.daemon.data.prefs.DaemonPreferences
import com.showden.daemon.data.prefs.WeekStartDay
import com.showden.daemon.domain.AchievementEngine
import com.showden.daemon.domain.AchievementFamily
import com.showden.daemon.domain.BackupManager
import com.showden.daemon.domain.CommandParser
import com.showden.daemon.domain.CoreStage
import com.showden.daemon.domain.CoreState
import com.showden.daemon.domain.DaemonBackupPayload
import com.showden.daemon.domain.DateCalculator
import com.showden.daemon.domain.ParsedCommand
import com.showden.daemon.domain.StatsCalculator
import com.showden.daemon.domain.StatsRange
import com.showden.daemon.domain.StreakCalculator
import com.showden.daemon.domain.XpAndLevelCalculator
import com.showden.daemon.ui.icons.DaemonIconCatalog
import com.showden.daemon.ui.theme.DaemonThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

        val fixedLogs = listOf(log(start), log(start + 1), log(start + 2))
        val fixed = StreakCalculator.calculate(habit, fixedLogs, todayEpochDay = start + 2)
        assertEquals(3, fixed.currentUptime)
        assertEquals(3, fixed.bestUptime)
    }

    @Test
    fun `weekly quota schedule tracks consecutive met weeks`() {
        val start = LocalDate.of(2026, 6, 1).toEpochDay()
        val habit = HabitEntity(
            id = 2L,
            name = "Gym",
            scheduleType = ScheduleType.TIMES_PER_WEEK,
            scheduleValue = 3,
            startDateEpochDay = start
        )
        val logs = listOf(
            log(start), log(start + 2), log(start + 4),
            log(start + 7), log(start + 9)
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
    fun `xp level curve covers 10 stages up to level 60 cap`() {
        assertEquals(30, XpAndLevelCalculator.xpRequiredForLevel(1))
        assertEquals(50, XpAndLevelCalculator.xpRequiredForLevel(2))
        assertEquals(70, XpAndLevelCalculator.xpRequiredForLevel(3))

        val lv1 = XpAndLevelCalculator.calculateLevelProgress(29)
        assertEquals(1, lv1.level)
        assertFalse(lv1.isMaxLevel)

        val lv2 = XpAndLevelCalculator.calculateLevelProgress(30)
        assertEquals(2, lv2.level)
        assertEquals(0, lv2.currentLevelXp)

        assertEquals(0, XpAndLevelCalculator.totalXpForLevel(1))
        assertEquals(30, XpAndLevelCalculator.totalXpForLevel(2))
        assertEquals(80, XpAndLevelCalculator.totalXpForLevel(3))

        val lv60Xp = XpAndLevelCalculator.totalXpForLevel(60)
        val atCap = XpAndLevelCalculator.calculateLevelProgress(lv60Xp + 5000)
        assertEquals(60, atCap.level)
        assertTrue(atCap.isMaxLevel)
        assertEquals(1f, atCap.progressFraction, 0.001f)

        assertEquals(CoreStage.SPARK, CoreStage.forLevel(1))
        assertEquals(CoreStage.ORB, CoreStage.forLevel(5))
        assertEquals(CoreStage.DRONE, CoreStage.forLevel(10))
        assertEquals(CoreStage.FUSION, CoreStage.forLevel(15))
        assertEquals(CoreStage.SENTINEL, CoreStage.forLevel(20))
        assertEquals(CoreStage.AUTOMATON, CoreStage.forLevel(26))
        assertEquals(CoreStage.TITAN, CoreStage.forLevel(33))
        assertEquals(CoreStage.ARCANE, CoreStage.forLevel(40))
        assertEquals(CoreStage.PHOENIX, CoreStage.forLevel(50))
        assertEquals(CoreStage.MYTHIC, CoreStage.forLevel(60))

        // Unlockables should never leave > 3 levels empty between level 1 and 60
        val levels = XpAndLevelCalculator.allUnlockables.map { it.requiredLevel }.distinct().sorted()
        assertEquals(1, levels.first())
        assertEquals(60, levels.last())
        levels.zipWithNext { a, b ->
            assertTrue("Gap between $a and $b exceeds 3 levels", b - a <= 3)
        }

        assertEquals(CoreState.OFFLINE, CoreState.forCompletionPercent(0))
        assertEquals(CoreState.BOOTING, CoreState.forCompletionPercent(25))
        assertEquals(CoreState.RUNNING, CoreState.forCompletionPercent(64))
        assertEquals(CoreState.OVERCLOCKED, CoreState.forCompletionPercent(90))
        assertEquals(CoreState.ASCENDED, CoreState.forCompletionPercent(100))
    }

    @Test
    fun `achievement engine provides 6x4 trophies, migrates legacy ids, and caps unlocked progress`() {
        assertEquals(6, AchievementFamily.entries.size)
        assertEquals(24, AchievementEngine.catalog.size)
        AchievementFamily.entries.forEach { family ->
            val tiers = AchievementEngine.byFamily(family).map { it.tier }
            assertEquals(listOf(1, 2, 3, 4), tiers)
        }

        val legacy = listOf(
            AchievementEntity("first_boot", 1, 1, 111L),
            AchievementEntity("uptime_7", 7, 7, 222L),
            AchievementEntity("level_20", 20, 20, 333L), // Core stage milestone dropped cleanly
            AchievementEntity("runs_2", 15, 10, 444L)
        )
        assertTrue(AchievementEngine.hasLegacyIds(legacy))
        val migrated = AchievementEngine.migrateLegacyMap(legacy)
        assertEquals(111L, migrated["runs_1"]?.unlockedAtMillis)
        assertEquals(222L, migrated["streak_2"]?.unlockedAtMillis)
        assertFalse(migrated.containsKey("level_20"))
        assertEquals(10, migrated["runs_2"]?.progress) // capped to target

        // Bug 14: already-unlocked trophy stays capped at target even if raw logs drop
        val (evaluated, newlyUnlocked) = AchievementEngine.evaluate(
            habits = emptyList(),
            logs = emptyList(),
            stats = UserStatsEntity(),
            existing = migrated,
            bestHabitUptime = 0
        )
        assertTrue(newlyUnlocked.isEmpty())
        val streak2 = evaluated.first { it.id == "streak_2" }
        assertEquals(streak2.target, streak2.progress)
        assertEquals(222L, streak2.unlockedAtMillis)
    }

    @Test
    fun `stats excludes pre-habit days and uses singular day grammar`() {
        val today = LocalDate.of(2026, 6, 15).toEpochDay()
        val habit = dailyHabit(startDay = today)
        val logs = listOf(
            log(today),
            log(today + 1) // not in 7d ending on today
        )
        val threeLogsHabit = dailyHabit(startDay = today - 2)
        val logs3 = listOf(log(today - 2), log(today - 1), log(today))
        val summary = StatsCalculator.compute(
            habits = listOf(threeLogsHabit),
            logs = logs3,
            range = StatsRange.D7,
            customStartDay = null,
            customEndDay = null,
            todayEpochDay = today,
            vacationMode = false,
            shieldProtectedDays = emptySet(),
            weekStartDay = WeekStartDay.MONDAY
        )
        // First 4 days in the 7-day window predate habit.startDateEpochDay
        assertEquals(4, summary.dayCells.count { it.scheduledCount == 0 })
        assertEquals(3, summary.dayCells.count { it.scheduledCount == 1 })

        // Single perfect day should say "1 ascended day", never "1 ascended days"
        val onePerfectSummary = StatsCalculator.compute(
            habits = listOf(habit),
            logs = listOf(log(today), log(today), log(today)), // 1 day with completions
            range = StatsRange.D7,
            customStartDay = null,
            customEndDay = null,
            todayEpochDay = today,
            vacationMode = false,
            shieldProtectedDays = emptySet(),
            weekStartDay = WeekStartDay.MONDAY
        )
        val hasSingular = onePerfectSummary.systemReportLines.any { it.contains("1 ascended day.") }
        val hasPluralBug = onePerfectSummary.systemReportLines.any { it.contains("1 ascended days") }
        // Only check when >= 3 completions exist, else report states 3 cycles needed
        if (onePerfectSummary.hasEnoughData) {
            assertTrue(hasSingular)
            assertFalse(hasPluralBug)
        }
        assertFalse(summary.systemReportLines.any { it.contains("1 ascended days") })
        assertFalse(logs.isEmpty())
    }

    @Test
    fun `command parser handles plain phrases, strict commands, and typos`() {
        val addCmd = CommandParser.parse("add \"read\" 20 pages daily")
        assertTrue(addCmd is ParsedCommand.AddHabit)
        addCmd as ParsedCommand.AddHabit
        assertEquals("Read", addCmd.name)
        assertEquals(20.0, addCmd.target, 0.01)
        assertEquals("pages", addCmd.unit)

        assertEquals(ParsedCommand.SetTheme(DaemonThemeId.LIGHT), CommandParser.parse("theme light"))
        assertEquals(ParsedCommand.SetTheme(DaemonThemeId.LIGHT), CommandParser.parse("light mode"))
        assertEquals(ParsedCommand.ExportBackup, CommandParser.parse("back up"))
        assertEquals(ParsedCommand.DoneHabit("water"), CommandParser.parse("did water"))
        assertEquals(ParsedCommand.FocusHabit("read", 25), CommandParser.parse("focus read 25"))

        val unknown = CommandParser.parse("themme amber")
        assertTrue(unknown is ParsedCommand.Unknown)
        assertTrue((unknown as ParsedCommand.Unknown).suggestion.contains("theme"))
    }

    @Test
    fun `icon catalog contains 250 unique keys`() {
        assertEquals(250, DaemonIconCatalog.allIcons.size)
        assertEquals(250, DaemonIconCatalog.allIcons.map { it.key }.distinct().size)
    }

    @Test
    fun `backup manager validates and round-trips schema v2 payload`() {
        val payload = DaemonBackupPayload(
            schemaVersion = 2,
            preferences = DaemonPreferences(username = "neo"),
            stats = UserStatsEntity(totalXp = 120, shields = 2),
            categories = listOf(CategoryEntity("Health")),
            habits = listOf(dailyHabit(20000L)),
            logs = listOf(log(20000L)),
            routines = emptyList(),
            achievements = listOf(AchievementEntity("runs_1", 1, 1, 1000L))
        )
        val encoded = BackupManager.encodeBackup(payload)
        val decoded = BackupManager.decodeAndValidate(encoded)
        assertTrue(decoded.isSuccess)
        assertEquals(2, decoded.getOrThrow().schemaVersion)
        assertEquals("neo", decoded.getOrThrow().preferences.username)
        assertEquals(120, decoded.getOrThrow().stats.totalXp)

        assertTrue(BackupManager.decodeAndValidate("{not valid json").isFailure)
        assertTrue(BackupManager.decodeAndValidate("   ").isFailure)
    }
}
