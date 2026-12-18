package com.showden.daemon.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.showden.daemon.DaemonApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as? DaemonApplication
                    if (app != null) {
                        val prefs = app.repository.settings.preferencesFlow.first()
                        val habits = app.repository.activeHabits.first()
                        ReminderScheduler.rescheduleAll(context, habits, prefs.notificationsEnabled)
                        app.repository.performRolloverIfNeeded()
                        TimerForegroundService.restoreIfNeeded(context)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
