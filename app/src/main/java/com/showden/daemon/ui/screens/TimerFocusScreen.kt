package com.showden.daemon.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitSessionStyle
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.data.db.SessionConfig
import com.showden.daemon.service.TimerForegroundService
import com.showden.daemon.ui.DaemonViewModel
import com.showden.daemon.ui.components.CliHairline
import com.showden.daemon.ui.components.SlideToCompleteTrack
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.screens.sessions.BreatheSessionView
import com.showden.daemon.ui.screens.sessions.CodeSessionView
import com.showden.daemon.ui.screens.sessions.FocusSessionView
import com.showden.daemon.ui.screens.sessions.HydrateSessionView
import com.showden.daemon.ui.screens.sessions.JournalSessionView
import com.showden.daemon.ui.screens.sessions.MeditateSessionView
import com.showden.daemon.ui.screens.sessions.ReadSessionView
import com.showden.daemon.ui.screens.sessions.SleepSessionView
import com.showden.daemon.ui.screens.sessions.StretchSessionView
import com.showden.daemon.ui.screens.sessions.StudySessionView
import com.showden.daemon.ui.screens.sessions.TidySessionView
import com.showden.daemon.ui.screens.sessions.WorkoutSessionView
import com.showden.daemon.ui.theme.DaemonTheme

@Composable
fun TimerFocusScreen(
    habitId: Long,
    overrideMinutes: Int,
    viewModel: DaemonViewModel,
    onBack: () -> Unit,
    demoStyle: String = ""
) {
    BackHandler { onBack() }

    val palette = DaemonTheme.palette
    val context = LocalContext.current
    val activity = context as? Activity
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val timerState by TimerForegroundService.state.collectAsStateWithLifecycle()

    val row = state.allActiveHabits.firstOrNull { it.habit.id == habitId }
    val demoEnum = remember(demoStyle) { HabitSessionStyle.fromKey(demoStyle) }
    val isDemo = row == null && demoEnum != HabitSessionStyle.NONE
    val habit = row?.habit ?: if (isDemo) {
        val demoIcon = when (demoEnum) {
            HabitSessionStyle.BREATHE -> "wind"
            HabitSessionStyle.FOCUS -> "focus"
            HabitSessionStyle.STUDY -> "book_open"
            HabitSessionStyle.READ -> "book"
            HabitSessionStyle.WORKOUT -> "dumbbell"
            HabitSessionStyle.STRETCH -> "stretch_horizontal"
            HabitSessionStyle.MEDITATE -> "flower_2"
            HabitSessionStyle.JOURNAL -> "notebook_pen"
            HabitSessionStyle.HYDRATE -> "glass_water"
            HabitSessionStyle.SLEEP -> "moon_star"
            HabitSessionStyle.TIDY -> "sparkles"
            HabitSessionStyle.CODE -> "code"
            HabitSessionStyle.NONE -> "timer"
        }
        HabitEntity(
            id = -99L,
            name = "${demoEnum.label} demo",
            iconKey = demoIcon,
            type = if (demoEnum == HabitSessionStyle.READ) HabitType.COUNT else HabitType.TIMER,
            targetValue = when (demoEnum) {
                HabitSessionStyle.READ -> 20.0
                HabitSessionStyle.HYDRATE -> 8.0
                else -> 15.0
            },
            unit = when (demoEnum) {
                HabitSessionStyle.READ -> "pages"
                HabitSessionStyle.HYDRATE -> "glasses"
                else -> "min"
            },
            startDateEpochDay = state.todayEpochDay,
            sessionStyle = demoEnum.name
        )
    } else null

    val sessionStyle = if (isDemo) {
        demoEnum
    } else {
        habit?.resolvedSessionStyle()?.let {
            if (it == HabitSessionStyle.NONE) HabitSessionStyle.FOCUS else it
        } ?: HabitSessionStyle.FOCUS
    }

    var config by remember(habit?.id, habit?.sessionConfigJson) {
        mutableStateOf(habit?.parsedSessionConfig() ?: SessionConfig())
    }
    var pendingSessionNote by remember(habit?.id) { mutableStateOf("") }

    fun persistConfig(updated: SessionConfig) {
        config = updated
        if (habit != null && !isDemo) {
            viewModel.saveHabit(habit.copy(sessionConfigJson = updated.toJson()))
        }
    }

    LaunchedEffect(timerState.isFinished, timerState.habitId) {
        if (timerState.habitId == habitId && timerState.isFinished && row != null && row.log?.isCompleted != true) {
            viewModel.completeHabit(row)
        }
    }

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
                text = "${state.prefs.username}@daemon ~/${sessionStyle.label} $",
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink
            )
        }
        CliHairline()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
            if (habit != null) {
                val effectiveHabit = if (overrideMinutes > 0) {
                    habit.copy(targetValue = overrideMinutes.toDouble())
                } else {
                    habit
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    DaemonIcon(
                        iconKey = habit.iconKey,
                        tint = palette.ink,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    when (sessionStyle) {
                        HabitSessionStyle.BREATHE -> BreatheSessionView(
                            habit = effectiveHabit,
                            config = config,
                            reducedMotion = state.prefs.reducedMotion,
                            soundsEnabled = state.prefs.soundsEnabled,
                            soundPack = state.prefs.selectedSoundPack,
                            onUpdateConfig = ::persistConfig
                        )
                        HabitSessionStyle.FOCUS, HabitSessionStyle.NONE -> FocusSessionView(
                            habit = effectiveHabit,
                            config = config,
                            timerState = timerState,
                            onUpdateConfig = ::persistConfig,
                            onStartTimer = { sec -> TimerForegroundService.start(context, habitId, habit.name, sec) },
                            onPauseTimer = { TimerForegroundService.pause(context) },
                            onResumeTimer = { TimerForegroundService.resume(context) },
                            onStopTimer = { TimerForegroundService.stop(context) },
                            onSetKeepScreenOn = { keepOn ->
                                if (keepOn) {
                                    activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                                } else {
                                    activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                                }
                            }
                        )
                        HabitSessionStyle.STUDY -> StudySessionView(
                            habit = effectiveHabit,
                            config = config,
                            timerState = timerState,
                            onUpdateConfig = ::persistConfig,
                            onStartTimer = { sec -> TimerForegroundService.start(context, habitId, habit.name, sec) },
                            onPauseTimer = { TimerForegroundService.pause(context) },
                            onResumeTimer = { TimerForegroundService.resume(context) },
                            onStopTimer = { TimerForegroundService.stop(context) },
                            onRecapChanged = { pendingSessionNote = it }
                        )
                        HabitSessionStyle.READ -> ReadSessionView(
                            habit = effectiveHabit,
                            row = row,
                            config = config,
                            timerState = timerState,
                            onUpdateConfig = ::persistConfig,
                            onStartTimer = { sec -> TimerForegroundService.start(context, habitId, habit.name, sec) },
                            onPauseTimer = { TimerForegroundService.pause(context) },
                            onResumeTimer = { TimerForegroundService.resume(context) },
                            onStopTimer = { TimerForegroundService.stop(context) },
                            onStepHabit = { delta -> if (row != null) viewModel.toggleOrStep(row, delta) }
                        )
                        HabitSessionStyle.WORKOUT -> WorkoutSessionView(
                            habit = effectiveHabit,
                            config = config,
                            soundsEnabled = state.prefs.soundsEnabled,
                            soundPack = state.prefs.selectedSoundPack
                        )
                        HabitSessionStyle.STRETCH -> StretchSessionView(
                            habit = effectiveHabit,
                            config = config,
                            soundsEnabled = state.prefs.soundsEnabled,
                            soundPack = state.prefs.selectedSoundPack
                        )
                        HabitSessionStyle.MEDITATE -> MeditateSessionView(
                            habit = effectiveHabit,
                            config = config,
                            timerState = timerState,
                            reducedMotion = state.prefs.reducedMotion,
                            soundsEnabled = state.prefs.soundsEnabled,
                            soundPack = state.prefs.selectedSoundPack,
                            onStartTimer = { sec -> TimerForegroundService.start(context, habitId, habit.name, sec) },
                            onPauseTimer = { TimerForegroundService.pause(context) },
                            onResumeTimer = { TimerForegroundService.resume(context) },
                            onStopTimer = { TimerForegroundService.stop(context) }
                        )
                        HabitSessionStyle.JOURNAL -> JournalSessionView(
                            habit = effectiveHabit,
                            config = config,
                            onJournalChanged = { pendingSessionNote = it }
                        )
                        HabitSessionStyle.HYDRATE -> HydrateSessionView(
                            habit = effectiveHabit,
                            row = row,
                            onStepHabit = { delta -> if (row != null) viewModel.toggleOrStep(row, delta) }
                        )
                        HabitSessionStyle.SLEEP -> SleepSessionView(
                            habit = effectiveHabit,
                            config = config
                        )
                        HabitSessionStyle.TIDY -> TidySessionView(
                            habit = effectiveHabit,
                            config = config,
                            timerState = timerState,
                            onStartTimer = { sec -> TimerForegroundService.start(context, habitId, habit.name, sec) },
                            onPauseTimer = { TimerForegroundService.pause(context) },
                            onResumeTimer = { TimerForegroundService.resume(context) },
                            onStopTimer = { TimerForegroundService.stop(context) }
                        )
                        HabitSessionStyle.CODE -> CodeSessionView(
                            habit = effectiveHabit,
                            config = config,
                            timerState = timerState,
                            onStartTimer = { sec -> TimerForegroundService.start(context, habitId, habit.name, sec) },
                            onPauseTimer = { TimerForegroundService.pause(context) },
                            onResumeTimer = { TimerForegroundService.resume(context) },
                            onStopTimer = { TimerForegroundService.stop(context) },
                            onCommitChanged = { pendingSessionNote = it }
                        )
                    }
                }
            }
        }

        CliHairline()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            SlideToCompleteTrack(
                reducedMotion = state.prefs.reducedMotion,
                onComplete = {
                    if (isDemo) {
                        viewModel.showNotice("demo session completed")
                    } else {
                        if (pendingSessionNote.isNotBlank() && habit != null) {
                            viewModel.saveNote(habit.id, state.selectedEpochDay, pendingSessionNote.trim())
                        }
                        if (row != null) {
                            viewModel.completeHabit(row)
                        }
                    }
                    TimerForegroundService.stop(context)
                    onBack()
                }
            )
        }
    }
}
