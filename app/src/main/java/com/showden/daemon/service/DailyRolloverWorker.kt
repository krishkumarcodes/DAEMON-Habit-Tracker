package com.showden.daemon.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.showden.daemon.DaemonApplication
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class DailyRolloverWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? DaemonApplication ?: return Result.success()
        app.repository.performRolloverIfNeeded()
        val prefs = app.repository.settings.preferencesFlow.first()
        val habits = app.repository.activeHabits.first()
        ReminderScheduler.rescheduleAll(applicationContext, habits, prefs.notificationsEnabled)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "daemon_daily_rollover"

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyRolloverWorker>(6, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
