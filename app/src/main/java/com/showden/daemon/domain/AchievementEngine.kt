package com.showden.daemon.domain

import com.showden.daemon.data.db.AchievementEntity
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitLogEntity
import com.showden.daemon.data.db.HabitSessionStyle
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.data.db.UserStatsEntity

enum class AchievementFamily(
    val id: String,
    val label: String,
    val iconKey: String
) {
    RUNS("runs", "runs", "terminal"),
    STREAK("streak", "streak", "flame"),
    PERFECT_DAYS("perfect_days", "perfect days", "sun"),
    ROUTINES("routines", "routines", "layers"),
    FOCUS_TIME("focus_time", "focus time", "timer"),
    VARIETY("variety", "variety", "compass")
}

data class AchievementDef(
    val id: String,
    val family: AchievementFamily,
    val tier: Int,
    val title: String,
    val description: String,
    val iconKey: String,
    val target: Int,
    val flavorMessage: String
) {
    val category: String get() = family.id
}

object AchievementEngine {

    val catalog: List<AchievementDef> = listOf(
        // 1. Runs (total completions)
        AchievementDef(
            id = "runs_1", family = AchievementFamily.RUNS, tier = 1,
            title = "first boot", description = "complete your first daemon.",
            iconKey = "power", target = 1,
            flavorMessage = "> process #1 exited cleanly."
        ),
        AchievementDef(
            id = "runs_2", family = AchievementFamily.RUNS, tier = 2,
            title = "deca-cycle", description = "log 10 total completions.",
            iconKey = "circle_check", target = 10,
            flavorMessage = "> 10 cycles committed to memory."
        ),
        AchievementDef(
            id = "runs_3", family = AchievementFamily.RUNS, tier = 3,
            title = "century run", description = "log 100 total completions.",
            iconKey = "cpu", target = 100,
            flavorMessage = "> 100 runs verified. core steady."
        ),
        AchievementDef(
            id = "runs_4", family = AchievementFamily.RUNS, tier = 4,
            title = "kernel veteran", description = "log 500 total completions.",
            iconKey = "server", target = 500,
            flavorMessage = "> 500 executions. daemon unstoppable."
        ),

        // 2. Streak (best habit uptime)
        AchievementDef(
            id = "streak_1", family = AchievementFamily.STREAK, tier = 1,
            title = "warming up", description = "reach a 3-day uptime on any daemon.",
            iconKey = "flame", target = 3,
            flavorMessage = "> 3-day uptime locked. signal clean."
        ),
        AchievementDef(
            id = "streak_2", family = AchievementFamily.STREAK, tier = 2,
            title = "one full week", description = "reach a 7-day uptime.",
            iconKey = "activity", target = 7,
            flavorMessage = "> achievement compiled. 7 days, zero crashes."
        ),
        AchievementDef(
            id = "streak_3", family = AchievementFamily.STREAK, tier = 3,
            title = "monthly daemon", description = "reach a 30-day uptime.",
            iconKey = "shield", target = 30,
            flavorMessage = "> 30 days continuous uptime."
        ),
        AchievementDef(
            id = "streak_4", family = AchievementFamily.STREAK, tier = 4,
            title = "centurion", description = "reach a 100-day uptime.",
            iconKey = "trophy", target = 100,
            flavorMessage = "> 100 days unbroken. kernel legend."
        ),

        // 3. Perfect days
        AchievementDef(
            id = "perfect_1", family = AchievementFamily.PERFECT_DAYS, tier = 1,
            title = "clean cycle", description = "achieve 1 ascended 100% day.",
            iconKey = "sun", target = 1,
            flavorMessage = "> 100% day cleared. zero pending."
        ),
        AchievementDef(
            id = "perfect_2", family = AchievementFamily.PERFECT_DAYS, tier = 2,
            title = "fivefold", description = "achieve 5 ascended days.",
            iconKey = "star", target = 5,
            flavorMessage = "> 5 ascended cycles archived."
        ),
        AchievementDef(
            id = "perfect_3", family = AchievementFamily.PERFECT_DAYS, tier = 3,
            title = "reactor prime", description = "achieve 14 ascended days.",
            iconKey = "sparkles", target = 14,
            flavorMessage = "> 14 perfect days. core humming."
        ),
        AchievementDef(
            id = "perfect_4", family = AchievementFamily.PERFECT_DAYS, tier = 4,
            title = "ascension month", description = "achieve 30 ascended days.",
            iconKey = "gem", target = 30,
            flavorMessage = "> 30 ascended days. peak discipline."
        ),

        // 4. Routines
        AchievementDef(
            id = "routines_1", family = AchievementFamily.ROUTINES, tier = 1,
            title = "pipeline boot", description = "finish your first routine run.",
            iconKey = "circle_play", target = 1,
            flavorMessage = "> pipeline #1 executed end-to-end."
        ),
        AchievementDef(
            id = "routines_2", family = AchievementFamily.ROUTINES, tier = 2,
            title = "batch runner", description = "finish 5 routine runs.",
            iconKey = "repeat", target = 5,
            flavorMessage = "> 5 routines chained without fail."
        ),
        AchievementDef(
            id = "routines_3", family = AchievementFamily.ROUTINES, tier = 3,
            title = "flow operator", description = "finish 15 routine runs.",
            iconKey = "workflow", target = 15,
            flavorMessage = "> 15 routines automated."
        ),
        AchievementDef(
            id = "routines_4", family = AchievementFamily.ROUTINES, tier = 4,
            title = "automation pro", description = "finish 30 routine runs.",
            iconKey = "layers", target = 30,
            flavorMessage = "> 30 pipelines mastered."
        ),

        // 5. Focus time (timer & session completions)
        AchievementDef(
            id = "focus_1", family = AchievementFamily.FOCUS_TIME, tier = 1,
            title = "deep focus", description = "complete 1 focus or session run.",
            iconKey = "timer", target = 1,
            flavorMessage = "> session lock engaged. +1 focus."
        ),
        AchievementDef(
            id = "focus_2", family = AchievementFamily.FOCUS_TIME, tier = 2,
            title = "steady clock", description = "complete 10 focus or session runs.",
            iconKey = "clock", target = 10,
            flavorMessage = "> 10 sessions locked in."
        ),
        AchievementDef(
            id = "focus_3", family = AchievementFamily.FOCUS_TIME, tier = 3,
            title = "monk mode", description = "complete 25 focus or session runs.",
            iconKey = "brain", target = 25,
            flavorMessage = "> 25 deep sessions compiled."
        ),
        AchievementDef(
            id = "focus_4", family = AchievementFamily.FOCUS_TIME, tier = 4,
            title = "chronos core", description = "complete 60 focus or session runs.",
            iconKey = "hourglass", target = 60,
            flavorMessage = "> 60 focus sessions. time mastered."
        ),

        // 6. Variety (distinct completed daemons)
        AchievementDef(
            id = "variety_1", family = AchievementFamily.VARIETY, tier = 1,
            title = "multi-thread", description = "complete 3 distinct daemons.",
            iconKey = "compass", target = 3,
            flavorMessage = "> 3 threads running in parallel."
        ),
        AchievementDef(
            id = "variety_2", family = AchievementFamily.VARIETY, tier = 2,
            title = "process architect", description = "complete 5 distinct daemons.",
            iconKey = "grid", target = 5,
            flavorMessage = "> 5 daemon processes active."
        ),
        AchievementDef(
            id = "variety_3", family = AchievementFamily.VARIETY, tier = 3,
            title = "polymath stack", description = "complete 8 distinct daemons.",
            iconKey = "network", target = 8,
            flavorMessage = "> 8 routines across your stack."
        ),
        AchievementDef(
            id = "variety_4", family = AchievementFamily.VARIETY, tier = 4,
            title = "full kernel", description = "complete 12 distinct daemons.",
            iconKey = "atom", target = 12,
            flavorMessage = "> 12 unique daemons in harmony."
        )
    )

    private val catalogById: Map<String, AchievementDef> = catalog.associateBy { it.id }

    private val legacyIdMapping: Map<String, String> = mapOf(
        "first_boot" to "runs_1",
        "ten_ticks" to "runs_2",
        "fifty_ticks" to "runs_3",
        "century_run" to "runs_3",
        "five_hundred" to "runs_4",
        "thousand_ops" to "runs_4",
        "early_bird" to "runs_2",
        "night_owl" to "runs_2",
        "uptime_3" to "streak_1",
        "uptime_7" to "streak_2",
        "uptime_14" to "streak_2",
        "quit_7" to "streak_2",
        "uptime_30" to "streak_3",
        "uptime_60" to "streak_3",
        "uptime_100" to "streak_4",
        "perfect_1" to "perfect_1",
        "perfect_5" to "perfect_2",
        "perfect_14" to "perfect_3",
        "perfect_30" to "perfect_4",
        "perfect_60" to "perfect_4",
        "routine_1" to "routines_1",
        "routine_10" to "routines_2",
        "routine_25" to "routines_3",
        "timer_user" to "focus_1",
        "habit_architect" to "variety_2"
    )

    fun byFamily(family: AchievementFamily): List<AchievementDef> =
        catalog.filter { it.family == family }.sortedBy { it.tier }

    fun hasLegacyIds(entities: List<AchievementEntity>): Boolean =
        entities.any { !catalogById.containsKey(it.id) }

    /**
     * Maps any pre-v3 achievement IDs into the 24-trophy 6x4 schema while preserving
     * unlocked timestamps and already-earned tier progress. Core stage IDs are discarded.
     */
    fun migrateLegacyMap(existing: List<AchievementEntity>): Map<String, AchievementEntity> {
        val result = mutableMapOf<String, AchievementEntity>()
        // 1. Copy over any already-migrated IDs
        for (item in existing) {
            val def = catalogById[item.id] ?: continue
            result[def.id] = item.copy(
                target = def.target,
                progress = if (item.unlockedAtMillis != null) def.target else item.progress.coerceIn(0, def.target)
            )
        }
        // 2. Map legacy unlocked IDs into the new tier IDs
        for (item in existing) {
            val mappedId = legacyIdMapping[item.id] ?: continue
            val def = catalogById[mappedId] ?: continue
            val current = result[mappedId]
            if (item.unlockedAtMillis != null) {
                val earlier = listOfNotNull(current?.unlockedAtMillis, item.unlockedAtMillis).minOrNull()
                result[mappedId] = AchievementEntity(
                    id = mappedId,
                    progress = def.target,
                    target = def.target,
                    unlockedAtMillis = earlier
                )
            } else if (current == null) {
                result[mappedId] = AchievementEntity(
                    id = mappedId,
                    progress = item.progress.coerceIn(0, def.target),
                    target = def.target,
                    unlockedAtMillis = null
                )
            }
        }
        return result
    }

    fun evaluate(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        stats: UserStatsEntity,
        existing: Map<String, AchievementEntity>,
        bestHabitUptime: Int,
        bestQuitUptime: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<List<AchievementEntity>, List<AchievementDef>> {
        val totalCompletions = logs.count { it.isCompleted }
        val habitMap = habits.associateBy { it.id }
        val focusCompletions = logs.count {
            if (!it.isCompleted) false
            else {
                val h = habitMap[it.habitId]
                h != null && (h.type == HabitType.TIMER || h.resolvedSessionStyle() != HabitSessionStyle.NONE)
            }
        }
        val distinctCompletedDaemons = logs
            .asSequence()
            .filter { it.isCompleted }
            .map { it.habitId }
            .distinct()
            .count()

        val bestStreak = maxOf(bestHabitUptime, bestQuitUptime)
        val updated = mutableListOf<AchievementEntity>()
        val newlyUnlocked = mutableListOf<AchievementDef>()

        for (def in catalog) {
            val rawProgress = when (def.family) {
                AchievementFamily.RUNS -> totalCompletions
                AchievementFamily.STREAK -> bestStreak
                AchievementFamily.PERFECT_DAYS -> stats.perfectDaysCount
                AchievementFamily.ROUTINES -> stats.routinesCompletedCount
                AchievementFamily.FOCUS_TIME -> focusCompletions
                AchievementFamily.VARIETY -> distinctCompletedDaemons
            }.coerceAtMost(def.target)

            val prev = existing[def.id]
            val unlockedAt = when {
                prev?.unlockedAtMillis != null -> prev.unlockedAtMillis
                rawProgress >= def.target -> {
                    newlyUnlocked.add(def)
                    nowMillis
                }
                else -> null
            }
            val effectiveProgress = if (prev?.unlockedAtMillis != null) def.target else rawProgress

            updated.add(
                AchievementEntity(
                    id = def.id,
                    progress = effectiveProgress,
                    target = def.target,
                    unlockedAtMillis = unlockedAt
                )
            )
        }

        return updated to newlyUnlocked
    }
}
