package com.showden.daemon.data

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.showden.daemon.data.db.AchievementEntity
import com.showden.daemon.data.db.CategoryEntity
import com.showden.daemon.data.db.DaemonDatabase
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitLogEntity
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.data.db.RoutineEntity
import com.showden.daemon.data.db.UserStatsEntity
import com.showden.daemon.data.prefs.DaemonPreferences
import com.showden.daemon.data.prefs.SettingsDataStore
import com.showden.daemon.data.prefs.WeekStartDay
import com.showden.daemon.domain.AchievementDef
import com.showden.daemon.domain.AchievementEngine
import com.showden.daemon.domain.BackupManager
import com.showden.daemon.domain.DaemonBackupPayload
import com.showden.daemon.domain.DateCalculator
import com.showden.daemon.domain.LibraryCatalog
import com.showden.daemon.domain.LibraryTemplate
import com.showden.daemon.domain.StarterRoutineTemplate
import com.showden.daemon.domain.StreakCalculator
import com.showden.daemon.domain.XpAndLevelCalculator
import com.showden.daemon.service.ReminderScheduler
import com.showden.daemon.widget.DaemonCoreWidget
import com.showden.daemon.widget.DaemonHeatmapWidget
import com.showden.daemon.widget.DaemonTodayWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.ZoneId

data class UndoSnapshot(
    val habitId: Long,
    val epochDay: Long,
    val previousLog: HabitLogEntity?,
    val previousStats: UserStatsEntity,
    val description: String
)

class DaemonRepository(
    private val context: Context,
    private val db: DaemonDatabase,
    val settings: SettingsDataStore
) {
    private val habitDao = db.habitDao()
    private val logDao = db.habitLogDao()
    private val routineDao = db.routineDao()
    private val categoryDao = db.categoryDao()
    private val statsDao = db.userStatsDao()
    private val achievementDao = db.achievementDao()

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _unlockedAchievements = MutableSharedFlow<AchievementDef>(extraBufferCapacity = 8)
    val unlockedAchievements = _unlockedAchievements.asSharedFlow()

    val activeHabits: Flow<List<HabitEntity>> = habitDao.observeActiveHabits()
    val allHabits: Flow<List<HabitEntity>> = habitDao.observeAllHabits()
    val allLogs: Flow<List<HabitLogEntity>> = logDao.observeAllLogs()
    val routines: Flow<List<RoutineEntity>> = routineDao.observeRoutines()
    val categories: Flow<List<CategoryEntity>> = categoryDao.observeCategories()
    val achievements: Flow<List<AchievementEntity>> = achievementDao.observeAchievements()
    val userStats: Flow<UserStatsEntity> = statsDao.observeStats().map { it ?: UserStatsEntity() }

    fun observeLogsBetween(startDay: Long, endDay: Long): Flow<List<HabitLogEntity>> =
        logDao.observeLogsBetween(startDay, endDay)

    fun observeHabit(habitId: Long): Flow<HabitEntity?> = habitDao.observeHabitById(habitId)

    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> = logDao.observeLogsForHabit(habitId)

    suspend fun initializeDefaults() {
        categoryDao.insertCategories(LibraryCatalog.builtInCategories)
        if (statsDao.getStatsOnce() == null) {
            statsDao.upsertStats(UserStatsEntity())
        }
        val existingAchievements = achievementDao.getAllAchievementsOnce()
        if (existingAchievements.isEmpty()) {
            achievementDao.upsertAchievements(
                AchievementEngine.catalog.map { AchievementEntity(id = it.id, progress = 0, target = it.target) }
            )
        } else if (AchievementEngine.hasLegacyIds(existingAchievements)) {
            recomputeAchievements(emitCelebrations = false)
        }
        performRolloverIfNeeded()
    }

    suspend fun currentEffectiveToday(): Long {
        val prefs = settings.preferencesFlow.first()
        return DateCalculator.effectiveEpochDay(
            instantMillis = System.currentTimeMillis(),
            zoneId = ZoneId.systemDefault(),
            dayResetHour = prefs.dayResetHour
        )
    }

    suspend fun saveHabit(habit: HabitEntity): Long {
        val toSave = if (habit.id == 0L) {
            val maxOrder = habitDao.getAllHabitsOnce().maxOfOrNull { it.sortOrder } ?: -1
            habit.copy(sortOrder = maxOrder + 1)
        } else {
            habit
        }
        val id = habitDao.insertHabit(toSave)
        rescheduleRemindersAndWidgets()
        recomputeAchievements()
        return id
    }

    suspend fun deleteHabit(habitId: Long) {
        habitDao.deleteHabitById(habitId)
        logDao.deleteLogsForHabit(habitId)
        rescheduleRemindersAndWidgets()
        recomputeAchievements()
    }

    suspend fun togglePause(habit: HabitEntity) {
        habitDao.updateHabit(habit.copy(isPaused = !habit.isPaused))
        rescheduleRemindersAndWidgets()
    }

    suspend fun archiveHabit(habit: HabitEntity) {
        habitDao.updateHabit(habit.copy(isArchived = true))
        rescheduleRemindersAndWidgets()
    }

    suspend fun reorderHabits(ordered: List<HabitEntity>) {
        val updated = ordered.mapIndexed { idx, h -> h.copy(sortOrder = idx) }
        habitDao.updateHabits(updated)
    }

    suspend fun resetQuitHabit(habit: HabitEntity) {
        val now = System.currentTimeMillis()
        habitDao.updateHabit(habit.copy(quitResetEpochMillis = now))
        val today = currentEffectiveToday()
        logDao.deleteLogForHabitOnDay(habit.id, today)
        recomputeAchievements()
        refreshWidgets()
    }

    suspend fun addCustomCategory(name: String, iconKey: String = "tag") {
        val clean = name.trim().take(24)
        if (clean.isEmpty()) return
        val maxOrder = categoryDao.getAllCategoriesOnce().maxOfOrNull { it.sortOrder } ?: 16
        categoryDao.insertCategory(
            CategoryEntity(name = clean, iconKey = iconKey, isBuiltIn = false, sortOrder = maxOrder + 1)
        )
    }

    suspend fun toggleOrStepHabit(
        habit: HabitEntity,
        epochDay: Long,
        incrementDelta: Double? = null
    ): UndoSnapshot {
        val prevStats = statsDao.getStatsOnce() ?: UserStatsEntity()
        val prevLog = logDao.getLogForHabitOnDay(habit.id, epochDay)
        val now = System.currentTimeMillis()

        val newLog = when (habit.type) {
            HabitType.CHECK, HabitType.TIMER -> {
                val nowComplete = !(prevLog?.isCompleted == true)
                val xpDelta = if (nowComplete && (prevLog?.xpAwarded ?: 0) == 0) XpAndLevelCalculator.XP_HABIT_COMPLETION else 0
                val newXp = if (nowComplete) {
                    (prevLog?.xpAwarded ?: 0).takeIf { it > 0 } ?: XpAndLevelCalculator.XP_HABIT_COMPLETION
                } else 0
                HabitLogEntity(
                    id = prevLog?.id ?: 0L,
                    habitId = habit.id,
                    epochDay = epochDay,
                    value = if (nowComplete) habit.targetValue.coerceAtLeast(1.0) else 0.0,
                    isCompleted = nowComplete,
                    isSkipped = false,
                    note = prevLog?.note ?: "",
                    completedAtMillis = if (nowComplete) now else null,
                    xpAwarded = newXp
                )
            }
            HabitType.COUNT, HabitType.AMOUNT -> {
                val step = incrementDelta ?: if (habit.type == HabitType.COUNT) 1.0 else (habit.targetValue / 4.0).coerceAtLeast(0.5)
                val currentVal = if (prevLog?.isSkipped == true) 0.0 else (prevLog?.value ?: 0.0)
                val nextVal = if (incrementDelta == null && currentVal >= habit.targetValue) {
                    0.0 // Tap after completion toggles back
                } else {
                    (currentVal + step).coerceAtLeast(0.0)
                }
                val nowComplete = nextVal >= habit.targetValue
                val newXp = if (nowComplete) {
                    (prevLog?.xpAwarded ?: 0).takeIf { it > 0 } ?: XpAndLevelCalculator.XP_HABIT_COMPLETION
                } else 0
                HabitLogEntity(
                    id = prevLog?.id ?: 0L,
                    habitId = habit.id,
                    epochDay = epochDay,
                    value = nextVal,
                    isCompleted = nowComplete,
                    isSkipped = false,
                    note = prevLog?.note ?: "",
                    completedAtMillis = if (nowComplete) now else prevLog?.completedAtMillis,
                    xpAwarded = newXp
                )
            }
            HabitType.QUIT -> {
                val nowComplete = !(prevLog?.isCompleted == true)
                val newXp = if (nowComplete) XpAndLevelCalculator.XP_HABIT_COMPLETION else 0
                HabitLogEntity(
                    id = prevLog?.id ?: 0L,
                    habitId = habit.id,
                    epochDay = epochDay,
                    value = if (nowComplete) 1.0 else 0.0,
                    isCompleted = nowComplete,
                    isSkipped = false,
                    note = prevLog?.note ?: "",
                    completedAtMillis = if (nowComplete) now else null,
                    xpAwarded = newXp
                )
            }
        }

        if (!newLog.isCompleted && !newLog.isSkipped && newLog.value <= 0.0 && newLog.note.isBlank()) {
            logDao.deleteLogForHabitOnDay(habit.id, epochDay)
        } else {
            logDao.upsertLog(newLog)
        }

        val xpDiff = newLog.xpAwarded - (prevLog?.xpAwarded ?: 0)
        applyXpAndEvaluateDay(prevStats, xpDiff, habit.id, epochDay)

        val actionLabel = if (newLog.isCompleted) "Completed ${habit.name}" else "Updated ${habit.name}"
        return UndoSnapshot(habit.id, epochDay, prevLog, prevStats, actionLabel)
    }

    suspend fun markHabitComplete(habit: HabitEntity, epochDay: Long): UndoSnapshot {
        val prevStats = statsDao.getStatsOnce() ?: UserStatsEntity()
        val prevLog = logDao.getLogForHabitOnDay(habit.id, epochDay)
        val xpAwarded = (prevLog?.xpAwarded ?: 0).takeIf { it > 0 } ?: XpAndLevelCalculator.XP_HABIT_COMPLETION
        val newLog = HabitLogEntity(
            id = prevLog?.id ?: 0L,
            habitId = habit.id,
            epochDay = epochDay,
            value = habit.targetValue.coerceAtLeast(1.0),
            isCompleted = true,
            isSkipped = false,
            note = prevLog?.note ?: "",
            completedAtMillis = System.currentTimeMillis(),
            xpAwarded = xpAwarded
        )
        logDao.upsertLog(newLog)
        val xpDiff = xpAwarded - (prevLog?.xpAwarded ?: 0)
        applyXpAndEvaluateDay(prevStats, xpDiff, habit.id, epochDay)
        return UndoSnapshot(habit.id, epochDay, prevLog, prevStats, "Completed ${habit.name}")
    }

    suspend fun skipHabit(habit: HabitEntity, epochDay: Long): UndoSnapshot {
        val prevStats = statsDao.getStatsOnce() ?: UserStatsEntity()
        val prevLog = logDao.getLogForHabitOnDay(habit.id, epochDay)
        val newLog = HabitLogEntity(
            id = prevLog?.id ?: 0L,
            habitId = habit.id,
            epochDay = epochDay,
            value = 0.0,
            isCompleted = false,
            isSkipped = true,
            note = prevLog?.note ?: "",
            completedAtMillis = null,
            xpAwarded = 0
        )
        logDao.upsertLog(newLog)
        val xpDiff = -(prevLog?.xpAwarded ?: 0)
        applyXpAndEvaluateDay(prevStats, xpDiff, habit.id, epochDay)
        return UndoSnapshot(habit.id, epochDay, prevLog, prevStats, "Skipped ${habit.name}")
    }

    suspend fun saveLogNote(habitId: Long, epochDay: Long, note: String) {
        val prev = logDao.getLogForHabitOnDay(habitId, epochDay)
        val updated = (prev ?: HabitLogEntity(habitId = habitId, epochDay = epochDay)).copy(note = note.trim())
        logDao.upsertLog(updated)
    }

    suspend fun undo(snapshot: UndoSnapshot) {
        if (snapshot.previousLog == null) {
            logDao.deleteLogForHabitOnDay(snapshot.habitId, snapshot.epochDay)
        } else {
            logDao.upsertLog(snapshot.previousLog)
        }
        statsDao.upsertStats(snapshot.previousStats)
        recomputeAchievements()
        refreshWidgets()
    }

    suspend fun finishRoutine(routine: RoutineEntity) {
        val stats = statsDao.getStatsOnce() ?: UserStatsEntity()
        val updated = stats.copy(
            totalXp = stats.totalXp + XpAndLevelCalculator.XP_ROUTINE_FINISHED,
            routinesCompletedCount = stats.routinesCompletedCount + 1
        )
        statsDao.upsertStats(updated)
        recomputeAchievements()
        refreshWidgets()
    }

    suspend fun installStarterRoutine(tpl: StarterRoutineTemplate) {
        val today = currentEffectiveToday()
        val existingHabits = habitDao.getAllHabitsOnce()
        var maxOrder = existingHabits.maxOfOrNull { it.sortOrder } ?: -1
        val templateMap = LibraryCatalog.templates.associateBy { it.id }

        val habitIds = mutableListOf<Long>()
        for (tid in tpl.templateIds) {
            val hTpl = templateMap[tid] ?: continue
            val existing = existingHabits.firstOrNull { !it.isArchived && it.name.equals(hTpl.name, ignoreCase = true) }
            val hid = if (existing != null) {
                existing.id
            } else {
                maxOrder += 1
                habitDao.insertHabit(hTpl.toHabitEntity(today, maxOrder))
            }
            habitIds.add(hid)
        }

        val routineOrder = (routineDao.getAllRoutinesOnce().maxOfOrNull { it.sortOrder } ?: -1) + 1
        routineDao.insertRoutine(
            RoutineEntity(
                name = tpl.name,
                iconKey = tpl.iconKey,
                colorHex = tpl.colorHex,
                timeOfDay = tpl.timeOfDay,
                habitIdsCsv = habitIds.joinToString(","),
                sortOrder = routineOrder
            )
        )
        rescheduleRemindersAndWidgets()
        recomputeAchievements()
    }

    suspend fun saveRoutine(routine: RoutineEntity): Long {
        val id = routineDao.insertRoutine(routine)
        refreshWidgets()
        return id
    }

    suspend fun deleteRoutine(routineId: Long) {
        routineDao.deleteRoutineById(routineId)
        refreshWidgets()
    }

    suspend fun addStarterHabitsFromOnboarding(templates: List<LibraryTemplate>) {
        val today = currentEffectiveToday()
        val entities = templates.mapIndexed { idx, tpl -> tpl.toHabitEntity(today, idx) }
        habitDao.insertHabits(entities)
        performRolloverIfNeeded()
        rescheduleRemindersAndWidgets()
        recomputeAchievements()
    }

    private suspend fun applyXpAndEvaluateDay(
        baseStats: UserStatsEntity,
        xpDiff: Int,
        habitId: Long,
        epochDay: Long
    ) {
        var newXp = (baseStats.totalXp + xpDiff).coerceAtLeast(0)
        var questClaimed = baseStats.dailyQuestClaimed

        // Daily quest bonus (+20 XP)
        if (baseStats.dailyQuestEpochDay == epochDay &&
            baseStats.dailyQuestHabitId == habitId &&
            !questClaimed
        ) {
            val log = logDao.getLogForHabitOnDay(habitId, epochDay)
            if (log?.isCompleted == true) {
                newXp += XpAndLevelCalculator.XP_DAILY_QUEST
                questClaimed = true
            }
        }

        // Check perfect day bonus (+25 XP once per epochDay)
        val activeHabits = habitDao.getActiveHabitsOnce()
        val scheduled = activeHabits.filter { DateCalculator.isScheduledOn(it, epochDay) }
        val dayLogs = logDao.getLogsForDayOnce(epochDay).associateBy { it.habitId }
        val perfectDaysSet = baseStats.perfectDayXpDaysCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        var perfectCount = baseStats.perfectDaysCount
        var shields = baseStats.shields

        val isPerfectNow = scheduled.isNotEmpty() && scheduled.all { h ->
            val l = dayLogs[h.id]
            l?.isCompleted == true || l?.isSkipped == true
        }
        val dayKey = epochDay.toString()
        if (isPerfectNow && !perfectDaysSet.contains(dayKey)) {
            perfectDaysSet.add(dayKey)
            newXp += XpAndLevelCalculator.XP_PERFECT_DAY
            perfectCount += 1
            if (perfectCount % XpAndLevelCalculator.PERFECT_DAYS_PER_SHIELD == 0 && shields < XpAndLevelCalculator.MAX_SHIELDS) {
                shields += 1
            }
        }

        val updated = baseStats.copy(
            totalXp = newXp,
            shields = shields,
            dailyQuestClaimed = questClaimed,
            perfectDaysCount = perfectCount,
            perfectDayXpDaysCsv = perfectDaysSet.joinToString(",")
        )
        statsDao.upsertStats(updated)
        recomputeAchievements()
        refreshWidgets()
    }

    /**
     * Evaluates daily rollover:
     * 1. Picks a daily quest habit if today's quest isn't assigned yet.
     * 2. Checks yesterday (and up to 3 days since last rollover) for missed scheduled daemons
     *    and automatically spends a Shield to protect uptime if vacation mode is off.
     */
    suspend fun performRolloverIfNeeded() {
        val prefs = settings.preferencesFlow.first()
        val today = currentEffectiveToday()
        val stats = statsDao.getStatsOnce() ?: UserStatsEntity()
        val habits = habitDao.getActiveHabitsOnce()

        var shields = stats.shields
        val protectedDays = stats.shieldProtectedDaysCsv.split(',').mapNotNull { it.toLongOrNull() }.toMutableSet()

        val lastRollover = stats.lastRolloverEpochDay
        if (lastRollover != null && lastRollover < today && !prefs.vacationMode) {
            val checkStart = maxOf(lastRollover, today - 3)
            for (day in checkStart until today) {
                val scheduled = habits.filter { DateCalculator.isScheduledOn(it, day) }
                if (scheduled.isEmpty()) continue
                val logs = logDao.getLogsForDayOnce(day).associateBy { it.habitId }
                val anyMissed = scheduled.any { h ->
                    val l = logs[h.id]
                    l == null || (!l.isCompleted && !l.isSkipped)
                }
                if (anyMissed && shields > 0 && !protectedDays.contains(day)) {
                    shields -= 1
                    protectedDays.add(day)
                }
            }
        }

        // Assign daily quest if needed
        var questHabitId = stats.dailyQuestHabitId
        var questDay = stats.dailyQuestEpochDay
        var questClaimed = stats.dailyQuestClaimed
        if (questDay != today) {
            val todayScheduled = habits.filter { DateCalculator.isScheduledOn(it, today) }
            questHabitId = if (todayScheduled.isNotEmpty()) {
                val idx = ((today % todayScheduled.size) + todayScheduled.size) % todayScheduled.size
                todayScheduled[idx.toInt()].id
            } else {
                null
            }
            questDay = today
            questClaimed = false
        }

        statsDao.upsertStats(
            stats.copy(
                shields = shields,
                shieldProtectedDaysCsv = protectedDays.toList().sorted().takeLast(60).joinToString(","),
                dailyQuestHabitId = questHabitId,
                dailyQuestEpochDay = questDay,
                dailyQuestClaimed = questClaimed,
                lastRolloverEpochDay = today
            )
        )
        refreshWidgets()
    }

    private suspend fun recomputeAchievements(emitCelebrations: Boolean = true) {
        val prefs = settings.preferencesFlow.first()
        val today = currentEffectiveToday()
        val habits = habitDao.getAllHabitsOnce()
        val logs = logDao.getAllLogsOnce()
        val stats = statsDao.getStatsOnce() ?: UserStatsEntity()
        val protectedDays = stats.shieldProtectedDaysCsv.split(',').mapNotNull { it.toLongOrNull() }.toSet()
        val weekStart = WeekStartDay.fromName(prefs.weekStart)

        val logsByHabit = logs.groupBy { it.habitId }
        var bestUptime = 0
        var bestQuitUptime = 0
        for (h in habits) {
            val streak = StreakCalculator.calculate(
                habit = h,
                logs = logsByHabit[h.id].orEmpty(),
                todayEpochDay = today,
                vacationMode = prefs.vacationMode,
                shieldProtectedDays = protectedDays,
                weekStartDay = weekStart
            )
            if (streak.bestUptime > bestUptime) bestUptime = streak.bestUptime
            if (h.type == HabitType.QUIT && streak.bestUptime > bestQuitUptime) {
                bestQuitUptime = streak.bestUptime
            }
        }

        val currentEntities = achievementDao.getAllAchievementsOnce()
        val hadLegacy = AchievementEngine.hasLegacyIds(currentEntities)
        val existingMap = AchievementEngine.migrateLegacyMap(currentEntities)
        val (updatedList, newlyUnlocked) = AchievementEngine.evaluate(
            habits = habits,
            logs = logs,
            stats = stats,
            existing = existingMap,
            bestHabitUptime = bestUptime,
            bestQuitUptime = bestQuitUptime
        )
        if (hadLegacy) {
            achievementDao.clearAchievements()
        }
        achievementDao.upsertAchievements(updatedList)
        if (emitCelebrations) {
            newlyUnlocked.forEach { _unlockedAchievements.tryEmit(it) }
        }
    }

    suspend fun createJsonBackup(): String {
        val prefs = settings.preferencesFlow.first()
        val stats = statsDao.getStatsOnce() ?: UserStatsEntity()
        val payload = DaemonBackupPayload(
            preferences = prefs,
            stats = stats,
            categories = categoryDao.getAllCategoriesOnce(),
            habits = habitDao.getAllHabitsOnce(),
            logs = logDao.getAllLogsOnce(),
            routines = routineDao.getAllRoutinesOnce(),
            achievements = achievementDao.getAllAchievementsOnce()
        )
        return BackupManager.encodeBackup(payload)
    }

    suspend fun restoreJsonBackup(rawJson: String): Result<Unit> {
        val decoded = BackupManager.decodeAndValidate(rawJson)
        return decoded.map { payload ->
            habitDao.clearAllHabits()
            logDao.clearAllLogs()
            routineDao.clearAllRoutines()
            categoryDao.clearCustomCategories()
            statsDao.clearStats()
            achievementDao.clearAchievements()

            categoryDao.insertCategories(LibraryCatalog.builtInCategories)
            categoryDao.insertCategories(payload.categories)
            habitDao.insertHabits(payload.habits)
            logDao.insertLogs(payload.logs)
            routineDao.insertRoutines(payload.routines)
            statsDao.upsertStats(payload.stats)
            achievementDao.upsertAchievements(payload.achievements)
            settings.restoreAll(payload.preferences)

            recomputeAchievements(emitCelebrations = false)
            rescheduleRemindersAndWidgets()
        }
    }

    suspend fun createCsvExport(): String {
        return BackupManager.exportCsv(habitDao.getAllHabitsOnce(), logDao.getAllLogsOnce())
    }

    suspend fun resetAllData() {
        logDao.clearAllLogs()
        routineDao.clearAllRoutines()
        habitDao.clearAllHabits()
        categoryDao.clearCustomCategories()
        statsDao.clearStats()
        achievementDao.clearAchievements()
        settings.resetAll()
        settings.setOnboardingCompleted(true)
        initializeDefaults()
        rescheduleRemindersAndWidgets()
    }

    fun rescheduleRemindersAndWidgets() {
        ioScope.launch {
            val prefs = settings.preferencesFlow.first()
            val habits = habitDao.getActiveHabitsOnce()
            ReminderScheduler.rescheduleAll(context, habits, prefs.notificationsEnabled)
            refreshWidgets()
        }
    }

    suspend fun refreshWidgets() {
        try {
            DaemonTodayWidget().updateAll(context)
            DaemonCoreWidget().updateAll(context)
            DaemonHeatmapWidget().updateAll(context)
        } catch (_: Throwable) {
            // Glance update can fail if no widget hosts exist in test env
        }
    }
}
