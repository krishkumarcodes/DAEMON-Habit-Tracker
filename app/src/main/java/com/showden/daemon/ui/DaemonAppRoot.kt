package com.showden.daemon.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import com.showden.daemon.BuildConfig
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.RoutineEntity
import com.showden.daemon.ui.components.CelebrationOverlay
import com.showden.daemon.ui.components.CliHairline
import com.showden.daemon.ui.components.CliMenuRow
import com.showden.daemon.ui.components.CliProgressBar
import com.showden.daemon.ui.components.CommandBarSheet
import com.showden.daemon.ui.components.HabitEditorSheet
import com.showden.daemon.ui.components.RoutineEditorSheet
import com.showden.daemon.ui.components.SpotlightGuideOverlay
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.navigation.DaemonRoute
import com.showden.daemon.ui.screens.FlexCardOverlay
import com.showden.daemon.ui.screens.HabitDetailScreen
import com.showden.daemon.ui.screens.LibraryScreen
import com.showden.daemon.ui.screens.OnboardingScreen
import com.showden.daemon.ui.screens.ProfileScreen
import com.showden.daemon.ui.screens.RoutineRunnerScreen
import com.showden.daemon.ui.screens.StatsScreen
import com.showden.daemon.ui.screens.TimerFocusScreen
import com.showden.daemon.ui.screens.TodayScreen
import com.showden.daemon.ui.theme.DaemonTheme
import com.showden.daemon.ui.theme.DaemonThemeId
import com.showden.daemon.ui.theme.DarkMonoPalette
import com.showden.daemon.ui.theme.FontSizeStep
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DaemonAppRoot(viewModel: DaemonViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val inAppNotice by viewModel.inAppNotice.collectAsStateWithLifecycle()
    val pulseTick by viewModel.corePulseTick.collectAsStateWithLifecycle()
    val burstTick by viewModel.ascendedBurstTick.collectAsStateWithLifecycle()
    val commandOutput by viewModel.commandOutput.collectAsStateWithLifecycle()
    val currentCelebration by viewModel.currentCelebration.collectAsStateWithLifecycle()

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

            if (state.isLoaded && state.prefs.onboardingCompleted && !state.prefs.v3GuideSeen && bootFinished) {
                SpotlightGuideOverlay(
                    onFinish = { viewModel.markV3GuideSeen() }
                )
            }

            currentCelebration?.let { event ->
                CelebrationOverlay(
                    event = event,
                    username = state.prefs.username,
                    skinId = state.prefs.selectedCoreSkin,
                    soundPack = state.prefs.selectedSoundPack,
                    soundsEnabled = state.prefs.soundsEnabled,
                    hapticsEnabled = state.prefs.hapticsEnabled,
                    reducedMotion = state.prefs.reducedMotion,
                    onDismiss = { viewModel.dismissCelebration() }
                )
            }

            if (!bootFinished) {
                DaemonBootOverlay(
                    isLoaded = state.isLoaded,
                    habitCount = state.allActiveHabits.size,
                    uptimeDays = state.totalUptimeDisplay,
                    coreLevel = state.levelProgress.level,
                    coreStageLabel = state.coreStage.label.lowercase(java.util.Locale.ROOT),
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
    coreLevel: Int,
    coreStageLabel: String,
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
                text = "> daemon v${BuildConfig.VERSION_NAME} booting",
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
                if (coreLevel >= 5) {
                    Text(
                        text = if (coreLevel >= 50) {
                            "> phoenix wings ignited ... $coreStageLabel core (lv $coreLevel)"
                        } else {
                            "> core online ... $coreStageLabel orb (lv $coreLevel)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = dim
                    )
                }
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
    var showFlexCard by remember { mutableStateOf(false) }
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
                    reducedMotion = state.prefs.reducedMotion,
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
                        observeHabitLogs = { hid -> viewModel.repo.observeLogsForHabit(hid) },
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
                        },
                        onOpenFlexCard = { showFlexCard = true },
                        onMarkCoreHoldHintSeen = { viewModel.markCoreHoldHintSeen() }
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
                        triggerExportSignal = triggerExportSignal,
                        onOpenFlexCard = { showFlexCard = true },
                        onNavigateToToday = {
                            navController.navigate(DaemonRoute.Today) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onLaunchDemoSession = { style ->
                            navController.navigate(
                                DaemonRoute.TimerFocus(
                                    habitId = -99L,
                                    overrideMinutes = -1,
                                    demoStyle = style.name
                                )
                            )
                        }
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
                        onBack = { navController.popBackStack() },
                        demoStyle = args.demoStyle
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

            // Floating two square buttons above + with 160ms spring and dimmed background
            AnimatedVisibility(
                visible = showCreateSheet && isTopLevel,
                enter = fadeIn(tween(if (state.prefs.reducedMotion) 0 else 160)),
                exit = fadeOut(tween(if (state.prefs.reducedMotion) 0 else 140))
            ) {
                val springSpec = if (state.prefs.reducedMotion) tween<IntOffset>(0) else spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMedium
                )
                val floatScaleSpec = if (state.prefs.reducedMotion) tween<Float>(0) else tween(160)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.bg.copy(alpha = 0.78f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showCreateSheet = false },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    AnimatedVisibility(
                        visible = showCreateSheet && isTopLevel,
                        enter = slideInVertically(springSpec) { it / 2 } + scaleIn(floatScaleSpec, initialScale = 0.84f),
                        exit = slideOutVertically(tween(if (state.prefs.reducedMotion) 0 else 120)) { it / 2 } + scaleOut(tween(if (state.prefs.reducedMotion) 0 else 120), targetScale = 0.84f)
                    ) {
                        Row(
                            modifier = Modifier.padding(bottom = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FloatingCreateSquareButton(
                                iconKey = "circle_check",
                                label = "habit",
                                tag = "create_new_habit",
                                onClick = {
                                    showCreateSheet = false
                                    editingHabit = null
                                    showHabitEditor = true
                                }
                            )
                            FloatingCreateSquareButton(
                                iconKey = "layers",
                                label = "routine",
                                tag = "create_new_routine",
                                onClick = {
                                    showCreateSheet = false
                                    editingRoutine = null
                                    showRoutineEditor = true
                                }
                            )
                        }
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
            state = state,
            outputMessage = commandOutput,
            onExecute = { viewModel.executeCommand(it) },
            onCompleteHabit = { viewModel.completeHabit(it) },
            onSkipHabit = { viewModel.skipHabit(it) },
            onStartTimer = { hid, mins ->
                navController.navigate(DaemonRoute.TimerFocus(hid, mins ?: -1))
            },
            onOpenNewHabit = {
                editingHabit = null
                showHabitEditor = true
            },
            onOpenStats = {
                navController.navigate(DaemonRoute.Stats) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            onSelectTheme = { viewModel.updateTheme(it) },
            onExportBackup = {
                navController.navigate(DaemonRoute.Profile) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
                triggerExportSignal = System.currentTimeMillis()
            },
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

    if (showFlexCard) {
        FlexCardOverlay(
            state = state,
            onSelectFrame = { viewModel.updateSelectedCardFrame(it) },
            onToggleHideName = { viewModel.updateFlexHideName(it) },
            onToggleHideStats = { viewModel.updateFlexHideStats(it) },
            onShowNotice = { viewModel.showNotice(it) },
            onDismiss = { showFlexCard = false }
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
private fun FloatingCreateSquareButton(
    iconKey: String,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    val palette = DaemonTheme.palette
    Column(
        modifier = Modifier
            .size(88.dp)
            .background(palette.surface, RoundedCornerShape(4.dp))
            .border(1.dp, palette.ink.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DaemonIcon(
            iconKey = iconKey,
            tint = palette.ink,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = palette.ink,
            maxLines = 1
        )
    }
}

@Composable
private fun DaemonBottomBar(
    isToday: Boolean,
    isStats: Boolean,
    isLibrary: Boolean,
    isProfile: Boolean,
    isCreateOpen: Boolean,
    reducedMotion: Boolean,
    onSelectTab: (DaemonRoute) -> Unit,
    onToggleCreate: () -> Unit
) {
    val palette = DaemonTheme.palette
    val plusRotation by animateFloatAsState(
        targetValue = if (isCreateOpen) 45f else 0f,
        animationSpec = if (reducedMotion) tween(0) else tween(160, easing = FastOutSlowInEasing),
        label = "plus_rotate"
    )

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
                    .semantics { contentDescription = if (isCreateOpen) "Close create menu" else "Create new habit or routine" }
                    .testTag("add_fab"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(if (isCreateOpen) palette.ink else palette.surface, RoundedCornerShape(4.dp))
                        .border(1.dp, if (isCreateOpen) palette.ink else palette.hairline, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    DaemonIcon(
                        iconKey = "plus",
                        tint = if (isCreateOpen) palette.bg else palette.ink,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = plusRotation }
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
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) palette.ink else palette.dim,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .width(if (selected) 14.dp else 0.dp)
                    .height(2.dp)
                    .background(if (selected) palette.ink else Color.Transparent)
            )
        }
    }
}
