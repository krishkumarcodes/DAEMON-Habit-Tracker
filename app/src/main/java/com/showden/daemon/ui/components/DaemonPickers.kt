package com.showden.daemon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.daemon.domain.DayCellStat
import com.showden.daemon.ui.theme.DaemonTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun <T> CliPickerContent(
    items: List<T>,
    selected: T?,
    itemLabel: (T) -> String,
    itemMeta: ((T) -> String?)? = null,
    searchable: Boolean = true,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null,
    onSelect: (T) -> Unit
) {
    val palette = DaemonTheme.palette
    var query by remember { mutableStateOf("") }
    val filtered = remember(items, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) items
        else items.filter {
            itemLabel(it).lowercase().contains(q) ||
                (itemMeta?.invoke(it)?.lowercase()?.contains(q) == true)
        }
    }

    if (searchable) {
        CliInput(
            value = query,
            onValueChange = { query = it },
            placeholder = "search…",
            prompt = "/"
        )
        Spacer(modifier = Modifier.height(10.dp))
    }
    if (extraActionLabel != null && onExtraAction != null) {
        CliMenuRow(
            label = "+ $extraActionLabel",
            trailing = null,
            onClick = onExtraAction
        )
    }
    if (filtered.isEmpty()) {
        CliEmptyState(
            ascii = listOf("+-----------+", "| 0 matches |", "+-----------+"),
            message = "nothing matches '${query.trim().lowercase(Locale.ROOT)}'."
        )
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(filtered) { item ->
                val isSelected = item == selected
                val label = itemLabel(item)
                val meta = itemMeta?.invoke(item)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(item) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .background(if (isSelected) palette.surface else palette.bg)
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isSelected) "> " else "  ",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (!meta.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.dim,
                                maxLines = 1
                            )
                        }
                    }
                    CliHairline()
                }
            }
        }
    }
}

@Composable
fun <T> CliPickerSheet(
    title: String,
    items: List<T>,
    selected: T?,
    itemLabel: (T) -> String,
    itemMeta: ((T) -> String?)? = null,
    searchable: Boolean = true,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    CliBottomSheet(title = title, onDismiss = onDismiss) {
        CliPickerContent(
            items = items,
            selected = selected,
            itemLabel = itemLabel,
            itemMeta = itemMeta,
            searchable = searchable,
            extraActionLabel = extraActionLabel,
            onExtraAction = onExtraAction,
            onSelect = onSelect
        )
    }
}

@Composable
fun CliCalendarContent(
    selectedEpochDay: Long,
    todayEpochDay: Long,
    dayRatios: Map<Long, Float> = emptyMap(),
    daySummaries: Map<Long, DayCellStat> = emptyMap(),
    immediateSelect: Boolean = false,
    onSelectDay: (Long) -> Unit
) {
    val palette = DaemonTheme.palette
    var focusedEpochDay by remember(selectedEpochDay) { mutableLongStateOf(selectedEpochDay) }
    val initialMonth = remember(selectedEpochDay) {
        YearMonth.from(LocalDate.ofEpochDay(selectedEpochDay))
    }
    var currentMonth by remember { mutableStateOf(initialMonth) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        CliButton(
            text = "<",
            onClick = { currentMonth = currentMonth.minusMonths(1) }
        )
        Text(
            text = currentMonth.format(DateTimeFormatter.ofPattern("yyyy-MM")),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.ink
        )
        CliButton(
            text = ">",
            onClick = { currentMonth = currentMonth.plusMonths(1) }
        )
    }
    Spacer(modifier = Modifier.height(10.dp))

    val dayLabels = listOf("m", "t", "w", "t", "f", "s", "s")
    Row(modifier = Modifier.fillMaxWidth()) {
        dayLabels.forEach { d ->
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(d, style = MaterialTheme.typography.labelMedium, color = palette.dim)
            }
        }
    }
    Spacer(modifier = Modifier.height(6.dp))

    val first = currentMonth.atDay(1)
    val leading = first.dayOfWeek.value - 1
    val total = currentMonth.lengthOfMonth()
    val cells = List(leading) { null } + (1..total).map { currentMonth.atDay(it) }
    val weeks = cells.chunked(7)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(currentMonth) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAccum > 64f) currentMonth = currentMonth.minusMonths(1)
                        else if (dragAccum < -64f) currentMonth = currentMonth.plusMonths(1)
                        dragAccum = 0f
                    },
                    onDragCancel = { dragAccum = 0f },
                    onHorizontalDrag = { _, delta -> dragAccum += delta }
                )
            }
    ) {
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                    val date = week.getOrNull(i)
                    if (date == null) {
                        Spacer(modifier = Modifier.weight(1f).height(48.dp))
                    } else {
                        val epoch = date.toEpochDay()
                        val isToday = epoch == todayEpochDay
                        val isSelected = epoch == focusedEpochDay
                        val ratio = dayRatios[epoch] ?: daySummaries[epoch]?.fillRatio ?: 0f
                        val isFuture = epoch > todayEpochDay
                        val hasScheduled = (daySummaries[epoch]?.scheduledCount ?: 0) > 0
                        val dither = when {
                            isFuture -> " "
                            ratio <= 0f && hasScheduled -> "·"
                            ratio <= 0f -> " "
                            ratio < 0.35f -> "░"
                            ratio < 0.7f -> "▒"
                            ratio < 0.99f -> "▓"
                            else -> "█"
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .background(if (isSelected) palette.ink else palette.bg)
                                .clickable {
                                    focusedEpochDay = epoch
                                    if (immediateSelect) {
                                        onSelectDay(epoch)
                                    }
                                }
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${date.dayOfMonth}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (isToday) TextDecoration.Underline else TextDecoration.None
                                    ),
                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) palette.bg else if (isFuture) palette.dim else palette.ink
                                )
                                Text(
                                    text = dither,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) palette.bg else palette.dim
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (!immediateSelect) {
        val stat = daySummaries[focusedEpochDay]
        val focusedDateStr = LocalDate.ofEpochDay(focusedEpochDay).toString()
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                .background(palette.surface)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val summaryText = when {
                focusedEpochDay > todayEpochDay -> "$focusedDateStr · future cycle"
                stat != null && stat.scheduledCount > 0 ->
                    "$focusedDateStr · ${stat.completedCount}/${stat.scheduledCount} done · +${stat.xpEarned} xp"
                else -> "$focusedDateStr · no cycles logged"
            }
            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (stat != null && stat.notes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "> ${stat.notes.joinToString(" | ").lowercase(Locale.ROOT)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "swipe month · today underlined · selected inverted",
        style = MaterialTheme.typography.bodySmall,
        color = palette.dim
    )
    Spacer(modifier = Modifier.height(10.dp))
    CliButton(
        text = "today",
        onClick = {
            currentMonth = YearMonth.from(LocalDate.ofEpochDay(todayEpochDay))
            focusedEpochDay = todayEpochDay
            onSelectDay(todayEpochDay)
        },
        modifier = Modifier.fillMaxWidth()
    )
    if (!immediateSelect) {
        Spacer(modifier = Modifier.height(8.dp))
        CliButton(
            text = "open ${LocalDate.ofEpochDay(focusedEpochDay)}",
            primary = true,
            onClick = { onSelectDay(focusedEpochDay) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun CliCalendarSheet(
    title: String,
    selectedEpochDay: Long,
    todayEpochDay: Long,
    dayRatios: Map<Long, Float> = emptyMap(),
    daySummaries: Map<Long, DayCellStat> = emptyMap(),
    immediateSelect: Boolean = false,
    onSelectDay: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    CliBottomSheet(title = title, onDismiss = onDismiss) {
        CliCalendarContent(
            selectedEpochDay = selectedEpochDay,
            todayEpochDay = todayEpochDay,
            dayRatios = dayRatios,
            daySummaries = daySummaries,
            immediateSelect = immediateSelect,
            onSelectDay = onSelectDay
        )
    }
}

@Composable
fun CliTimePickerContent(
    initialHour: Int = 9,
    initialMinute: Int = 0,
    onSelectTime: (Int, Int) -> Unit
) {
    val palette = DaemonTheme.palette
    var hour by remember { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var minute by remember { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CliButton(text = "+", onClick = { hour = (hour + 1) % 24 })
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "%02d".format(hour),
                style = MaterialTheme.typography.displayMedium,
                color = palette.ink
            )
            Spacer(modifier = Modifier.height(6.dp))
            CliButton(text = "-", onClick = { hour = (hour + 23) % 24 })
        }
        Text(
            text = " : ",
            style = MaterialTheme.typography.displayMedium,
            color = palette.dim,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CliButton(text = "+", onClick = { minute = (minute + 5) % 60 })
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "%02d".format(minute),
                style = MaterialTheme.typography.displayMedium,
                color = palette.ink
            )
            Spacer(modifier = Modifier.height(6.dp))
            CliButton(text = "-", onClick = { minute = (minute + 55) % 60 })
        }
    }
    Spacer(modifier = Modifier.height(14.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(8 to 0, 12 to 30, 18 to 0, 21 to 30).forEach { (h, m) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                    .clickable { hour = h; minute = m },
                contentAlignment = Alignment.Center
            ) {
                Text("%02d:%02d".format(h, m), style = MaterialTheme.typography.bodySmall, color = palette.ink)
            }
        }
    }
    Spacer(modifier = Modifier.height(16.dp))
    CliButton(
        text = "set %02d:%02d".format(hour, minute),
        onClick = { onSelectTime(hour, minute) },
        primary = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun CliTimePickerSheet(
    title: String,
    initialHour: Int = 9,
    initialMinute: Int = 0,
    onSelectTime: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    CliBottomSheet(title = title, onDismiss = onDismiss) {
        CliTimePickerContent(
            initialHour = initialHour,
            initialMinute = initialMinute,
            onSelectTime = onSelectTime
        )
    }
}
