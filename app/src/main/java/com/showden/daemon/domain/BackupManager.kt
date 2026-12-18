package com.showden.daemon.domain

import com.showden.daemon.data.db.AchievementEntity
import com.showden.daemon.data.db.CategoryEntity
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitLogEntity
import com.showden.daemon.data.db.RoutineEntity
import com.showden.daemon.data.db.UserStatsEntity
import com.showden.daemon.data.prefs.DaemonPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class DaemonBackupPayload(
    val schemaVersion: Int = 2,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val preferences: DaemonPreferences,
    val stats: UserStatsEntity,
    val categories: List<CategoryEntity>,
    val habits: List<HabitEntity>,
    val logs: List<HabitLogEntity>,
    val routines: List<RoutineEntity>,
    val achievements: List<AchievementEntity>
)

object BackupManager {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeBackup(payload: DaemonBackupPayload): String = json.encodeToString(payload)

    fun decodeAndValidate(raw: String): Result<DaemonBackupPayload> {
        return runCatching {
            require(raw.isNotBlank()) { "Backup file is empty." }
            val parsed = json.decodeFromString<DaemonBackupPayload>(raw)
            require(parsed.schemaVersion in 1..2) { "Unsupported backup schema version: ${parsed.schemaVersion}." }
            require(parsed.habits.all { it.name.isNotBlank() && it.targetValue >= 0.0 }) {
                "Invalid daemon entries detected in backup."
            }
            require(parsed.stats.shields in 0..10 && parsed.stats.totalXp >= 0) {
                "Invalid stats block in backup."
            }
            parsed
        }
    }

    fun exportCsv(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>
    ): String {
        val habitMap = habits.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("date,epoch_day,daemon_id,daemon_name,category,type,value,target,unit,completed,skipped,xp_awarded,note")
        logs.sortedWith(compareByDescending<HabitLogEntity> { it.epochDay }.thenBy { it.habitId })
            .forEach { log ->
                val h = habitMap[log.habitId]
                val dateStr = LocalDate.ofEpochDay(log.epochDay).toString()
                val name = csvEscape(h?.name ?: "Unknown")
                val cat = csvEscape(h?.category ?: "")
                val type = h?.type?.name ?: ""
                val target = h?.targetValue ?: 0.0
                val unit = csvEscape(h?.unit ?: "")
                val note = csvEscape(log.note)
                sb.appendLine(
                    "$dateStr,${log.epochDay},${log.habitId},$name,$cat,$type,${log.value},$target,$unit,${log.isCompleted},${log.isSkipped},${log.xpAwarded},$note"
                )
            }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\n", " ").replace("\r", " ")
        return if (clean.contains(',') || clean.contains('"')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
