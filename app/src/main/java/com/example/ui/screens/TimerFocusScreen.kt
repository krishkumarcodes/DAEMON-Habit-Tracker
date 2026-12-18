package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.TimerForegroundService
import com.example.ui.DaemonViewModel
import com.example.ui.components.CliButton
import com.example.ui.components.CliHairline
import com.example.ui.components.CliProgressBar
import com.example.ui.icons.DaemonIcon
import com.example.ui.theme.DaemonTheme
import java.util.Locale

@Composable
fun TimerFocusScreen(
    habitId: Long,
    overrideMinutes: Int,
    viewModel: DaemonViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val palette = DaemonTheme.palette
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val timerState by TimerForegroundService.state.collectAsStateWithLifecycle()

    val row = state.allActiveHabits.firstOrNull { it.habit.id == habitId }
    val habit = row?.habit
    val targetMinutes = if (overrideMinutes > 0) overrideMinutes else (habit?.targetValue?.toInt()?.coerceAtLeast(1) ?: 25)
    val totalSeconds = if (timerState.habitId == habitId && timerState.totalSeconds > 0) timerState.totalSeconds else targetMinutes * 60
    val remaining = if (timerState.habitId == habitId && timerState.totalSeconds > 0) timerState.remainingSeconds else totalSeconds
    val isActiveForThis = timerState.habitId == habitId && timerState.totalSeconds > 0

    LaunchedEffect(timerState.isFinished, timerState.habitId) {
        if (timerState.habitId == habitId && timerState.isFinished && row != null && row.log?.isCompleted != true) {
            viewModel.completeHabit(row)
        }
    }

    val progress = if (totalSeconds <= 0) 0f else (1f - (remaining.toFloat() / totalSeconds)).coerceIn(0f, 1f)
    val mins = remaining / 60
    val secs = remaining % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                DaemonIcon(
                    iconKey = "arrow_left",
                    tint = palette.ink,
                    modifier = Modifier.size(20.dp),
                    contentDescription = "Back"
                )
            }
            Text(
                text = "${state.prefs.username}@daemon ~/focus $",
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink
            )
        }
        CliHairline()

        Spacer(modifier = Modifier.weight(1f))

        if (habit != null) {
            DaemonIcon(
                iconKey = habit.iconKey,
                tint = palette.ink,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = habit.name,
                style = MaterialTheme.typography.displayMedium,
                color = palette.ink
            )
            if (habit.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = habit.note.lowercase(Locale.ROOT),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Box(
            modifier = Modifier.size(216.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(stroke / 2f, stroke / 2f)
                drawArc(
                    color = palette.hairline,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
                drawArc(
                    color = palette.ink,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "%02d:%02d".format(mins, secs),
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        isActiveForThis && timerState.isFinished -> "complete"
                        isActiveForThis && timerState.isRunning -> "running"
                        isActiveForThis -> "paused"
                        else -> "ready"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.dim
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        CliProgressBar(
            progress = progress,
            segments = 12,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp)
        )

        Spacer(modifier = Modifier.weight(1f))
        CliHairline()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isActiveForThis) {
                    CliButton(
                        text = "start ${targetMinutes}m",
                        primary = true,
                        onClick = {
                            TimerForegroundService.start(context, habitId, habit?.name ?: "Focus", targetMinutes * 60)
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else if (timerState.isRunning) {
                    CliButton(
                        text = "pause",
                        primary = true,
                        onClick = { TimerForegroundService.pause(context) },
                        modifier = Modifier.weight(1f)
                    )
                } else if (!timerState.isFinished) {
                    CliButton(
                        text = "resume",
                        primary = true,
                        onClick = { TimerForegroundService.resume(context) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isActiveForThis) {
                    CliButton(
                        text = "reset",
                        onClick = { TimerForegroundService.stop(context) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            CliButton(
                text = "mark complete & exit",
                onClick = {
                    if (row != null) viewModel.completeHabit(row)
                    TimerForegroundService.stop(context)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
