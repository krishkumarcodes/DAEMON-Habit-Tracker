package com.showden.daemon.ui.components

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.RoutineEntity
import com.showden.daemon.data.db.TimeOfDaySlot
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import java.util.Locale

@Composable
fun RoutineEditorSheet(
    initialRoutine: RoutineEntity?,
    availableHabits: List<HabitEntity>,
    onSave: (RoutineEntity) -> Unit,
    onDelete: ((Long) -> Unit)?,
    onDismiss: () -> Unit
) {
    val palette = DaemonTheme.palette
    var name by remember(initialRoutine) { mutableStateOf(initialRoutine?.name ?: "") }
    var timeOfDay by remember(initialRoutine) { mutableStateOf(initialRoutine?.timeOfDay ?: TimeOfDaySlot.MORNING) }
    var selectedIds by remember(initialRoutine) {
        mutableStateOf(
            (initialRoutine?.habitIdsCsv ?: "")
                .split(',')
                .mapNotNull { it.trim().toLongOrNull() }
        )
    }
    var habitQuery by remember { mutableStateOf("") }
    val filteredHabits = remember(availableHabits, habitQuery) {
        val q = habitQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) availableHabits
        else availableHabits.filter {
            it.name.lowercase(Locale.ROOT).contains(q) || it.category.lowercase(Locale.ROOT).contains(q)
        }
    }

    val isValid = name.trim().isNotEmpty() && selectedIds.isNotEmpty()

    CliBottomSheet(
        title = if (initialRoutine == null) "new routine" else "edit routine",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("name", style = MaterialTheme.typography.bodySmall, color = palette.dim)
            CliInput(
                value = name,
                onValueChange = { name = it },
                placeholder = "morning boot"
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text("time of day", style = MaterialTheme.typography.bodySmall, color = palette.dim)
            Spacer(modifier = Modifier.height(6.dp))
            val slots = TimeOfDaySlot.entries
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                slots.chunked(2).forEach { rowSlots ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowSlots.forEach { slot ->
                            val selected = slot == timeOfDay
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) palette.ink else palette.hairline,
                                        shape = RoundedCornerShape(2.dp)
                                    )
                                    .background(if (selected) palette.ink else palette.bg)
                                    .clickable { timeOfDay = slot }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = slot.label.lowercase(Locale.ROOT),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) palette.bg else palette.dim,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (selectedIds.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text("## chain order (${selectedIds.size})", style = MaterialTheme.typography.labelLarge, color = palette.ink)
                Spacer(modifier = Modifier.height(6.dp))
                val byId = availableHabits.associateBy { it.id }
                selectedIds.forEachIndexed { idx, hid ->
                    val h = byId[hid] ?: return@forEachIndexed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.CenterStart) {
                            Text("${idx + 1}.", style = MaterialTheme.typography.bodyMedium, color = palette.dim)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            DaemonIcon(h.iconKey, palette.ink, Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = h.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable(enabled = idx > 0) {
                                    val m = selectedIds.toMutableList()
                                    val item = m.removeAt(idx)
                                    m.add(idx - 1, item)
                                    selectedIds = m
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            DaemonIcon("arrow_up", if (idx > 0) palette.ink else palette.hairline, Modifier.size(18.dp), "move up")
                        }
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable(enabled = idx < selectedIds.lastIndex) {
                                    val m = selectedIds.toMutableList()
                                    val item = m.removeAt(idx)
                                    m.add(idx + 1, item)
                                    selectedIds = m
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            DaemonIcon("arrow_down", if (idx < selectedIds.lastIndex) palette.ink else palette.hairline, Modifier.size(18.dp), "move down")
                        }
                    }
                    CliHairline()
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("## select habits", style = MaterialTheme.typography.labelLarge, color = palette.ink)
            if (availableHabits.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                CliInput(
                    value = habitQuery,
                    onValueChange = { habitQuery = it },
                    placeholder = "search habits…",
                    prompt = "/"
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (availableHabits.isEmpty()) {
                Text("create at least one habit first.", style = MaterialTheme.typography.bodySmall, color = palette.dim)
            } else if (filteredHabits.isEmpty()) {
                CliEmptyState(
                    ascii = listOf("+-----------+", "| 0 matches |", "+-----------+"),
                    message = "no habits match '${habitQuery.trim().lowercase(Locale.ROOT)}'."
                )
            } else {
                filteredHabits.forEach { h ->
                    val checked = selectedIds.contains(h.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                                selectedIds = if (checked) selectedIds - h.id else selectedIds + h.id
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CliCheckbox(
                            checked = checked,
                            onClick = null,
                            modifier = Modifier.width(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            DaemonIcon(h.iconKey, palette.ink, Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = h.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CliHairline()
                }
            }

            if (initialRoutine != null && onDelete != null) {
                Spacer(modifier = Modifier.height(16.dp))
                CliHoldDestructiveButton(
                    text = "delete routine",
                    onConfirm = { onDelete(initialRoutine.id) }
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        CliHairline()
        Spacer(modifier = Modifier.height(10.dp))
        CliButton(
            text = "save",
            onClick = {
                onSave(
                    RoutineEntity(
                        id = initialRoutine?.id ?: 0L,
                        name = name.trim(),
                        iconKey = initialRoutine?.iconKey ?: "circle_play",
                        colorHex = 0xFFF5F5F5L,
                        timeOfDay = timeOfDay,
                        habitIdsCsv = selectedIds.joinToString(","),
                        sortOrder = initialRoutine?.sortOrder ?: 0
                    )
                )
            },
            enabled = isValid,
            primary = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
