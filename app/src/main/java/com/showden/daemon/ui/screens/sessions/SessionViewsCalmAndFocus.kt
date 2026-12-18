package com.showden.daemon.ui.screens.sessions

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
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
import com.showden.daemon.ui.components.CliSegmentedPicker
import com.showden.daemon.ui.components.CliToggle
import com.showden.daemon.ui.theme.DaemonTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BreatheSessionView(
    habit: HabitEntity,
    config: SessionConfig,
    reducedMotion: Boolean,
    soundsEnabled: Boolean,
    soundPack: String,
    onUpdateConfig: (SessionConfig) -> Unit
) {
    val palette = DaemonTheme.palette
    var running by remember { mutableStateOf(true) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var cyclesDone by remember { mutableIntStateOf(0) }

    val phases = remember(config.breathePattern, config.inhaleSec, config.hold1Sec, config.exhaleSec, config.hold2Sec) {
        buildList {
            add("inhale" to config.inhaleSec.coerceAtLeast(1))
            if (config.hold1Sec > 0) add("hold" to config.hold1Sec)
            add("exhale" to config.exhaleSec.coerceAtLeast(1))
            if (config.hold2Sec > 0) add("hold" to config.hold2Sec)
        }
    }
    val totalCycleSec = phases.sumOf { it.second }.coerceAtLeast(2)

    LaunchedEffect(running, totalCycleSec) {
        if (!running) return@LaunchedEffect
        while (running) {
            delay(1000L)
            elapsedSec += 1
            if (elapsedSec % totalCycleSec == 0) {
                cyclesDone += 1
                if (soundsEnabled) SoundEffects.playComplete(soundPack)
            }
        }
    }

    val cyclePos = elapsedSec % totalCycleSec
    var acc = 0
    var activePhase = phases.first().first
    var activePhaseRem = phases.first().second
    var activePhaseFraction = 0f
    for ((pName, pDur) in phases) {
        if (cyclePos < acc + pDur) {
            activePhase = pName
            activePhaseRem = (acc + pDur) - cyclePos
            activePhaseFraction = (cyclePos - acc).toFloat() / pDur.toFloat()
            break
        }
        acc += pDur
    }

    val radiusScale = when {
        reducedMotion -> 0.72f
        activePhase == "inhale" -> 0.38f + 0.60f * activePhaseFraction
        activePhase == "exhale" -> 0.98f - 0.60f * activePhaseFraction
        else -> {
            // hold after inhale stays expanded, hold after exhale stays contracted
            val prevWasInhale = phases.indexOfFirst { it.first == "hold" } == 1 && cyclePos < (phases[0].second + phases[1].second)
            if (prevWasInhale) 0.98f else 0.38f
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(habit.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.ink)
        Spacer(modifier = Modifier.height(6.dp))
        CliSegmentedPicker(
            options = listOf("box 4-4-4-4", "4-7-8", "custom"),
            selectedIndex = when (config.breathePattern) {
                "478" -> 1
                "custom" -> 2
                else -> 0
            },
            onSelect = { idx ->
                val next = when (idx) {
                    1 -> config.copy(breathePattern = "478", inhaleSec = 4, hold1Sec = 7, exhaleSec = 8, hold2Sec = 0)
                    2 -> config.copy(breathePattern = "custom")
                    else -> config.copy(breathePattern = "box", inhaleSec = 4, hold1Sec = 4, exhaleSec = 4, hold2Sec = 4)
                }
                elapsedSec = 0
                onUpdateConfig(next)
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (config.breathePattern == "custom") {
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactCountAdjust("in", config.inhaleSec, 1, 12, Modifier.weight(1f)) { onUpdateConfig(config.copy(inhaleSec = it)) }
                CompactCountAdjust("h1", config.hold1Sec, 0, 12, Modifier.weight(1f)) { onUpdateConfig(config.copy(hold1Sec = it)) }
                CompactCountAdjust("out", config.exhaleSec, 1, 12, Modifier.weight(1f)) { onUpdateConfig(config.copy(exhaleSec = it)) }
                CompactCountAdjust("h2", config.hold2Sec, 0, 12, Modifier.weight(1f)) { onUpdateConfig(config.copy(hold2Sec = it)) }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = (size.minDimension / 2f) - 10.dp.toPx()
                val ringCount = 4
                for (ring in 1..ringCount) {
                    val r = maxR * (ring / ringCount.toFloat()) * radiusScale
                    val dots = 8 * ring
                    for (i in 0 until dots) {
                        val angle = (2.0 * PI * i) / dots
                        val dx = center.x + (r * cos(angle)).toFloat()
                        val dy = center.y + (r * sin(angle)).toFloat()
                        drawCircle(
                            color = if (ring == ringCount) palette.ink else palette.ink.copy(alpha = 0.55f),
                            radius = (2.2f + ring * 0.45f).dp.toPx(),
                            center = Offset(dx, dy)
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = activePhase,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                Text(
                    text = "${activePhaseRem}s",
                    style = MaterialTheme.typography.displayMedium,
                    color = palette.ink
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text("cycles completed: $cyclesDone", style = MaterialTheme.typography.bodySmall, color = palette.dim)
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CliButton(
                text = if (running) "pause" else "resume",
                primary = true,
                onClick = { running = !running },
                modifier = Modifier.weight(1f)
            )
            CliButton(
                text = "reset",
                onClick = { elapsedSec = 0; cyclesDone = 0 },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun FocusSessionView(
    habit: HabitEntity,
    config: SessionConfig,
    timerState: TimerServiceState,
    onUpdateConfig: (SessionConfig) -> Unit,
    onStartTimer: (Int) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit
) {
    val palette = DaemonTheme.palette
    var currentRound by remember { mutableIntStateOf(1) }
    var isBreakPhase by remember { mutableStateOf(false) }

    DisposableEffect(config.keepScreenOn) {
        onSetKeepScreenOn(config.keepScreenOn)
        onDispose { onSetKeepScreenOn(false) }
    }

    val targetMin = if (isBreakPhase) config.focusBreakMin.coerceAtLeast(1) else habit.targetValue.toInt().coerceAtLeast(1)
    val isActiveForThis = timerState.habitId == habit.id && timerState.totalSeconds > 0
    val totalSeconds = if (isActiveForThis) timerState.totalSeconds else targetMin * 60
    val remaining = if (isActiveForThis) timerState.remainingSeconds else totalSeconds
    val progress = if (totalSeconds <= 0) 0f else (1f - (remaining.toFloat() / totalSeconds)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(habit.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.ink)
        Spacer(modifier = Modifier.height(6.dp))
        // Round dots
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            for (r in 1..config.focusRounds.coerceIn(1, 8)) {
                Text(
                    text = if (r < currentRound) "[■]" else if (r == currentRound) "[▶]" else "[ ]",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (r <= currentRound) palette.ink else palette.dim
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (isBreakPhase) "break · round $currentRound/${config.focusRounds}" else "pomodoro · round $currentRound/${config.focusRounds}",
            style = MaterialTheme.typography.labelMedium,
            color = palette.dim
        )

        Spacer(modifier = Modifier.height(16.dp))
        TimerRingDisplay(remaining = remaining, status = when {
            isActiveForThis && timerState.isFinished -> "complete"
            isActiveForThis && timerState.isRunning -> "running"
            isActiveForThis -> "paused"
            else -> "ready"
        }, progress = progress)

        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CliButton(
                text = if (isBreakPhase) "work ${habit.targetValue.toInt().coerceAtLeast(1)}m" else "break ${config.focusBreakMin}m",
                onClick = {
                    isBreakPhase = !isBreakPhase
                    onStopTimer()
                },
                modifier = Modifier.weight(1f)
            )
            CliButton(
                text = "next round",
                onClick = {
                    currentRound = if (currentRound >= config.focusRounds) 1 else currentRound + 1
                    isBreakPhase = false
                    onStopTimer()
                },
                modifier = Modifier.weight(1f)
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
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("keep screen on", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
            CliToggle(
                checked = config.keepScreenOn,
                onCheckedChange = { onUpdateConfig(config.copy(keepScreenOn = it)) }
            )
        }
    }
}

@Composable
fun StudySessionView(
    habit: HabitEntity,
    config: SessionConfig,
    timerState: TimerServiceState,
    onUpdateConfig: (SessionConfig) -> Unit,
    onStartTimer: (Int) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onRecapChanged: (String) -> Unit
) {
    val palette = DaemonTheme.palette
    var subject by remember(habit.id) { mutableStateOf(config.studySubject.ifBlank { habit.name }) }
    var round by remember { mutableIntStateOf(1) }
    var recap by remember { mutableStateOf("") }

    val targetMin = habit.targetValue.toInt().coerceAtLeast(1)
    val isActiveForThis = timerState.habitId == habit.id && timerState.totalSeconds > 0
    val totalSeconds = if (isActiveForThis) timerState.totalSeconds else targetMin * 60
    val remaining = if (isActiveForThis) timerState.remainingSeconds else totalSeconds
    val progress = if (totalSeconds <= 0) 0f else (1f - (remaining.toFloat() / totalSeconds)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("subject", style = MaterialTheme.typography.labelSmall, color = palette.dim)
        Spacer(modifier = Modifier.height(4.dp))
        CliInput(
            value = subject,
            onValueChange = {
                subject = it
                onUpdateConfig(config.copy(studySubject = it))
            },
            placeholder = "subject label"
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 1..config.studyRounds.coerceIn(1, 6)) {
                Text(
                    text = if (r <= round) "[■ r$r]" else "[□ r$r]",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (r <= round) palette.ink else palette.dim,
                    modifier = Modifier.clickable { round = r }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        TimerRingDisplay(
            remaining = remaining,
            status = if (isActiveForThis && timerState.isRunning) "studying · r$round" else "round $round/${config.studyRounds}",
            progress = progress,
            ringSizeDp = 176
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
        Spacer(modifier = Modifier.height(12.dp))
        Text("one-line recap (saved to note)", style = MaterialTheme.typography.labelSmall, color = palette.dim)
        Spacer(modifier = Modifier.height(4.dp))
        CliInput(
            value = recap,
            onValueChange = {
                recap = it
                onRecapChanged("[$subject] $it".trim())
            },
            placeholder = "> key takeaway from this session..."
        )
    }
}

@Composable
fun ReadSessionView(
    habit: HabitEntity,
    row: HabitRowUi?,
    config: SessionConfig,
    timerState: TimerServiceState,
    onUpdateConfig: (SessionConfig) -> Unit,
    onStartTimer: (Int) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onStepHabit: (Double) -> Unit
) {
    val palette = DaemonTheme.palette
    var currentPage by remember(habit.id) { mutableIntStateOf(config.bookCurrentPage) }
    val totalPages = config.bookTotalPages.coerceAtLeast(1)
    val bookProgress = (currentPage.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)

    val targetMin = if (habit.unit.equals("min", true)) habit.targetValue.toInt().coerceAtLeast(1) else 20
    val isActiveForThis = timerState.habitId == habit.id && timerState.totalSeconds > 0
    val totalSeconds = if (isActiveForThis) timerState.totalSeconds else targetMin * 60
    val remaining = if (isActiveForThis) timerState.remainingSeconds else totalSeconds
    val mins = remaining / 60
    val secs = remaining % 60

    fun bumpPages(delta: Int) {
        val next = (currentPage + delta).coerceIn(0, totalPages)
        currentPage = next
        onUpdateConfig(config.copy(bookCurrentPage = next))
        if (delta > 0 && row != null && !habit.unit.equals("min", true)) {
            onStepHabit(delta.toDouble())
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = config.bookTitle.ifBlank { habit.name },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = palette.ink
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "%02d:%02d".format(mins, secs),
            style = MaterialTheme.typography.displayLarge,
            color = palette.ink
        )
        Spacer(modifier = Modifier.height(8.dp))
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("book progress", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.ink)
            Text("p.$currentPage / $totalPages (${(bookProgress * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = palette.dim)
        }
        Spacer(modifier = Modifier.height(8.dp))
        CliProgressBar(progress = bookProgress, segments = 14, showPercent = false)
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CliButton(text = "-5", onClick = { bumpPages(-5) }, modifier = Modifier.weight(1f))
            CliButton(text = "-1", onClick = { bumpPages(-1) }, modifier = Modifier.weight(1f))
            CliButton(text = "+1 p", primary = true, onClick = { bumpPages(1) }, modifier = Modifier.weight(1f))
            CliButton(text = "+5 p", primary = true, onClick = { bumpPages(5) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun MeditateSessionView(
    habit: HabitEntity,
    config: SessionConfig,
    timerState: TimerServiceState,
    reducedMotion: Boolean,
    soundsEnabled: Boolean,
    soundPack: String,
    onStartTimer: (Int) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit
) {
    val palette = DaemonTheme.palette
    val targetMin = habit.targetValue.toInt().coerceAtLeast(1)
    val isActiveForThis = timerState.habitId == habit.id && timerState.totalSeconds > 0
    val totalSeconds = if (isActiveForThis) timerState.totalSeconds else targetMin * 60
    val remaining = if (isActiveForThis) timerState.remainingSeconds else totalSeconds

    val infinite = rememberInfiniteTransition(label = "meditate_ring")
    val slowPulse by infinite.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "meditate_pulse"
    )
    val ringScale = if (reducedMotion) 0.94f else slowPulse

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = (size.minDimension / 2f - 12.dp.toPx()) * ringScale
                drawCircle(
                    color = palette.hairline,
                    radius = size.minDimension / 2f - 12.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = palette.ink,
                    radius = r,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "%02d:%02d".format(remaining / 60, remaining % 60),
                    style = MaterialTheme.typography.displayMedium,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(habit.name.lowercase(), style = MaterialTheme.typography.bodySmall, color = palette.dim)
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CliButton(
                text = if (isActiveForThis && timerState.isRunning) "pause" else if (isActiveForThis) "resume" else "begin ${targetMin}m",
                primary = true,
                onClick = {
                    when {
                        !isActiveForThis -> onStartTimer(targetMin * 60)
                        timerState.isRunning -> onPauseTimer()
                        else -> onResumeTimer()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            CliButton(
                text = "chime",
                onClick = { if (soundsEnabled) SoundEffects.playTimerDone(soundPack) },
                modifier = Modifier.weight(1f)
            )
            if (isActiveForThis) {
                CliButton(text = "reset", onClick = onStopTimer, modifier = Modifier.weight(0.8f))
            }
        }
    }
}

@Composable
fun SleepSessionView(
    habit: HabitEntity,
    config: SessionConfig
) {
    val palette = DaemonTheme.palette
    var dimmedMode by remember { mutableStateOf(true) }
    val items = remember(config.sleepChecklistCsv) {
        config.sleepChecklistCsv.split('|').map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf("dim lights", "dock phone", "brush & wash", "set tomorrow cue") }
    }
    var checked by remember { mutableStateOf(setOf<Int>()) }

    val textColor = if (dimmedMode) palette.dim else palette.ink

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .background(palette.bg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(habit.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = textColor)
                Text("wind-down protocol (${checked.size}/${items.size})", style = MaterialTheme.typography.bodySmall, color = palette.dim)
            }
            CliButton(
                text = if (dimmedMode) "dim: on" else "dim: off",
                onClick = { dimmedMode = !dimmedMode }
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        CliHairline()
        items.forEachIndexed { idx, step ->
            val isDone = checked.contains(idx)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clickable(role = Role.Checkbox) {
                        checked = if (isDone) checked - idx else checked + idx
                    }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isDone) "[■]" else "[ ]",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDone) palette.dim else textColor,
                    modifier = Modifier.width(40.dp)
                )
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isDone) palette.dim else textColor
                )
            }
            CliHairline()
        }
    }
}

@Composable
internal fun TimerRingDisplay(
    remaining: Int,
    status: String,
    progress: Float,
    ringSizeDp: Int = 196
) {
    val palette = DaemonTheme.palette
    val mins = remaining / 60
    val secs = remaining % 60
    Box(modifier = Modifier.size(ringSizeDp.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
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
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = status, style = MaterialTheme.typography.labelMedium, color = palette.dim)
        }
    }
}

@Composable
internal fun TimerTransportControls(
    isActive: Boolean,
    timerState: TimerServiceState,
    startLabel: String,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!isActive) {
            CliButton(text = startLabel, primary = true, onClick = onStart, modifier = Modifier.weight(1f))
        } else if (timerState.isRunning) {
            CliButton(text = "pause", primary = true, onClick = onPause, modifier = Modifier.weight(1f))
        } else if (!timerState.isFinished) {
            CliButton(text = "resume", primary = true, onClick = onResume, modifier = Modifier.weight(1f))
        }
        if (isActive) {
            CliButton(text = "reset", onClick = onReset, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CompactCountAdjust(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit
) {
    val palette = DaemonTheme.palette
    Column(
        modifier = modifier
            .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("$label $value", style = MaterialTheme.typography.labelSmall, color = palette.ink)
        Row {
            Text(
                "-",
                style = MaterialTheme.typography.labelLarge,
                color = palette.dim,
                modifier = Modifier
                    .defaultMinSize(minWidth = 28.dp, minHeight = 32.dp)
                    .clickable { onChange((value - 1).coerceAtLeast(min)) }
                    .padding(horizontal = 6.dp)
            )
            Text(
                "+",
                style = MaterialTheme.typography.labelLarge,
                color = palette.ink,
                modifier = Modifier
                    .defaultMinSize(minWidth = 28.dp, minHeight = 32.dp)
                    .clickable { onChange((value + 1).coerceAtMost(max)) }
                    .padding(horizontal = 6.dp)
            )
        }
    }
}
