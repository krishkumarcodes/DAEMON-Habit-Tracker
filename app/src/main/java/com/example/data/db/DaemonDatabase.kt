package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class DaemonTypeConverters {
    @TypeConverter
    fun fromHabitType(value: HabitType): String = value.name

    @TypeConverter
    fun toHabitType(value: String): HabitType =
        HabitType.entries.firstOrNull { it.name == value } ?: HabitType.CHECK

    @TypeConverter
    fun fromScheduleType(value: ScheduleType): String = value.name

    @TypeConverter
    fun toScheduleType(value: String): ScheduleType =
        ScheduleType.entries.firstOrNull { it.name == value } ?: ScheduleType.DAILY

    @TypeConverter
    fun fromTimeOfDay(value: TimeOfDaySlot): String = value.name

    @TypeConverter
    fun toTimeOfDay(value: String): TimeOfDaySlot =
        TimeOfDaySlot.entries.firstOrNull { it.name == value } ?: TimeOfDaySlot.ANYTIME
}

@Database(
    entities = [
        HabitEntity::class,
        HabitLogEntity::class,
        RoutineEntity::class,
        CategoryEntity::class,
        UserStatsEntity::class,
        AchievementEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(DaemonTypeConverters::class)
abstract class DaemonDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitLogDao(): HabitLogDao
    abstract fun routineDao(): RoutineDao
    abstract fun categoryDao(): CategoryDao
    abstract fun userStatsDao(): UserStatsDao
    abstract fun achievementDao(): AchievementDao

    companion object {
        @Volatile
        private var INSTANCE: DaemonDatabase? = null

        fun getInstance(context: Context): DaemonDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DaemonDatabase::class.java,
                    "daemon.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
