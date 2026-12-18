package com.showden.daemon.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.daemon.domain.CommandParser
import com.showden.daemon.ui.DaemonUiState
import com.showden.daemon.ui.HabitRowUi
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import com.showden.daemon.ui.theme.DaemonThemeId
import java.util.Locale

private enum class QuickActionPage(val title: String) {
    MAIN("quick actions"),
    PICK_COMPLETE("complete a habit"),
    PICK_TIMER("start a timer"),
    PICK_TIMER_MINS("choose duration"),
    PICK_SKIP("skip today"),
    PICK_THEME("change theme")
}

@Composable
fun CommandBarSheet(
    state: DaemonUiState,
    outputMessage: String?,
    onExecute: (String) -> Unit,
    onCompleteHabit: (HabitRowUi) -> Unit,
    onSkipHabit: (HabitRowUi) -> Unit,
    onStartTimer: (Long, Int?) -> Unit,
    onOpenNewHabit: () -> Unit,
    onOpenStats: () -> Unit,
    onSelectTheme: (DaemonThemeId) -> Unit,
    onExportBackup: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = DaemonTheme.palette
    var input by remember { mutableStateOf("") }
    var page by remember { mutableStateOf(QuickActionPage.MAIN) }
    var selectedTimerHabit by remember { mutableStateOf<HabitRowUi?>(null) }
    var showAdvanced by remember { mutableStateOf(false) }

    val preview = remember(input, state.allActiveHabits) {
        CommandParser.previewPlainAction(input, state.allActiveHabits)
    }

    BackHandler(enabled = page != QuickActionPage.MAIN) {
        page = when (page) {
            QuickActionPage.PICK_TIMER_MINS -> QuickActionPage.PICK_TIMER
            else -> QuickActionPage.MAIN
        }
    }

    CliBottomSheet(
        title = page.title,
        onBack = if (page != QuickActionPage.MAIN) {
            {
                page = when (page) {
                    QuickActionPage.PICK_TIMER_MINS -> QuickActionPage.PICK_TIMER
                    else -> QuickActionPage.MAIN
                }
            }
        } else null,
        onDismiss = onDismiss
    ) {
        when (page) {
            QuickActionPage.MAIN -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CliInput(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = "what do you want to do?",
                        prompt = ">",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (input.isNotBlank()) {
                                onExecute(input)
                                input = ""
                            }
                        }),
                        modifier = Modifier.weight(1f),
                        testTag = "command_bar_input"
                    )
                    if (input.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        CliButton(
                            text = "run",
                            primary = true,
                            onClick = {
                                onExecute(input)
                                input = ""
                            },
                            testTag = "command_bar_send"
                        )
                    }
                }

                if (preview != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (preview.isRunnable) palette.ink else palette.hairline, RoundedCornerShape(2.dp))
                            .background(palette.surface)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "> ${preview.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.ink
                            )
                            Text(
                                text = preview.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.dim
                            )
                        }
                        if (preview.isRunnable) {
                            Spacer(modifier = Modifier.width(8.dp))
                            CliButton(
                                text = "run",
                                primary = true,
                                onClick = {
                                    onExecute(input)
                                    input = ""
                                }
                            )
                        }
                    }
                }

                if (!outputMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                            .background(palette.surface)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = outputMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.ink
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                CliHairline()

                val actions = listOf(
                    Triple("circle_check", "complete a habit", "mark any habit done for today") to {
                        page = QuickActionPage.PICK_COMPLETE
                    },
                    Triple("plus", "add a habit", "create a new daily, timed, or quit habit") to {
                        onDismiss()
                        onOpenNewHabit()
                    },
                    Triple("timer", "start a timer", "launch focus, breathe, workout or other session") to {
                        page = QuickActionPage.PICK_TIMER
                    },
                    Triple("skip_forward", "skip today", "pause a habit for today without losing uptime") to {
                        page = QuickActionPage.PICK_SKIP
                    },
                    Triple("chart_bar", "see my stats", "open charts, streaks and weekly report") to {
                        onDismiss()
                        onOpenStats()
                    },
                    Triple("sliders_horizontal", "change theme", "switch between dark, light, or system") to {
                        page = QuickActionPage.PICK_THEME
                    },
                    Triple("download", "back up", "save a full json backup to your device") to {
                        onDismiss()
                        onExportBackup()
                    }
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(actions) { (spec, onTap) ->
                        val (iconKey, title, subtitle) = spec
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onTap)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    DaemonIcon(
                                        iconKey = iconKey,
                                        tint = palette.ink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.dim,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                DaemonIcon(
                                    iconKey = "chevron_right",
                                    tint = palette.dim,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            CliHairline()
                        }
                    }

                    item(key = "advanced_toggle") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { showAdvanced = !showAdvanced }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "advanced (raw syntax)",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.dim
                            )
                            DaemonIcon(
                                iconKey = if (showAdvanced) "chevron_down" else "chevron_right",
                                tint = palette.dim,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (showAdvanced) {
                        items(CommandParser.quickChips) { chip ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        input = chip
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("> ", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                                    Text(chip, style = MaterialTheme.typography.bodySmall, color = palette.ink)
                                }
                                CliHairline()
                            }
                        }
                    }
                }
            }

            QuickActionPage.PICK_COMPLETE -> {
                val pending = state.allActiveHabits.filter { it.log?.isCompleted != true }
                val list = pending.ifEmpty { state.allActiveHabits }
                if (list.isEmpty()) {
                    CliEmptyState(
                        ascii = listOf("[ 0 habits ]"),
                        message = "no active habits yet. add one first.",
                        actionLabel = "add a habit",
                        onAction = {
                            onDismiss()
                            onOpenNewHabit()
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(list, key = { "qa_done_${it.habit.id}" }) { row ->
                            QuickHabitPickRow(
                                row = row,
                                trailing = if (row.log?.isCompleted == true) "[done]" else "[complete]",
                                onClick = {
                                    onCompleteHabit(row)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }

            QuickActionPage.PICK_TIMER -> {
                if (state.allActiveHabits.isEmpty()) {
                    CliEmptyState(
                        ascii = listOf("[ 0 habits ]"),
                        message = "create a habit first to start a session."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(state.allActiveHabits, key = { "qa_tm_${it.habit.id}" }) { row ->
                            QuickHabitPickRow(
                                row = row,
                                trailing = ">",
                                onClick = {
                                    selectedTimerHabit = row
                                    page = QuickActionPage.PICK_TIMER_MINS
                                }
                            )
                        }
                    }
                }
            }

            QuickActionPage.PICK_TIMER_MINS -> {
                val h = selectedTimerHabit
                if (h != null) {
                    Text(
                        text = h.habit.name.lowercase(Locale.ROOT),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val presets = listOf(5, 10, 15, 25, 45)
                    presets.forEach { mins ->
                        CliMenuRow(
                            label = "$mins minutes",
                            trailing = "[start]",
                            onClick = {
                                onDismiss()
                                onStartTimer(h.habit.id, mins)
                            }
                        )
                    }
                }
            }

            QuickActionPage.PICK_SKIP -> {
                val list = state.allActiveHabits.filter { it.log?.isSkipped != true }
                if (list.isEmpty()) {
                    CliEmptyState(
                        ascii = listOf("[ nothing to skip ]"),
                        message = "no scheduled habits left to skip."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(list, key = { "qa_sk_${it.habit.id}" }) { row ->
                            QuickHabitPickRow(
                                row = row,
                                trailing = "[skip]",
                                onClick = {
                                    onSkipHabit(row)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }

            QuickActionPage.PICK_THEME -> {
                val current = DaemonThemeId.fromId(state.prefs.themeId)
                DaemonThemeId.entries.forEach { tid ->
                    CliMenuRow(
                        label = tid.label.lowercase(Locale.ROOT),
                        detail = if (tid == current) "active" else null,
                        trailing = if (tid == current) "[■]" else "[ ]",
                        onClick = {
                            onSelectTheme(tid)
                            onDismiss()
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun QuickHabitPickRow(
    row: HabitRowUi,
    trailing: String,
    onClick: () -> Unit
) {
    val palette = DaemonTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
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
                    text = "${row.habit.category.lowercase(Locale.ROOT)} · ${row.streak.currentUptime}d uptime",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = palette.ink
            )
        }
        CliHairline()
    }
}
