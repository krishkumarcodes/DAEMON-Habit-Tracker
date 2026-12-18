package com.showden.daemon.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class HabitType(val label: String) {
    CHECK("Check"),
    COUNT("Count"),
    AMOUNT("Amount"),
    TIMER("Timer"),
    QUIT("Quit")
}

enum class ScheduleType(val label: String) {
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    TIMES_PER_WEEK("X / week"),
    TIMES_PER_MONTH("X / month"),
    INTERVAL_DAYS("Every N days")
}

enum class TimeOfDaySlot(val label: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    ANYTIME("Anytime")
}

@Serializable
enum class HabitSessionStyle(val key: String, val label: String, val summary: String) {
    NONE("", "none", "standard tap / quick log"),
    BREATHE("breathe", "breathe", "expanding dot field; box, 4-7-8 or custom"),
    FOCUS("focus", "focus", "pomodoro rounds, breaks & keep screen on"),
    STUDY("study", "study", "subject label, rounds & one-line recap"),
    READ("read", "read", "reading timer, page stepper & book progress"),
    WORKOUT("workout", "workout", "work/rest intervals, sets & big countdown"),
    STRETCH("stretch", "stretch", "step-by-step poses with per-step timer"),
    MEDITATE("meditate", "meditate", "near-empty screen, slow ring & soft chime"),
    JOURNAL("journal", "journal", "prompt, terminal editor & word count goal"),
    HYDRATE("hydrate", "hydrate", "dot-filling glass & +1 glass tracker"),
    SLEEP("sleep", "sleep", "wind-down checklist & dimmed display"),
    TIDY("tidy", "tidy", "sprint timer with tidied item counter"),
    CODE("code", "code", "commit-style sprint & work log");

    companion object {
        fun fromKey(key: String?): HabitSessionStyle {
            val clean = key?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.key == clean || it.name.equals(clean, ignoreCase = true) } ?: NONE
        }
    }
}

@Serializable
data class SessionConfig(
    val breathePattern: String = "box", // "box", "478", "custom"
    val inhaleSec: Int = 4,
    val hold1Sec: Int = 4,
    val exhaleSec: Int = 4,
    val hold2Sec: Int = 4,
    val focusWorkMin: Int = 25,
    val focusBreakMin: Int = 5,
    val focusRounds: Int = 4,
    val keepScreenOn: Boolean = true,
    val studySubject: String = "",
    val studyRounds: Int = 2,
    val bookTitle: String = "",
    val bookCurrentPage: Int = 0,
    val bookTotalPages: Int = 240,
    val workoutWorkSec: Int = 40,
    val workoutRestSec: Int = 20,
    val workoutSets: Int = 4,
    val stretchSecPerStep: Int = 45,
    val stretchPosesCsv: String = "neck rolls|shoulder opener|cat-cow|hamstring fold|spinal twist",
    val journalPrompt: String = "what moved forward today?",
    val journalWordGoal: Int = 80,
    val sleepChecklistCsv: String = "dim lights|dock phone|brush & wash|set tomorrow cue",
    val tidyTargetItems: Int = 10,
    val codeRepoLabel: String = "main"
) {
    fun toJson(): String = sessionJson.encodeToString(this)

    companion object {
        private val sessionJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun fromJson(raw: String?): SessionConfig {
            if (raw.isNullOrBlank() || raw == "{}") return SessionConfig()
            return runCatching { sessionJson.decodeFromString<SessionConfig>(raw) }
                .getOrElse { SessionConfig() }
        }
    }
}

@Serializable
@Entity(
    tableName = "habits",
    indices = [
        Index(value = ["isArchived", "sortOrder"]),
        Index(value = ["category"])
    ]
)
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconKey: String = "terminal",
    val colorHex: Long = 0xFF8B7CFFL,
    val category: String = "Health",
    val note: String = "",
    val type: HabitType = HabitType.CHECK,
    val targetValue: Double = 1.0,
    val unit: String = "",
    val scheduleType: ScheduleType = ScheduleType.DAILY,
    /**
     * Meaning depends on scheduleType:
     * - WEEKDAYS: bitmask Mon(1)..Sun(64) (e.g., 127 = all 7 days, Mon=1 shl 0 .. Sun=1 shl 6)
     * - TIMES_PER_WEEK / TIMES_PER_MONTH: target count X
     * - INTERVAL_DAYS: interval N (>= 1)
     */
    val scheduleValue: Int = 127,
    val timeOfDay: TimeOfDaySlot = TimeOfDaySlot.ANYTIME,
    /** Comma-separated HH:mm reminder times, e.g. "08:00,20:00" */
    val reminderTimesCsv: String = "",
    val startDateEpochDay: Long,
    val endDateEpochDay: Long? = null,
    /** For QUIT habits: timestamp when clean counter last started/reset */
    val quitResetEpochMillis: Long? = null,
    val isPaused: Boolean = false,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val sessionStyle: String = "",
    val sessionConfigJson: String = "{}"
) {
    fun resolvedSessionStyle(): HabitSessionStyle {
        val explicit = HabitSessionStyle.fromKey(sessionStyle)
        if (explicit != HabitSessionStyle.NONE) return explicit
        return if (type == HabitType.TIMER) HabitSessionStyle.FOCUS else HabitSessionStyle.NONE
    }

    fun parsedSessionConfig(): SessionConfig = SessionConfig.fromJson(sessionConfigJson)
}

@Serializable
@Entity(
    tableName = "habit_logs",
    indices = [
        Index(value = ["habitId", "epochDay"], unique = true),
        Index(value = ["epochDay"])
    ]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val habitId: Long,
    val epochDay: Long,
    val value: Double = 0.0,
    val isCompleted: Boolean = false,
    val isSkipped: Boolean = false,
    val note: String = "",
    val completedAtMillis: Long? = null,
    val xpAwarded: Int = 0
)

@Serializable
@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconKey: String = "play_circle",
    val colorHex: Long = 0xFF5CE1E6L,
    val timeOfDay: TimeOfDaySlot = TimeOfDaySlot.MORNING,
    /** Ordered comma-separated habit IDs */
    val habitIdsCsv: String = "",
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val name: String,
    val iconKey: String = "tag",
    val isBuiltIn: Boolean = false,
    val sortOrder: Int = 0
)

@Serializable
@Entity(tableName = "user_stats")
data class UserStatsEntity(
    @PrimaryKey val id: Int = 1,
    val totalXp: Int = 0,
    val shields: Int = 1,
    val shieldProtectedDaysCsv: String = "",
    val dailyQuestHabitId: Long? = null,
    val dailyQuestEpochDay: Long? = null,
    val dailyQuestClaimed: Boolean = false,
    val lastRolloverEpochDay: Long? = null,
    val perfectDaysCount: Int = 0,
    val perfectDayXpDaysCsv: String = "",
    val routinesCompletedCount: Int = 0
)

@Serializable
@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val progress: Int = 0,
    val target: Int = 1,
    val unlockedAtMillis: Long? = null
)
