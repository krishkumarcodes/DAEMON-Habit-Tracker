package com.showden.daemon.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.daemon.domain.CategorySplitStat
import com.showden.daemon.domain.DayCellStat
import com.showden.daemon.domain.StatsSummary
import com.showden.daemon.domain.TimeSlotStat
import com.showden.daemon.domain.WeekdayStat
import com.showden.daemon.domain.WeeklyBarStat
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StatsOverviewBlock(
    summary: StatsSummary,
    reducedMotion: Boolean = false
) {
    var expanded by remember { mutableStateOf(true) }
    var triggered by remember(summary.startEpochDay, summary.endEpochDay) { mutableStateOf(reducedMotion) }
    LaunchedEffect(summary.startEpochDay, summary.endEpochDay, reducedMotion) {
        triggered = true
    }
    val animDur = if (reducedMotion) 0 else 420
    val rate by animateIntAsState(if (triggered) summary.completionPercent else 0, tween(animDur), label = "st_rate")
    val cur by animateIntAsState(if (triggered) summary.currentBestUptime else 0, tween(animDur), label = "st_cur")
    val best by animateIntAsState(if (triggered) summary.allTimeBestUptime else 0, tween(animDur), label = "st_best")
    val perf by animateIntAsState(if (triggered) summary.perfectDays else 0, tween(animDur), label = "st_perf")
    val runs by animateIntAsState(if (triggered) summary.totalCompletions else 0, tween(animDur), label = "st_runs")

    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(
            title = "overview",
            expanded = expanded,
            onToggle = { expanded = !expanded }
        )
        if (expanded) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                CliKeyValueRow(key = "completion rate", value = "$rate%")
                CliKeyValueRow(key = "current uptime", value = "${cur}d")
                CliKeyValueRow(key = "all-time best", value = "${best}d")
                CliKeyValueRow(key = "perfect days", value = "$perf")
                CliKeyValueRow(key = "total runs", value = "$runs")
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        CliHairline()
    }
}

@Composable
fun ContributionHeatmapSection(dayCells: List<DayCellStat>) {
    val palette = DaemonTheme.palette
    var expanded by remember { mutableStateOf(true) }
    var selectedCell by remember(dayCells) { mutableStateOf(dayCells.lastOrNull()) }

    val displayCells = dayCells.takeLast(140)
    val columns = displayCells.chunked(7)
    val dayAxis = listOf("m", " ", "w", " ", "f", " ", "s")

    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(
            title = "heatmap",
            expanded = expanded,
            onToggle = { expanded = !expanded }
        )
        if (expanded) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val axisWidth = 18.dp
                val axisGap = 6.dp
                val cols = columns.size.coerceAtLeast(1)
                val gridAvail = (maxWidth - axisWidth - axisGap).coerceAtLeast(120.dp)
                val gap = 3.dp
                val cellSize = ((gridAvail - gap * (cols - 1)) / cols).coerceIn(11.dp, 26.dp)
                val colArrangement = if (cols in 1..10 && cellSize * cols + gap * (cols - 1) < gridAvail) {
                    Arrangement.SpaceBetween
                } else {
                    Arrangement.spacedBy(gap)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        dayAxis.forEach { lbl ->
                            Box(
                                modifier = Modifier.width(axisWidth).height(cellSize),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = palette.dim)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(axisGap))
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = colArrangement
                    ) {
                        columns.forEach { col ->
                            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                                for (rowIdx in 0 until 7) {
                                    val cell = col.getOrNull(rowIdx)
                                    if (cell == null) {
                                        Spacer(modifier = Modifier.size(cellSize))
                                    } else {
                                        val fill = when {
                                            cell.fillRatio <= 0f -> palette.hairline.copy(alpha = 0.4f)
                                            cell.fillRatio < 0.4f -> palette.dim.copy(alpha = 0.45f)
                                            cell.fillRatio < 0.8f -> palette.dim
                                            else -> palette.ink
                                        }
                                        val isSelected = selectedCell?.epochDay == cell.epochDay
                                        Box(
                                            modifier = Modifier
                                                .size(cellSize)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(fill)
                                                .then(
                                                    if (isSelected) Modifier.border(1.5.dp, palette.ink, RoundedCornerShape(2.dp))
                                                    else Modifier
                                                )
                                                .clickable { selectedCell = cell }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "less ░ ▒ ▓ █ more",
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
                    text = "note: ${selectedCell?.notes?.joinToString(" | ").orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        }
        CliHairline()
    }
}

@Composable
fun WeeklyBarsSection(
    weeklyBars: List<WeeklyBarStat>,
    reducedMotion: Boolean = false
) {
    val palette = DaemonTheme.palette
    var expanded by remember { mutableStateOf(true) }
    var selectedIdx by remember(weeklyBars) { mutableIntStateOf(weeklyBars.lastIndex.coerceAtLeast(0)) }
    var grown by remember(weeklyBars) { mutableStateOf(reducedMotion) }
    LaunchedEffect(weeklyBars, reducedMotion) { grown = true }
    val growth by animateFloatAsState(
        targetValue = if (grown) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 420),
        label = "weekly_bar_growth"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(
            title = "weekly throughput",
            expanded = expanded,
            onToggle = { expanded = !expanded }
        )
        if (expanded) {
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
                        .pointerInput(weeklyBars) {
                            detectTapGestures { offset ->
                                val count = weeklyBars.size.coerceAtLeast(1)
                                val idx = ((offset.x / size.width) * count).toInt().coerceIn(0, count - 1)
                                selectedIdx = idx
                            }
                        }
                ) {
                    val count = weeklyBars.size.coerceAtLeast(1)
                    val slotW = size.width / count
                    val barW = (slotW * 0.52f).coerceAtLeast(6f)
                    val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    // Subtle baseline + mid axis hairline
                    drawLine(
                        color = palette.hairline.copy(alpha = 0.45f),
                        start = Offset(0f, size.height * 0.5f),
                        end = Offset(size.width, size.height * 0.5f),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = palette.hairline.copy(alpha = 0.65f),
                        start = Offset(0f, size.height - 1f),
                        end = Offset(size.width, size.height - 1f),
                        strokeWidth = 1.dp.toPx()
                    )
                    weeklyBars.forEachIndexed { idx, bar ->
                        val x = idx * slotW + (slotW - barW) / 2f
                        val h = (bar.ratio * growth * size.height).coerceAtLeast(2.dp.toPx())
                        drawRoundRect(
                            color = if (idx == selectedIdx || bar.ratio >= 0.7f) palette.ink else palette.dim,
                            topLeft = Offset(x, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = radius
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 34.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val total = weeklyBars.size
                val step = when {
                    total <= 4 -> 1
                    else -> 2
                }
                weeklyBars.forEachIndexed { idx, bar ->
                    val show = idx == 0 || idx == weeklyBars.lastIndex || (idx % step == 0 && idx < weeklyBars.lastIndex - 1)
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (show) {
                            Text(
                                text = bar.label.lowercase(Locale.ROOT),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.dim,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            weeklyBars.getOrNull(selectedIdx)?.let { sel ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "week ${sel.label.lowercase(Locale.ROOT)} · ${sel.completed}/${sel.scheduled} done (${(sel.ratio * 100).toInt()}%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        }
        CliHairline()
    }
}

@Composable
fun WeekdayPerformanceSection(
    stats: List<WeekdayStat>,
    reducedMotion: Boolean = false
) {
    val palette = DaemonTheme.palette
    var expanded by remember { mutableStateOf(true) }
    var selectedWeekday by remember(stats) { mutableStateOf<WeekdayStat?>(null) }
    var grown by remember(stats) { mutableStateOf(reducedMotion) }
    LaunchedEffect(stats, reducedMotion) { grown = true }
    val growth by animateFloatAsState(
        targetValue = if (grown) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 420),
        label = "weekday_bar_growth"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(
            title = "weekday performance",
            expanded = expanded,
            onToggle = { expanded = !expanded }
        )
        if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            stats.forEach { day ->
                val isSel = selectedWeekday?.dayOfWeek == day.dayOfWeek
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedWeekday = day },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${(day.ratio * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSel) palette.ink else palette.dim,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height((64f * day.ratio * growth).coerceAtLeast(2f).dp)
                                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                .background(if (day.ratio >= 0.7f || isSel) palette.ink else palette.dim)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = day.shortLabel.lowercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSel) palette.ink else palette.dim,
                        maxLines = 1
                    )
                }
            }
        }
        selectedWeekday?.let { sel ->
            Text(
                text = "${sel.dayOfWeek.name.lowercase(Locale.ROOT)} · ${sel.count}/${sel.scheduledCount} completed (${(sel.ratio * 100).toInt()}%)",
                style = MaterialTheme.typography.bodySmall,
                color = palette.dim,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        }
        CliHairline()
    }
}

@Composable
fun TimeOfDaySpreadSection(slots: List<TimeSlotStat>) {
    val palette = DaemonTheme.palette
    var expanded by remember { mutableStateOf(true) }
    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(
            title = "time of day",
            expanded = expanded,
            onToggle = { expanded = !expanded }
        )
        if (expanded) {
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
        }
        CliHairline()
    }
}

@Composable
fun CategorySplitSection(items: List<CategorySplitStat>) {
    val palette = DaemonTheme.palette
    if (items.isEmpty()) return
    var expanded by remember { mutableStateOf(true) }
    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(
            title = "category split",
            expanded = expanded,
            onToggle = { expanded = !expanded }
        )
        if (expanded) {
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
        }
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
    var expanded by remember { mutableStateOf(true) }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    val cellMap = remember(dayCells) { dayCells.associateBy { it.epochDay } }

    Column(modifier = Modifier.fillMaxWidth()) {
        CliSectionHeader(
            title = "month calendar",
            expanded = expanded,
            onToggle = { expanded = !expanded }
        )
        if (expanded) {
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
                            val dotColor = when {
                                fill <= 0f -> Color.Transparent
                                fill < 0.35f -> palette.hairline
                                fill < 0.7f -> palette.dim.copy(alpha = 0.65f)
                                fill < 0.99f -> palette.dim
                                else -> palette.ink
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 40.dp)
                                    .padding(vertical = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 26.dp, height = 22.dp)
                                        .background(
                                            if (isToday) palette.ink else Color.Transparent,
                                            RoundedCornerShape(4.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${date.dayOfMonth}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isToday || fill > 0f) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isToday) palette.bg else palette.ink
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(if (fill >= 0.99f) 10.dp else 5.dp)
                                        .height(3.dp)
                                        .background(dotColor, RoundedCornerShape(2.dp))
                                )
                            }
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
