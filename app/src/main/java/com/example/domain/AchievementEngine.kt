package com.example.domain

import com.example.data.db.AchievementEntity
import com.example.data.db.HabitEntity
import com.example.data.db.HabitLogEntity
import com.example.data.db.HabitType
import com.example.data.db.UserStatsEntity

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val target: Int,
    val category: String
)

object AchievementEngine {

    val catalog: List<AchievementDef> = listOf(
        // Completions (1..6)
        AchievementDef("first_boot", "first boot", "complete your first daemon.", "power", 1, "system"),
        AchievementDef("ten_ticks", "deca-cycle", "log 10 total completions.", "circle_check", 10, "system"),
        AchievementDef("fifty_ticks", "fifty processes", "log 50 total completions.", "cpu", 50, "system"),
        AchievementDef("century_run", "century run", "log 100 total completions.", "microchip", 100, "system"),
        AchievementDef("five_hundred", "kernel veteran", "log 500 total completions.", "server", 500, "system"),
        AchievementDef("thousand_ops", "daemon lord", "log 1,000 total completions.", "crown", 1000, "system"),

        // Streaks / Uptime (7..12)
        AchievementDef("uptime_3", "warming up", "reach a 3-day uptime on any daemon.", "flame", 3, "uptime"),
        AchievementDef("uptime_7", "one full week", "reach a 7-day uptime.", "activity", 7, "uptime"),
        AchievementDef("uptime_14", "fortnight sync", "reach a 14-day uptime.", "zap", 14, "uptime"),
        AchievementDef("uptime_30", "monthly daemon", "reach a 30-day uptime.", "shield", 30, "uptime"),
        AchievementDef("uptime_60", "zero drift", "reach a 60-day uptime.", "compass", 60, "uptime"),
        AchievementDef("uptime_100", "centurion", "reach a 100-day uptime.", "trophy", 100, "uptime"),

        // Perfect Days (13..17)
        AchievementDef("perfect_1", "clean cycle", "achieve 1 ascended 100% day.", "sun", 1, "core"),
        AchievementDef("perfect_5", "fivefold", "achieve 5 ascended days.", "star", 5, "core"),
        AchievementDef("perfect_14", "reactor prime", "achieve 14 ascended days.", "sparkles", 14, "core"),
        AchievementDef("perfect_30", "ascension month", "achieve 30 ascended days.", "gem", 30, "core"),
        AchievementDef("perfect_60", "perpetual core", "achieve 60 ascended days.", "atom", 60, "core"),

        // Levels & Core Stages (18..22)
        AchievementDef("level_5", "stage: orb", "reach level 5 to evolve core to orb.", "circle_dot", 5, "evolution"),
        AchievementDef("level_10", "stage: drone", "reach level 10 to evolve core to drone.", "bot", 10, "evolution"),
        AchievementDef("level_20", "stage: sentinel", "reach level 20 to evolve core to sentinel.", "radar", 20, "evolution"),
        AchievementDef("level_35", "stage: titan", "reach level 35 to evolve core to titan.", "hexagon", 35, "evolution"),
        AchievementDef("level_50", "stage: mythic", "reach level 50 to evolve core to mythic.", "orbit", 50, "evolution"),

        // Routines, Modes & Variety (23..30)
        AchievementDef("habit_architect", "process architect", "maintain 5 active daemons.", "layers", 5, "build"),
        AchievementDef("routine_1", "pipeline boot", "finish your first routine run.", "circle_play", 1, "routines"),
        AchievementDef("routine_10", "batch runner", "finish 10 routine runs.", "repeat", 10, "routines"),
        AchievementDef("routine_25", "automation pro", "finish 25 routine runs.", "workflow", 25, "routines"),
        AchievementDef("timer_user", "deep focus", "complete a timer daemon.", "timer", 1, "focus"),
        AchievementDef("quit_7", "clean signal", "hold a 7-day clean run on a quit daemon.", "cigarette_off", 7, "quit"),
        AchievementDef("early_bird", "morning boot", "complete 10 morning daemons.", "sunrise", 10, "schedule"),
        AchievementDef("night_owl", "shutdown hook", "complete 10 evening daemons.", "moon", 10, "schedule")
    )

    fun evaluate(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        stats: UserStatsEntity,
        existing: Map<String, AchievementEntity>,
        bestHabitUptime: Int,
        bestQuitUptime: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<List<AchievementEntity>, List<AchievementDef>> {
        val totalCompletions = logs.count { it.isCompleted }
        val activeCount = habits.count { !it.isArchived }
        val level = XpAndLevelCalculator.calculateLevelProgress(stats.totalXp).level
        val habitMap = habits.associateBy { it.id }
        val timerCompletions = logs.count { it.isCompleted && habitMap[it.habitId]?.type == HabitType.TIMER }
        val morningCompletions = logs.count {
            it.isCompleted && habitMap[it.habitId]?.timeOfDay == com.example.data.db.TimeOfDaySlot.MORNING
        }
        val eveningCompletions = logs.count {
            it.isCompleted && habitMap[it.habitId]?.timeOfDay == com.example.data.db.TimeOfDaySlot.EVENING
        }

        val updated = mutableListOf<AchievementEntity>()
        val newlyUnlocked = mutableListOf<AchievementDef>()

        for (def in catalog) {
            val progress = when (def.id) {
                "first_boot", "ten_ticks", "fifty_ticks", "century_run", "five_hundred", "thousand_ops" -> totalCompletions
                "uptime_3", "uptime_7", "uptime_14", "uptime_30", "uptime_60", "uptime_100" -> bestHabitUptime
                "perfect_1", "perfect_5", "perfect_14", "perfect_30", "perfect_60" -> stats.perfectDaysCount
                "level_5", "level_10", "level_20", "level_35", "level_50" -> level
                "habit_architect" -> activeCount
                "routine_1", "routine_10", "routine_25" -> stats.routinesCompletedCount
                "timer_user" -> timerCompletions
                "quit_7" -> bestQuitUptime
                "early_bird" -> morningCompletions
                "night_owl" -> eveningCompletions
                else -> 0
            }.coerceAtMost(def.target)

            val prev = existing[def.id]
            val wasUnlocked = prev?.unlockedAtMillis != null
            val unlockedAt = when {
                wasUnlocked -> prev!!.unlockedAtMillis
                progress >= def.target -> {
                    newlyUnlocked.add(def)
                    nowMillis
                }
                else -> null
            }

            updated.add(
                AchievementEntity(
                    id = def.id,
                    progress = progress,
                    target = def.target,
                    unlockedAtMillis = unlockedAt
                )
            )
        }

        return updated to newlyUnlocked
    }
}
