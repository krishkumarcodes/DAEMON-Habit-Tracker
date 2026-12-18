package com.showden.daemon.domain

enum class CoreStage(
    val stageNumber: Int,
    val minLevel: Int,
    val label: String,
    val idleAnimationLabel: String,
    val milestoneUnlockLabel: String,
    val description: String
) {
    SPARK(1, 1, "Spark", "flicker", "default", "Flickering ember cluster humming inside the shell."),
    ORB(2, 5, "Orb", "breathing sphere", "orb boot line", "Stabilized plasma sphere orbiting an inner ring."),
    DRONE(3, 10, "Drone", "hovering, scanning eye", "focus sound", "Hovering sentinel chassis with a scanning eye."),
    FUSION(4, 15, "Fusion", "rotating hexagonal turbine", "new session backdrop", "Rotating hexagonal turbine radiating steady flux."),
    SENTINEL(5, 20, "Sentinel", "shield plates assembling", "emblem", "Tactical core framed by assembling shield plates."),
    AUTOMATON(6, 26, "Automaton", "blinks, reacts to taps", "sound pack", "Original geometric robot core that blinks and reacts."),
    TITAN(7, 33, "Titan", "heavy layered pulse", "app icon", "Heavy armored matrix pulsing with deep harmonics."),
    ARCANE(8, 40, "Arcane", "rune circle & orbiting glyphs", "unlock effect", "Geometric rune circle orbited by monochrome glyphs."),
    PHOENIX(9, 50, "Phoenix", "wings of rising dots", "boot animation", "Twin wings forged from rising dot particles."),
    MYTHIC(10, 60, "Mythic", "morphing 3D lattice", "prestige card frame", "Transcendent morphing 3D lattice at peak harmony.");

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
    val totalXp: Int,
    val isMaxLevel: Boolean = level >= XpAndLevelCalculator.MAX_LEVEL
) {
    val progressFraction: Float
        get() = if (isMaxLevel) 1f else if (xpForNextLevel <= 0) 0f else (currentLevelXp.toFloat() / xpForNextLevel).coerceIn(0f, 1f)
}

data class UnlockableItem(
    val id: String,
    val name: String,
    val requiredLevel: Int,
    val kind: UnlockKind,
    val description: String
)

enum class UnlockKind(val label: String) {
    CORE_SKIN("core skin"),
    SOUND_PACK("sound pack"),
    APP_BADGE("emblem"),
    CARD_FRAME("card frame"),
    SESSION_BACKDROP("session backdrop"),
    BOOT_STYLE("boot animation"),
    UNLOCK_EFFECT("unlock effect")
}

object XpAndLevelCalculator {
    const val MAX_LEVEL = 60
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

    /**
     * Total cumulative XP needed to reach [level] (level 1 = 0 XP).
     */
    fun totalXpForLevel(level: Int): Int {
        val target = level.coerceIn(1, MAX_LEVEL)
        var sum = 0
        for (lv in 1 until target) {
            sum += xpRequiredForLevel(lv)
        }
        return sum
    }

    fun calculateLevelProgress(totalXp: Int): LevelProgress {
        val safeTotal = totalXp.coerceAtLeast(0)
        var remaining = safeTotal
        var level = 1
        while (level < MAX_LEVEL) {
            val needed = xpRequiredForLevel(level)
            if (remaining < needed) {
                return LevelProgress(
                    level = level,
                    currentLevelXp = remaining,
                    xpForNextLevel = needed,
                    totalXp = safeTotal,
                    isMaxLevel = false
                )
            }
            remaining -= needed
            level += 1
        }
        val capBar = xpRequiredForLevel(MAX_LEVEL)
        return LevelProgress(
            level = MAX_LEVEL,
            currentLevelXp = capBar,
            xpForNextLevel = capBar,
            totalXp = safeTotal,
            isMaxLevel = true
        )
    }

    /**
     * Unlockables spaced at <= 3 levels across levels 1..60, including all 10 stage milestones.
     */
    val allUnlockables: List<UnlockableItem> = listOf(
        // Level 1 defaults
        UnlockableItem("default", "Reactor Classic", 1, UnlockKind.CORE_SKIN, "Standard dot-matrix reactor"),
        UnlockableItem("synth", "Synth Pulse", 1, UnlockKind.SOUND_PACK, "Clean terminal harmonic chimes"),
        UnlockableItem("core", "Core Octagon", 1, UnlockKind.APP_BADGE, "Standard reactor emblem"),
        UnlockableItem("terminal", "Terminal Frame", 1, UnlockKind.CARD_FRAME, "Crisp CLI border frame"),
        UnlockableItem("blueprint", "Blueprint Grid", 1, UnlockKind.CARD_FRAME, "Corner crosshairs and grid ticks"),
        UnlockableItem("hairline", "Hairline Minimal", 1, UnlockKind.CARD_FRAME, "Ultra-clean single-line border"),

        // Early progression (every 1-3 levels)
        UnlockableItem("voxel", "Voxel Grid", 3, UnlockKind.CORE_SKIN, "Crisp retro scanline dot aura"),
        UnlockableItem("crt", "Retro CRT", 4, UnlockKind.SOUND_PACK, "8-bit square wave confirmation blips"),
        UnlockableItem("orb_boot", "Orb Boot Line", 5, UnlockKind.BOOT_STYLE, "Orb telemetry boot line"),
        UnlockableItem("terminal", "Root Prompt", 6, UnlockKind.APP_BADGE, "Monospace >_ sigil"),
        UnlockableItem("prism", "Prism Lattice", 8, UnlockKind.CORE_SKIN, "Faceted diamond energy cage"),
        UnlockableItem("focus_tone", "Focus Harmonic", 10, UnlockKind.SOUND_PACK, "Drone-tuned deep focus chime"),
        UnlockableItem("minimal", "Soft Click", 12, UnlockKind.SOUND_PACK, "Subtle low-frequency mechanical ticks"),
        UnlockableItem("fusion_backdrop", "Fusion Grid", 15, UnlockKind.SESSION_BACKDROP, "Subtle radial dot backdrop in sessions"),
        UnlockableItem("nebula", "Nova Halo", 17, UnlockKind.CORE_SKIN, "Orbital rings with ember flares"),
        UnlockableItem("crown", "Ascended Crest", 18, UnlockKind.APP_BADGE, "High-uptime crest emblem"),
        UnlockableItem("sentinel_badge", "Sentinel Shield", 20, UnlockKind.APP_BADGE, "Layered guardian emblem"),
        UnlockableItem("circuit_frame", "Circuit Matrix", 23, UnlockKind.CARD_FRAME, "Corner-notched telemetry card frame"),
        UnlockableItem("automaton_pack", "Automaton Chirp", 26, UnlockKind.SOUND_PACK, "Playful binary synth pulse"),
        UnlockableItem("singularity", "Singularity", 29, UnlockKind.CORE_SKIN, "Inverted dark core with twin corona"),
        UnlockableItem("void", "Void Ring", 31, UnlockKind.CORE_SKIN, "Hollow ring around a sparse core"),
        UnlockableItem("titan_badge", "Titan Glyph", 33, UnlockKind.APP_BADGE, "Heavy armored header & icon mark"),
        UnlockableItem("matrix", "Full Matrix", 36, UnlockKind.CORE_SKIN, "Unmasked full-square dot matrix"),
        UnlockableItem("lattice_backdrop", "Hex Lattice", 38, UnlockKind.SESSION_BACKDROP, "Geometric lattice backdrop in sessions"),
        UnlockableItem("arcane_fx", "Arcane Shockwave", 40, UnlockKind.UNLOCK_EFFECT, "Rune burst layer on celebrations"),
        UnlockableItem("radar_frame", "Radar Scope", 43, UnlockKind.CARD_FRAME, "Crosshair scan card frame"),
        UnlockableItem("cipher_pack", "Cipher Key", 46, UnlockKind.SOUND_PACK, "Crisp cryptographic relay ticks"),
        UnlockableItem("monolith", "Monolith Slab", 48, UnlockKind.CORE_SKIN, "Dense rectangular kernel field"),
        UnlockableItem("phoenix_boot", "Phoenix Boot", 50, UnlockKind.BOOT_STYLE, "Rising particle boot animation"),
        UnlockableItem("phoenix_fx", "Ember Cascade", 53, UnlockKind.UNLOCK_EFFECT, "Rising dot wing celebration burst"),
        UnlockableItem("quantum", "Quantum Flux", 56, UnlockKind.CORE_SKIN, "Phase-shifted dual-wave dot matrix"),
        UnlockableItem("void_backdrop", "Abyssal Pulse", 58, UnlockKind.SESSION_BACKDROP, "Minimal deep-focus wave backdrop"),
        UnlockableItem("prestige", "Mythic Prestige", 60, UnlockKind.CARD_FRAME, "Double-line isometric prestige frame")
    )
}
