package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CategorySplitStat
import com.example.domain.DayCellStat
import com.example.domain.StatsSummary
import com.example.domain.TimeSlotStat
import com.example.domain.WeekdayStat
import com.example.domain.WeeklyBarStat
import com.example.ui.icons.DaemonIcon
import com.example.ui.theme.DaemonTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StatsOverviewBlock(summary: StatsSummary) {
    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(title = "overview")
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
            CliKeyValueRow(key = "completion rate", value = "${summary.completionPercent}%")
            CliKeyValueRow(key = "current uptime", value = "${summary.currentBestUptime}d")
            CliKeyValueRow(key = "all-time best", value = "${summary.allTimeBestUptime}d")
            CliKeyValueRow(key = "perfect days", value = "${summary.perfectDays}")
            CliKeyValueRow(key = "total runs", value = "${summary.totalCompletions}")
        }
        Spacer(modifier = Modifier.height(8.dp))
        CliHairline()
    }
}

@Composable
fun ContributionHeatmapSection(dayCells: List<DayCellStat>) {
    val palette = DaemonTheme.palette
    var selectedCell by remember(dayCells) { mutableStateOf(dayCells.lastOrNull()) }

    val displayCells = dayCells.takeLast(140)
    val columns = displayCells.chunked(7)
    val dayAxis = listOf("m", " ", "w", " ", "f", " ", "s")

    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(title = "heatmap")
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    dayAxis.forEach { lbl ->
                        Box(
                            modifier = Modifier.size(14.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = palette.dim)
                        }
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    columns.forEach { col ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            col.forEach { cell ->
                                val fill = when {
                                    cell.fillRatio <= 0f -> palette.hairline
                                    cell.fillRatio < 0.4f -> palette.dim.copy(alpha = 0.45f)
                                    cell.fillRatio < 0.8f -> palette.dim
                                    else -> palette.ink
                                }
                                val isSelected = selectedCell?.epochDay == cell.epochDay
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(fill)
                                        .then(
                                            if (isSelected) Modifier.border(1.5.dp, palette.ink)
                                            else Modifier
                                        )
                                        .clickable { selectedCell = cell }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "0% ░ ▒ ▓ █ 100%",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.dim
                )
                selectedCell?.let { sel ->
                    val d = LocalDate.ofEpochDay(sel.epochDay)
                        .format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))
                        .lowercase(Locale.ROOT)
                    Text(
                        text = "$d · ${sel.completedCount}/${sel.scheduledCount} · +${sel.xpEarned}xp",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!selectedCell?.notes.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "> note: ${selectedCell?.notes?.joinToString(" | ").orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        CliHairline()
    }
}

@Composable
fun WeeklyBarsSection(weeklyBars: List<WeeklyBarStat>) {
    val palette = DaemonTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(title = "weekly throughput")
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .width(34.dp)
                        .height(96.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("100", style = MaterialTheme.typography.labelSmall, color = palette.dim)
                    Text("50", style = MaterialTheme.typography.labelSmall, color = palette.dim)
                    Text("0%", style = MaterialTheme.typography.labelSmall, color = palette.dim)
                }
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(96.dp)
                ) {
                    val count = weeklyBars.size.coerceAtLeast(1)
                    val slotW = size.width / count
                    val barW = (slotW * 0.56f).coerceAtLeast(6f)
                    // Baseline + mid axis hairline
                    drawLine(
                        color = palette.hairline,
                        start = Offset(0f, size.height * 0.5f),
                        end = Offset(size.width, size.height * 0.5f),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = palette.hairline,
                        start = Offset(0f, size.height - 1f),
                        end = Offset(size.width, size.height - 1f),
                        strokeWidth = 1.dp.toPx()
                    )
                    weeklyBars.forEachIndexed { idx, bar ->
                        val x = idx * slotW + (slotW - barW) / 2f
                        val h = (bar.ratio * size.height).coerceAtLeast(2.dp.toPx())
                        drawRect(
                            color = palette.surface,
                            topLeft = Offset(x, 0f),
                            size = Size(barW, size.height)
                        )
                        drawRect(
                            color = if (bar.ratio >= 0.7f) palette.ink else palette.dim,
                            topLeft = Offset(x, size.height - h),
                            size = Size(barW, h)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 34.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                weeklyBars.forEach { bar ->
                    Text(
                        text = bar.label.lowercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.dim,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        CliHairline()
    }
}

@Composable
fun WeekdayPerformanceSection(stats: List<WeekdayStat>) {
    val palette = DaemonTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(title = "weekday performance")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            stats.forEach { day ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${(day.ratio * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.dim,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .background(palette.surface),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((68f * day.ratio).coerceAtLeast(2f).dp)
                                .background(if (day.ratio >= 0.7f) palette.ink else palette.dim)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = day.shortLabel.lowercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.ink,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        CliHairline()
    }
}

@Composable
fun TimeOfDaySpreadSection(slots: List<TimeSlotStat>) {
    val palette = DaemonTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(title = "time of day")
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
            slots.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.slot.label.lowercase(Locale.ROOT),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.ink,
                        modifier = Modifier.width(88.dp),
                        maxLines = 1
                    )
                    CliProgressBar(
                        progress = item.ratio,
                        segments = 10,
                        showPercent = false,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${item.completed}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.dim,
                        modifier = Modifier.width(36.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        CliHairline()
    }
}

@Composable
fun CategorySplitSection(items: List<CategorySplitStat>) {
    val palette = DaemonTheme.palette
    if (items.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(title = "category split")
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
            items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.category.lowercase(Locale.ROOT),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(104.dp)
                    )
                    CliProgressBar(
                        progress = item.share,
                        segments = 10,
                        showPercent = false,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${(item.share * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.ink,
                        modifier = Modifier.width(38.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        CliHairline()
    }
}

@Composable
fun MonthCalendarSection(
    dayCells: List<DayCellStat>,
    todayEpochDay: Long
) {
    val palette = DaemonTheme.palette
    val today = LocalDate.ofEpochDay(todayEpochDay)
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    val cellMap = remember(dayCells) { dayCells.associateBy { it.epochDay } }

    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(title = "month calendar")
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                    DaemonIcon("chevron_left", tint = palette.ink, modifier = Modifier.size(18.dp), contentDescription = "Previous month")
                }
                Text(
                    text = currentMonth.format(DateTimeFormatter.ofPattern("yyyy-MM")),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                    DaemonIcon("chevron_right", tint = palette.ink, modifier = Modifier.size(18.dp), contentDescription = "Next month")
                }
            }

            val dayLabels = listOf("m", "t", "w", "t", "f", "s", "s")
            Row(modifier = Modifier.fillMaxWidth()) {
                dayLabels.forEach { lbl ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = palette.dim)
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))

            val firstDay = currentMonth.atDay(1)
            val leadingEmpty = firstDay.dayOfWeek.value - 1
            val totalDays = currentMonth.lengthOfMonth()
            val slots = List(leadingEmpty) { null } + (1..totalDays).map { currentMonth.atDay(it) }
            val rows = slots.chunked(7)

            rows.forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (i in 0 until 7) {
                        val date = week.getOrNull(i)
                        if (date == null) {
                            Spacer(modifier = Modifier.weight(1f).height(42.dp))
                        } else {
                            val epoch = date.toEpochDay()
                            val fill = cellMap[epoch]?.fillRatio ?: 0f
                            val isToday = epoch == todayEpochDay
                            val dither = when {
                                fill <= 0f -> " "
                                fill < 0.35f -> "░"
                                fill < 0.7f -> "▒"
                                fill < 0.99f -> "▓"
                                else -> "█"
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 42.dp)
                                    .background(if (isToday) palette.ink else Color.Transparent)
                                    .padding(vertical = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "${date.dayOfMonth}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        textDecoration = if (isToday) TextDecoration.Underline else TextDecoration.None
                                    ),
                                    fontWeight = if (isToday || fill > 0f) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isToday) palette.bg else palette.ink
                                )
                                Text(
                                    text = dither,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) palette.bg else palette.dim
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        CliHairline()
    }
}

@Composable
fun MiniHabitSparkline(
    values: List<Float>,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    Canvas(modifier = modifier) {
        if (values.isEmpty()) return@Canvas
        drawLine(
            color = palette.hairline,
            start = Offset(0f, size.height - 1f),
            end = Offset(size.width, size.height - 1f),
            strokeWidth = 1.dp.toPx()
        )
        val stepX = if (values.size <= 1) size.width else size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = size.height - (v.coerceIn(0f, 1f) * (size.height - 3.dp.toPx())) - 1.5.dp.toPx()
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = palette.ink,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}
