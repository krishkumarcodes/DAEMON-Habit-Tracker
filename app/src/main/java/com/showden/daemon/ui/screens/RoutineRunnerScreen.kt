package com.showden.daemon.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.ui.DaemonViewModel
import com.showden.daemon.ui.components.CliButton
import com.showden.daemon.ui.components.CliHairline
import com.showden.daemon.ui.components.CliProgressBar
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun RoutineRunnerScreen(
    routineId: Long,
    viewModel: DaemonViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val palette = DaemonTheme.palette
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val routineRow = state.routineRows.firstOrNull { it.routine.id == routineId }

    var stepIndex by remember(routineId) { mutableIntStateOf(0) }
    var completedSteps by remember(routineId) { mutableIntStateOf(0) }
    var skippedSteps by remember(routineId) { mutableIntStateOf(0) }
    var isFinished by remember(routineId) { mutableStateOf(false) }

    val steps = routineRow?.habits.orEmpty()
    val currentRow = steps.getOrNull(stepIndex)

    var stepSecondsLeft by remember(stepIndex, currentRow?.habit?.id) {
        val mins = if (currentRow?.habit?.type == HabitType.TIMER) currentRow.habit.targetValue.toInt().coerceAtLeast(1) else 0
        mutableIntStateOf(mins * 60)
    }
    var timerRunning by remember(stepIndex, currentRow?.habit?.id) { mutableStateOf(false) }

    LaunchedEffect(timerRunning, stepIndex) {
        while (timerRunning && stepSecondsLeft > 0) {
            delay(1000L)
            stepSecondsLeft -= 1
        }
        if (timerRunning && stepSecondsLeft == 0) {
            timerRunning = false
        }
    }

    fun advance(wasComplete: Boolean) {
        if (wasComplete) completedSteps += 1 else skippedSteps += 1
        if (stepIndex + 1 < steps.size) {
            stepIndex += 1
        } else {
            routineRow?.let { viewModel.finishRoutine(it.routine) }
            isFinished = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$ ${(routineRow?.routine?.name ?: "routine").lowercase(Locale.ROOT)}",
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onBack) {
                DaemonIcon(
                    iconKey = "x",
                    tint = palette.ink,
                    modifier = Modifier.size(20.dp),
                    contentDescription = "Exit routine"
                )
            }
        }
        CliHairline()

        if (steps.isEmpty()) {
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "this routine has no active daemons.",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.dim,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(modifier = Modifier.padding(20.dp)) {
                CliButton(
                    text = "close",
                    primary = true,
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            return@Column
        }

        if (!isFinished && currentRow != null) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                CliProgressBar(
                    progress = (stepIndex + 1f) / steps.size,
                    segments = steps.size.coerceIn(4, 14)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "step ${stepIndex + 1} / ${steps.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim
                )
            }
            CliHairline()

            Spacer(modifier = Modifier.weight(1f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(1.dp, palette.hairline)
                    .background(palette.surface)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DaemonIcon(
                    iconKey = currentRow.habit.iconKey,
                    tint = palette.ink,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = currentRow.habit.name,
                    style = MaterialTheme.typography.displayMedium,
                    color = palette.ink
                )
                if (currentRow.habit.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = currentRow.habit.note.lowercase(Locale.ROOT),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.dim
                    )
                }

                if (currentRow.habit.type == HabitType.TIMER) {
                    Spacer(modifier = Modifier.height(20.dp))
                    val m = stepSecondsLeft / 60
                    val s = stepSecondsLeft % 60
                    Text(
                        text = "%02d:%02d".format(m, s),
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.ink
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    CliButton(
                        text = if (timerRunning) "pause timer" else "start timer",
                        onClick = { timerRunning = !timerRunning }
                    )
                } else if (currentRow.habit.type in listOf(HabitType.COUNT, HabitType.AMOUNT)) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val tgt = if (currentRow.habit.targetValue % 1.0 == 0.0) currentRow.habit.targetValue.toInt().toString() else currentRow.habit.targetValue.toString()
                    Text(
                        text = "target: $tgt ${currentRow.habit.unit}".trim().lowercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.dim
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            CliHairline()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CliButton(
                    text = "skip",
                    onClick = {
                        viewModel.skipHabit(currentRow)
                        advance(false)
                    },
                    modifier = Modifier.weight(1f)
                )
                CliButton(
                    text = if (stepIndex + 1 < steps.size) "done & next" else "finish",
                    primary = true,
                    onClick = {
                        viewModel.completeHabit(currentRow)
                        advance(true)
                    },
                    modifier = Modifier.weight(1.5f)
                )
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(1.dp, palette.ink)
                    .background(palette.surface)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "routine complete",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "+15 routine xp awarded",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "completed: $completedSteps · skipped: $skippedSteps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.dim
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            CliHairline()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                CliButton(
                    text = "return to today",
                    primary = true,
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
