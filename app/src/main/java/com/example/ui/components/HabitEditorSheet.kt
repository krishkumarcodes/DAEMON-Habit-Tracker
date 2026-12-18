package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.CategoryEntity
import com.example.data.db.HabitEntity
import com.example.data.db.HabitType
import com.example.data.db.ScheduleType
import com.example.data.db.TimeOfDaySlot
import com.example.ui.icons.DaemonIcon
import com.example.ui.theme.DaemonTheme
import java.time.LocalDate

@Composable
fun HabitEditorSheet(
    initialHabit: HabitEntity?,
    todayEpochDay: Long,
    categories: List<CategoryEntity>,
    onSave: (HabitEntity) -> Unit,
    onDelete: ((Long) -> Unit)?,
    onCreateCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = DaemonTheme.palette

    var name by remember(initialHabit) { mutableStateOf(initialHabit?.name ?: "") }
    var iconKey by remember(initialHabit) { mutableStateOf(initialHabit?.iconKey ?: "terminal") }
    var category by remember(initialHabit) { mutableStateOf(initialHabit?.category ?: "Health") }
    var note by remember(initialHabit) { mutableStateOf(initialHabit?.note ?: "") }
    var type by remember(initialHabit) { mutableStateOf(initialHabit?.type ?: HabitType.CHECK) }
    var targetText by remember(initialHabit) {
        val t = initialHabit?.targetValue ?: 1.0
        mutableStateOf(if (t % 1.0 == 0.0) t.toInt().toString() else t.toString())
    }
    var unit by remember(initialHabit) { mutableStateOf(initialHabit?.unit ?: "") }
    var scheduleType by remember(initialHabit) { mutableStateOf(initialHabit?.scheduleType ?: ScheduleType.DAILY) }
    var scheduleValue by remember(initialHabit) { mutableIntStateOf(initialHabit?.scheduleValue ?: 127) }
    var timeOfDay by remember(initialHabit) { mutableStateOf(initialHabit?.timeOfDay ?: TimeOfDaySlot.ANYTIME) }
    var reminders by remember(initialHabit) {
        mutableStateOf(
            (initialHabit?.reminderTimesCsv ?: "")
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        )
    }
    var startEpochDay by remember(initialHabit) { mutableLongStateOf(initialHabit?.startDateEpochDay ?: todayEpochDay) }
    var endEpochDay by remember(initialHabit) { mutableStateOf(initialHabit?.endDateEpochDay) }

    var showIconPicker by remember { mutableStateOf(false) }
    var showTypePicker by remember { mutableStateOf(false) }
    var showSchedulePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showNewCatDialog by remember { mutableStateOf(false) }
    var showReminderPicker by remember { mutableStateOf(false) }
    var showStartCalendar by remember { mutableStateOf(false) }
    var showEndCalendar by remember { mutableStateOf(false) }

    val parsedTarget = targetText.toDoubleOrNull() ?: 0.0
    val isValid = name.trim().isNotEmpty() && when (type) {
        HabitType.CHECK, HabitType.QUIT -> true
        HabitType.COUNT, HabitType.AMOUNT, HabitType.TIMER -> parsedTarget > 0.0
    } && when (scheduleType) {
        ScheduleType.WEEKDAYS -> scheduleValue != 0
        ScheduleType.TIMES_PER_WEEK -> scheduleValue in 1..7
        ScheduleType.TIMES_PER_MONTH -> scheduleValue in 1..31
        ScheduleType.INTERVAL_DAYS -> scheduleValue >= 1
        ScheduleType.DAILY -> true
    }

    val scheduleSummary = when (scheduleType) {
        ScheduleType.DAILY -> "daily"
        ScheduleType.WEEKDAYS -> {
            val letters = listOf("m", "t", "w", "t", "f", "s", "s")
            letters.filterIndexed { i, _ -> (scheduleValue and (1 shl i)) != 0 }.joinToString("")
                .ifEmpty { "none" }
        }
        ScheduleType.TIMES_PER_WEEK -> "${scheduleValue}x/week"
        ScheduleType.TIMES_PER_MONTH -> "${scheduleValue}x/month"
        ScheduleType.INTERVAL_DAYS -> "every ${scheduleValue}d"
    }

    CliBottomSheet(
        title = if (initialHabit == null || initialHabit.id == 0L) "new habit" else "edit habit",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Live preview row using exact v2 row grid
            Text("preview", style = MaterialTheme.typography.bodySmall, color = palette.dim)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                    .background(palette.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.CenterStart) {
                    Text("[ ]", style = MaterialTheme.typography.titleMedium, color = palette.dim)
                }
                DaemonIcon(iconKey = iconKey, tint = palette.ink, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name.ifBlank { "new habit" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (type != HabitType.CHECK) {
                        val sub = when (type) {
                            HabitType.QUIT -> "0d clean"
                            else -> "0/${targetText.ifBlank { "1" }} ${unit}".trim()
                        }
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = palette.dim, maxLines = 1)
                    }
                }
                Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.CenterEnd) {
                    Text("0d", style = MaterialTheme.typography.bodyMedium, color = palette.dim)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Name input
            Text("name", style = MaterialTheme.typography.bodySmall, color = palette.dim)
            CliInput(
                value = name,
                onValueChange = { name = it },
                placeholder = "drink water",
                testTag = "habit_name_input"
            )

            Spacer(modifier = Modifier.height(6.dp))
            EditorFieldRow(
                label = "icon",
                value = iconKey,
                leadingIconKey = iconKey,
                onClick = { showIconPicker = true },
                testTag = "pick_icon_button"
            )
            EditorFieldRow(
                label = "type",
                value = type.label.lowercase(),
                onClick = { showTypePicker = true }
            )

            if (type in listOf(HabitType.COUNT, HabitType.AMOUNT, HabitType.TIMER)) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (type == HabitType.TIMER) "minutes" else "target",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.dim
                        )
                        CliInput(
                            value = targetText,
                            onValueChange = { targetText = it },
                            placeholder = "1",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (type == HabitType.AMOUNT) KeyboardType.Decimal else KeyboardType.Number
                            )
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("unit", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                        CliInput(
                            value = if (type == HabitType.TIMER) "min" else unit,
                            onValueChange = { if (type != HabitType.TIMER) unit = it },
                            placeholder = "glasses"
                        )
                    }
                }
            }

            EditorFieldRow(
                label = "schedule",
                value = scheduleSummary,
                onClick = { showSchedulePicker = true }
            )

            if (scheduleType == ScheduleType.WEEKDAYS) {
                Spacer(modifier = Modifier.height(8.dp))
                val labels = listOf("m", "t", "w", "t", "f", "s", "s")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    labels.forEachIndexed { idx, lbl ->
                        val bit = 1 shl idx
                        val active = (scheduleValue and bit) != 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .border(1.dp, if (active) palette.ink else palette.hairline, RoundedCornerShape(2.dp))
                                .background(if (active) palette.ink else palette.bg)
                                .clickable { scheduleValue = scheduleValue xor bit },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (active) palette.bg else palette.dim
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            } else if (scheduleType in listOf(ScheduleType.TIMES_PER_WEEK, ScheduleType.TIMES_PER_MONTH, ScheduleType.INTERVAL_DAYS)) {
                Spacer(modifier = Modifier.height(8.dp))
                val maxVal = when (scheduleType) {
                    ScheduleType.TIMES_PER_WEEK -> 7
                    ScheduleType.TIMES_PER_MONTH -> 31
                    else -> 30
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when (scheduleType) {
                            ScheduleType.TIMES_PER_WEEK -> "$scheduleValue times / week"
                            ScheduleType.TIMES_PER_MONTH -> "$scheduleValue times / month"
                            else -> "every $scheduleValue days"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.ink
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CliButton(text = "-", onClick = { scheduleValue = (scheduleValue - 1).coerceAtLeast(1) })
                        CliButton(text = "+", onClick = { scheduleValue = (scheduleValue + 1).coerceAtMost(maxVal) })
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            EditorFieldRow(
                label = "time",
                value = timeOfDay.label.lowercase(),
                onClick = { showTimePicker = true }
            )
            EditorFieldRow(
                label = "category",
                value = category,
                onClick = { showCategoryPicker = true }
            )
            EditorFieldRow(
                label = "reminders",
                value = if (reminders.isEmpty()) "none (+ add)" else reminders.joinToString(", "),
                onClick = { showReminderPicker = true }
            )
            if (reminders.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    reminders.forEach { r ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { reminders = reminders - r }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("  ping $r", style = MaterialTheme.typography.bodyMedium, color = palette.dim)
                            Text("[remove]", style = MaterialTheme.typography.bodySmall, color = palette.ink)
                        }
                        CliHairline()
                    }
                }
            }

            EditorFieldRow(
                label = "start",
                value = LocalDate.ofEpochDay(startEpochDay).toString(),
                onClick = { showStartCalendar = true }
            )
            EditorFieldRow(
                label = "end",
                value = endEpochDay?.let { LocalDate.ofEpochDay(it).toString() } ?: "none",
                onClick = {
                    if (endEpochDay != null) endEpochDay = null else showEndCalendar = true
                }
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text("note", style = MaterialTheme.typography.bodySmall, color = palette.dim)
            CliInput(
                value = note,
                onValueChange = { note = it },
                placeholder = "intention or cue (optional)",
                singleLine = false,
                maxLines = 2
            )

            if (initialHabit != null && initialHabit.id != 0L && onDelete != null) {
                Spacer(modifier = Modifier.height(16.dp))
                CliHoldDestructiveButton(
                    text = "delete habit",
                    onConfirm = { onDelete(initialHabit.id) }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        CliHairline()
        Spacer(modifier = Modifier.height(10.dp))
        CliButton(
            text = "save",
            onClick = {
                val saved = HabitEntity(
                    id = initialHabit?.id ?: 0L,
                    name = name.trim(),
                    iconKey = iconKey,
                    colorHex = 0xFFF5F5F5L,
                    category = category,
                    note = note.trim(),
                    type = type,
                    targetValue = when (type) {
                        HabitType.CHECK -> 1.0
                        HabitType.QUIT -> 0.0
                        else -> parsedTarget
                    },
                    unit = if (type == HabitType.TIMER) "min" else unit.trim(),
                    scheduleType = scheduleType,
                    scheduleValue = scheduleValue,
                    timeOfDay = timeOfDay,
                    reminderTimesCsv = reminders.joinToString(","),
                    startDateEpochDay = startEpochDay,
                    endDateEpochDay = endEpochDay,
                    quitResetEpochMillis = if (type == HabitType.QUIT) {
                        initialHabit?.quitResetEpochMillis ?: System.currentTimeMillis()
                    } else null,
                    isPaused = initialHabit?.isPaused ?: false,
                    isArchived = initialHabit?.isArchived ?: false,
                    sortOrder = initialHabit?.sortOrder ?: 0,
                    createdAtMillis = initialHabit?.createdAtMillis ?: System.currentTimeMillis()
                )
                onSave(saved)
            },
            enabled = isValid,
            primary = true,
            modifier = Modifier.fillMaxWidth(),
            testTag = "save_habit_button"
        )
    }

    if (showIconPicker) {
        IconPickerSheet(
            selectedIconKey = iconKey,
            onSelect = {
                iconKey = it
                showIconPicker = false
            },
            onDismiss = { showIconPicker = false }
        )
    }

    if (showTypePicker) {
        CliPickerSheet(
            title = "habit type",
            items = HabitType.entries,
            selected = type,
            itemLabel = { it.label.lowercase() },
            searchable = false,
            onSelect = { t ->
                type = t
                when (t) {
                    HabitType.CHECK -> { targetText = "1"; unit = "" }
                    HabitType.COUNT -> if (parsedTarget <= 1.0) { targetText = "8"; if (unit.isEmpty()) unit = "reps" }
                    HabitType.AMOUNT -> if (parsedTarget <= 1.0) { targetText = "2.5"; if (unit.isEmpty()) unit = "L" }
                    HabitType.TIMER -> { targetText = "25"; unit = "min" }
                    HabitType.QUIT -> { targetText = "0"; unit = "" }
                }
                showTypePicker = false
            },
            onDismiss = { showTypePicker = false }
        )
    }

    if (showSchedulePicker) {
        CliPickerSheet(
            title = "schedule",
            items = ScheduleType.entries,
            selected = scheduleType,
            itemLabel = { it.label.lowercase() },
            searchable = false,
            onSelect = { st ->
                scheduleType = st
                scheduleValue = when (st) {
                    ScheduleType.DAILY -> 127
                    ScheduleType.WEEKDAYS -> 0b0011111
                    ScheduleType.TIMES_PER_WEEK -> 3
                    ScheduleType.TIMES_PER_MONTH -> 8
                    ScheduleType.INTERVAL_DAYS -> 2
                }
                showSchedulePicker = false
            },
            onDismiss = { showSchedulePicker = false }
        )
    }

    if (showTimePicker) {
        CliPickerSheet(
            title = "time of day",
            items = TimeOfDaySlot.entries,
            selected = timeOfDay,
            itemLabel = { it.label.lowercase() },
            searchable = false,
            onSelect = {
                timeOfDay = it
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    if (showCategoryPicker) {
        CliPickerSheet(
            title = "category",
            items = categories.map { it.name },
            selected = category,
            itemLabel = { it },
            searchable = true,
            extraActionLabel = "new category",
            onExtraAction = {
                showCategoryPicker = false
                showNewCatDialog = true
            },
            onSelect = {
                category = it
                showCategoryPicker = false
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showNewCatDialog) {
        var newCatName by remember { mutableStateOf("") }
        CliDialog(title = "new category", onDismiss = { showNewCatDialog = false }) {
            CliInput(
                value = newCatName,
                onValueChange = { newCatName = it },
                placeholder = "category name",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    val clean = newCatName.trim()
                    if (clean.isNotEmpty()) {
                        onCreateCategory(clean)
                        category = clean
                    }
                    showNewCatDialog = false
                })
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CliButton(text = "cancel", onClick = { showNewCatDialog = false }, modifier = Modifier.weight(1f))
                CliButton(
                    text = "create",
                    primary = true,
                    onClick = {
                        val clean = newCatName.trim()
                        if (clean.isNotEmpty()) {
                            onCreateCategory(clean)
                            category = clean
                        }
                        showNewCatDialog = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showReminderPicker) {
        CliTimePickerSheet(
            title = "add reminder",
            initialHour = 9,
            initialMinute = 0,
            onSelectTime = { h, m ->
                val formatted = "%02d:%02d".format(h, m)
                if (!reminders.contains(formatted)) reminders = reminders + formatted
                showReminderPicker = false
            },
            onDismiss = { showReminderPicker = false }
        )
    }

    if (showStartCalendar) {
        CliCalendarSheet(
            title = "start date",
            selectedEpochDay = startEpochDay,
            todayEpochDay = todayEpochDay,
            onSelectDay = {
                startEpochDay = it
                showStartCalendar = false
            },
            onDismiss = { showStartCalendar = false }
        )
    }

    if (showEndCalendar) {
        CliCalendarSheet(
            title = "end date",
            selectedEpochDay = endEpochDay ?: (startEpochDay + 30),
            todayEpochDay = todayEpochDay,
            onSelectDay = {
                endEpochDay = it
                showEndCalendar = false
            },
            onDismiss = { showEndCalendar = false }
        )
    }
}

@Composable
private fun EditorFieldRow(
    label: String,
    value: String,
    leadingIconKey: String? = null,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val palette = DaemonTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.dim,
                modifier = Modifier.width(104.dp)
            )
            if (leadingIconKey != null) {
                DaemonIcon(iconKey = leadingIconKey, tint = palette.ink, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(">", style = MaterialTheme.typography.bodyMedium, color = palette.dim)
        }
        CliHairline()
    }
}
