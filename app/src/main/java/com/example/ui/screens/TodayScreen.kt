package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.HabitEntity
import com.example.data.db.HabitType
import com.example.data.db.RoutineEntity
import com.example.data.prefs.RowDensity
import com.example.ui.DaemonUiState
import com.example.ui.HabitRowUi
import com.example.ui.RoutineRowUi
import com.example.ui.components.CliBottomSheet
import com.example.ui.components.CliButton
import com.example.ui.components.CliCalendarSheet
import com.example.ui.components.CliCheckbox
import com.example.ui.components.CliDialog
import com.example.ui.components.CliEmptyState
import com.example.ui.components.CliHairline
import com.example.ui.components.CliHeader
import com.example.ui.components.CliHoldDestructiveButton
import com.example.ui.components.CliInput
import com.example.ui.components.CliMenuRow
import com.example.ui.components.CliSectionHeader
import com.example.ui.components.DaemonCoreDotMatrix
import com.example.ui.icons.DaemonIcon
import com.example.ui.theme.DaemonTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodayScreen(
    state: DaemonUiState,
    pulseTick: Long,
    ascendedBurstTick: Long,
    onOpenCommandBar: () -> Unit,
    onSelectDay: (Long) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onJumpToDate: (Long) -> Unit,
    onTapHabit: (HabitRowUi) -> Unit,
    onSwipeComplete: (HabitRowUi) -> Unit,
    onSwipeSkip: (HabitRowUi) -> Unit,
    onOpenTimer: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onTogglePause: (HabitEntity) -> Unit,
    onArchiveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onResetQuitHabit: (HabitEntity) -> Unit,
    onSaveNote: (Long, Long, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onMoveHabitInSection: (List<HabitRowUi>, Int, Int) -> Unit,
    onRunRoutine: (Long) -> Unit,
    onEditRoutine: (RoutineEntity) -> Unit,
    onOpenNewHabit: () -> Unit,
    onBrowseLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    val haptic = LocalHapticFeedback.current
    val density = RowDensity.fromName(state.prefs.rowDensity)

    var reorderMode by remember { mutableStateOf(false) }
    var collapsedSections by remember { mutableStateOf(setOf<String>()) }
    var showCalendarSheet by remember { mutableStateOf(false) }
    var contextHabitRow by remember { mutableStateOf<HabitRowUi?>(null) }
    var noteTargetRow by remember { mutableStateOf<HabitRowUi?>(null) }
    var deleteTarget by remember { mutableStateOf<HabitEntity?>(null) }
    var resetQuitTarget by remember { mutableStateOf<HabitEntity?>(null) }

    fun toggleSection(key: String) {
        collapsedSections = if (collapsedSections.contains(key)) {
            collapsedSections - key
        } else {
            collapsedSections + key
        }
    }

    val dayRatios = remember(state.statsSummary?.dayCells) {
        state.statsSummary?.dayCells?.associate { it.epochDay to it.fillRatio }.orEmpty()
    }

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
            contentPadding = PaddingValues(bottom = 108.dp)
        ) {
            // CLI Header
            item(key = "header") {
                CliHeader(
                    path = "today",
                    username = state.prefs.username,
                    reducedMotion = state.prefs.reducedMotion,
                    actions = {
                        if (state.prefs.vacationMode) {
                            Box(
                                modifier = Modifier
                                    .border(1.dp, palette.ink, RoundedCornerShape(2.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("vac", style = MaterialTheme.typography.labelSmall, color = palette.ink)
                            }
                        }
                        IconButton(
                            onClick = { reorderMode = !reorderMode },
                            modifier = Modifier.testTag("toggle_reorder_button")
                        ) {
                            DaemonIcon(
                                iconKey = if (reorderMode) "check" else "square_pen",
                                tint = palette.ink,
                                modifier = Modifier.size(20.dp),
                                contentDescription = if (reorderMode) "Finish reordering" else "Reorder daemons"
                            )
                        }
                        IconButton(
                            onClick = onOpenCommandBar,
                            modifier = Modifier.testTag("open_command_bar")
                        ) {
                            DaemonIcon(
                                iconKey = "terminal",
                                tint = palette.ink,
                                modifier = Modifier.size(20.dp),
                                contentDescription = "Open command prompt"
                            )
                        }
                    }
                )
            }

            // Bare dot-matrix Core readout
            item(key = "core_panel") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DaemonCoreDotMatrix(
                        percent = state.corePercent,
                        stage = state.coreStage,
                        state = state.coreState,
                        skinId = state.prefs.selectedCoreSkin,
                        palette = palette,
                        reducedMotion = state.prefs.reducedMotion,
                        pulseTick = pulseTick,
                        ascendedBurstTick = ascendedBurstTick,
                        modifier = Modifier.size(116.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${state.corePercent}%",
                                style = MaterialTheme.typography.displayLarge,
                                color = palette.ink
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = state.coreState.label.lowercase(Locale.ROOT),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.dim,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${state.coreStage.label.lowercase(Locale.ROOT)} core",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.dim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "lv ${state.levelProgress.level} · ${state.levelProgress.currentLevelXp}/${state.levelProgress.xpForNextLevel} xp · up ${state.totalUptimeDisplay}d · sh ${state.shields}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.dim,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                CliHairline()
            }

            // Daily Quest Strip
            if (state.dailyQuestHabit != null) {
                item(key = "daily_quest") {
                    val q = state.dailyQuestHabit
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(enabled = state.isSelectedDayEditable) { onTapHabit(q) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    if (state.dailyQuestClaimed) Color.Transparent else palette.ink,
                                    RoundedCornerShape(2.dp)
                                )
                                .border(1.dp, palette.ink, RoundedCornerShape(2.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (state.dailyQuestClaimed) "cleared" else "quest",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (state.dailyQuestClaimed) palette.dim else palette.bg
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = q.habit.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (state.dailyQuestClaimed) palette.dim else palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier.width(56.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = "+20xp",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (state.dailyQuestClaimed) palette.dim else palette.ink
                            )
                        }
                    }
                    CliHairline()
                }
            }

            // Week Strip (borderless 7 equal columns + custom calendar)
            item(key = "week_strip") {
                val selectedDate = LocalDate.ofEpochDay(state.selectedEpochDay)
                val dateLabel = selectedDate
                    .format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))
                    .lowercase(Locale.ROOT)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = { onShiftWeek(-1) }) {
                            DaemonIcon(
                                iconKey = "chevron_left",
                                tint = palette.dim,
                                modifier = Modifier.size(18.dp),
                                contentDescription = "Previous week"
                            )
                        }
                        Text(
                            text = if (state.selectedEpochDay == state.todayEpochDay) "today · $dateLabel" else dateLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isSelectedDayFuture) palette.dim else palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IconButton(onClick = { onShiftWeek(1) }) {
                            DaemonIcon(
                                iconKey = "chevron_right",
                                tint = palette.dim,
                                modifier = Modifier.size(18.dp),
                                contentDescription = "Next week"
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.selectedEpochDay != state.todayEpochDay) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable(role = Role.Button) { onJumpToDate(state.todayEpochDay) }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "[today]",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.ink
                                )
                            }
                        }
                        IconButton(
                            onClick = { showCalendarSheet = true },
                            modifier = Modifier.testTag("open_calendar_sheet")
                        ) {
                            DaemonIcon(
                                iconKey = "calendar",
                                tint = palette.ink,
                                modifier = Modifier.size(20.dp),
                                contentDescription = "Open calendar"
                            )
                        }
                    }
                }

                var dragAccum by remember { mutableFloatStateOf(0f) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dragAccum > 60f) onShiftWeek(-1)
                                    else if (dragAccum < -60f) onShiftWeek(1)
                                    dragAccum = 0f
                                },
                                onDragCancel = { dragAccum = 0f },
                                onHorizontalDrag = { _, delta -> dragAccum += delta }
                            )
                        }
                ) {
                    state.weekStrip.forEach { cell ->
                        val dither = when {
                            cell.fillRatio <= 0f -> " "
                            cell.fillRatio < 0.35f -> "░"
                            cell.fillRatio < 0.7f -> "▒"
                            cell.fillRatio < 0.99f -> "▓"
                            else -> "█"
                        }
                        val inverted = cell.isSelected
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 56.dp)
                                .background(if (inverted) palette.ink else Color.Transparent)
                                .clickable { onSelectDay(cell.epochDay) }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = cell.dayLetter.lowercase(Locale.ROOT),
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    inverted -> palette.bg
                                    cell.isFuture -> palette.dim.copy(alpha = 0.55f)
                                    else -> palette.dim
                                }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = cell.dayNumber,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (cell.isToday) TextDecoration.Underline else TextDecoration.None
                                ),
                                fontWeight = if (cell.isToday || cell.isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    inverted -> palette.bg
                                    cell.isFuture -> palette.dim.copy(alpha = 0.55f)
                                    else -> palette.ink
                                }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = dither,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (inverted) palette.bg else palette.dim
                            )
                        }
                    }
                }

                if (!state.isSelectedDayEditable) {
                    Text(
                        text = if (state.isSelectedDayFuture) {
                            "read-only: future cycles locked"
                        } else {
                            "read-only: cycles older than 7 days locked"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.dim,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                CliHairline()
            }

            // Empty state
            val anyScheduled = state.morningHabits.isNotEmpty() ||
                state.afternoonHabits.isNotEmpty() ||
                state.eveningHabits.isNotEmpty() ||
                state.anytimeHabits.isNotEmpty()

            if (!anyScheduled && state.routineRows.isEmpty()) {
                item(key = "empty_today") {
                    CliEmptyState(
                        ascii = listOf(
                            "+-------------+",
                            "| [ ] standby |",
                            "| 0 daemons   |",
                            "+-------------+"
                        ),
                        message = "no daemons scheduled for this cycle.",
                        actionLabel = "new daemon",
                        onAction = onOpenNewHabit
                    )
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        CliButton(
                            text = "browse library",
                            onClick = onBrowseLibrary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Routines section
            if (state.routineRows.isNotEmpty()) {
                item(key = "sec_routines") {
                    CliSectionHeader(
                        title = "routines",
                        trailing = "${state.routineRows.size}",
                        expanded = !collapsedSections.contains("routines"),
                        onToggle = { toggleSection("routines") }
                    )
                }
                if (!collapsedSections.contains("routines")) {
                    itemsIndexed(state.routineRows, key = { _, r -> "rt_${r.routine.id}" }) { _, rRow ->
                        RoutineTerminalRow(
                            rRow = rRow,
                            onRun = { onRunRoutine(rRow.routine.id) },
                            onEdit = { onEditRoutine(rRow.routine) }
                        )
                    }
                }
            }

            // Habit Sections
            val sections = listOf(
                "morning" to state.morningHabits,
                "afternoon" to state.afternoonHabits,
                "evening" to state.eveningHabits,
                "anytime" to state.anytimeHabits
            )
            sections.forEach { (title, list) ->
                if (list.isNotEmpty()) {
                    val done = list.count { it.log?.isCompleted == true }
                    item(key = "sec_$title") {
                        CliSectionHeader(
                            title = title,
                            trailing = "$done/${list.size}",
                            expanded = !collapsedSections.contains(title),
                            onToggle = { toggleSection(title) }
                        )
                    }
                    if (!collapsedSections.contains(title)) {
                        itemsIndexed(list, key = { _, row -> "h_${row.habit.id}" }) { index, row ->
                            HabitTerminalRow(
                                row = row,
                                editable = state.isSelectedDayEditable,
                                density = density,
                                reducedMotion = state.prefs.reducedMotion,
                                reorderMode = reorderMode,
                                canMoveUp = index > 0,
                                canMoveDown = index < list.lastIndex,
                                onTap = {
                                    if (state.prefs.hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    if (row.habit.type == HabitType.TIMER && row.log?.isCompleted != true) {
                                        onOpenTimer(row.habit.id)
                                    } else {
                                        onTapHabit(row)
                                    }
                                },
                                onSwipeComplete = {
                                    if (state.prefs.hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onSwipeComplete(row)
                                },
                                onSwipeSkip = { onSwipeSkip(row) },
                                onLongPress = { contextHabitRow = row },
                                onMoveUp = { onMoveHabitInSection(list, index, index - 1) },
                                onMoveDown = { onMoveHabitInSection(list, index, index + 1) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCalendarSheet) {
        CliCalendarSheet(
            title = "jump to date",
            selectedEpochDay = state.selectedEpochDay,
            todayEpochDay = state.todayEpochDay,
            dayRatios = dayRatios,
            onSelectDay = { day ->
                onJumpToDate(day)
                showCalendarSheet = false
            },
            onDismiss = { showCalendarSheet = false }
        )
    }

    // Long-press context sheet
    contextHabitRow?.let { row ->
        CliBottomSheet(
            title = row.habit.name,
            onDismiss = { contextHabitRow = null }
        ) {
            Text(
                text = "${row.habit.category.lowercase(Locale.ROOT)} · ${row.streak.currentUptime}d uptime",
                style = MaterialTheme.typography.bodySmall,
                color = palette.dim
            )
            Spacer(modifier = Modifier.height(10.dp))
            CliHairline()

            if (row.habit.type == HabitType.TIMER) {
                CliMenuRow(
                    label = "open focus timer",
                    trailing = ">",
                    onClick = {
                        contextHabitRow = null
                        onOpenTimer(row.habit.id)
                    }
                )
            }
            if (row.habit.type == HabitType.QUIT) {
                CliMenuRow(
                    label = "reset clean counter",
                    trailing = ">",
                    onClick = {
                        contextHabitRow = null
                        resetQuitTarget = row.habit
                    }
                )
            }
            CliMenuRow(
                label = "view stats & history",
                trailing = ">",
                onClick = {
                    contextHabitRow = null
                    onOpenHabitDetail(row.habit.id)
                }
            )
            CliMenuRow(
                label = "add / edit daily note",
                trailing = ">",
                onClick = {
                    contextHabitRow = null
                    noteTargetRow = row
                }
            )
            CliMenuRow(
                label = "edit daemon",
                trailing = ">",
                onClick = {
                    contextHabitRow = null
                    onEditHabit(row.habit)
                }
            )
            CliMenuRow(
                label = if (row.habit.isPaused) "resume daemon" else "pause daemon",
                trailing = ">",
                onClick = {
                    contextHabitRow = null
                    onTogglePause(row.habit)
                }
            )
            CliMenuRow(
                label = "archive daemon",
                trailing = ">",
                onClick = {
                    contextHabitRow = null
                    onArchiveHabit(row.habit)
                }
            )
            Spacer(modifier = Modifier.height(14.dp))
            CliHoldDestructiveButton(
                text = "delete daemon",
                onConfirm = {
                    contextHabitRow = null
                    onDeleteHabit(row.habit.id)
                }
            )
        }
    }

    noteTargetRow?.let { row ->
        var noteText by remember(row) { mutableStateOf(row.log?.note ?: "") }
        CliDialog(
            title = "note: ${row.habit.name}",
            onDismiss = { noteTargetRow = null }
        ) {
            CliInput(
                value = noteText,
                onValueChange = { noteText = it },
                placeholder = "cycle note…",
                singleLine = false,
                maxLines = 4
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CliButton(
                    text = "cancel",
                    onClick = { noteTargetRow = null },
                    modifier = Modifier.weight(1f)
                )
                CliButton(
                    text = "save",
                    primary = true,
                    onClick = {
                        onSaveNote(row.habit.id, state.selectedEpochDay, noteText)
                        noteTargetRow = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    deleteTarget?.let { h ->
        CliDialog(
            title = "delete daemon",
            onDismiss = { deleteTarget = null }
        ) {
            Text(
                text = "delete '${h.name}' and all logged cycles?",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.dim
            )
            Spacer(modifier = Modifier.height(16.dp))
            CliHoldDestructiveButton(
                text = "delete '${h.name}'",
                onConfirm = {
                    onDeleteHabit(h.id)
                    deleteTarget = null
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            CliButton(
                text = "cancel",
                onClick = { deleteTarget = null },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    resetQuitTarget?.let { h ->
        CliDialog(
            title = "reset quit timer",
            onDismiss = { resetQuitTarget = null }
        ) {
            Text(
                text = "reset clean streak for '${h.name}' back to 0d? every reset is a fresh start.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.dim
            )
            Spacer(modifier = Modifier.height(16.dp))
            CliHoldDestructiveButton(
                text = "reset clean counter",
                onConfirm = {
                    onResetQuitHabit(h)
                    resetQuitTarget = null
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            CliButton(
                text = "cancel",
                onClick = { resetQuitTarget = null },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RoutineTerminalRow(
    rRow: RoutineRowUi,
    onRun: () -> Unit,
    onEdit: () -> Unit
) {
    val palette = DaemonTheme.palette
    val allDone = rRow.habits.isNotEmpty() && rRow.completedCount == rRow.habits.size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.bg)
            .combinedClickable(
                onClick = onRun,
                onLongClick = onEdit
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 32dp state
            Box(
                modifier = Modifier.width(32.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = if (allDone) "[■]" else "[>]",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (allDone) palette.dim else palette.ink
                )
            }
            // 24dp icon
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                DaemonIcon(
                    iconKey = rRow.routine.iconKey,
                    tint = palette.ink,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rRow.routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${rRow.completedCount}/${rRow.habits.size} steps · ${rRow.routine.timeOfDay.label.lowercase(Locale.ROOT)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier.width(56.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "[run]",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink,
                    maxLines = 1
                )
            }
        }
        CliHairline()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun HabitTerminalRow(
    row: HabitRowUi,
    editable: Boolean,
    density: RowDensity,
    reducedMotion: Boolean,
    reorderMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onTap: () -> Unit,
    onSwipeComplete: () -> Unit,
    onSwipeSkip: () -> Unit,
    onLongPress: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val palette = DaemonTheme.palette
    val completed = row.log?.isCompleted == true
    val skipped = row.log?.isSkipped == true
    val isCountOrAmount = row.habit.type == HabitType.COUNT || row.habit.type == HabitType.AMOUNT

    val strikeProgress by animateFloatAsState(
        targetValue = if (completed) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 180),
        label = "habit_strike"
    )

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (!editable || reorderMode) return@rememberSwipeToDismissBoxState false
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onSwipeComplete()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeSkip()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = editable && !reorderMode,
        enableDismissFromEndToStart = editable && !reorderMode,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.ink)
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "complete",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.bg
                        )
                    }
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.surface)
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = "skip",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink
                        )
                    }
                }
                SwipeToDismissBoxValue.Settled -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.bg)
                    )
                }
            }
        }
    ) {
        val rowBg = if (completed || skipped) palette.surface else palette.bg
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .combinedClickable(
                    enabled = editable && !reorderMode,
                    onClick = onTap,
                    onLongClick = onLongPress
                )
                .testTag("habit_row_${row.habit.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 20.dp, vertical = density.verticalPaddingDp.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 32dp state
                CliCheckbox(
                    checked = completed,
                    skipped = skipped,
                    onClick = null,
                    modifier = Modifier.width(32.dp)
                )

                // 24dp Lucide icon
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DaemonIcon(
                        iconKey = row.habit.iconKey,
                        tint = if (completed || skipped) palette.dim else palette.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 12dp gap
                Spacer(modifier = Modifier.width(12.dp))

                // Title (1 line) + dim subtitle
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (completed || skipped) palette.dim else palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.drawWithContent {
                            drawContent()
                            if (strikeProgress > 0.01f) {
                                val y = size.height * 0.52f
                                drawLine(
                                    color = palette.dim,
                                    start = Offset(0f, y),
                                    end = Offset(size.width * strikeProgress, y),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                            }
                        }
                    )
                    val subtitle = when (row.habit.type) {
                        HabitType.CHECK -> if (skipped) "skipped · uptime preserved" else row.log?.note?.takeIf { it.isNotBlank() }
                        HabitType.COUNT, HabitType.AMOUNT -> {
                            val unitStr = row.habit.unit.trim()
                            if (unitStr.isNotEmpty()) "$unitStr · ${row.streak.currentUptime}d" else "${row.streak.currentUptime}d uptime"
                        }
                        HabitType.TIMER -> {
                            val mins = row.habit.targetValue.toInt()
                            if (completed) "${mins}m focused" else "${mins}m timer"
                        }
                        HabitType.QUIT -> "${row.streak.currentUptime}d clean"
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.dim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (reorderMode) {
                    IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                        DaemonIcon(
                            iconKey = "arrow_up",
                            tint = if (canMoveUp) palette.ink else palette.hairline,
                            modifier = Modifier.size(18.dp),
                            contentDescription = "Move up"
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                        DaemonIcon(
                            iconKey = "arrow_down",
                            tint = if (canMoveDown) palette.ink else palette.hairline,
                            modifier = Modifier.size(18.dp),
                            contentDescription = "Move down"
                        )
                    }
                } else {
                    // Fixed 56dp right-aligned column
                    Box(
                        modifier = Modifier.width(56.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        val rightText = if (isCountOrAmount) {
                            val cur = row.log?.value ?: 0.0
                            val curStr = if (cur % 1.0 == 0.0) cur.toInt().toString() else "%.1f".format(cur)
                            val tgtStr = if (row.habit.targetValue % 1.0 == 0.0) row.habit.targetValue.toInt().toString() else "%.1f".format(row.habit.targetValue)
                            "[$curStr/$tgtStr]"
                        } else {
                            "${row.streak.currentUptime}d"
                        }
                        Text(
                            text = rightText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (completed || skipped || row.streak.currentUptime == 0) palette.dim else palette.ink,
                            textAlign = TextAlign.End,
                            maxLines = 1
                        )
                    }
                }
            }

            if (isCountOrAmount) {
                val ratio = ((row.log?.value ?: 0.0) / row.habit.targetValue.coerceAtLeast(1.0))
                    .toFloat()
                    .coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(palette.hairline)
                ) {
                    if (ratio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(2.dp)
                                .background(palette.ink)
                        )
                    }
                }
            }
            CliHairline()
        }
    }
}
