package com.showden.daemon.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.showden.daemon.R
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitLogEntity
import com.showden.daemon.data.db.TimeOfDaySlot
import com.showden.daemon.data.prefs.WeekStartDay
import com.showden.daemon.ui.theme.DaemonPalette
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

enum class StatsRange(val label: String, val days: Int?) {
    D7("7d", 7),
    D30("30d", 30),
    D90("90d", 90),
    Y1("1y", 365),
    ALL("All", null),
    CUSTOM("Custom", null)
}

data class DayCellStat(
    val epochDay: Long,
    val scheduledCount: Int,
    val completedCount: Int,
    val skippedCount: Int,
    val xpEarned: Int,
    val notes: List<String>
) {
    val fillRatio: Float
        get() = if (scheduledCount <= 0) 0f else (completedCount.toFloat() / scheduledCount).coerceIn(0f, 1f)
}

data class WeeklyBarStat(
    val label: String,
    val ratio: Float,
    val completed: Int,
    val scheduled: Int
)

data class WeekdayStat(
    val dayOfWeek: DayOfWeek,
    val shortLabel: String,
    val ratio: Float,
    val count: Int,
    val scheduledCount: Int = 0
)

data class TimeSlotStat(
    val slot: TimeOfDaySlot,
    val ratio: Float,
    val completed: Int
)

data class CategorySplitStat(
    val category: String,
    val completed: Int,
    val share: Float
)

data class StatsSummary(
    val startEpochDay: Long,
    val endEpochDay: Long,
    val hasEnoughData: Boolean,
    val minimumDataMessage: String?,
    val completionPercent: Int,
    val currentBestUptime: Int,
    val allTimeBestUptime: Int,
    val perfectDays: Int,
    val totalCompletions: Int,
    val dayCells: List<DayCellStat>,
    val weeklyBars: List<WeeklyBarStat>,
    val weekdayPerformance: List<WeekdayStat>,
    val timeOfDaySpread: List<TimeSlotStat>,
    val categorySplit: List<CategorySplitStat>,
    val systemReportLines: List<String>
)

object StatsCalculator {

    fun compute(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        range: StatsRange,
        customStartDay: Long?,
        customEndDay: Long?,
        todayEpochDay: Long,
        vacationMode: Boolean,
        shieldProtectedDays: Set<Long>,
        weekStartDay: WeekStartDay,
        filterHabitId: Long? = null
    ): StatsSummary {
        val scopedHabits = if (filterHabitId != null) {
            habits.filter { it.id == filterHabitId }
        } else {
            habits.filter { !it.isArchived }
        }
        val scopedLogs = if (filterHabitId != null) {
            logs.filter { it.habitId == filterHabitId }
        } else {
            logs
        }

        val earliestHabitDay = scopedHabits.minOfOrNull { it.startDateEpochDay } ?: (todayEpochDay - 29)
        val earliestLogDay = scopedLogs.minOfOrNull { it.epochDay } ?: todayEpochDay
        val minAvailableDay = minOf(earliestHabitDay, earliestLogDay)

        val (startDay, endDay) = when (range) {
            StatsRange.CUSTOM -> {
                val s = customStartDay ?: (todayEpochDay - 29)
                val e = customEndDay ?: todayEpochDay
                minOf(s, e) to maxOf(s, e)
            }
            StatsRange.ALL -> minAvailableDay to todayEpochDay
            else -> {
                val len = (range.days ?: 30).toLong()
                (todayEpochDay - len + 1) to todayEpochDay
            }
        }

        val logsByDay = scopedLogs.groupBy { it.epochDay }
        val logsByHabit = scopedLogs.groupBy { it.habitId }

        var totalScheduled = 0
        var totalCompleted = 0
        var perfectDays = 0
        val dayCells = mutableListOf<DayCellStat>()

        for (day in startDay..endDay) {
            val scheduled = scopedHabits.filter { DateCalculator.isScheduledOn(it, day, includePaused = true) }
            val dayLogs = logsByDay[day].orEmpty()
            val logByHabit = dayLogs.associateBy { it.habitId }
            val completedCount = scheduled.count { logByHabit[it.id]?.isCompleted == true }
            val skippedCount = scheduled.count { logByHabit[it.id]?.isSkipped == true }
            val xp = dayLogs.sumOf { it.xpAwarded }
            val notes = dayLogs.mapNotNull { it.note.takeIf { n -> n.isNotBlank() } }

            totalScheduled += scheduled.size
            totalCompleted += completedCount
            if (scheduled.isNotEmpty() && completedCount + skippedCount >= scheduled.size && completedCount > 0) {
                perfectDays += 1
            }

            dayCells.add(
                DayCellStat(
                    epochDay = day,
                    scheduledCount = scheduled.size,
                    completedCount = completedCount,
                    skippedCount = skippedCount,
                    xpEarned = xp,
                    notes = notes
                )
            )
        }

        val totalLogsInRange = dayCells.sumOf { it.completedCount }
        val hasEnoughData = scopedHabits.isNotEmpty() && totalLogsInRange >= 3
        val minMsg = when {
            scopedHabits.isEmpty() -> "Add at least 1 daemon to start collecting telemetry."
            totalLogsInRange < 3 -> "Need ${3 - totalLogsInRange} more completions in this range to render reliable charts."
            else -> null
        }

        val completionPct = if (totalScheduled == 0) 0 else ((totalCompleted * 100f) / totalScheduled).toInt().coerceIn(0, 100)

        var currentBest = 0
        var allTimeBest = 0
        for (h in scopedHabits) {
            val st = StreakCalculator.calculate(
                habit = h,
                logs = logsByHabit[h.id].orEmpty(),
                todayEpochDay = todayEpochDay,
                vacationMode = vacationMode,
                shieldProtectedDays = shieldProtectedDays,
                weekStartDay = weekStartDay
            )
            if (st.currentUptime > currentBest) currentBest = st.currentUptime
            if (st.bestUptime > allTimeBest) allTimeBest = st.bestUptime
        }

        // Weekly bars (up to last 8 weeks inside range)
        val weeklyBars = buildWeeklyBars(dayCells, weekStartDay).takeLast(8)

        // Weekday performance
        val weekdayOrder = if (weekStartDay == WeekStartDay.MONDAY) {
            DayOfWeek.entries
        } else {
            listOf(
                DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
            )
        }
        val weekdayPerformance = weekdayOrder.map { dow ->
            val matching = dayCells.filter { LocalDate.ofEpochDay(it.epochDay).dayOfWeek == dow }
            val s = matching.sumOf { it.scheduledCount }
            val c = matching.sumOf { it.completedCount }
            WeekdayStat(
                dayOfWeek = dow,
                shortLabel = dow.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                ratio = if (s == 0) 0f else (c.toFloat() / s).coerceIn(0f, 1f),
                count = c,
                scheduledCount = s
            )
        }

        // Time of day spread
        val rangeLogs = scopedLogs.filter { it.epochDay in startDay..endDay && it.isCompleted }
        val habitMap = scopedHabits.associateBy { it.id }
        val totalCompletedAll = rangeLogs.size.coerceAtLeast(1)
        val timeOfDaySpread = TimeOfDaySlot.entries.map { slot ->
            val count = rangeLogs.count { habitMap[it.habitId]?.timeOfDay == slot }
            TimeSlotStat(
                slot = slot,
                ratio = count.toFloat() / totalCompletedAll,
                completed = count
            )
        }

        // Category split
        val byCat = rangeLogs.groupBy { habitMap[it.habitId]?.category ?: "Other" }
        val categorySplit = byCat.entries
            .map { (cat, list) ->
                CategorySplitStat(
                    category = cat,
                    completed = list.size,
                    share = list.size.toFloat() / totalCompletedAll
                )
            }
            .sortedByDescending { it.completed }
            .take(6)

        // Plain-words weekly system report
        val reportLines = buildSystemReport(
            habits = scopedHabits,
            logs = scopedLogs,
            todayEpochDay = todayEpochDay,
            completionPct = completionPct,
            perfectDays = perfectDays,
            weekdayPerformance = weekdayPerformance,
            timeOfDaySpread = timeOfDaySpread,
            totalCompleted = totalLogsInRange
        )

        return StatsSummary(
            startEpochDay = startDay,
            endEpochDay = endDay,
            hasEnoughData = hasEnoughData,
            minimumDataMessage = minMsg,
            completionPercent = completionPct,
            currentBestUptime = currentBest,
            allTimeBestUptime = allTimeBest,
            perfectDays = perfectDays,
            totalCompletions = totalLogsInRange,
            dayCells = dayCells,
            weeklyBars = weeklyBars,
            weekdayPerformance = weekdayPerformance,
            timeOfDaySpread = timeOfDaySpread,
            categorySplit = categorySplit,
            systemReportLines = reportLines
        )
    }

    private fun buildWeeklyBars(dayCells: List<DayCellStat>, weekStartDay: WeekStartDay): List<WeeklyBarStat> {
        if (dayCells.isEmpty()) return emptyList()
        val grouped = dayCells.groupBy { DateCalculator.startOfWeekEpochDay(it.epochDay, weekStartDay) }
        return grouped.entries.sortedBy { it.key }.map { (wStart, cells) ->
            val s = cells.sumOf { it.scheduledCount }
            val c = cells.sumOf { it.completedCount }
            val d = LocalDate.ofEpochDay(wStart)
            WeeklyBarStat(
                label = "${d.monthValue}/${d.dayOfMonth}",
                ratio = if (s == 0) 0f else (c.toFloat() / s).coerceIn(0f, 1f),
                completed = c,
                scheduled = s
            )
        }
    }

    private fun buildSystemReport(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        todayEpochDay: Long,
        completionPct: Int,
        perfectDays: Int,
        weekdayPerformance: List<WeekdayStat>,
        timeOfDaySpread: List<TimeSlotStat>,
        totalCompleted: Int
    ): List<String> {
        if (habits.isEmpty() || totalCompleted < 3) {
            return listOf(
                "System report requires at least 3 completed cycles.",
                "Complete a few daemons in Today to generate your personal summary."
            )
        }

        val last7Start = todayEpochDay - 6
        val prev7Start = todayEpochDay - 13
        val last7Count = logs.count { it.epochDay in last7Start..todayEpochDay && it.isCompleted }
        val prev7Count = logs.count { it.epochDay in prev7Start until last7Start && it.isCompleted }
        val trendLine = when {
            prev7Count == 0 && last7Count > 0 -> "Momentum is booting up with $last7Count completions in the last 7 days."
            last7Count > prev7Count -> "Throughput is up ${last7Count - prev7Count} completions compared to the prior 7 days."
            last7Count < prev7Count -> "Throughput dipped by ${prev7Count - last7Count} completions vs last week — steady small steps recover pace."
            else -> "Throughput held steady at $last7Count completions across consecutive weeks."
        }

        val activeWeekdays = weekdayPerformance.filter { it.scheduledCount > 0 }
        val bestDay = activeWeekdays.filter { it.count > 0 }.maxByOrNull { it.ratio }
        val weakDay = activeWeekdays.minByOrNull { it.ratio }?.takeIf { it.ratio < 1f }
        val peakSlot = timeOfDaySpread.maxByOrNull { it.completed }
        val topHabit = habits.maxByOrNull { h -> logs.count { it.habitId == h.id && it.isCompleted } }

        val dayWord = if (perfectDays == 1) "day" else "days"
        val lines = mutableListOf<String>()
        lines.add("Overall completion stands at $completionPct% with $perfectDays ascended $dayWord.")
        lines.add(trendLine)
        if (bestDay != null) {
            val pct = (bestDay.ratio * 100).toInt()
            lines.add("Strongest weekday: ${bestDay.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())} ($pct% completion).")
        }
        if (weakDay != null && bestDay != null && weakDay.dayOfWeek != bestDay.dayOfWeek) {
            lines.add("Friction point: ${weakDay.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())} shows the lowest follow-through.")
        }
        if (peakSlot != null && peakSlot.completed > 0) {
            lines.add("Most reliable execution window: ${peakSlot.slot.label} (${peakSlot.completed} runs).")
        }
        if (topHabit != null) {
            lines.add("Most consistent daemon: ${topHabit.name}.")
        }
        return lines
    }

    fun shareReportAsImage(
        context: Context,
        title: String,
        summary: StatsSummary,
        palette: DaemonPalette
    ) {
        val width = 1080
        val height = 1350
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        fun colorInt(c: androidx.compose.ui.graphics.Color): Int {
            return android.graphics.Color.argb(
                (c.alpha * 255).toInt(),
                (c.red * 255).toInt(),
                (c.green * 255).toInt(),
                (c.blue * 255).toInt()
            )
        }

        val monoFont = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull() ?: Typeface.MONOSPACE
        val monoBold = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono_bold) }.getOrNull() ?: monoFont

        canvas.drawColor(colorInt(palette.bg))

        val surfacePaint = Paint().apply { color = colorInt(palette.surface) }
        val hairlinePaint = Paint().apply {
            color = colorInt(palette.hairline)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt(palette.ink)
            textSize = 44f
            typeface = monoBold
        }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt(palette.ink)
            textSize = 32f
            typeface = monoBold
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt(palette.ink)
            textSize = 26f
            typeface = monoFont
        }
        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt(palette.dim)
            textSize = 22f
            typeface = monoFont
        }
        val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt(palette.ink)
            textSize = 46f
            typeface = monoBold
        }

        // Border frame
        canvas.drawRect(36f, 36f, width - 36f, height - 36f, hairlinePaint)
        canvas.drawText("daemon // system report", 72f, 118f, titlePaint)
        canvas.drawText(title.lowercase(Locale.ROOT), 72f, 166f, dimPaint)

        // Overview band
        canvas.drawRect(72f, 210f, width - 72f, 400f, surfacePaint)
        canvas.drawRect(72f, 210f, width - 72f, 400f, hairlinePaint)

        canvas.drawText("${summary.completionPercent}%", 108f, 290f, statPaint)
        canvas.drawText("rate", 108f, 340f, dimPaint)

        canvas.drawText("${summary.currentBestUptime}d", 420f, 290f, statPaint)
        canvas.drawText("uptime", 420f, 340f, dimPaint)

        canvas.drawText("${summary.perfectDays}", 720f, 290f, statPaint)
        canvas.drawText("perfect", 720f, 340f, dimPaint)

        // Weekday bars
        canvas.drawText("weekday performance", 72f, 480f, headPaint)
        val barTop = 520f
        val barMaxH = 180f
        val barW = 90f
        val gap = 36f
        canvas.drawLine(72f, barTop + barMaxH, width - 72f, barTop + barMaxH, hairlinePaint)
        summary.weekdayPerformance.forEachIndexed { idx, stat ->
            val bx = 90f + idx * (barW + gap)
            val bh = (stat.ratio * barMaxH).coerceAtLeast(6f)
            val fillPaint = Paint().apply {
                color = colorInt(if (stat.ratio >= 0.7f) palette.ink else palette.dim)
            }
            canvas.drawRect(bx, barTop + (barMaxH - bh), bx + barW, barTop + barMaxH, fillPaint)
            canvas.drawText(stat.shortLabel.lowercase(Locale.ROOT), bx + 14f, barTop + barMaxH + 40f, dimPaint)
        }

        // Plain-words findings
        canvas.drawText("diagnostics", 72f, 820f, headPaint)
        var y = 880f
        for (line in summary.systemReportLines) {
            val wrapped = wrapText(line.lowercase(Locale.ROOT), 54)
            for (w in wrapped) {
                canvas.drawText("> $w", 72f, y, bodyPaint)
                y += 42f
            }
            y += 10f
        }

        canvas.drawText("generated locally by daemon — zero cloud, zero tracking", 72f, height - 80f, dimPaint)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "daemon_report_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share System Report"))
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        val words = text.split(' ')
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (w in words) {
            if (current.length + w.length + 1 > maxChars && current.isNotEmpty()) {
                lines.add(current.toString())
                current = StringBuilder(w)
            } else {
                if (current.isNotEmpty()) current.append(' ')
                current.append(w)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
