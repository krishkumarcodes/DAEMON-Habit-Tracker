package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.db.HabitEntity
import com.example.data.db.RoutineEntity
import com.example.ui.components.CliHairline
import com.example.ui.components.CliMenuRow
import com.example.ui.components.CliProgressBar
import com.example.ui.components.CommandBarSheet
import com.example.ui.components.HabitEditorSheet
import com.example.ui.components.RoutineEditorSheet
import com.example.ui.navigation.DaemonRoute
import com.example.ui.screens.HabitDetailScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RoutineRunnerScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TimerFocusScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.DaemonTheme
import com.example.ui.theme.DaemonThemeId
import com.example.ui.theme.DarkMonoPalette
import com.example.ui.theme.FontSizeStep
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DaemonAppRoot(viewModel: DaemonViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val inAppNotice by viewModel.inAppNotice.collectAsStateWithLifecycle()
    val pulseTick by viewModel.corePulseTick.collectAsStateWithLifecycle()
    val burstTick by viewModel.ascendedBurstTick.collectAsStateWithLifecycle()
    val commandOutput by viewModel.commandOutput.collectAsStateWithLifecycle()

    val themeId = DaemonThemeId.fromId(state.prefs.themeId)
    val fontStep = FontSizeStep.fromStep(state.prefs.fontSizeStep)
    var bootFinished by rememberSaveable { mutableStateOf(false) }

    DaemonTheme(
        themeId = themeId,
        fontSizeStep = fontStep
    ) {
        val palette = DaemonTheme.palette

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
        ) {
            if (state.isLoaded) {
                if (!state.prefs.onboardingCompleted) {
                    OnboardingScreen(
                        onComplete = { username, templates ->
                            viewModel.completeOnboarding(username, templates)
                        }
                    )
                } else {
                    MainDaemonShell(
                        state = state,
                        inAppNotice = inAppNotice,
                        pulseTick = pulseTick,
                        burstTick = burstTick,
                        commandOutput = commandOutput,
                        viewModel = viewModel
                    )
                }
            }

            if (!bootFinished) {
                DaemonBootOverlay(
                    isLoaded = state.isLoaded,
                    habitCount = state.allActiveHabits.size,
                    uptimeDays = state.totalUptimeDisplay,
                    reducedMotion = state.prefs.reducedMotion,
                    onBootComplete = { bootFinished = true }
                )
            }
        }
    }
}

@Composable
private fun DaemonBootOverlay(
    isLoaded: Boolean,
    habitCount: Int,
    uptimeDays: Int,
    reducedMotion: Boolean,
    onBootComplete: () -> Unit
) {
    val bootProgress = remember { Animatable(0f) }
    val wipeProgress = remember { Animatable(0f) }

    LaunchedEffect(isLoaded, reducedMotion) {
        if (isLoaded && reducedMotion) {
            onBootComplete()
            return@LaunchedEffect
        }
        if (bootProgress.value < 0.72f) {
            bootProgress.animateTo(
                targetValue = 0.72f,
                animationSpec = tween(durationMillis = 520, easing = LinearEasing)
            )
        }
        if (isLoaded) {
            bootProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = LinearEasing)
            )
            wipeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
            onBootComplete()
        }
    }

    val p = bootProgress.value
    val wipe = wipeProgress.value
    val ink = DarkMonoPalette.ink
    val dim = DarkMonoPalette.dim

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = -size.height * wipe
                alpha = 1f - wipe * 0.25f
            }
            .background(DarkMonoPalette.bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (isLoaded) onBootComplete()
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 28.dp)
            .testTag("boot_overlay")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "> daemon v2 booting",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ink
            )
            if (p >= 0.28f || isLoaded) {
                val mountText = if (isLoaded) "> mounting habits ($habitCount) ... ok" else "> mounting habits ..."
                Text(
                    text = mountText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = dim
                )
            }
            if (isLoaded && p >= 0.56f) {
                Text(
                    text = "> restoring uptime ... ${uptimeDays}d",
                    style = MaterialTheme.typography.bodyMedium,
                    color = dim
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            CliProgressBar(
                progress = p,
                segments = 10,
                showPercent = true
            )
            if (isLoaded) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "tap anywhere to skip",
                    style = MaterialTheme.typography.bodySmall,
                    color = dim
                )
            }
        }
    }
}

@Composable
private fun MainDaemonShell(
    state: DaemonUiState,
    inAppNotice: InAppNotice?,
    pulseTick: Long,
    burstTick: Long,
    commandOutput: String?,
    viewModel: DaemonViewModel
) {
    val palette = DaemonTheme.palette
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val isTopLevel = currentDest == null ||
        currentDest.hasRoute<DaemonRoute.Today>() ||
        currentDest.hasRoute<DaemonRoute.Stats>() ||
        currentDest.hasRoute<DaemonRoute.Library>() ||
        currentDest.hasRoute<DaemonRoute.Profile>()

    var showCommandBar by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showHabitEditor by remember { mutableStateOf(false) }
    var editingRoutine by remember { mutableStateOf<RoutineEntity?>(null) }
    var showRoutineEditor by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var triggerExportSignal by remember { mutableLongStateOf(0L) }

    val slideDuration = if (state.prefs.reducedMotion) 0 else 180

    LaunchedEffect(Unit) {
        viewModel.commandEffects.collect { effect ->
            when (effect) {
                is UiCommandEffect.OpenFocusTimer -> {
                    showCommandBar = false
                    navController.navigate(DaemonRoute.TimerFocus(effect.habitId, effect.minutes ?: -1))
                }
                UiCommandEffect.OpenStats -> {
                    showCommandBar = false
                    navController.navigate(DaemonRoute.Stats) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
                UiCommandEffect.TriggerExport -> {
                    showCommandBar = false
                    navController.navigate(DaemonRoute.Profile) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                    triggerExportSignal = System.currentTimeMillis()
                }
            }
        }
    }

    if (showCreateSheet) {
        BackHandler { showCreateSheet = false }
    }

    Scaffold(
        containerColor = palette.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isTopLevel) {
                DaemonBottomBar(
                    isToday = currentDest?.hasRoute<DaemonRoute.Today>() != false,
                    isStats = currentDest?.hasRoute<DaemonRoute.Stats>() == true,
                    isLibrary = currentDest?.hasRoute<DaemonRoute.Library>() == true,
                    isProfile = currentDest?.hasRoute<DaemonRoute.Profile>() == true,
                    isCreateOpen = showCreateSheet,
                    onSelectTab = { route ->
                        showCreateSheet = false
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onToggleCreate = { showCreateSheet = !showCreateSheet }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (isTopLevel) Modifier.statusBarsPadding() else Modifier)
        ) {
            NavHost(
                navController = navController,
                startDestination = DaemonRoute.Today,
                enterTransition = {
                    slideInHorizontally(tween(slideDuration)) { it / 6 } +
                        fadeIn(tween(slideDuration))
                },
                exitTransition = {
                    slideOutHorizontally(tween(slideDuration)) { -it / 6 } +
                        fadeOut(tween(slideDuration))
                },
                popEnterTransition = {
                    slideInHorizontally(tween(slideDuration)) { -it / 6 } +
                        fadeIn(tween(slideDuration))
                },
                popExitTransition = {
                    slideOutHorizontally(tween(slideDuration)) { it / 6 } +
                        fadeOut(tween(slideDuration))
                }
            ) {
                composable<DaemonRoute.Today> {
                    TodayScreen(
                        state = state,
                        pulseTick = pulseTick,
                        ascendedBurstTick = burstTick,
                        onOpenCommandBar = {
                            viewModel.clearCommandOutput()
                            showCommandBar = true
                        },
                        onSelectDay = { viewModel.selectDay(it) },
                        onShiftWeek = { viewModel.shiftWeek(it) },
                        onJumpToDate = { viewModel.jumpToDate(it) },
                        onTapHabit = { viewModel.toggleOrStep(it) },
                        onSwipeComplete = { viewModel.completeHabit(it) },
                        onSwipeSkip = { viewModel.skipHabit(it) },
                        onOpenTimer = { hid -> navController.navigate(DaemonRoute.TimerFocus(hid)) },
                        onEditHabit = { h ->
                            editingHabit = h
                            showHabitEditor = true
                        },
                        onTogglePause = { viewModel.togglePause(it) },
                        onArchiveHabit = { viewModel.archiveHabit(it) },
                        onDeleteHabit = { viewModel.deleteHabit(it) },
                        onResetQuitHabit = { viewModel.resetQuitHabit(it) },
                        onSaveNote = { hid, day, note -> viewModel.saveNote(hid, day, note) },
                        onOpenHabitDetail = { hid -> navController.navigate(DaemonRoute.HabitDetail(hid)) },
                        onMoveHabitInSection = { rows, from, to -> viewModel.moveHabitInSection(rows, from, to) },
                        onRunRoutine = { rid -> navController.navigate(DaemonRoute.RoutineRunner(rid)) },
                        onEditRoutine = { r ->
                            editingRoutine = r
                            showRoutineEditor = true
                        },
                        onOpenNewHabit = {
                            editingHabit = null
                            showHabitEditor = true
                        },
                        onBrowseLibrary = {
                            navController.navigate(DaemonRoute.Library) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable<DaemonRoute.Stats> {
                    StatsScreen(
                        state = state,
                        onSelectRange = { viewModel.setStatsRange(it) },
                        onSetCustomRange = { s, e -> viewModel.setCustomStatsRange(s, e) },
                        onOpenHabitDetail = { hid -> navController.navigate(DaemonRoute.HabitDetail(hid)) }
                    )
                }
                composable<DaemonRoute.Library> {
                    LibraryScreen(
                        state = state,
                        onAddPrefilledHabit = { prefilled ->
                            editingHabit = prefilled
                            showHabitEditor = true
                        },
                        onInstallRoutine = { viewModel.installStarterRoutine(it) },
                        onCreateCategory = { viewModel.addCustomCategory(it) }
                    )
                }
                composable<DaemonRoute.Profile> {
                    ProfileScreen(
                        state = state,
                        viewModel = viewModel,
                        triggerExportSignal = triggerExportSignal
                    )
                }
                composable<DaemonRoute.HabitDetail> { entry ->
                    val args = entry.toRoute<DaemonRoute.HabitDetail>()
                    HabitDetailScreen(
                        habitId = args.habitId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<DaemonRoute.TimerFocus> { entry ->
                    val args = entry.toRoute<DaemonRoute.TimerFocus>()
                    TimerFocusScreen(
                        habitId = args.habitId,
                        overrideMinutes = args.overrideMinutes,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<DaemonRoute.RoutineRunner> { entry ->
                    val args = entry.toRoute<DaemonRoute.RoutineRunner>()
                    RoutineRunnerScreen(
                        routineId = args.routineId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Anchored two-row create sheet directly above the bottom bar
            AnimatedVisibility(
                visible = showCreateSheet && isTopLevel,
                enter = fadeIn(tween(slideDuration)),
                exit = fadeOut(tween(slideDuration))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.bg.copy(alpha = 0.72f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showCreateSheet = false },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.bg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {}
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(palette.ink)
                        )
                        CliMenuRow(
                            label = "new habit",
                            detail = "check, count, timer, or quit daemon",
                            trailing = "+",
                            onClick = {
                                showCreateSheet = false
                                editingHabit = null
                                showHabitEditor = true
                            },
                            testTag = "create_new_habit"
                        )
                        CliMenuRow(
                            label = "new routine",
                            detail = "chain habits into one sequence",
                            trailing = "+",
                            onClick = {
                                showCreateSheet = false
                                editingRoutine = null
                                showRoutineEditor = true
                            },
                            testTag = "create_new_routine"
                        )
                    }
                }
            }

            // Unified 40dp inverted in-app notification strip directly above the bottom bar
            AnimatedVisibility(
                visible = inAppNotice != null && !showCreateSheet,
                enter = slideInVertically(tween(if (state.prefs.reducedMotion) 0 else 150)) { it } +
                    fadeIn(tween(if (state.prefs.reducedMotion) 0 else 150)),
                exit = slideOutVertically(tween(if (state.prefs.reducedMotion) 0 else 150)) { it } +
                    fadeOut(tween(if (state.prefs.reducedMotion) 0 else 150)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                inAppNotice?.let { notice ->
                    InAppNoticeStrip(
                        notice = notice,
                        reducedMotion = state.prefs.reducedMotion,
                        onUndo = { viewModel.performUndo() },
                        onDismiss = { viewModel.dismissNotice() }
                    )
                }
            }
        }
    }

    if (showCommandBar) {
        CommandBarSheet(
            outputMessage = commandOutput,
            onExecute = { viewModel.executeCommand(it) },
            onDismiss = { showCommandBar = false }
        )
    }

    if (showHabitEditor) {
        HabitEditorSheet(
            initialHabit = editingHabit,
            todayEpochDay = state.todayEpochDay,
            categories = state.categories,
            onSave = { saved ->
                viewModel.saveHabit(saved)
                showHabitEditor = false
            },
            onDelete = { id ->
                viewModel.deleteHabit(id)
                showHabitEditor = false
            },
            onCreateCategory = { viewModel.addCustomCategory(it) },
            onDismiss = { showHabitEditor = false }
        )
    }

    if (showRoutineEditor) {
        RoutineEditorSheet(
            initialRoutine = editingRoutine,
            availableHabits = state.allActiveHabits.map { it.habit },
            onSave = { r ->
                viewModel.saveRoutine(r)
                showRoutineEditor = false
            },
            onDelete = { id ->
                viewModel.deleteRoutine(id)
                showRoutineEditor = false
            },
            onDismiss = { showRoutineEditor = false }
        )
    }
}

@Composable
private fun InAppNoticeStrip(
    notice: InAppNotice,
    reducedMotion: Boolean,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = DaemonTheme.palette
    var dragOffsetX by remember(notice.id) { mutableFloatStateOf(0f) }
    val countdown = remember(notice.id) { Animatable(1f) }

    LaunchedEffect(notice.id) {
        if (reducedMotion) {
            countdown.snapTo(1f)
        } else {
            countdown.snapTo(1f)
            countdown.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = notice.durationMillis.toInt(), easing = LinearEasing)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(dragOffsetX.roundToInt(), 0) }
            .background(palette.ink)
            .pointerInput(notice.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (abs(dragOffsetX) > 120f) onDismiss()
                        else dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f },
                    onHorizontalDrag = { _, delta -> dragOffsetX += delta }
                )
            }
            .testTag("in_app_notice_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = notice.text,
                style = MaterialTheme.typography.bodySmall,
                color = palette.bg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (notice.undoSnapshot != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .fillMaxHeight()
                        .clickable(role = Role.Button, onClick = onUndo)
                        .padding(horizontal = 8.dp)
                        .testTag("notice_undo_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "[undo]",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.bg,
                        maxLines = 1
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(palette.ink)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(countdown.value.coerceIn(0f, 1f))
                    .height(2.dp)
                    .background(palette.bg)
            )
        }
    }
}

@Composable
private fun DaemonBottomBar(
    isToday: Boolean,
    isStats: Boolean,
    isLibrary: Boolean,
    isProfile: Boolean,
    isCreateOpen: Boolean,
    onSelectTab: (DaemonRoute) -> Unit,
    onToggleCreate: () -> Unit
) {
    val palette = DaemonTheme.palette

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.bg)
            .navigationBarsPadding()
    ) {
        CliHairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            NavTabText("today", isToday && !isCreateOpen, "nav_today", Modifier.weight(1f)) {
                onSelectTab(DaemonRoute.Today)
            }
            NavTabText("stats", isStats && !isCreateOpen, "nav_stats", Modifier.weight(1f)) {
                onSelectTab(DaemonRoute.Stats)
            }

            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(role = Role.Button, onClick = onToggleCreate)
                    .semantics { contentDescription = "Create new habit or routine" }
                    .testTag("add_fab"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(if (isCreateOpen) palette.ink else palette.bg, RoundedCornerShape(2.dp))
                        .border(1.dp, palette.ink, RoundedCornerShape(2.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isCreateOpen) palette.bg else palette.ink,
                        maxLines = 1
                    )
                }
            }

            NavTabText("lib", isLibrary && !isCreateOpen, "nav_library", Modifier.weight(1f)) {
                onSelectTab(DaemonRoute.Library)
            }
            NavTabText("me", isProfile && !isCreateOpen, "nav_profile", Modifier.weight(1f)) {
                onSelectTab(DaemonRoute.Profile)
            }
        }
    }
}

@Composable
private fun NavTabText(
    label: String,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = DaemonTheme.palette
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 2.dp, vertical = 6.dp)
            .background(if (selected) palette.ink else Color.Transparent, RoundedCornerShape(2.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) palette.bg else palette.dim,
            maxLines = 1
        )
    }
}
