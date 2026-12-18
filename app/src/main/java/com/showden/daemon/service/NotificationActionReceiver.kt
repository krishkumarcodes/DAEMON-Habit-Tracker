package com.showden.daemon.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.showden.daemon.DaemonApplication
import com.showden.daemon.domain.StreakCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val habitId = intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1L)
        if (habitId <= 0L) return
        val notifId = ReminderAlarmReceiver.notificationIdFor(habitId)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (action == ACTION_SNOOZE) {
            nm.cancel(notifId)
            val habitName = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_NAME) ?: "habit"
            val snoozeAt = System.currentTimeMillis() + 15 * 60 * 1000L
            val fireIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                putExtra(ReminderScheduler.EXTRA_HABIT_ID, habitId)
                putExtra(ReminderScheduler.EXTRA_HABIT_NAME, habitName)
                putExtra(ReminderScheduler.EXTRA_TIME_STR, "snoozed +15m")
            }
            val pi = PendingIntent.getBroadcast(
                context,
                (habitId * 100L + 99).toInt(),
                fireIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            if (am != null) {
                val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
                if (canExact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeAt, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeAt, pi)
            }
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? DaemonApplication ?: return@launch
                val habit = app.database.habitDao().getHabitById(habitId) ?: return@launch
                val today = app.repository.currentEffectiveToday()

                when (action) {
                    ACTION_DONE -> {
                        app.repository.markHabitComplete(habit, today)
                        nm.cancel(notifId)
                    }
                    ACTION_STEP_ONE -> {
                        app.repository.toggleOrStepHabit(habit, today, incrementDelta = 1.0)
                        val updatedLog = app.database.habitLogDao().getLogForHabitOnDay(habitId, today)
                        if (updatedLog?.isCompleted == true) {
                            nm.cancel(notifId)
                        } else {
                            val logs = app.database.habitLogDao().getAllLogsOnce().filter { it.habitId == habitId }
                            val prefs = app.repository.settings.preferencesFlow.first()
                            val streak = StreakCalculator.calculate(
                                habit = habit,
                                logs = logs,
                                todayEpochDay = today,
                                vacationMode = prefs.vacationMode
                            )
                            ReminderAlarmReceiver.postReminderNotification(
                                context = context,
                                habit = habit,
                                timeStr = "updated",
                                currentValue = updatedLog?.value ?: 0.0,
                                uptimeDays = streak.currentUptime
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_DONE = "com.showden.daemon.action.NOTIF_DONE"
        const val ACTION_STEP_ONE = "com.showden.daemon.action.NOTIF_STEP_ONE"
        const val ACTION_SNOOZE = "com.showden.daemon.action.NOTIF_SNOOZE"
    }
}
