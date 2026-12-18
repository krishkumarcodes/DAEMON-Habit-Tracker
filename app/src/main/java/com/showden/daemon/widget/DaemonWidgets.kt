package com.showden.daemon.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.showden.daemon.DaemonApplication
import com.showden.daemon.MainActivity
import com.showden.daemon.data.db.DaemonDatabase
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitLogEntity
import com.showden.daemon.data.prefs.SettingsDataStore
import com.showden.daemon.data.prefs.WeekStartDay
import com.showden.daemon.domain.CoreStage
import com.showden.daemon.domain.CoreState
import com.showden.daemon.domain.DateCalculator
import com.showden.daemon.domain.StreakCalculator
import com.showden.daemon.domain.XpAndLevelCalculator
import com.showden.daemon.ui.theme.DaemonPalette
import com.showden.daemon.ui.theme.DaemonThemeId
import com.showden.daemon.ui.theme.DarkMonoPalette
import com.showden.daemon.ui.theme.LightMonoPalette
import com.showden.daemon.ui.theme.paletteForTheme
import kotlinx.coroutines.flow.first
import java.time.ZoneId
import java.util.Locale

private val HabitIdParam = ActionParameters.Key<Long>("habit_id")
private val EpochDayParam = ActionParameters.Key<Long>("epoch_day")

private fun resolveWidgetPalette(context: Context, themeId: String): DaemonPalette {
    val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val systemDark = nightMode == Configuration.UI_MODE_NIGHT_YES
    return paletteForTheme(DaemonThemeId.fromId(themeId), systemDark)
}

class ToggleHabitWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[HabitIdParam] ?: return
        val epochDay = parameters[EpochDayParam] ?: return
        val app = context.applicationContext as? DaemonApplication ?: return
        val habit = app.database.habitDao().getHabitById(habitId) ?: return
        app.repository.toggleOrStepHabit(habit, epochDay)
    }
}

class DaemonTodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = DaemonDatabase.getInstance(context)
        val settings = SettingsDataStore(context)
        val prefs = settings.preferencesFlow.first()
        val palette = resolveWidgetPalette(context, prefs.themeId)
        val today = DateCalculator.effectiveEpochDay(System.currentTimeMillis(), ZoneId.systemDefault(), prefs.dayResetHour)
        val habits = db.habitDao().getActiveHabitsOnce().filter { DateCalculator.isScheduledOn(it, today) }.take(5)
        val logs = db.habitLogDao().getLogsForDayOnce(today).associateBy { it.habitId }

        provideContent {
            TodayWidgetContent(habits, logs, today, prefs.username, palette, context)
        }
    }

    @Composable
    private fun TodayWidgetContent(
        habits: List<HabitEntity>,
        logs: Map<Long, HabitLogEntity>,
        today: Long,
        username: String,
        palette: DaemonPalette,
        context: Context
    ) {
        val completedCount = habits.count { logs[it.id]?.isCompleted == true }
        val launchIntent = Intent(context, MainActivity::class.java)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(palette.bg)
                .padding(12.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(launchIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$username@daemon",
                    style = TextStyle(
                        color = ColorProvider(palette.ink),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "$completedCount/${habits.size}",
                    style = TextStyle(
                        color = ColorProvider(palette.ink),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                )
            }
            Spacer(modifier = GlanceModifier.height(6.dp))
            Box(
                modifier = GlanceModifier.fillMaxWidth().height(1.dp).background(palette.hairline)
            ) {}
            Spacer(modifier = GlanceModifier.height(6.dp))
            if (habits.isEmpty()) {
                Text(
                    text = "no daemons scheduled today.",
                    style = TextStyle(
                        color = ColorProvider(palette.dim),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                )
            } else {
                habits.forEach { habit ->
                    val log = logs[habit.id]
                    val done = log?.isCompleted == true
                    val mark = if (done) "[■]" else "[ ]"
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(if (done) palette.surface else palette.bg)
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .clickable(
                                actionRunCallback<ToggleHabitWidgetAction>(
                                    actionParametersOf(HabitIdParam to habit.id, EpochDayParam to today)
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mark,
                            style = TextStyle(
                                color = ColorProvider(if (done) palette.dim else palette.ink),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = habit.name,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(if (done) palette.dim else palette.ink),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                    }
                    Box(
                        modifier = GlanceModifier.fillMaxWidth().height(1.dp).background(palette.hairline)
                    ) {}
                }
            }
        }
    }
}

class DaemonTodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DaemonTodayWidget()
}

class DaemonCoreWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = DaemonDatabase.getInstance(context)
        val settings = SettingsDataStore(context)
        val prefs = settings.preferencesFlow.first()
        val palette = resolveWidgetPalette(context, prefs.themeId)
        val today = DateCalculator.effectiveEpochDay(System.currentTimeMillis(), ZoneId.systemDefault(), prefs.dayResetHour)
        val habits = db.habitDao().getActiveHabitsOnce()
        val scheduled = habits.filter { DateCalculator.isScheduledOn(it, today) }
        val todayLogs = db.habitLogDao().getLogsForDayOnce(today).associateBy { it.habitId }
        val allLogs = db.habitLogDao().getAllLogsOnce().groupBy { it.habitId }
        val stats = db.userStatsDao().getStatsOnce()

        val completed = scheduled.count { todayLogs[it.id]?.isCompleted == true }
        val pct = if (scheduled.isEmpty()) 0 else (completed * 100) / scheduled.size
        val levelInfo = XpAndLevelCalculator.calculateLevelProgress(stats?.totalXp ?: 0)
        val stage = CoreStage.forLevel(levelInfo.level)
        val state = CoreState.forCompletionPercent(pct)
        val protectedDays = (stats?.shieldProtectedDaysCsv ?: "").split(',').mapNotNull { it.toLongOrNull() }.toSet()
        val bestUptime = habits.maxOfOrNull {
            StreakCalculator.calculate(it, allLogs[it.id].orEmpty(), today, prefs.vacationMode, protectedDays, WeekStartDay.fromName(prefs.weekStart)).currentUptime
        } ?: 0

        val launchIntent = Intent(context, MainActivity::class.java)

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.bg)
                    .padding(12.dp)
                    .clickable(actionStartActivity(launchIntent)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${stage.label.lowercase(Locale.ROOT)} lv ${levelInfo.level}",
                    style = TextStyle(
                        color = ColorProvider(palette.dim),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "$pct%",
                    style = TextStyle(
                        color = ColorProvider(palette.ink),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                )
                Text(
                    text = state.label.lowercase(Locale.ROOT),
                    style = TextStyle(
                        color = ColorProvider(palette.ink),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "up ${bestUptime}d · sh ${stats?.shields ?: 0}",
                    style = TextStyle(
                        color = ColorProvider(palette.dim),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                )
            }
        }
    }
}

class DaemonCoreWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DaemonCoreWidget()
}

class DaemonHeatmapWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = DaemonDatabase.getInstance(context)
        val settings = SettingsDataStore(context)
        val prefs = settings.preferencesFlow.first()
        val palette = resolveWidgetPalette(context, prefs.themeId)
        val today = DateCalculator.effectiveEpochDay(System.currentTimeMillis(), ZoneId.systemDefault(), prefs.dayResetHour)
        val habits = db.habitDao().getActiveHabitsOnce()
        val allLogs = db.habitLogDao().getAllLogsOnce()
        val logsByDay = allLogs.groupBy { it.epochDay }
        val stats = db.userStatsDao().getStatsOnce()
        val protectedDays = (stats?.shieldProtectedDaysCsv ?: "").split(',').mapNotNull { it.toLongOrNull() }.toSet()
        val logsByHabit = allLogs.groupBy { it.habitId }
        val bestUptime = habits.maxOfOrNull {
            StreakCalculator.calculate(it, logsByHabit[it.id].orEmpty(), today, prefs.vacationMode, protectedDays, WeekStartDay.fromName(prefs.weekStart)).currentUptime
        } ?: 0

        val totalDays = 70
        val startDay = today - totalDays + 1
        val ratios = (startDay..today).map { day ->
            val sched = habits.filter { DateCalculator.isScheduledOn(it, day, includePaused = true) }
            val dayLogs = logsByDay[day].orEmpty().associateBy { it.habitId }
            val done = sched.count { dayLogs[it.id]?.isCompleted == true }
            if (sched.isEmpty()) 0f else done.toFloat() / sched.size
        }

        val launchIntent = Intent(context, MainActivity::class.java)

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.bg)
                    .padding(12.dp)
                    .clickable(actionStartActivity(launchIntent))
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Text(
                        text = "daemon // 70d",
                        style = TextStyle(
                            color = ColorProvider(palette.ink),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Text(
                        text = "up ${bestUptime}d",
                        style = TextStyle(
                            color = ColorProvider(palette.dim),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (col in 0 until 10) {
                        Column {
                            for (row in 0 until 7) {
                                val idx = col * 7 + row
                                val r = ratios.getOrElse(idx) { 0f }
                                val cellColor = when {
                                    r <= 0f -> palette.hairline
                                    r < 0.4f -> palette.dim.copy(alpha = 0.45f)
                                    r < 0.8f -> palette.dim
                                    else -> palette.ink
                                }
                                Box(
                                    modifier = GlanceModifier
                                        .size(11.dp)
                                        .padding(1.dp)
                                ) {
                                    Box(
                                        modifier = GlanceModifier
                                            .fillMaxSize()
                                            .background(cellColor)
                                    ) {}
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class DaemonHeatmapWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DaemonHeatmapWidget()
}
