package com.showden.daemon.domain

import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.ScheduleType
import com.showden.daemon.data.prefs.WeekStartDay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object DateCalculator {

    /**
     * Converts a wall-clock instant in [zoneId] into the user's effective habit epochDay,
     * honoring custom [dayResetHour] (0..5). If the local hour is before [dayResetHour],
     * it still belongs to the previous habit day.
     */
    fun effectiveEpochDay(
        instantMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        dayResetHour: Int = 0
    ): Long {
        val zoned = Instant.ofEpochMilli(instantMillis).atZone(zoneId)
        val clampedReset = dayResetHour.coerceIn(0, 5)
        val localDate = if (zoned.hour < clampedReset) {
            zoned.toLocalDate().minusDays(1)
        } else {
            zoned.toLocalDate()
        }
        return localDate.toEpochDay()
    }

    /**
     * Returns whether [habit] is scheduled on [epochDay], taking start/end dates,
     * archive/pause status, and schedule rules into account.
     */
    fun isScheduledOn(habit: HabitEntity, epochDay: Long, includePaused: Boolean = false): Boolean {
        if (habit.isArchived) return false
        if (!includePaused && habit.isPaused) return false
        if (epochDay < habit.startDateEpochDay) return false
        val end = habit.endDateEpochDay
        if (end != null && epochDay > end) return false

        val date = LocalDate.ofEpochDay(epochDay)
        return when (habit.scheduleType) {
            ScheduleType.DAILY -> true
            ScheduleType.WEEKDAYS -> {
                val bit = 1 shl (date.dayOfWeek.value - 1) // Mon=0 .. Sun=6
                (habit.scheduleValue and bit) != 0
            }
            ScheduleType.TIMES_PER_WEEK -> true // Flexible within week; shown in Today until target met or always accessible
            ScheduleType.TIMES_PER_MONTH -> true
            ScheduleType.INTERVAL_DAYS -> {
                val interval = habit.scheduleValue.coerceAtLeast(1)
                val diff = epochDay - habit.startDateEpochDay
                diff >= 0 && (diff % interval == 0L)
            }
        }
    }

    /**
     * Returns the 7 epochDays for the week containing [anchorEpochDay], starting on [weekStartDay].
     */
    fun weekEpochDays(anchorEpochDay: Long, weekStartDay: WeekStartDay): List<Long> {
        val anchor = LocalDate.ofEpochDay(anchorEpochDay)
        val targetStartIso = weekStartDay.isoDayValue // 1=Mon, 7=Sun
        val currentIso = anchor.dayOfWeek.value
        val offset = (currentIso - targetStartIso + 7) % 7
        val start = anchor.minusDays(offset.toLong())
        return (0L..6L).map { start.plusDays(it).toEpochDay() }
    }

    fun startOfWeekEpochDay(epochDay: Long, weekStartDay: WeekStartDay): Long {
        return weekEpochDays(epochDay, weekStartDay).first()
    }

    fun startOfMonthEpochDay(epochDay: Long): Long {
        val d = LocalDate.ofEpochDay(epochDay)
        return d.withDayOfMonth(1).toEpochDay()
    }

    fun endOfMonthEpochDay(epochDay: Long): Long {
        val d = LocalDate.ofEpochDay(epochDay)
        return d.withDayOfMonth(d.lengthOfMonth()).toEpochDay()
    }

    fun daysBetween(startEpochDay: Long, endEpochDay: Long): Long =
        ChronoUnit.DAYS.between(LocalDate.ofEpochDay(startEpochDay), LocalDate.ofEpochDay(endEpochDay))
}
