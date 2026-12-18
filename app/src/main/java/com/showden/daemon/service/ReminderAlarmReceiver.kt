package com.showden.daemon.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.showden.daemon.DaemonApplication
import com.showden.daemon.MainActivity
import com.showden.daemon.R
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.domain.StreakCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1L)
        val fallbackName = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_NAME) ?: "habit"
        val timeStr = intent.getStringExtra(ReminderScheduler.EXTRA_TIME_STR) ?: ""

        ReminderScheduler.ensureChannels(context)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? DaemonApplication
                if (ReminderScheduler.hasNotificationPermission(context)) {
                    if (app != null && habitId > 0L) {
                        val habit = app.database.habitDao().getHabitById(habitId)
                        if (habit != null && !habit.isArchived && !habit.isPaused) {
                            val today = app.repository.currentEffectiveToday()
                            val log = app.database.habitLogDao().getLogForHabitOnDay(habitId, today)
                            if (log?.isCompleted != true) {
                                val prefs = app.repository.settings.preferencesFlow.first()
                                val logs = app.database.habitLogDao().getAllLogsOnce().filter { it.habitId == habitId }
                                val streak = StreakCalculator.calculate(
                                    habit = habit,
                                    logs = logs,
                                    todayEpochDay = today,
                                    vacationMode = prefs.vacationMode
                                )
                                postReminderNotification(
                                    context = context,
                                    habit = habit,
                                    timeStr = timeStr,
                                    currentValue = log?.value ?: 0.0,
                                    uptimeDays = streak.currentUptime
                                )
                            }
                        }
                    } else {
                        postFallbackNotification(context, habitId, fallbackName, timeStr)
                    }
                }

                if (app != null) {
                    val prefs = app.repository.settings.preferencesFlow.first()
                    val habits = app.repository.activeHabits.first()
                    ReminderScheduler.rescheduleAll(context, habits, prefs.notificationsEnabled)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun notificationIdFor(habitId: Long): Int = habitId.toInt().coerceAtLeast(1000)

        fun postReminderNotification(
            context: Context,
            habit: HabitEntity,
            timeStr: String,
            currentValue: Double,
            uptimeDays: Int
        ) {
            if (!ReminderScheduler.hasNotificationPermission(context)) return
            val slug = habit.name.trim().lowercase().replace(Regex("\\s+"), "-")
            val countSuffix = when (habit.type) {
                HabitType.COUNT, HabitType.AMOUNT -> {
                    val cur = if (currentValue % 1.0 == 0.0) currentValue.toInt().toString() else "%.1f".format(currentValue)
                    val tgt = if (habit.targetValue % 1.0 == 0.0) habit.targetValue.toInt().toString() else "%.1f".format(habit.targetValue)
                    "  [$cur/$tgt]"
                }
                else -> ""
            }
            val titleLine = "$ remind $slug$countSuffix"
            val subLine = buildString {
                if (timeStr.isNotBlank()) append(timeStr) else append("ping")
                append(" · uptime ${uptimeDays}d")
            }

            val remote = RemoteViews(context.packageName, R.layout.notif_reminder_compact).apply {
                setTextViewText(R.id.notif_title, titleLine)
                setTextViewText(R.id.notif_sub, subLine)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(ReminderScheduler.EXTRA_HABIT_ID, habit.id)
            }
            val openPi = PendingIntent.getActivity(
                context,
                notificationIdFor(habit.id),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val donePi = actionPi(context, habit, NotificationActionReceiver.ACTION_DONE, 1)
            val snoozePi = actionPi(context, habit, NotificationActionReceiver.ACTION_SNOOZE, 3)

            val builder = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_stat_daemon)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(remote)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .addAction(0, "done", donePi)

            if (habit.type == HabitType.COUNT || habit.type == HabitType.AMOUNT) {
                val stepPi = actionPi(context, habit, NotificationActionReceiver.ACTION_STEP_ONE, 2)
                builder.addAction(0, "+1", stepPi)
            }
            builder.addAction(0, "snooze", snoozePi)

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(notificationIdFor(habit.id), builder.build())
        }

        private fun postFallbackNotification(
            context: Context,
            habitId: Long,
            habitName: String,
            timeStr: String
        ) {
            val slug = habitName.trim().lowercase().replace(Regex("\\s+"), "-")
            val remote = RemoteViews(context.packageName, R.layout.notif_reminder_compact).apply {
                setTextViewText(R.id.notif_title, "$ remind $slug")
                setTextViewText(R.id.notif_sub, timeStr.ifBlank { "ready in today" })
            }
            val openPi = PendingIntent.getActivity(
                context,
                notificationIdFor(habitId),
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_stat_daemon)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(remote)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .build()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(notificationIdFor(habitId), notification)
        }

        private fun actionPi(
            context: Context,
            habit: HabitEntity,
            action: String,
            slotOffset: Int
        ): PendingIntent {
            val intent = Intent(context, NotificationActionReceiver::class.java).apply {
                this.action = action
                putExtra(ReminderScheduler.EXTRA_HABIT_ID, habit.id)
                putExtra(ReminderScheduler.EXTRA_HABIT_NAME, habit.name)
            }
            val code = (habit.id * 10L + slotOffset).toInt()
            return PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
