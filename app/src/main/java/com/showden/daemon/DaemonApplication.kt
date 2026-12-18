package com.showden.daemon

import android.app.Application
import androidx.work.Configuration
import com.showden.daemon.data.DaemonRepository
import com.showden.daemon.data.db.DaemonDatabase
import com.showden.daemon.data.prefs.SettingsDataStore
import com.showden.daemon.service.DailyRolloverWorker
import com.showden.daemon.service.ReminderScheduler
import com.showden.daemon.service.TimerForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DaemonApplication : Application(), Configuration.Provider {
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    lateinit var database: DaemonDatabase
        private set
    lateinit var settingsDataStore: SettingsDataStore
        private set
    lateinit var repository: DaemonRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = DaemonDatabase.getInstance(this)
        settingsDataStore = SettingsDataStore(this)
        repository = DaemonRepository(this, database, settingsDataStore)

        ReminderScheduler.ensureChannels(this)
        DailyRolloverWorker.enqueue(this)
        TimerForegroundService.restoreIfNeeded(this)

        appScope.launch {
            repository.initializeDefaults()
        }
    }
}
