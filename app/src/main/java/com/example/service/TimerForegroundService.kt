package com.example.service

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
import com.example.MainActivity
import com.example.R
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
                _state.value = TimerServiceState(
                    habitId = habitId,
                    habitName = habitName,
                    totalSeconds = seconds,
                    remainingSeconds = seconds,
                    isRunning = true,
                    isFinished = false
                )
                promoteToForeground()
                startTicker()
            }
            ACTION_PAUSE -> {
                tickJob?.cancel()
                _state.value = _state.value.copy(isRunning = false)
                updateNotification()
            }
            ACTION_RESUME -> {
                if (_state.value.remainingSeconds > 0) {
                    _state.value = _state.value.copy(isRunning = true)
                    startTicker()
                }
            }
            ACTION_STOP -> {
                tickJob?.cancel()
                _state.value = TimerServiceState()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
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
                val next = (current.remainingSeconds - 1).coerceAtLeast(0)
                _state.value = current.copy(
                    remainingSeconds = next,
                    isRunning = next > 0,
                    isFinished = next == 0
                )
                updateNotification()
                if (next == 0) {
                    SoundEffects.playTimerDone("synth")
                    break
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
        const val ACTION_START = "com.example.action.TIMER_START"
        const val ACTION_PAUSE = "com.example.action.TIMER_PAUSE"
        const val ACTION_RESUME = "com.example.action.TIMER_RESUME"
        const val ACTION_STOP = "com.example.action.TIMER_STOP"
        const val EXTRA_HABIT_ID = "habit_id"
        const val EXTRA_HABIT_NAME = "habit_name"
        const val EXTRA_SECONDS = "seconds"

        private val _state = MutableStateFlow(TimerServiceState())
        val state: StateFlow<TimerServiceState> = _state.asStateFlow()

        fun start(context: Context, habitId: Long, habitName: String, seconds: Int) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_HABIT_ID, habitId)
                putExtra(EXTRA_HABIT_NAME, habitName)
                putExtra(EXTRA_SECONDS, seconds)
            }
            context.startForegroundService(intent)
        }

        fun pause(context: Context) {
            context.startService(Intent(context, TimerForegroundService::class.java).apply { action = ACTION_PAUSE })
        }

        fun resume(context: Context) {
            context.startService(Intent(context, TimerForegroundService::class.java).apply { action = ACTION_RESUME })
        }

        fun stop(context: Context) {
            context.startService(Intent(context, TimerForegroundService::class.java).apply { action = ACTION_STOP })
        }
    }
}
