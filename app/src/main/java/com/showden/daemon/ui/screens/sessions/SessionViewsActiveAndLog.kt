package com.showden.daemon.ui.screens.sessions

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.SessionConfig
import com.showden.daemon.service.SoundEffects
import com.showden.daemon.service.TimerServiceState
import com.showden.daemon.ui.HabitRowUi
import com.showden.daemon.ui.components.CliButton
import com.showden.daemon.ui.components.CliHairline
import com.showden.daemon.ui.components.CliInput
import com.showden.daemon.ui.components.CliProgressBar
import com.showden.daemon.ui.theme.DaemonTheme
import kotlinx.coroutines.delay

@Composable
fun WorkoutSessionView(
    habit: HabitEntity,
    config: SessionConfig,
    soundsEnabled: Boolean,
    soundPack: String
) {
    val palette = DaemonTheme.palette
    val totalSets = config.workoutSets.coerceIn(1, 12)
    val workSec = config.workoutWorkSec.coerceAtLeast(10)
    val restSec = config.workoutRestSec.coerceAtLeast(5)

    var running by remember { mutableStateOf(false) }
    var isWork by remember { mutableStateOf(true) }
    var currentSet by remember { mutableIntStateOf(1) }
    var remaining by remember(workSec) { mutableIntStateOf(workSec) }

    LaunchedEffect(running, isWork, currentSet) {
        if (!running) return@LaunchedEffect
        while (running) {
            delay(1000L)
            if (remaining > 1) {
                remaining -= 1
            } else {
                if (soundsEnabled) SoundEffects.playComplete(soundPack)
                if (isWork) {
                    if (currentSet >= totalSets) {
                        running = false
                        remaining = 0
                    } else {
                        isWork = false
                        remaining = restSec
                    }
                } else {
                    isWork = true
                    currentSet += 1
                    remaining = workSec
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(habit.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.ink)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "set $currentSet / $totalSets · ${if (isWork) "work" else "rest"}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = palette.ink
        )
        Spacer(modifier = Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, palette.ink, RoundedCornerShape(2.dp))
                .background(if (isWork) palette.surface else palette.bg)
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isWork) "WORK" else "REST",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.dim
                )
                Text(
                    text = "%02d:%02d".format(remaining / 60, remaining % 60),
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.ink
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        CliProgressBar(
            progress = (currentSet.toFloat() / totalSets.toFloat()).coerceIn(0f, 1f),
            segments = totalSets.coerceAtMost(12),
            showPercent = false
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CliButton(
                text = if (running) "pause" else "start",
                primary = true,
                onClick = {
                    if (remaining == 0) {
                        currentSet = 1
                        isWork = true
                        remaining = workSec
                    }
                    running = !running
                },
                modifier = Modifier.weight(1f)
            )
            CliButton(
                text = "+1 set",
                onClick = { currentSet = (currentSet + 1).coerceAtMost(totalSets) },
                modifier = Modifier.weight(1f)
            )
            CliButton(
                text = "reset",
                onClick = {
                    running = false
                    isWork = true
                    currentSet = 1
                    remaining = workSec
                },
                modifier = Modifier.weight(0.8f)
            )
        }
    }
}

@Composable
fun StretchSessionView(
    habit: HabitEntity,
    config: SessionConfig,
    soundsEnabled: Boolean,
    soundPack: String
) {
    val palette = DaemonTheme.palette
    val poses = remember(config.stretchPosesCsv) {
        config.stretchPosesCsv.split('|').map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf("neck rolls", "shoulder opener", "cat-cow", "hamstring fold", "spinal twist") }
    }
    val stepSec = config.stretchSecPerStep.coerceAtLeast(10)
    var stepIndex by remember { mutableIntStateOf(0) }
    var remaining by remember(stepSec) { mutableIntStateOf(stepSec) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running, stepIndex) {
        if (!running) return@LaunchedEffect
        while (running) {
            delay(1000L)
            if (remaining > 1) {
                remaining -= 1
            } else {
                if (soundsEnabled) SoundEffects.playComplete(soundPack)
                if (stepIndex < poses.lastIndex) {
                    stepIndex += 1
                    remaining = stepSec
                } else {
                    running = false
                    remaining = 0
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(habit.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.ink)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "pose ${stepIndex + 1} / ${poses.size} · ${remaining}s",
            style = MaterialTheme.typography.displayMedium,
            color = palette.ink
        )
        Spacer(modifier = Modifier.height(12.dp))
        poses.forEachIndexed { idx, pose ->
            val active = idx == stepIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .background(if (active) palette.ink else palette.bg)
                    .clickable {
                        stepIndex = idx
                        remaining = stepSec
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${idx + 1}. $pose",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) palette.bg else if (idx < stepIndex) palette.dim else palette.ink
                )
                Text(
                    text = when {
                        idx < stepIndex -> "✓"
                        active -> "${remaining}s"
                        else -> "${stepSec}s"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) palette.bg else palette.dim
                )
            }
            CliHairline()
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CliButton(
                text = "prev",
                enabled = stepIndex > 0,
                onClick = { stepIndex -= 1; remaining = stepSec },
                modifier = Modifier.weight(0.8f)
            )
            CliButton(
                text = if (running) "pause" else "start",
                primary = true,
                onClick = {
                    if (remaining == 0) remaining = stepSec
                    running = !running
                },
                modifier = Modifier.weight(1.2f)
            )
            CliButton(
                text = "next",
                enabled = stepIndex < poses.lastIndex,
                onClick = { stepIndex += 1; remaining = stepSec },
                modifier = Modifier.weight(0.8f)
            )
        }
    }
}

@Composable
fun JournalSessionView(
    habit: HabitEntity,
    config: SessionConfig,
    onJournalChanged: (String) -> Unit
) {
    val palette = DaemonTheme.palette
    val prompts = remember(config.journalPrompt) {
        listOf(
            config.journalPrompt.ifBlank { "what moved forward today?" },
            "what drained energy and what restored it?",
            "one lesson worth keeping from today?",
            "what is the simplest next step tomorrow?"
        ).distinct()
    }
    var promptIdx by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    val words = remember(text) {
        text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val goal = config.journalWordGoal.coerceAtLeast(20)

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(habit.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.ink)
            CliButton(text = "next prompt", onClick = { promptIdx = (promptIdx + 1) % prompts.size })
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "> ${prompts[promptIdx]}",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.dim
        )
        Spacer(modifier = Modifier.height(10.dp))
        CliInput(
            value = text,
            onValueChange = {
                text = it
                onJournalChanged(it.trim())
            },
            placeholder = "write freely (saved to today's log note)...",
            singleLine = false,
            maxLines = 8
        )
        Spacer(modifier = Modifier.height(8.dp))
        CliProgressBar(
            progress = (words.toFloat() / goal.toFloat()).coerceIn(0f, 1f),
            segments = 10,
            showPercent = false
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$words / $goal words",
            style = MaterialTheme.typography.labelSmall,
            color = if (words >= goal) palette.ink else palette.dim
        )
    }
}

@Composable
fun HydrateSessionView(
    habit: HabitEntity,
    row: HabitRowUi?,
    onStepHabit: (Double) -> Unit
) {
    val palette = DaemonTheme.palette
    val target = habit.targetValue.toInt().coerceAtLeast(1)
    var localCount by remember(row?.log?.value) { mutableIntStateOf((row?.log?.value ?: 0.0).toInt()) }
    val fillRatio = (localCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(habit.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.ink)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "$localCount / $target ${habit.unit.ifBlank { "glasses" }}",
            style = MaterialTheme.typography.displayMedium,
            color = palette.ink
        )
        Spacer(modifier = Modifier.height(16.dp))
        Box(modifier = Modifier.size(width = 148.dp, height = 192.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topW = size.width * 0.84f
                val botW = size.width * 0.62f
                val topY = 8.dp.toPx()
                val botY = size.height - 8.dp.toPx()
                val cx = size.width / 2f

                // Dot matrix fill inside glass trapezoid
                val cols = 9
                val rows = 12
                val filledRows = (rows * fillRatio).toInt()
                for (r in 0 until filledRows) {
                    val y = botY - ((r + 0.5f) / rows) * (botY - topY)
                    val t = (y - topY) / (botY - topY)
                    val halfSpan = (topW + (botW - topW) * t) * 0.42f
                    for (c in 0 until cols) {
                        val x = cx - halfSpan + (c.toFloat() / (cols - 1)) * (halfSpan * 2f)
                        drawCircle(
                            color = palette.ink,
                            radius = 2.6.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }

                // Glass outline
                val glassPath = Path().apply {
                    moveTo(cx - topW / 2f, topY)
                    lineTo(cx + topW / 2f, topY)
                    lineTo(cx + botW / 2f, botY)
                    lineTo(cx - botW / 2f, botY)
                    close()
                }
                drawPath(path = glassPath, color = palette.ink, style = Stroke(width = 2.dp.toPx()))
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CliButton(
                text = "-1",
                enabled = localCount > 0,
                onClick = {
                    if (localCount > 0) {
                        localCount -= 1
                        onStepHabit(-1.0)
                    }
                },
                modifier = Modifier.weight(0.7f)
            )
            CliButton(
                text = "+1 glass",
                primary = true,
                onClick = {
                    localCount += 1
                    onStepHabit(1.0)
                },
                modifier = Modifier.weight(1.3f)
            )
        }
    }
}

@Composable
fun TidySessionView(
    habit: HabitEntity,
    config: SessionConfig,
    timerState: TimerServiceState,
    onStartTimer: (Int) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit
) {
    val palette = DaemonTheme.palette
    val targetItems = config.tidyTargetItems.coerceAtLeast(3)
    var tidiedCount by remember { mutableIntStateOf(0) }
    val targetMin = habit.targetValue.toInt().coerceAtLeast(5)
    val isActiveForThis = timerState.habitId == habit.id && timerState.totalSeconds > 0
    val totalSeconds = if (isActiveForThis) timerState.totalSeconds else targetMin * 60
    val remaining = if (isActiveForThis) timerState.remainingSeconds else totalSeconds

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(habit.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.ink)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "%02d:%02d sprint".format(remaining / 60, remaining % 60),
            style = MaterialTheme.typography.displayMedium,
            color = palette.ink
        )
        Spacer(modifier = Modifier.height(10.dp))
        TimerTransportControls(
            isActive = isActiveForThis,
            timerState = timerState,
            startLabel = "start ${targetMin}m",
            onStart = { onStartTimer(targetMin * 60) },
            onPause = onPauseTimer,
            onResume = onResumeTimer,
            onReset = onStopTimer
        )
        Spacer(modifier = Modifier.height(16.dp))
        CliHairline()
        Spacer(modifier = Modifier.height(12.dp))
        Text("items tidied: $tidiedCount / $targetItems", style = MaterialTheme.typography.titleMedium, color = palette.ink)
        Spacer(modifier = Modifier.height(8.dp))
        CliProgressBar(
            progress = (tidiedCount.toFloat() / targetItems).coerceIn(0f, 1f),
            segments = targetItems.coerceAtMost(12),
            showPercent = false
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CliButton(text = "-1", enabled = tidiedCount > 0, onClick = { tidiedCount = (tidiedCount - 1).coerceAtLeast(0) }, modifier = Modifier.weight(0.7f))
            CliButton(text = "+1 item", primary = true, onClick = { tidiedCount += 1 }, modifier = Modifier.weight(1.2f))
            CliButton(text = "+5", onClick = { tidiedCount += 5 }, modifier = Modifier.weight(0.8f))
        }
    }
}

@Composable
fun CodeSessionView(
    habit: HabitEntity,
    config: SessionConfig,
    timerState: TimerServiceState,
    onStartTimer: (Int) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onCommitChanged: (String) -> Unit
) {
    val palette = DaemonTheme.palette
    val tags = remember { listOf("feat", "fix", "refactor", "test", "docs") }
    var selectedTag by remember { mutableStateOf("feat") }
    var commitMsg by remember { mutableStateOf("") }

    val targetMin = if (habit.targetValue.toInt() > 1) habit.targetValue.toInt() else 25
    val isActiveForThis = timerState.habitId == habit.id && timerState.totalSeconds > 0
    val totalSeconds = if (isActiveForThis) timerState.totalSeconds else targetMin * 60
    val remaining = if (isActiveForThis) timerState.remainingSeconds else totalSeconds

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(habit.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.ink)
                Text("branch: ${config.codeRepoLabel.ifBlank { "main" }}", style = MaterialTheme.typography.labelSmall, color = palette.dim)
            }
            Text(
                text = "%02d:%02d".format(remaining / 60, remaining % 60),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.ink
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        TimerTransportControls(
            isActive = isActiveForThis,
            timerState = timerState,
            startLabel = "start ${targetMin}m",
            onStart = { onStartTimer(targetMin * 60) },
            onPause = onPauseTimer,
            onResume = onResumeTimer,
            onReset = onStopTimer
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tags.forEach { tag ->
                val selected = selectedTag == tag
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .background(if (selected) palette.ink else palette.bg, RoundedCornerShape(2.dp))
                        .border(1.dp, if (selected) palette.ink else palette.hairline, RoundedCornerShape(2.dp))
                        .clickable {
                            selectedTag = tag
                            if (commitMsg.isNotBlank()) onCommitChanged("[$tag] $commitMsg".trim())
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(tag, style = MaterialTheme.typography.labelSmall, color = if (selected) palette.bg else palette.ink)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        CliInput(
            value = commitMsg,
            onValueChange = {
                commitMsg = it
                onCommitChanged(if (it.isBlank()) "" else "[$selectedTag] ${it.trim()}")
            },
            placeholder = "git commit -m \"what did you ship?\"",
            singleLine = false,
            maxLines = 4
        )
        if (commitMsg.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "> [${config.codeRepoLabel.ifBlank { "main" }}] $selectedTag: ${commitMsg.trim()}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.dim
            )
        }
    }
}
