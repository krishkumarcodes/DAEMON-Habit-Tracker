package com.showden.daemon.domain

import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitLogEntity
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.data.db.ScheduleType
import com.showden.daemon.data.prefs.WeekStartDay
import java.time.LocalDate

data class StreakResult(
    val currentUptime: Int,
    val bestUptime: Int
)

object StreakCalculator {

    /**
     * Deterministically computes current and best uptime (streak) for [habit]
     * up to [todayEpochDay], honoring:
     * - skips (`isSkipped = true` keeps streak alive without incrementing)
     * - pauses (`isPaused = true` freezes current streak)
     * - vacation mode (`vacationMode = true` protects days without breaking)
     * - shield-protected days (`shieldProtectedDays` keeps streak alive across missed days)
     * - schedule types (daily, weekdays, interval, X/week, X/month)
     * - quit habits (days clean since quitResetEpochMillis or startDateEpochDay)
     */
    fun calculate(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        todayEpochDay: Long,
        vacationMode: Boolean = false,
        shieldProtectedDays: Set<Long> = emptySet(),
        weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
        nowMillis: Long = System.currentTimeMillis()
    ): StreakResult {
        if (habit.type == HabitType.QUIT) {
            return calculateQuitUptime(habit, logs, todayEpochDay, nowMillis)
        }

        val logMap = logs.associateBy { it.epochDay }
        val startDay = habit.startDateEpochDay
        val effectiveEnd = minOf(todayEpochDay, habit.endDateEpochDay ?: todayEpochDay)
        if (effectiveEnd < startDay) return StreakResult(0, 0)

        return when (habit.scheduleType) {
            ScheduleType.DAILY,
            ScheduleType.WEEKDAYS,
            ScheduleType.INTERVAL_DAYS -> calculateDailyPatternStreak(
                habit = habit,
                logMap = logMap,
                startDay = startDay,
                todayEpochDay = effectiveEnd,
                vacationMode = vacationMode,
                shieldProtectedDays = shieldProtectedDays
            )
            ScheduleType.TIMES_PER_WEEK -> calculateWeeklyQuotaStreak(
                habit = habit,
                logMap = logMap,
                startDay = startDay,
                todayEpochDay = effectiveEnd,
                vacationMode = vacationMode,
                weekStartDay = weekStartDay
            )
            ScheduleType.TIMES_PER_MONTH -> calculateMonthlyQuotaStreak(
                habit = habit,
                logMap = logMap,
                startDay = startDay,
                todayEpochDay = effectiveEnd,
                vacationMode = vacationMode
            )
        }
    }

    private fun calculateQuitUptime(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        todayEpochDay: Long,
        nowMillis: Long
    ): StreakResult {
        val resetEpochDay = habit.quitResetEpochMillis?.let {
            DateCalculator.effectiveEpochDay(it)
        } ?: habit.startDateEpochDay
        val baseStart = maxOf(habit.startDateEpochDay, resetEpochDay)
        val currentDays = (todayEpochDay - baseStart).coerceAtLeast(0L).toInt()
        // Check historical logs in case user logged explicit resets or clean days
        val loggedBest = logs.count { it.isCompleted }
        val best = maxOf(currentDays, loggedBest)
        return StreakResult(currentUptime = currentDays, bestUptime = best)
    }

    private fun calculateDailyPatternStreak(
        habit: HabitEntity,
        logMap: Map<Long, HabitLogEntity>,
        startDay: Long,
        todayEpochDay: Long,
        vacationMode: Boolean,
        shieldProtectedDays: Set<Long>
    ): StreakResult {
        var best = 0
        var running = 0

        for (day in startDay..todayEpochDay) {
            val scheduled = DateCalculator.isScheduledOn(habit, day, includePaused = true)
            if (!scheduled) continue

            val log = logMap[day]
            when {
                log?.isCompleted == true -> {
                    running += 1
                    if (running > best) best = running
                }
                log?.isSkipped == true -> {
                    // Skip preserves streak without incrementing
                }
                day == todayEpochDay -> {
                    // Today isn't over yet; don't break streak before day closes
                }
                habit.isPaused || vacationMode || shieldProtectedDays.contains(day) -> {
                    // Frozen / protected day preserves streak without incrementing
                }
                else -> {
                    running = 0
                }
            }
        }
        return StreakResult(currentUptime = running, bestUptime = maxOf(best, running))
    }

    private fun calculateWeeklyQuotaStreak(
        habit: HabitEntity,
        logMap: Map<Long, HabitLogEntity>,
        startDay: Long,
        todayEpochDay: Long,
        vacationMode: Boolean,
        weekStartDay: WeekStartDay
    ): StreakResult {
        val target = habit.scheduleValue.coerceIn(1, 7)
        var weekStart = DateCalculator.startOfWeekEpochDay(startDay, weekStartDay)
        val currentWeekStart = DateCalculator.startOfWeekEpochDay(todayEpochDay, weekStartDay)

        var running = 0
        var best = 0
        while (weekStart <= currentWeekStart) {
            val weekEnd = weekStart + 6
            val completedCount = (weekStart..weekEnd).count { logMap[it]?.isCompleted == true }
            val skippedCount = (weekStart..weekEnd).count { logMap[it]?.isSkipped == true }
            val isCurrentWeek = weekStart == currentWeekStart

            if (completedCount + skippedCount >= target) {
                running += completedCount
                if (running > best) best = running
            } else if (isCurrentWeek || habit.isPaused || vacationMode) {
                // Current week still open; add completed so far to current display
                running += completedCount
                if (running > best) best = running
            } else {
                running = 0
            }
            weekStart += 7
        }
        return StreakResult(currentUptime = running, bestUptime = maxOf(best, running))
    }

    private fun calculateMonthlyQuotaStreak(
        habit: HabitEntity,
        logMap: Map<Long, HabitLogEntity>,
        startDay: Long,
        todayEpochDay: Long,
        vacationMode: Boolean
    ): StreakResult {
        val target = habit.scheduleValue.coerceIn(1, 31)
        var monthCursor = LocalDate.ofEpochDay(startDay).withDayOfMonth(1)
        val currentMonthStart = LocalDate.ofEpochDay(todayEpochDay).withDayOfMonth(1)

        var running = 0
        var best = 0
        while (!monthCursor.isAfter(currentMonthStart)) {
            val mStart = monthCursor.toEpochDay()
            val mEnd = monthCursor.withDayOfMonth(monthCursor.lengthOfMonth()).toEpochDay()
            val completedCount = (mStart..mEnd).count { logMap[it]?.isCompleted == true }
            val skippedCount = (mStart..mEnd).count { logMap[it]?.isSkipped == true }
            val isCurrentMonth = monthCursor == currentMonthStart

            if (completedCount + skippedCount >= target) {
                running += completedCount
                if (running > best) best = running
            } else if (isCurrentMonth || habit.isPaused || vacationMode) {
                running += completedCount
                if (running > best) best = running
            } else {
                running = 0
            }
            monthCursor = monthCursor.plusMonths(1)
        }
        return StreakResult(currentUptime = running, bestUptime = maxOf(best, running))
    }
}
