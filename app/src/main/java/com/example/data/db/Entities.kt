package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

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
    val createdAtMillis: Long = System.currentTimeMillis()
)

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
