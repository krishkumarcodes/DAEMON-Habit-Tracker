package com.showden.daemon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.daemon.domain.StatsCalculator
import com.showden.daemon.domain.StatsRange
import com.showden.daemon.ui.DaemonUiState
import com.showden.daemon.ui.components.CategorySplitSection
import com.showden.daemon.ui.components.CliCalendarSheet
import com.showden.daemon.ui.components.CliEmptyState
import com.showden.daemon.ui.components.CliHairline
import com.showden.daemon.ui.components.CliHeader
import com.showden.daemon.ui.components.CliSectionHeader
import com.showden.daemon.ui.components.CliSegmentedPicker
import com.showden.daemon.ui.components.ContributionHeatmapSection
import com.showden.daemon.ui.components.MiniHabitSparkline
import com.showden.daemon.ui.components.MonthCalendarSection
import com.showden.daemon.ui.components.StatsOverviewBlock
import com.showden.daemon.ui.components.TimeOfDaySpreadSection
import com.showden.daemon.ui.components.WeekdayPerformanceSection
import com.showden.daemon.ui.components.WeeklyBarsSection
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import java.util.Locale

@Composable
fun StatsScreen(
    state: DaemonUiState,
    onSelectRange: (StatsRange) -> Unit,
    onSetCustomRange: (Long, Long) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    val context = LocalContext.current
    val summary = state.statsSummary

    var customPickStage by remember { mutableStateOf(0) } // 0=closed, 1=start, 2=end
    var pendingStartDay by remember { mutableStateOf(state.customStartDay ?: (state.todayEpochDay - 14)) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(bottom = 124.dp)
        ) {
            item(key = "stats_header") {
                CliHeader(
                    path = "stats",
                    username = state.prefs.username,
                    reducedMotion = state.prefs.reducedMotion,
                    actions = {
                        if (summary != null) {
                            IconButton(
                                onClick = {
                                    StatsCalculator.shareReportAsImage(
                                        context = context,
                                        title = "${state.prefs.username}@daemon · range ${state.statsRange.label}",
                                        summary = summary,
                                        palette = palette
                                    )
                                },
                                modifier = Modifier.testTag("share_report_button")
                            ) {
                                DaemonIcon(
                                    iconKey = "share_2",
                                    tint = palette.ink,
                                    modifier = Modifier.size(20.dp),
                                    contentDescription = "Share system report image"
                                )
                            }
                        }
                    }
                )
            }

            item(key = "range_tabs") {
                val ranges = StatsRange.entries
                val labels = listOf("7d", "30d", "90d", "1y", "all", "rng")
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    CliSegmentedPicker(
                        options = labels,
                        selectedIndex = ranges.indexOf(state.statsRange).coerceAtLeast(0),
                        onSelect = { idx ->
                            val picked = ranges[idx]
                            if (picked == StatsRange.CUSTOM) {
                                customPickStage = 1
                            } else {
                                onSelectRange(picked)
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                CliHairline()
            }

            if (summary != null) {
                item(key = "overview") {
                    StatsOverviewBlock(summary, reducedMotion = state.prefs.reducedMotion)
                }

                item(key = "sys_report") {
                    var reportExpanded by remember { mutableStateOf(true) }
                    var typedOnce by rememberSaveable { mutableStateOf(false) }
                    var visibleLineCount by remember { mutableIntStateOf(if (typedOnce || state.prefs.reducedMotion) summary.systemReportLines.size else 0) }
                    LaunchedEffect(summary.systemReportLines, state.prefs.reducedMotion) {
                        if (typedOnce || state.prefs.reducedMotion) {
                            visibleLineCount = summary.systemReportLines.size
                        } else {
                            for (i in 1..summary.systemReportLines.size) {
                                visibleLineCount = i
                                kotlinx.coroutines.delay(90L)
                            }
                            typedOnce = true
                        }
                    }

                    CliSectionHeader(
                        title = "system report",
                        expanded = reportExpanded,
                        onToggle = { reportExpanded = !reportExpanded }
                    )
                    if (reportExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                        ) {
                            summary.systemReportLines.take(visibleLineCount).forEach { line ->
                                Text(
                                    text = "> ${line.lowercase(Locale.ROOT)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.ink,
                                    modifier = Modifier.padding(vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    CliHairline()
                }

                if (!summary.hasEnoughData) {
                    item(key = "insufficient_data") {
                        CliEmptyState(
                            ascii = listOf(
                                "100% |",
                                " 50% |   . .",
                                "  0% +---------",
                                "      mon   sun"
                            ),
                            message = (summary.minimumDataMessage ?: "not enough logs yet for charts.").lowercase(Locale.ROOT)
                        )
                        CliHairline()
                    }
                } else {
                    item(key = "heatmap") {
                        ContributionHeatmapSection(summary.dayCells)
                    }
                    item(key = "weekly_bars") {
                        WeeklyBarsSection(summary.weeklyBars, reducedMotion = state.prefs.reducedMotion)
                    }
                    item(key = "weekday_perf") {
                        WeekdayPerformanceSection(summary.weekdayPerformance, reducedMotion = state.prefs.reducedMotion)
                    }
                    item(key = "time_spread") {
                        TimeOfDaySpreadSection(summary.timeOfDaySpread)
                    }
                    item(key = "cat_split") {
                        CategorySplitSection(summary.categorySplit)
                    }
                    item(key = "month_cal") {
                        MonthCalendarSection(summary.dayCells, state.todayEpochDay)
                    }
                }
            }

            if (state.allActiveHabits.isNotEmpty()) {
                item(key = "per_habit_hdr") {
                    CliSectionHeader(
                        title = "per-daemon",
                        trailing = "${state.allActiveHabits.size}"
                    )
                }
                items(state.allActiveHabits, key = { "st_h_${it.habit.id}" }) { row ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenHabitDetail(row.habit.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                DaemonIcon(
                                    iconKey = row.habit.iconKey,
                                    tint = palette.ink,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.habit.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "up ${row.streak.currentUptime}d · best ${row.streak.bestUptime}d",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.dim,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            MiniHabitSparkline(
                                values = row.recent14DaySparkline,
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(22.dp)
                            )
                        }
                        CliHairline()
                    }
                }
            }
        }
    }

    if (customPickStage == 1) {
        CliCalendarSheet(
            title = "custom start date",
            selectedEpochDay = pendingStartDay,
            todayEpochDay = state.todayEpochDay,
            onSelectDay = { day ->
                pendingStartDay = day
                customPickStage = 2
            },
            onDismiss = { customPickStage = 0 }
        )
    } else if (customPickStage == 2) {
        CliCalendarSheet(
            title = "custom end date",
            selectedEpochDay = state.customEndDay ?: state.todayEpochDay,
            todayEpochDay = state.todayEpochDay,
            onSelectDay = { endDay ->
                onSetCustomRange(pendingStartDay, endDay)
                customPickStage = 0
            },
            onDismiss = { customPickStage = 0 }
        )
    }
}
