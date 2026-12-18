package com.example.domain

enum class CoreStage(val minLevel: Int, val label: String, val description: String) {
    SPARK(1, "Spark", "An infant spark humming inside the shell."),
    ORB(5, "Orb", "A stabilized plasma sphere orbiting a core ring."),
    DRONE(10, "Drone", "An agile sentinel unit with twin stabilizing fins."),
    SENTINEL(20, "Sentinel", "A multi-ring tactical guardian reactor."),
    TITAN(35, "Titan", "A heavy armored matrix radiating steady flux."),
    MYTHIC(50, "Mythic", "A transcendent star-lattice running at peak harmony.");

    companion object {
        fun forLevel(level: Int): CoreStage =
            entries.lastOrNull { level >= it.minLevel } ?: SPARK
    }
}

enum class CoreState(val label: String) {
    OFFLINE("OFFLINE"),
    BOOTING("BOOTING"),
    RUNNING("RUNNING"),
    OVERCLOCKED("OVERCLOCKED"),
    ASCENDED("ASCENDED");

    companion object {
        fun forCompletionPercent(percent: Int): CoreState = when {
            percent <= 0 -> OFFLINE
            percent <= 39 -> BOOTING
            percent <= 79 -> RUNNING
            percent <= 99 -> OVERCLOCKED
            else -> ASCENDED
        }
    }
}

data class LevelProgress(
    val level: Int,
    val currentLevelXp: Int,
    val xpForNextLevel: Int,
    val totalXp: Int
) {
    val progressFraction: Float
        get() = if (xpForNextLevel <= 0) 0f else (currentLevelXp.toFloat() / xpForNextLevel).coerceIn(0f, 1f)
}

data class UnlockableItem(
    val id: String,
    val name: String,
    val requiredLevel: Int,
    val kind: UnlockKind,
    val description: String
)

enum class UnlockKind {
    CORE_SKIN,
    SOUND_PACK,
    APP_BADGE
}

object XpAndLevelCalculator {
    const val XP_HABIT_COMPLETION = 10
    const val XP_ROUTINE_FINISHED = 15
    const val XP_PERFECT_DAY = 25
    const val XP_DAILY_QUEST = 20
    const val MAX_SHIELDS = 3
    const val PERFECT_DAYS_PER_SHIELD = 7

    /**
     * Level n to n+1 costs 30 + 20 * (n - 1) XP.
     */
    fun xpRequiredForLevel(level: Int): Int {
        val n = level.coerceAtLeast(1)
        return 30 + 20 * (n - 1)
    }

    fun calculateLevelProgress(totalXp: Int): LevelProgress {
        var remaining = totalXp.coerceAtLeast(0)
        var level = 1
        while (true) {
            val needed = xpRequiredForLevel(level)
            if (remaining < needed) {
                return LevelProgress(
                    level = level,
                    currentLevelXp = remaining,
                    xpForNextLevel = needed,
                    totalXp = totalXp.coerceAtLeast(0)
                )
            }
            remaining -= needed
            level += 1
        }
    }

    val allUnlockables: List<UnlockableItem> = listOf(
        // Core skins
        UnlockableItem("default", "Reactor Classic", 1, UnlockKind.CORE_SKIN, "Standard polygonal reactor core"),
        UnlockableItem("voxel", "Voxel Grid", 3, UnlockKind.CORE_SKIN, "Crisp retro scanline pixel aura"),
        UnlockableItem("prism", "Prism Lattice", 8, UnlockKind.CORE_SKIN, "Faceted diamond energy cage"),
        UnlockableItem("nebula", "Nova Halo", 15, UnlockKind.CORE_SKIN, "Orbital rings with ember flares"),
        UnlockableItem("singularity", "Singularity", 25, UnlockKind.CORE_SKIN, "Inverted dark core with twin corona"),

        // Sound packs
        UnlockableItem("synth", "Synth Pulse", 1, UnlockKind.SOUND_PACK, "Clean terminal harmonic chimes"),
        UnlockableItem("crt", "Retro CRT", 4, UnlockKind.SOUND_PACK, "8-bit square wave confirmation blips"),
        UnlockableItem("minimal", "Soft Click", 12, UnlockKind.SOUND_PACK, "Subtle low-frequency mechanical ticks"),

        // App Header Badges
        UnlockableItem("core", "Core Octagon", 1, UnlockKind.APP_BADGE, "Standard reactor icon"),
        UnlockableItem("terminal", "Root Prompt", 6, UnlockKind.APP_BADGE, "Monospace >_ sigil"),
        UnlockableItem("crown", "Ascended Crest", 18, UnlockKind.APP_BADGE, "Mythic uptime emblem")
    )
}
