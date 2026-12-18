package com.showden.daemon.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.showden.daemon.MainActivity
import com.showden.daemon.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TimerServiceState(
    val habitId: Long = -1L,
    val habitName: String = "",
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false
)

class TimerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ReminderScheduler.ensureChannels(this)
        when (intent?.action) {
            ACTION_START -> {
                val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
                val habitName = intent.getStringExtra(EXTRA_HABIT_NAME) ?: "focus"
                val seconds = intent.getIntExtra(EXTRA_SECONDS, 1500).coerceAtLeast(10)
                val newState = TimerServiceState(
                    habitId = habitId,
                    habitName = habitName,
                    totalSeconds = seconds,
                    remainingSeconds = seconds,
                    isRunning = true,
                    isFinished = false
                )
                _state.value = newState
                saveToPrefs(this, newState, endWallMillis = System.currentTimeMillis() + seconds * 1000L)
                promoteToForeground()
                startTicker()
            }
            ACTION_RESTORE -> {
                val restored = loadFromPrefs(this)
                if (restored != null && restored.habitId > 0L && restored.totalSeconds > 0) {
                    _state.value = restored
                    promoteToForeground()
                    if (restored.isRunning && restored.remainingSeconds > 0) {
                        startTicker()
                    } else {
                        updateNotification()
                    }
                } else {
                    promoteToForeground()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
            ACTION_PAUSE -> {
                tickJob?.cancel()
                val paused = _state.value.copy(isRunning = false)
                _state.value = paused
                saveToPrefs(this, paused, endWallMillis = 0L)
                updateNotification()
            }
            ACTION_RESUME -> {
                if (_state.value.remainingSeconds > 0) {
                    val resumed = _state.value.copy(isRunning = true, isFinished = false)
                    _state.value = resumed
                    saveToPrefs(
                        this,
                        resumed,
                        endWallMillis = System.currentTimeMillis() + resumed.remainingSeconds * 1000L
                    )
                    promoteToForeground()
                    startTicker()
                }
            }
            ACTION_STOP -> {
                tickJob?.cancel()
                _state.value = TimerServiceState()
                clearPrefs(this)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            null -> {
                // System restarted sticky service after process kill
                val restored = loadFromPrefs(this)
                if (restored != null && restored.habitId > 0L && restored.totalSeconds > 0) {
                    _state.value = restored
                    promoteToForeground()
                    if (restored.isRunning && restored.remainingSeconds > 0) {
                        startTicker()
                    } else {
                        updateNotification()
                    }
                } else {
                    promoteToForeground()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (_state.value.isRunning && _state.value.remainingSeconds > 0) {
                delay(1000L)
                val current = _state.value
                if (!current.isRunning) break
                val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                val endWall = prefs.getLong(KEY_END_WALL, 0L)
                val next = if (endWall > 0L) {
                    ((endWall - System.currentTimeMillis() + 500L) / 1000L).toInt().coerceAtLeast(0)
                } else {
                    (current.remainingSeconds - 1).coerceAtLeast(0)
                }
                val updated = current.copy(
                    remainingSeconds = next,
                    isRunning = next > 0,
                    isFinished = next == 0
                )
                _state.value = updated
                if (next == 0) {
                    saveToPrefs(this@TimerForegroundService, updated, endWallMillis = 0L)
                    updateNotification()
                    SoundEffects.playTimerDone("synth")
                    break
                } else {
                    updateNotification()
                }
            }
        }
    }

    private fun updateNotification() {
        if (!ReminderScheduler.hasNotificationPermission(this)) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val st = _state.value
        val mins = st.remainingSeconds / 60
        val secs = st.remainingSeconds % 60
        val timeText = "%02d:%02d".format(mins, secs)

        val elapsed = (st.totalSeconds - st.remainingSeconds).coerceAtLeast(0)
        val pct = if (st.totalSeconds <= 0) 0f else (elapsed.toFloat() / st.totalSeconds).coerceIn(0f, 1f)
        val filled = (pct * 10 + 0.01f).toInt().coerceIn(0, 10)
        val bar = "█".repeat(filled) + "░".repeat(10 - filled)
        val glyph = when {
            st.isFinished -> "✓"
            st.isRunning -> "▶"
            else -> "‖"
        }

        val line1 = "$glyph focus $timeText [$bar]"
        val slug = st.habitName.trim().lowercase().replace(Regex("\\s+"), "-")
        val line2 = when {
            st.isFinished -> "$slug · cycle complete"
            st.isRunning -> "$slug · running"
            else -> "$slug · paused"
        }

        val remote = RemoteViews(packageName, R.layout.notif_timer_compact).apply {
            setTextViewText(R.id.notif_timer_line, line1)
            setTextViewText(R.id.notif_timer_sub, line2)
        }

        val openPi = PendingIntent.getActivity(
            this,
            901,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, TimerForegroundService::class.java).apply {
            action = if (st.isRunning) ACTION_PAUSE else ACTION_RESUME
        }
        val togglePi = PendingIntent.getService(
            this,
            902,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, TimerForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            903,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, ReminderScheduler.CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_stat_daemon)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(remote)
            .setOngoing(st.isRunning)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .apply {
                if (!st.isFinished) {
                    addAction(0, if (st.isRunning) "pause" else "resume", togglePi)
                }
                addAction(0, "stop", stopPi)
            }
            .build()
    }

    override fun onDestroy() {
        tickJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 4201
        private const val PREFS_NAME = "daemon_timer_prefs"
        private const val KEY_HABIT_ID = "habit_id"
        private const val KEY_HABIT_NAME = "habit_name"
        private const val KEY_TOTAL_SEC = "total_seconds"
        private const val KEY_REMAINING_SEC = "remaining_seconds"
        private const val KEY_END_WALL = "end_wall_millis"
        private const val KEY_IS_RUNNING = "is_running"
        private const val KEY_IS_FINISHED = "is_finished"

        const val ACTION_START = "com.showden.daemon.action.TIMER_START"
        const val ACTION_RESTORE = "com.showden.daemon.action.TIMER_RESTORE"
        const val ACTION_PAUSE = "com.showden.daemon.action.TIMER_PAUSE"
        const val ACTION_RESUME = "com.showden.daemon.action.TIMER_RESUME"
        const val ACTION_STOP = "com.showden.daemon.action.TIMER_STOP"
        const val EXTRA_HABIT_ID = "habit_id"
        const val EXTRA_HABIT_NAME = "habit_name"
        const val EXTRA_SECONDS = "seconds"

        private val _state = MutableStateFlow(TimerServiceState())
        val state: StateFlow<TimerServiceState> = _state.asStateFlow()

        private fun saveToPrefs(context: Context, st: TimerServiceState, endWallMillis: Long) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                .putLong(KEY_HABIT_ID, st.habitId)
                .putString(KEY_HABIT_NAME, st.habitName)
                .putInt(KEY_TOTAL_SEC, st.totalSeconds)
                .putInt(KEY_REMAINING_SEC, st.remainingSeconds)
                .putLong(KEY_END_WALL, endWallMillis)
                .putBoolean(KEY_IS_RUNNING, st.isRunning)
                .putBoolean(KEY_IS_FINISHED, st.isFinished)
                .apply()
        }

        private fun clearPrefs(context: Context) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().clear().apply()
        }

        fun loadFromPrefs(context: Context): TimerServiceState? {
            val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            val habitId = prefs.getLong(KEY_HABIT_ID, -1L)
            val total = prefs.getInt(KEY_TOTAL_SEC, 0)
            if (habitId <= 0L || total <= 0) return null
            val name = prefs.getString(KEY_HABIT_NAME, "focus") ?: "focus"
            val wasRunning = prefs.getBoolean(KEY_IS_RUNNING, false)
            val wasFinished = prefs.getBoolean(KEY_IS_FINISHED, false)
            val savedRemaining = prefs.getInt(KEY_REMAINING_SEC, total)
            val endWall = prefs.getLong(KEY_END_WALL, 0L)

            return if (wasRunning && endWall > 0L) {
                val left = ((endWall - System.currentTimeMillis() + 500L) / 1000L).toInt().coerceAtLeast(0)
                TimerServiceState(
                    habitId = habitId,
                    habitName = name,
                    totalSeconds = total,
                    remainingSeconds = left,
                    isRunning = left > 0,
                    isFinished = left == 0
                )
            } else {
                TimerServiceState(
                    habitId = habitId,
                    habitName = name,
                    totalSeconds = total,
                    remainingSeconds = savedRemaining,
                    isRunning = false,
                    isFinished = wasFinished
                )
            }
        }

        fun restoreIfNeeded(context: Context) {
            val restored = loadFromPrefs(context) ?: return
            _state.value = restored
            if (restored.isRunning && restored.remainingSeconds > 0) {
                runCatching {
                    context.startForegroundService(
                        Intent(context, TimerForegroundService::class.java).apply {
                            action = ACTION_RESTORE
                        }
                    )
                }
            }
        }

        fun start(context: Context, habitId: Long, habitName: String, seconds: Int) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_HABIT_ID, habitId)
                putExtra(EXTRA_HABIT_NAME, habitName)
                putExtra(EXTRA_SECONDS, seconds)
            }
            runCatching { context.startForegroundService(intent) }
        }

        fun pause(context: Context) {
            runCatching {
                context.startService(Intent(context, TimerForegroundService::class.java).apply { action = ACTION_PAUSE })
            }
        }

        fun resume(context: Context) {
            runCatching {
                context.startService(Intent(context, TimerForegroundService::class.java).apply { action = ACTION_RESUME })
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.startService(Intent(context, TimerForegroundService::class.java).apply { action = ACTION_STOP })
            }
        }
    }
}
