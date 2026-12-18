package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.data.DaemonRepository
import com.example.data.db.DaemonDatabase
import com.example.data.prefs.SettingsDataStore
import com.example.service.DailyRolloverWorker
import com.example.service.ReminderScheduler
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

        appScope.launch {
            repository.initializeDefaults()
        }
    }
}
