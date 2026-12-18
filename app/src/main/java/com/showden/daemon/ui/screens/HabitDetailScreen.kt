package com.showden.daemon.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.data.prefs.WeekStartDay
import com.showden.daemon.domain.StatsCalculator
import com.showden.daemon.ui.DaemonViewModel
import com.showden.daemon.ui.components.CliEmptyState
import com.showden.daemon.ui.components.CliHairline
import com.showden.daemon.ui.components.CliHoldDestructiveButton
import com.showden.daemon.ui.components.CliSectionHeader
import com.showden.daemon.ui.components.ContributionHeatmapSection
import com.showden.daemon.ui.components.MonthCalendarSection
import com.showden.daemon.ui.components.StatsOverviewBlock
import com.showden.daemon.ui.components.WeekdayPerformanceSection
import com.showden.daemon.ui.components.WeeklyBarsSection
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import java.time.LocalDate
import java.util.Locale

@Composable
fun HabitDetailScreen(
    habitId: Long,
    viewModel: DaemonViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val palette = DaemonTheme.palette
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val habit by viewModel.repo.observeHabit(habitId).collectAsStateWithLifecycle(initialValue = null)
    val logs by viewModel.repo.observeLogsForHabit(habitId).collectAsStateWithLifecycle(initialValue = emptyList())

    val h = habit
    val summary = remember(
        h,
        logs,
        state.statsRange,
        state.customStartDay,
        state.customEndDay,
        state.todayEpochDay,
        state.stats.shieldProtectedDaysCsv,
        state.prefs.vacationMode,
        state.prefs.weekStart
    ) {
        if (h == null) null else {
            val protectedDays = state.stats.shieldProtectedDaysCsv.split(',').mapNotNull { it.toLongOrNull() }.toSet()
            StatsCalculator.compute(
                habits = listOf(h),
                logs = logs,
                range = state.statsRange,
                customStartDay = state.customStartDay,
                customEndDay = state.customEndDay,
                todayEpochDay = state.todayEpochDay,
                vacationMode = state.prefs.vacationMode,
                shieldProtectedDays = protectedDays,
                weekStartDay = WeekStartDay.fromName(state.prefs.weekStart),
                filterHabitId = h.id
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            item(key = "detail_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        DaemonIcon(
                            iconKey = "arrow_left",
                            tint = palette.ink,
                            modifier = Modifier.size(20.dp),
                            contentDescription = "Back"
                        )
                    }
                    if (h != null) {
                        DaemonIcon(
                            iconKey = h.iconKey,
                            tint = palette.ink,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = h.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${h.category.lowercase(Locale.ROOT)} · ${h.type.label.lowercase(Locale.ROOT)} · ${h.scheduleType.label.lowercase(Locale.ROOT)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.dim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (summary != null && h != null) {
                        IconButton(onClick = {
                            StatsCalculator.shareReportAsImage(context, "daemon: ${h.name}", summary, palette)
                        }) {
                            DaemonIcon(
                                iconKey = "share_2",
                                tint = palette.ink,
                                modifier = Modifier.size(20.dp),
                                contentDescription = "Share daemon report"
                            )
                        }
                    }
                }
                CliHairline()
            }

            if (h != null && h.note.isNotBlank()) {
                item(key = "detail_note") {
                    Text(
                        text = "> ${h.note}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.ink,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                    CliHairline()
                }
            }

            if (h != null && h.type == HabitType.QUIT) {
                item(key = "quit_reset") {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        CliHoldDestructiveButton(
                            text = "reset clean counter",
                            onConfirm = { viewModel.resetQuitHabit(h) }
                        )
                    }
                    CliHairline()
                }
            }

            if (summary != null) {
                item(key = "detail_overview") {
                    StatsOverviewBlock(summary)
                }
                if (!summary.hasEnoughData) {
                    item(key = "detail_empty") {
                        CliEmptyState(
                            ascii = listOf(
                                "100% |",
                                " 50% |   . .",
                                "  0% +---------"
                            ),
                            message = (summary.minimumDataMessage ?: "need more completions.").lowercase(Locale.ROOT)
                        )
                        CliHairline()
                    }
                } else {
                    item(key = "detail_heatmap") { ContributionHeatmapSection(summary.dayCells) }
                    item(key = "detail_weekly") { WeeklyBarsSection(summary.weeklyBars) }
                    item(key = "detail_weekday") { WeekdayPerformanceSection(summary.weekdayPerformance) }
                    item(key = "detail_month") { MonthCalendarSection(summary.dayCells, state.todayEpochDay) }
                }
            }

            item(key = "detail_history_hdr") {
                CliSectionHeader(title = "history & notes", trailing = "${logs.size}")
            }

            items(logs.take(60), key = { it.id }) { log ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = LocalDate.ofEpochDay(log.epochDay).toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.ink
                            )
                            Text(
                                text = when {
                                    log.isCompleted -> "completed (+${log.xpAwarded}xp)"
                                    log.isSkipped -> "skipped"
                                    else -> "logged ${log.value}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (log.isCompleted) palette.ink else palette.dim
                            )
                        }
                        if (log.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = log.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.dim
                            )
                        }
                    }
                    CliHairline()
                }
            }
        }
    }
}
