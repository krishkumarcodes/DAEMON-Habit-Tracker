package com.showden.daemon.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.showden.daemon.DaemonApplication
import com.showden.daemon.data.UndoSnapshot
import com.showden.daemon.data.db.AchievementEntity
import com.showden.daemon.data.db.CategoryEntity
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitLogEntity
import com.showden.daemon.data.db.RoutineEntity
import com.showden.daemon.data.db.TimeOfDaySlot
import com.showden.daemon.data.db.UserStatsEntity
import com.showden.daemon.data.prefs.DaemonPreferences
import com.showden.daemon.data.prefs.RowDensity
import com.showden.daemon.data.prefs.UnitSystem
import com.showden.daemon.data.prefs.WeekStartDay
import com.showden.daemon.domain.AchievementDef
import com.showden.daemon.domain.AchievementEngine
import com.showden.daemon.domain.CommandParser
import com.showden.daemon.domain.CoreStage
import com.showden.daemon.domain.CoreState
import com.showden.daemon.domain.DateCalculator
import com.showden.daemon.domain.LevelProgress
import com.showden.daemon.domain.LibraryTemplate
import com.showden.daemon.domain.ParsedCommand
import com.showden.daemon.domain.StarterRoutineTemplate
import com.showden.daemon.domain.StatsCalculator
import com.showden.daemon.domain.StatsRange
import com.showden.daemon.domain.StatsSummary
import com.showden.daemon.domain.StreakCalculator
import com.showden.daemon.domain.StreakResult
import com.showden.daemon.domain.UnlockableItem
import com.showden.daemon.domain.XpAndLevelCalculator
import com.showden.daemon.service.SoundEffects
import com.showden.daemon.ui.theme.DaemonThemeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId

data class HabitRowUi(
    val habit: HabitEntity,
    val log: HabitLogEntity?,
    val streak: StreakResult,
    val isScheduledOnSelectedDay: Boolean,
    val isDailyQuest: Boolean,
    val recent14DaySparkline: List<Float> = emptyList()
)

data class RoutineRowUi(
    val routine: RoutineEntity,
    val habits: List<HabitRowUi>,
    val completedCount: Int
)

data class WeekDayCellUi(
    val epochDay: Long,
    val dayLetter: String,
    val dayNumber: String,
    val fillRatio: Float,
    val hasScheduled: Boolean = false,
    val isToday: Boolean,
    val isSelected: Boolean,
    val isFuture: Boolean,
    val isEditable: Boolean
)

data class DaemonUiState(
    val isLoaded: Boolean = false,
    val prefs: DaemonPreferences = DaemonPreferences(),
    val todayEpochDay: Long = DateCalculator.effectiveEpochDay(System.currentTimeMillis()),
    val selectedEpochDay: Long = DateCalculator.effectiveEpochDay(System.currentTimeMillis()),
    val weekOffset: Int = 0,
    val weekStrip: List<WeekDayCellUi> = emptyList(),
    val isSelectedDayEditable: Boolean = true,
    val isSelectedDayFuture: Boolean = false,
    val corePercent: Int = 0,
    val coreStage: CoreStage = CoreStage.SPARK,
    val coreState: CoreState = CoreState.OFFLINE,
    val levelProgress: LevelProgress = XpAndLevelCalculator.calculateLevelProgress(0),
    val totalUptimeDisplay: Int = 0,
    val shields: Int = 1,
    val dailyQuestHabit: HabitRowUi? = null,
    val dailyQuestClaimed: Boolean = false,
    val routineRows: List<RoutineRowUi> = emptyList(),
    val morningHabits: List<HabitRowUi> = emptyList(),
    val afternoonHabits: List<HabitRowUi> = emptyList(),
    val eveningHabits: List<HabitRowUi> = emptyList(),
    val anytimeHabits: List<HabitRowUi> = emptyList(),
    val allActiveHabits: List<HabitRowUi> = emptyList(),
    val pausedOrArchivedHabits: List<HabitEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val stats: UserStatsEntity = UserStatsEntity(),
    val statsSummary: StatsSummary? = null,
    val statsRange: StatsRange = StatsRange.D30,
    val customStartDay: Long? = null,
    val customEndDay: Long? = null
)

data class InAppNotice(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val undoSnapshot: UndoSnapshot? = null,
    val durationMillis: Long = 4500L
)

sealed interface UiCommandEffect {
    data class OpenFocusTimer(val habitId: Long, val minutes: Int?) : UiCommandEffect
    data object OpenStats : UiCommandEffect
    data object TriggerExport : UiCommandEffect
}

sealed interface CelebrationEvent {
    data class Trophy(val def: AchievementDef) : CelebrationEvent
    data class LevelUp(
        val newLevel: Int,
        val stage: CoreStage,
        val isNewStage: Boolean,
        val unlockedItems: List<UnlockableItem>
    ) : CelebrationEvent
}

class DaemonViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DaemonApplication
    val repo = app.repository

    private val selectedEpochDay = MutableStateFlow(
        DateCalculator.effectiveEpochDay(System.currentTimeMillis())
    )
    private val weekOffset = MutableStateFlow(0)
    private val statsRange = MutableStateFlow(StatsRange.D30)
    private val customRangeDays = MutableStateFlow<Pair<Long?, Long?>>(null to null)

    private val _undoSnapshot = MutableStateFlow<UndoSnapshot?>(null)
    val undoSnapshot: StateFlow<UndoSnapshot?> = _undoSnapshot.asStateFlow()
    private var undoTimeoutJob: Job? = null

    private val _inAppNotice = MutableStateFlow<InAppNotice?>(null)
    val inAppNotice: StateFlow<InAppNotice?> = _inAppNotice.asStateFlow()
    private var noticeTimeoutJob: Job? = null

    private val _corePulseTick = MutableStateFlow(0L)
    val corePulseTick: StateFlow<Long> = _corePulseTick.asStateFlow()

    private val _ascendedBurstTick = MutableStateFlow(0L)
    val ascendedBurstTick: StateFlow<Long> = _ascendedBurstTick.asStateFlow()

    private val _achievementBanner = MutableStateFlow<AchievementDef?>(null)
    val achievementBanner: StateFlow<AchievementDef?> = _achievementBanner.asStateFlow()

    private val celebrationQueue = ArrayDeque<CelebrationEvent>()
    private val _currentCelebration = MutableStateFlow<CelebrationEvent?>(null)
    val currentCelebration: StateFlow<CelebrationEvent?> = _currentCelebration.asStateFlow()
    private var lastObservedLevel: Int? = null
    private var suppressNextLevelCelebration: Boolean = false

    private val _commandOutput = MutableStateFlow<String?>(null)
    val commandOutput: StateFlow<String?> = _commandOutput.asStateFlow()

    private val _commandEffects = MutableSharedFlow<UiCommandEffect>(extraBufferCapacity = 4)
    val commandEffects = _commandEffects.asSharedFlow()

    private val baseDataFlow = combine(
        repo.settings.preferencesFlow,
        repo.allHabits,
        repo.allLogs,
        repo.routines,
        repo.categories
    ) { prefs, habits, logs, routines, categories ->
        BaseBundle(prefs, habits, logs, routines, categories)
    }

    private val metaDataFlow = combine(
        repo.userStats,
        repo.achievements,
        selectedEpochDay,
        weekOffset,
        statsRange,
        customRangeDays
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        MetaBundle(
            stats = arr[0] as UserStatsEntity,
            achievements = arr[1] as List<AchievementEntity>,
            selectedDay = arr[2] as Long,
            weekOffset = arr[3] as Int,
            range = arr[4] as StatsRange,
            customRange = arr[5] as Pair<Long?, Long?>
        )
    }

    val uiState: StateFlow<DaemonUiState> = combine(baseDataFlow, metaDataFlow) { base, meta ->
        val prefs = base.prefs
        val today = DateCalculator.effectiveEpochDay(
            System.currentTimeMillis(),
            ZoneId.systemDefault(),
            prefs.dayResetHour
        )
        val selDay = meta.selectedDay
        val weekStartDay = WeekStartDay.fromName(prefs.weekStart)
        val protectedDays = meta.stats.shieldProtectedDaysCsv.split(',').mapNotNull { it.toLongOrNull() }.toSet()

        val logsByHabit = base.logs.groupBy { it.habitId }
        val logsByDay = base.logs.groupBy { it.epochDay }
        val selectedDayLogs = logsByDay[selDay].orEmpty().associateBy { it.habitId }

        val activeEntities = base.habits.filter { !it.isArchived }
        val archivedOrPaused = base.habits.filter { it.isArchived || it.isPaused }

        val allActiveRows = activeEntities.map { habit ->
            val habitLogs = logsByHabit[habit.id].orEmpty()
            val streak = StreakCalculator.calculate(
                habit = habit,
                logs = habitLogs,
                todayEpochDay = today,
                vacationMode = prefs.vacationMode,
                shieldProtectedDays = protectedDays,
                weekStartDay = weekStartDay
            )
            val logMap = habitLogs.associateBy { it.epochDay }
            val sparkline = (13 downTo 0).map { offset ->
                val day = today - offset
                val l = logMap[day]
                when {
                    l?.isCompleted == true -> 1f
                    l?.isSkipped == true -> 0.5f
                    l != null && habit.targetValue > 0.0 && l.value > 0.0 ->
                        (l.value / habit.targetValue).toFloat().coerceIn(0.15f, 0.95f)
                    else -> 0f
                }
            }
            HabitRowUi(
                habit = habit,
                log = selectedDayLogs[habit.id],
                streak = streak,
                isScheduledOnSelectedDay = DateCalculator.isScheduledOn(habit, selDay),
                isDailyQuest = meta.stats.dailyQuestEpochDay == today && meta.stats.dailyQuestHabitId == habit.id,
                recent14DaySparkline = sparkline
            )
        }

        val scheduledSelectedRows = allActiveRows.filter { it.isScheduledOnSelectedDay }
        val completedSelected = scheduledSelectedRows.count { it.log?.isCompleted == true }
        val corePercent = if (scheduledSelectedRows.isEmpty()) 0 else {
            ((completedSelected * 100f) / scheduledSelectedRows.size).toInt().coerceIn(0, 100)
        }
        val levelProgress = XpAndLevelCalculator.calculateLevelProgress(meta.stats.totalXp)
        val coreStage = CoreStage.forLevel(levelProgress.level)
        val coreState = CoreState.forCompletionPercent(corePercent)
        val topUptime = allActiveRows.maxOfOrNull { it.streak.currentUptime } ?: 0

        val rowById = allActiveRows.associateBy { it.habit.id }
        val routineRows = base.routines.map { r ->
            val ids = r.habitIdsCsv.split(',').mapNotNull { it.trim().toLongOrNull() }
            val rHabits = ids.mapNotNull { rowById[it] }
            RoutineRowUi(
                routine = r,
                habits = rHabits,
                completedCount = rHabits.count { it.log?.isCompleted == true }
            )
        }

        // Week strip
        val weekAnchor = today + (meta.weekOffset * 7L)
        val weekDays = DateCalculator.weekEpochDays(weekAnchor, weekStartDay)
        val weekStrip = weekDays.map { day ->
            val d = java.time.LocalDate.ofEpochDay(day)
            val sched = activeEntities.filter { DateCalculator.isScheduledOn(it, day, includePaused = true) }
            val dLogs = logsByDay[day].orEmpty().associateBy { it.habitId }
            val done = sched.count { dLogs[it.id]?.isCompleted == true }
            val ratio = if (sched.isEmpty()) 0f else (done.toFloat() / sched.size).coerceIn(0f, 1f)
            WeekDayCellUi(
                epochDay = day,
                dayLetter = d.dayOfWeek.name.take(1),
                dayNumber = d.dayOfMonth.toString(),
                fillRatio = ratio,
                hasScheduled = sched.isNotEmpty(),
                isToday = day == today,
                isSelected = day == selDay,
                isFuture = day > today,
                isEditable = day in (today - 7)..today
            )
        }

        val statsSummary = StatsCalculator.compute(
            habits = base.habits,
            logs = base.logs,
            range = meta.range,
            customStartDay = meta.customRange.first,
            customEndDay = meta.customRange.second,
            todayEpochDay = today,
            vacationMode = prefs.vacationMode,
            shieldProtectedDays = protectedDays,
            weekStartDay = weekStartDay
        )

        val questRow = meta.stats.dailyQuestHabitId?.let { qid ->
            if (meta.stats.dailyQuestEpochDay == today && selDay == today) rowById[qid] else null
        }

        DaemonUiState(
            isLoaded = true,
            prefs = prefs,
            todayEpochDay = today,
            selectedEpochDay = selDay,
            weekOffset = meta.weekOffset,
            weekStrip = weekStrip,
            isSelectedDayEditable = selDay in (today - 7)..today,
            isSelectedDayFuture = selDay > today,
            corePercent = corePercent,
            coreStage = coreStage,
            coreState = coreState,
            levelProgress = levelProgress,
            totalUptimeDisplay = topUptime,
            shields = meta.stats.shields,
            dailyQuestHabit = questRow,
            dailyQuestClaimed = meta.stats.dailyQuestClaimed,
            routineRows = routineRows,
            morningHabits = scheduledSelectedRows.filter { it.habit.timeOfDay == TimeOfDaySlot.MORNING },
            afternoonHabits = scheduledSelectedRows.filter { it.habit.timeOfDay == TimeOfDaySlot.AFTERNOON },
            eveningHabits = scheduledSelectedRows.filter { it.habit.timeOfDay == TimeOfDaySlot.EVENING },
            anytimeHabits = scheduledSelectedRows.filter { it.habit.timeOfDay == TimeOfDaySlot.ANYTIME },
            allActiveHabits = allActiveRows,
            pausedOrArchivedHabits = archivedOrPaused,
            categories = base.categories,
            achievements = meta.achievements,
            stats = meta.stats,
            statsSummary = statsSummary,
            statsRange = meta.range,
            customStartDay = meta.customRange.first,
            customEndDay = meta.customRange.second
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DaemonUiState())

    init {
        viewModelScope.launch {
            repo.unlockedAchievements.collect { def ->
                enqueueCelebration(CelebrationEvent.Trophy(def))
                _achievementBanner.value = def
                showNotice("trophy unlocked: ${def.title.lowercase()}")
                delay(3600L)
                if (_achievementBanner.value?.id == def.id) {
                    _achievementBanner.value = null
                }
            }
        }
        viewModelScope.launch {
            uiState.collect { st ->
                if (!st.isLoaded) return@collect
                val newLv = st.levelProgress.level
                val prevLv = lastObservedLevel
                if (prevLv == null || suppressNextLevelCelebration) {
                    lastObservedLevel = newLv
                    suppressNextLevelCelebration = false
                } else if (newLv > prevLv) {
                    val prevStage = CoreStage.forLevel(prevLv)
                    val newStage = CoreStage.forLevel(newLv)
                    val unlocked = XpAndLevelCalculator.allUnlockables.filter {
                        it.requiredLevel in (prevLv + 1)..newLv
                    }
                    enqueueCelebration(
                        CelebrationEvent.LevelUp(
                            newLevel = newLv,
                            stage = newStage,
                            isNewStage = newStage != prevStage,
                            unlockedItems = unlocked
                        )
                    )
                    lastObservedLevel = newLv
                } else if (newLv < prevLv) {
                    lastObservedLevel = newLv
                }
            }
        }
    }

    private fun enqueueCelebration(event: CelebrationEvent) {
        if (_currentCelebration.value == null) {
            _currentCelebration.value = event
        } else {
            celebrationQueue.addLast(event)
        }
    }

    fun dismissCelebration() {
        _currentCelebration.value = if (celebrationQueue.isEmpty()) null else celebrationQueue.removeFirst()
    }

    fun suppressLevelCelebrationOnce() {
        suppressNextLevelCelebration = true
    }

    fun selectDay(epochDay: Long) {
        selectedEpochDay.value = epochDay
    }

    fun shiftWeek(delta: Int) {
        weekOffset.value += delta
    }

    fun jumpToDate(epochDay: Long) {
        val today = uiState.value.todayEpochDay
        selectedEpochDay.value = epochDay
        val weekStart = WeekStartDay.fromName(uiState.value.prefs.weekStart)
        val todayWeek = DateCalculator.startOfWeekEpochDay(today, weekStart)
        val targetWeek = DateCalculator.startOfWeekEpochDay(epochDay, weekStart)
        weekOffset.value = ((targetWeek - todayWeek) / 7L).toInt()
    }

    fun toggleOrStep(row: HabitRowUi, incrementDelta: Double? = null) {
        val st = uiState.value
        if (!st.isSelectedDayEditable) return
        viewModelScope.launch {
            val prevPct = st.corePercent
            val snap = repo.toggleOrStepHabit(row.habit, st.selectedEpochDay, incrementDelta)
            showUndo(snap)
            triggerCompletionFeedback(prevPct)
        }
    }

    fun completeHabit(row: HabitRowUi) {
        val st = uiState.value
        if (!st.isSelectedDayEditable) return
        viewModelScope.launch {
            val prevPct = st.corePercent
            val snap = repo.markHabitComplete(row.habit, st.selectedEpochDay)
            showUndo(snap)
            triggerCompletionFeedback(prevPct)
        }
    }

    fun skipHabit(row: HabitRowUi) {
        val st = uiState.value
        if (!st.isSelectedDayEditable) return
        viewModelScope.launch {
            val snap = repo.skipHabit(row.habit, st.selectedEpochDay)
            showUndo(snap)
        }
    }

    private fun triggerCompletionFeedback(prevPercent: Int) {
        _corePulseTick.value = System.currentTimeMillis()
        val prefs = uiState.value.prefs
        if (prefs.soundsEnabled) {
            SoundEffects.playComplete(prefs.selectedSoundPack)
        }
        viewModelScope.launch {
            delay(180L)
            if (prevPercent < 100 && uiState.value.corePercent >= 100) {
                _ascendedBurstTick.value = System.currentTimeMillis()
                if (prefs.soundsEnabled) {
                    SoundEffects.playAscended(prefs.selectedSoundPack)
                }
            }
        }
    }

    fun showNotice(text: String, undoSnapshot: UndoSnapshot? = null, durationMillis: Long = 4500L) {
        val notice = InAppNotice(
            id = System.currentTimeMillis(),
            text = text,
            undoSnapshot = undoSnapshot,
            durationMillis = durationMillis
        )
        _inAppNotice.value = notice
        noticeTimeoutJob?.cancel()
        noticeTimeoutJob = viewModelScope.launch {
            delay(durationMillis)
            if (_inAppNotice.value?.id == notice.id) {
                _inAppNotice.value = null
            }
        }
    }

    fun dismissNotice() {
        noticeTimeoutJob?.cancel()
        _inAppNotice.value = null
        undoTimeoutJob?.cancel()
        _undoSnapshot.value = null
    }

    private fun showUndo(snapshot: UndoSnapshot) {
        _undoSnapshot.value = snapshot
        undoTimeoutJob?.cancel()
        undoTimeoutJob = viewModelScope.launch {
            delay(4500L)
            _undoSnapshot.value = null
        }
        val cleanDesc = snapshot.description.lowercase()
        showNotice("✓ $cleanDesc", undoSnapshot = snapshot, durationMillis = 4500L)
    }

    fun performUndo() {
        val snap = _inAppNotice.value?.undoSnapshot ?: _undoSnapshot.value ?: return
        undoTimeoutJob?.cancel()
        noticeTimeoutJob?.cancel()
        _undoSnapshot.value = null
        _inAppNotice.value = null
        viewModelScope.launch {
            repo.undo(snap)
        }
    }

    fun dismissUndo() {
        dismissNotice()
    }

    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch { repo.saveHabit(habit) }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch { repo.deleteHabit(habitId) }
    }

    fun togglePause(habit: HabitEntity) {
        viewModelScope.launch { repo.togglePause(habit) }
    }

    fun archiveHabit(habit: HabitEntity) {
        viewModelScope.launch { repo.archiveHabit(habit) }
    }

    fun unarchiveHabit(habit: HabitEntity) {
        viewModelScope.launch { repo.saveHabit(habit.copy(isArchived = false, isPaused = false)) }
    }

    fun resetQuitHabit(habit: HabitEntity) {
        viewModelScope.launch { repo.resetQuitHabit(habit) }
    }

    fun saveNote(habitId: Long, epochDay: Long, note: String) {
        viewModelScope.launch { repo.saveLogNote(habitId, epochDay, note) }
    }

    fun moveHabitInSection(sectionRows: List<HabitRowUi>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in sectionRows.indices || toIndex !in sectionRows.indices || fromIndex == toIndex) return
        val mutable = sectionRows.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        // Reassign sortOrder across those items preserving their set of sortOrders
        val sortedOrders = sectionRows.map { it.habit.sortOrder }.sorted()
        val updated = mutable.mapIndexed { idx, row ->
            row.habit.copy(sortOrder = sortedOrders.getOrElse(idx) { idx })
        }
        viewModelScope.launch {
            updated.forEach { repo.saveHabit(it) }
        }
    }

    fun saveRoutine(routine: RoutineEntity) {
        viewModelScope.launch { repo.saveRoutine(routine) }
    }

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch { repo.deleteRoutine(routineId) }
    }

    fun installStarterRoutine(tpl: StarterRoutineTemplate) {
        viewModelScope.launch { repo.installStarterRoutine(tpl) }
    }

    fun finishRoutine(routine: RoutineEntity) {
        viewModelScope.launch {
            repo.finishRoutine(routine)
            if (uiState.value.prefs.soundsEnabled) {
                SoundEffects.playAscended(uiState.value.prefs.selectedSoundPack)
            }
        }
    }

    fun addCustomCategory(name: String) {
        viewModelScope.launch { repo.addCustomCategory(name) }
    }

    fun setStatsRange(range: StatsRange) {
        statsRange.value = range
    }

    fun setCustomStatsRange(startDay: Long, endDay: Long) {
        customRangeDays.value = startDay to endDay
        statsRange.value = StatsRange.CUSTOM
    }

    fun executeCommand(rawInput: String) {
        val parsed = CommandParser.parse(rawInput)
        val st = uiState.value
        viewModelScope.launch {
            when (parsed) {
                is ParsedCommand.AddHabit -> {
                    val h = HabitEntity(
                        name = parsed.name,
                        targetValue = parsed.target,
                        unit = parsed.unit,
                        type = parsed.type,
                        scheduleType = parsed.scheduleType,
                        startDateEpochDay = st.todayEpochDay
                    )
                    repo.saveHabit(h)
                    _commandOutput.value = "Spawned daemon '${parsed.name}' (${parsed.type.label}, ${parsed.scheduleType.label})."
                }
                is ParsedCommand.DoneHabit -> {
                    val match = st.allActiveHabits.firstOrNull {
                        it.habit.name.contains(parsed.query, ignoreCase = true)
                    }
                    if (match != null) {
                        val snap = repo.markHabitComplete(match.habit, st.todayEpochDay)
                        showUndo(snap)
                        triggerCompletionFeedback(st.corePercent)
                        _commandOutput.value = "Marked '${match.habit.name}' complete (+10 XP)."
                    } else {
                        _commandOutput.value = "No active daemon matching '${parsed.query}'."
                    }
                }
                is ParsedCommand.SkipHabit -> {
                    val match = st.allActiveHabits.firstOrNull {
                        it.habit.name.contains(parsed.query, ignoreCase = true)
                    }
                    if (match != null) {
                        val snap = repo.skipHabit(match.habit, st.todayEpochDay)
                        showUndo(snap)
                        _commandOutput.value = "Skipped '${match.habit.name}' (uptime preserved)."
                    } else {
                        _commandOutput.value = "No active daemon matching '${parsed.query}'."
                    }
                }
                is ParsedCommand.FocusHabit -> {
                    val match = CommandParser.resolveFocusMatch(parsed.query, st.allActiveHabits)
                    if (match != null) {
                        _commandOutput.value = "Launching focus timer for '${match.habit.name}'..."
                        _commandEffects.tryEmit(UiCommandEffect.OpenFocusTimer(match.habit.id, parsed.minutes))
                    } else {
                        _commandOutput.value = "No active daemon matching '${parsed.query}'."
                    }
                }
                is ParsedCommand.OpenStats -> {
                    statsRange.value = parsed.range
                    _commandOutput.value = "Switched stats range to ${parsed.range.label}."
                    _commandEffects.tryEmit(UiCommandEffect.OpenStats)
                }
                is ParsedCommand.SetTheme -> {
                    repo.settings.updateTheme(parsed.themeId)
                    _commandOutput.value = "Theme switched to ${parsed.themeId.label}."
                }
                ParsedCommand.ExportBackup -> {
                    _commandOutput.value = "Opening backup export..."
                    _commandEffects.tryEmit(UiCommandEffect.TriggerExport)
                }
                ParsedCommand.Help -> {
                    _commandOutput.value = "Commands: add \"name\" [N unit] [daily], done <name>, skip <name>, focus <name> [min], stats [week|month|year|all], theme <name>, export"
                }
                is ParsedCommand.Unknown -> {
                    _commandOutput.value = "Unknown command '${parsed.raw}'. Closest: ${parsed.suggestion}"
                }
            }
        }
    }

    fun clearCommandOutput() {
        _commandOutput.value = null
    }

    // Settings updates
    fun updateUsername(v: String) = viewModelScope.launch { repo.settings.updateUsername(v) }
    fun updateTheme(v: DaemonThemeId) = viewModelScope.launch { repo.settings.updateTheme(v) }
    fun updateCustomAccent(v: Long?) = viewModelScope.launch { repo.settings.updateCustomAccent(v) }
    fun updateBgImage(v: String?) = viewModelScope.launch { repo.settings.updateBgImage(v) }
    fun updateBgBlur(v: Float) = viewModelScope.launch { repo.settings.updateBgBlur(v) }
    fun updateBgDim(v: Float) = viewModelScope.launch { repo.settings.updateBgDim(v) }
    fun updateFontSizeStep(v: Int) = viewModelScope.launch { repo.settings.updateFontSizeStep(v) }
    fun updateRowDensity(v: RowDensity) = viewModelScope.launch { repo.settings.updateRowDensity(v) }
    fun updateSoundsEnabled(v: Boolean) = viewModelScope.launch { repo.settings.updateSoundsEnabled(v) }
    fun updateHapticsEnabled(v: Boolean) = viewModelScope.launch { repo.settings.updateHapticsEnabled(v) }
    fun updateReducedMotion(v: Boolean) = viewModelScope.launch { repo.settings.updateReducedMotion(v) }
    fun updateWeekStart(v: WeekStartDay) = viewModelScope.launch { repo.settings.updateWeekStart(v) }
    fun updateUse24Hour(v: Boolean) = viewModelScope.launch { repo.settings.updateUse24Hour(v) }
    fun updateUnitSystem(v: UnitSystem) = viewModelScope.launch { repo.settings.updateUnitSystem(v) }
    fun updateDayResetHour(v: Int) = viewModelScope.launch { repo.settings.updateDayResetHour(v) }
    fun updateVacationMode(v: Boolean) = viewModelScope.launch { repo.settings.updateVacationMode(v) }
    fun updateNotificationsEnabled(v: Boolean) = viewModelScope.launch {
        repo.settings.updateNotificationsEnabled(v)
        repo.rescheduleRemindersAndWidgets()
    }
    fun updateSelectedCoreSkin(v: String) = viewModelScope.launch { repo.settings.updateSelectedCoreSkin(v) }
    fun updateSelectedSoundPack(v: String) = viewModelScope.launch { repo.settings.updateSelectedSoundPack(v) }
    fun updateSelectedAppBadge(v: String) = viewModelScope.launch { repo.settings.updateSelectedAppBadge(v) }
    fun updateSelectedCardFrame(v: String) = viewModelScope.launch { repo.settings.updateSelectedCardFrame(v) }
    fun markV3GuideSeen() = viewModelScope.launch { repo.settings.setV3GuideSeen(true) }
    fun resetV3GuideForReplay() = viewModelScope.launch { repo.settings.setV3GuideSeen(false) }
    fun markCoreHoldHintSeen() = viewModelScope.launch { repo.settings.setCoreHoldHintSeen(true) }
    fun updateFlexHideName(v: Boolean) = viewModelScope.launch { repo.settings.updateFlexHideName(v) }
    fun updateFlexHideStats(v: Boolean) = viewModelScope.launch { repo.settings.updateFlexHideStats(v) }

    fun completeOnboarding(username: String, pickedTemplates: List<LibraryTemplate>) {
        viewModelScope.launch {
            if (username.isNotBlank()) repo.settings.updateUsername(username)
            if (pickedTemplates.isNotEmpty()) {
                repo.addStarterHabitsFromOnboarding(pickedTemplates)
            }
            repo.settings.setOnboardingCompleted(true)
            repo.settings.setV3GuideSeen(true)
        }
    }

    fun resetAllData() {
        suppressNextLevelCelebration = true
        celebrationQueue.clear()
        _currentCelebration.value = null
        viewModelScope.launch { repo.resetAllData() }
    }

    private data class BaseBundle(
        val prefs: DaemonPreferences,
        val habits: List<HabitEntity>,
        val logs: List<HabitLogEntity>,
        val routines: List<RoutineEntity>,
        val categories: List<CategoryEntity>
    )

    private data class MetaBundle(
        val stats: UserStatsEntity,
        val achievements: List<AchievementEntity>,
        val selectedDay: Long,
        val weekOffset: Int,
        val range: StatsRange,
        val customRange: Pair<Long?, Long?>
    )
}
