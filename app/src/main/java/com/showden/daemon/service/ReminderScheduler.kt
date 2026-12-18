package com.showden.daemon.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.domain.DateCalculator
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

object ReminderScheduler {
    const val CHANNEL_REMINDERS = "daemon_reminders"
    const val CHANNEL_TIMER = "daemon_timer"
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_HABIT_NAME = "extra_habit_name"
    const val EXTRA_TIME_STR = "extra_time_str"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Daemon Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Scheduled habit reminder pings"
        }
        val timerChannel = NotificationChannel(
            CHANNEL_TIMER,
            "Focus Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Active countdown timer for timed daemons"
        }
        nm.createNotificationChannel(reminderChannel)
        nm.createNotificationChannel(timerChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun rescheduleAll(context: Context, habits: List<HabitEntity>, notificationsEnabled: Boolean) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // Cancel existing alarms for all habits first (up to 6 reminders per habit)
        for (habit in habits) {
            for (slot in 0 until 6) {
                val pi = buildPendingIntent(context, habit.id, habit.name, "", slot, PendingIntent.FLAG_NO_CREATE)
                if (pi != null) {
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            }
        }

        if (!notificationsEnabled || !hasNotificationPermission(context)) return

        val now = ZonedDateTime.now()
        for (habit in habits) {
            if (habit.isArchived || habit.isPaused) continue
            val times = habit.reminderTimesCsv
                .split(',')
                .map { it.trim() }
                .filter { it.matches(Regex("\\d{1,2}:\\d{2}")) }
                .take(6)

            times.forEachIndexed { index, hhmm ->
                val parts = hhmm.split(':')
                val hour = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return@forEachIndexed
                val minute = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return@forEachIndexed

                var triggerDate = LocalDate.now()
                var triggerZdt = triggerDate.atTime(LocalTime.of(hour, minute)).atZone(now.zone)
                if (!triggerZdt.isAfter(now)) {
                    triggerDate = triggerDate.plusDays(1)
                    triggerZdt = triggerDate.atTime(LocalTime.of(hour, minute)).atZone(now.zone)
                }

                // Advance to next scheduled day up to 14 days ahead
                var guard = 0
                while (!DateCalculator.isScheduledOn(habit, triggerDate.toEpochDay()) && guard < 14) {
                    triggerDate = triggerDate.plusDays(1)
                    triggerZdt = triggerDate.atTime(LocalTime.of(hour, minute)).atZone(now.zone)
                    guard++
                }
                if (guard >= 14) return@forEachIndexed

                val pi = buildPendingIntent(
                    context = context,
                    habitId = habit.id,
                    habitName = habit.name,
                    timeStr = hhmm,
                    slot = index,
                    extraFlags = PendingIntent.FLAG_UPDATE_CURRENT
                ) ?: return@forEachIndexed

                val triggerAtMillis = triggerZdt.toInstant().toEpochMilli()
                val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    alarmManager.canScheduleExactAlarms()
                } else {
                    true
                }
                if (canExact) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            }
        }
    }

    private fun buildPendingIntent(
        context: Context,
        habitId: Long,
        habitName: String,
        timeStr: String,
        slot: Int,
        extraFlags: Int
    ): PendingIntent? {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_HABIT_NAME, habitName)
            putExtra(EXTRA_TIME_STR, timeStr)
        }
        val requestCode = ((habitId * 10L) + slot).toInt()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            extraFlags or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
