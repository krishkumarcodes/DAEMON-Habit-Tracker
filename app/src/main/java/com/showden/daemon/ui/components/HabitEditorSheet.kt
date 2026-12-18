package com.showden.daemon.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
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
import com.showden.daemon.data.db.CategoryEntity
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitSessionStyle
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.data.db.ScheduleType
import com.showden.daemon.data.db.SessionConfig
import com.showden.daemon.data.db.TimeOfDaySlot
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.icons.DaemonIconCatalog
import com.showden.daemon.ui.theme.DaemonTheme
import java.time.LocalDate
import java.util.Locale

private enum class EditorSubPage {
    MAIN,
    ICON_PICKER,
    ICON_CATEGORY,
    TYPE_PICKER,
    SESSION_STYLE_PICKER,
    SCHEDULE_PICKER,
    TIME_PICKER,
    CATEGORY_PICKER,
    NEW_CATEGORY,
    REMINDER_TIME,
    START_CALENDAR,
    END_CALENDAR
}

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
    var sessionStyle by remember(initialHabit) {
        mutableStateOf(initialHabit?.resolvedSessionStyle() ?: HabitSessionStyle.NONE)
    }
    var sessionConfig by remember(initialHabit) {
        mutableStateOf(initialHabit?.parsedSessionConfig() ?: SessionConfig())
    }

    var subPage by remember { mutableStateOf(EditorSubPage.MAIN) }
    var iconCategory by remember { mutableStateOf("all") }
    var newCatName by remember { mutableStateOf("") }

    BackHandler(enabled = subPage != EditorSubPage.MAIN) {
        subPage = when (subPage) {
            EditorSubPage.ICON_CATEGORY -> EditorSubPage.ICON_PICKER
            EditorSubPage.NEW_CATEGORY -> EditorSubPage.CATEGORY_PICKER
            else -> EditorSubPage.MAIN
        }
    }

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

    val sheetTitle = when (subPage) {
        EditorSubPage.MAIN -> if (initialHabit == null || initialHabit.id == 0L) "new habit" else "edit habit"
        EditorSubPage.ICON_PICKER -> "pick icon"
        EditorSubPage.ICON_CATEGORY -> "icon category"
        EditorSubPage.TYPE_PICKER -> "habit type"
        EditorSubPage.SESSION_STYLE_PICKER -> "session style"
        EditorSubPage.SCHEDULE_PICKER -> "schedule"
        EditorSubPage.TIME_PICKER -> "time of day"
        EditorSubPage.CATEGORY_PICKER -> "category"
        EditorSubPage.NEW_CATEGORY -> "new category"
        EditorSubPage.REMINDER_TIME -> "add reminder"
        EditorSubPage.START_CALENDAR -> "start date"
        EditorSubPage.END_CALENDAR -> "end date"
    }

    CliBottomSheet(
        title = sheetTitle,
        onBack = if (subPage == EditorSubPage.MAIN) null else {
            {
                subPage = when (subPage) {
                    EditorSubPage.ICON_CATEGORY -> EditorSubPage.ICON_PICKER
                    EditorSubPage.NEW_CATEGORY -> EditorSubPage.CATEGORY_PICKER
                    else -> EditorSubPage.MAIN
                }
            }
        },
        onDismiss = onDismiss
    ) {
        when (subPage) {
            EditorSubPage.MAIN -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Live preview row aligned to exact Today row grid (32dp + 12dp + 24dp + 12dp)
                    Text("preview", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                            .background(palette.surface)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.CenterStart) {
                            Text("[ ]", style = MaterialTheme.typography.titleMedium, color = palette.dim)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            DaemonIcon(iconKey = iconKey, tint = palette.ink, modifier = Modifier.size(20.dp))
                        }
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
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.CenterEnd) {
                            Text("0d", style = MaterialTheme.typography.bodyMedium, color = palette.dim)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("## basics", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("name", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                    CliInput(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "drink water",
                        testTag = "habit_name_input"
                    )

                    EditorFieldRow(
                        label = "icon",
                        value = iconKey,
                        leadingIconKey = iconKey,
                        onClick = { subPage = EditorSubPage.ICON_PICKER },
                        testTag = "pick_icon_button"
                    )
                    EditorFieldRow(
                        label = "type",
                        value = type.label.lowercase(Locale.ROOT),
                        helper = when (type) {
                            HabitType.CHECK -> "check: tap once when done"
                            HabitType.COUNT -> "count: tap to add one step"
                            HabitType.AMOUNT -> "amount: log decimal progress"
                            HabitType.TIMER -> "timer: run focused session"
                            HabitType.QUIT -> "quit: count clean days"
                        },
                        onClick = { subPage = EditorSubPage.TYPE_PICKER }
                    )

                    EditorFieldRow(
                        label = "session style",
                        value = sessionStyle.label,
                        helper = sessionStyle.summary,
                        onClick = { subPage = EditorSubPage.SESSION_STYLE_PICKER },
                        testTag = "pick_session_style_button"
                    )

                    SessionConfigQuickFields(
                        sessionStyle = sessionStyle,
                        config = sessionConfig,
                        onChange = { sessionConfig = it }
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

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("## schedule", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.ink)
                    EditorFieldRow(
                        label = "schedule",
                        value = scheduleSummary,
                        helper = when (scheduleType) {
                            ScheduleType.DAILY -> "runs every day"
                            ScheduleType.WEEKDAYS -> "pick specific days of the week"
                            ScheduleType.TIMES_PER_WEEK -> "complete a set number per week"
                            ScheduleType.TIMES_PER_MONTH -> "complete a set number per month"
                            ScheduleType.INTERVAL_DAYS -> "repeats every N days"
                        },
                        onClick = { subPage = EditorSubPage.SCHEDULE_PICKER }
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
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                CliButton(text = "-", onClick = { scheduleValue = (scheduleValue - 1).coerceAtLeast(1) })
                                CliButton(text = "+", onClick = { scheduleValue = (scheduleValue + 1).coerceAtMost(maxVal) })
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    EditorFieldRow(
                        label = "time",
                        value = timeOfDay.label.lowercase(Locale.ROOT),
                        onClick = { subPage = EditorSubPage.TIME_PICKER }
                    )
                    EditorFieldRow(
                        label = "category",
                        value = category,
                        onClick = { subPage = EditorSubPage.CATEGORY_PICKER }
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("## reminders", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.ink)
                    EditorFieldRow(
                        label = "reminders",
                        value = if (reminders.isEmpty()) "none (+ add)" else reminders.joinToString(", "),
                        onClick = { subPage = EditorSubPage.REMINDER_TIME }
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

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("## extra", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.ink)
                    EditorFieldRow(
                        label = "start",
                        value = LocalDate.ofEpochDay(startEpochDay).toString(),
                        onClick = { subPage = EditorSubPage.START_CALENDAR }
                    )
                    EditorFieldRow(
                        label = "end",
                        value = endEpochDay?.let { LocalDate.ofEpochDay(it).toString() } ?: "none",
                        onClick = {
                            if (endEpochDay != null) endEpochDay = null else subPage = EditorSubPage.END_CALENDAR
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
                            createdAtMillis = initialHabit?.createdAtMillis ?: System.currentTimeMillis(),
                            sessionStyle = sessionStyle.key,
                            sessionConfigJson = sessionConfig.toJson()
                        )
                        onSave(saved)
                    },
                    enabled = isValid,
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "save_habit_button"
                )
            }

            EditorSubPage.ICON_PICKER -> {
                IconPickerContent(
                    selectedIconKey = iconKey,
                    selectedCategory = iconCategory,
                    onOpenCategoryPicker = { subPage = EditorSubPage.ICON_CATEGORY },
                    onSelect = {
                        iconKey = it
                        subPage = EditorSubPage.MAIN
                    }
                )
            }

            EditorSubPage.ICON_CATEGORY -> {
                CliPickerContent(
                    items = DaemonIconCatalog.categories,
                    selected = iconCategory,
                    itemLabel = { it },
                    searchable = true,
                    onSelect = {
                        iconCategory = it
                        subPage = EditorSubPage.ICON_PICKER
                    }
                )
            }

            EditorSubPage.TYPE_PICKER -> {
                CliPickerContent(
                    items = HabitType.entries,
                    selected = type,
                    itemLabel = { it.label.lowercase(Locale.ROOT) },
                    itemMeta = {
                        when (it) {
                            HabitType.CHECK -> "tap when done"
                            HabitType.COUNT -> "tap to count"
                            HabitType.AMOUNT -> "numeric target"
                            HabitType.TIMER -> "focused session"
                            HabitType.QUIT -> "clean streak"
                        }
                    },
                    searchable = true,
                    onSelect = { t ->
                        type = t
                        when (t) {
                            HabitType.CHECK -> { targetText = "1"; unit = "" }
                            HabitType.COUNT -> if (parsedTarget <= 1.0) { targetText = "8"; if (unit.isEmpty()) unit = "reps" }
                            HabitType.AMOUNT -> if (parsedTarget <= 1.0) { targetText = "2.5"; if (unit.isEmpty()) unit = "L" }
                            HabitType.TIMER -> { targetText = "25"; unit = "min" }
                            HabitType.QUIT -> { targetText = "0"; unit = "" }
                        }
                        subPage = EditorSubPage.MAIN
                    }
                )
            }

            EditorSubPage.SESSION_STYLE_PICKER -> {
                CliPickerContent(
                    items = HabitSessionStyle.entries,
                    selected = sessionStyle,
                    itemLabel = { it.label },
                    itemMeta = { it.summary },
                    searchable = true,
                    onSelect = { chosen ->
                        sessionStyle = chosen
                        subPage = EditorSubPage.MAIN
                    }
                )
            }

            EditorSubPage.SCHEDULE_PICKER -> {
                CliPickerContent(
                    items = ScheduleType.entries,
                    selected = scheduleType,
                    itemLabel = { it.label.lowercase(Locale.ROOT) },
                    searchable = true,
                    onSelect = { st ->
                        scheduleType = st
                        scheduleValue = when (st) {
                            ScheduleType.DAILY -> 127
                            ScheduleType.WEEKDAYS -> 0b0011111
                            ScheduleType.TIMES_PER_WEEK -> 3
                            ScheduleType.TIMES_PER_MONTH -> 8
                            ScheduleType.INTERVAL_DAYS -> 2
                        }
                        subPage = EditorSubPage.MAIN
                    }
                )
            }

            EditorSubPage.TIME_PICKER -> {
                CliPickerContent(
                    items = TimeOfDaySlot.entries,
                    selected = timeOfDay,
                    itemLabel = { it.label.lowercase(Locale.ROOT) },
                    searchable = false,
                    onSelect = {
                        timeOfDay = it
                        subPage = EditorSubPage.MAIN
                    }
                )
            }

            EditorSubPage.CATEGORY_PICKER -> {
                CliPickerContent(
                    items = categories.map { it.name },
                    selected = category,
                    itemLabel = { it },
                    searchable = true,
                    extraActionLabel = "new category",
                    onExtraAction = {
                        newCatName = ""
                        subPage = EditorSubPage.NEW_CATEGORY
                    },
                    onSelect = {
                        category = it
                        subPage = EditorSubPage.MAIN
                    }
                )
            }

            EditorSubPage.NEW_CATEGORY -> {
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
                        subPage = EditorSubPage.MAIN
                    })
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CliButton(
                        text = "cancel",
                        onClick = { subPage = EditorSubPage.CATEGORY_PICKER },
                        modifier = Modifier.weight(1f)
                    )
                    CliButton(
                        text = "create",
                        primary = true,
                        onClick = {
                            val clean = newCatName.trim()
                            if (clean.isNotEmpty()) {
                                onCreateCategory(clean)
                                category = clean
                            }
                            subPage = EditorSubPage.MAIN
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            EditorSubPage.REMINDER_TIME -> {
                CliTimePickerContent(
                    initialHour = 9,
                    initialMinute = 0,
                    onSelectTime = { h, m ->
                        val formatted = "%02d:%02d".format(h, m)
                        if (!reminders.contains(formatted)) reminders = reminders + formatted
                        subPage = EditorSubPage.MAIN
                    }
                )
            }

            EditorSubPage.START_CALENDAR -> {
                CliCalendarContent(
                    selectedEpochDay = startEpochDay,
                    todayEpochDay = todayEpochDay,
                    immediateSelect = true,
                    onSelectDay = {
                        startEpochDay = it
                        subPage = EditorSubPage.MAIN
                    }
                )
            }

            EditorSubPage.END_CALENDAR -> {
                CliCalendarContent(
                    selectedEpochDay = endEpochDay ?: (startEpochDay + 30),
                    todayEpochDay = todayEpochDay,
                    immediateSelect = true,
                    onSelectDay = {
                        endEpochDay = it
                        subPage = EditorSubPage.MAIN
                    }
                )
            }
        }
    }
}

@Composable
private fun EditorFieldRow(
    label: String,
    value: String,
    leadingIconKey: String? = null,
    helper: String? = null,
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
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (leadingIconKey != null) {
                        DaemonIcon(iconKey = leadingIconKey, tint = palette.ink, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!helper.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = helper,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.dim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(">", style = MaterialTheme.typography.bodyMedium, color = palette.dim)
        }
        CliHairline()
    }
}

@Composable
private fun SessionConfigQuickFields(
    sessionStyle: HabitSessionStyle,
    config: SessionConfig,
    onChange: (SessionConfig) -> Unit
) {
    val palette = DaemonTheme.palette
    when (sessionStyle) {
        HabitSessionStyle.BREATHE -> {
            Spacer(modifier = Modifier.height(6.dp))
            Text("breathe pattern", style = MaterialTheme.typography.bodySmall, color = palette.dim)
            Spacer(modifier = Modifier.height(4.dp))
            CliSegmentedPicker(
                options = listOf("box", "478", "custom"),
                selectedIndex = when (config.breathePattern) {
                    "478" -> 1
                    "custom" -> 2
                    else -> 0
                },
                onSelect = { idx ->
                    val next = when (idx) {
                        1 -> config.copy(breathePattern = "478", inhaleSec = 4, hold1Sec = 7, exhaleSec = 8, hold2Sec = 0)
                        2 -> config.copy(breathePattern = "custom")
                        else -> config.copy(breathePattern = "box", inhaleSec = 4, hold1Sec = 4, exhaleSec = 4, hold2Sec = 4)
                    }
                    onChange(next)
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (config.breathePattern == "custom") {
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStepper("in", config.inhaleSec, 1, 12, Modifier.weight(1f)) { onChange(config.copy(inhaleSec = it)) }
                    MiniStepper("hold", config.hold1Sec, 0, 12, Modifier.weight(1f)) { onChange(config.copy(hold1Sec = it)) }
                    MiniStepper("out", config.exhaleSec, 1, 12, Modifier.weight(1f)) { onChange(config.copy(exhaleSec = it)) }
                }
            }
        }
        HabitSessionStyle.FOCUS -> {
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStepper("rounds", config.focusRounds, 1, 8, Modifier.weight(1f)) { onChange(config.copy(focusRounds = it)) }
                MiniStepper("break m", config.focusBreakMin, 1, 20, Modifier.weight(1f)) { onChange(config.copy(focusBreakMin = it)) }
            }
        }
        HabitSessionStyle.STUDY -> {
            Spacer(modifier = Modifier.height(6.dp))
            Text("subject label", style = MaterialTheme.typography.bodySmall, color = palette.dim)
            CliInput(
                value = config.studySubject,
                onValueChange = { onChange(config.copy(studySubject = it)) },
                placeholder = "algorithms / biology"
            )
        }
        HabitSessionStyle.READ -> {
            Spacer(modifier = Modifier.height(6.dp))
            Text("book title", style = MaterialTheme.typography.bodySmall, color = palette.dim)
            CliInput(
                value = config.bookTitle,
                onValueChange = { onChange(config.copy(bookTitle = it)) },
                placeholder = "book name"
            )
            Spacer(modifier = Modifier.height(6.dp))
            MiniStepper("total pages", config.bookTotalPages, 20, 2000, Modifier.fillMaxWidth(), step = 20) {
                onChange(config.copy(bookTotalPages = it))
            }
        }
        HabitSessionStyle.WORKOUT -> {
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStepper("work s", config.workoutWorkSec, 10, 180, Modifier.weight(1f), step = 5) { onChange(config.copy(workoutWorkSec = it)) }
                MiniStepper("rest s", config.workoutRestSec, 5, 120, Modifier.weight(1f), step = 5) { onChange(config.copy(workoutRestSec = it)) }
                MiniStepper("sets", config.workoutSets, 1, 12, Modifier.weight(1f)) { onChange(config.copy(workoutSets = it)) }
            }
        }
        HabitSessionStyle.STRETCH -> {
            Spacer(modifier = Modifier.height(6.dp))
            MiniStepper("sec per pose", config.stretchSecPerStep, 15, 120, Modifier.fillMaxWidth(), step = 5) {
                onChange(config.copy(stretchSecPerStep = it))
            }
        }
        HabitSessionStyle.JOURNAL -> {
            Spacer(modifier = Modifier.height(6.dp))
            MiniStepper("word goal", config.journalWordGoal, 20, 1000, Modifier.fillMaxWidth(), step = 20) {
                onChange(config.copy(journalWordGoal = it))
            }
        }
        HabitSessionStyle.TIDY -> {
            Spacer(modifier = Modifier.height(6.dp))
            MiniStepper("target items", config.tidyTargetItems, 3, 50, Modifier.fillMaxWidth()) {
                onChange(config.copy(tidyTargetItems = it))
            }
        }
        HabitSessionStyle.CODE -> {
            Spacer(modifier = Modifier.height(6.dp))
            Text("branch / tag", style = MaterialTheme.typography.bodySmall, color = palette.dim)
            CliInput(
                value = config.codeRepoLabel,
                onValueChange = { onChange(config.copy(codeRepoLabel = it)) },
                placeholder = "main"
            )
        }
        else -> Unit
    }
}

@Composable
private fun MiniStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    modifier: Modifier = Modifier,
    step: Int = 1,
    onChange: (Int) -> Unit
) {
    val palette = DaemonTheme.palette
    Row(
        modifier = modifier
            .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("$label: $value", style = MaterialTheme.typography.labelSmall, color = palette.ink)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            CliButton(text = "-", onClick = { onChange((value - step).coerceAtLeast(min)) })
            CliButton(text = "+", onClick = { onChange((value + step).coerceAtMost(max)) })
        }
    }
}
