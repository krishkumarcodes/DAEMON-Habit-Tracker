package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.HabitEntity
import com.example.data.db.HabitType
import com.example.domain.LibraryCatalog
import com.example.domain.StarterRoutineTemplate
import com.example.ui.DaemonUiState
import com.example.ui.components.CliButton
import com.example.ui.components.CliDialog
import com.example.ui.components.CliEmptyState
import com.example.ui.components.CliHairline
import com.example.ui.components.CliHeader
import com.example.ui.components.CliInput
import com.example.ui.components.CliPickerSheet
import com.example.ui.components.CliSectionHeader
import com.example.ui.icons.DaemonIcon
import com.example.ui.theme.DaemonTheme
import java.util.Locale

@Composable
fun LibraryScreen(
    state: DaemonUiState,
    onAddPrefilledHabit: (HabitEntity) -> Unit,
    onInstallRoutine: (StarterRoutineTemplate) -> Unit,
    onCreateCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Popular") }
    var routinesExpanded by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showNewCatDialog by remember { mutableStateOf(false) }

    val categoryTabs = remember(state.categories) {
        LibraryCatalog.allCategoryTabs(state.categories)
    }
    val filteredTemplates = remember(query, selectedCategory) {
        LibraryCatalog.filterTemplates(query, selectedCategory)
    }
    val activeHabitNames = remember(state.allActiveHabits) {
        state.allActiveHabits.map { it.habit.name.trim().lowercase(Locale.ROOT) }.toSet()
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
            item(key = "lib_header") {
                CliHeader(
                    path = "library",
                    username = state.prefs.username,
                    reducedMotion = state.prefs.reducedMotion
                )
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    CliInput(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "search…",
                        prompt = "/",
                        singleLine = true,
                        testTag = "library_search_input"
                    )
                }
            }

            // Underlined category tab line + [all] picker trigger
            item(key = "cat_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        categoryTabs.forEach { tab ->
                            val selected = tab == selectedCategory
                            Column(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { selectedCategory = tab }
                                    .padding(horizontal = 2.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = tab.lowercase(Locale.ROOT),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) palette.ink else palette.dim,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(2.dp)
                                        .background(if (selected) palette.ink else palette.bg)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(role = Role.Button) { showCategoryPicker = true }
                            .padding(horizontal = 8.dp)
                            .testTag("library_all_categories"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "[all]",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink,
                            maxLines = 1
                        )
                    }
                }
                CliHairline()
            }

            // Collapsible vertical starter routines
            item(key = "starter_routines_hdr") {
                CliSectionHeader(
                    title = "starter routines",
                    trailing = "${LibraryCatalog.starterRoutines.size}",
                    expanded = routinesExpanded,
                    onToggle = { routinesExpanded = !routinesExpanded }
                )
            }
            if (routinesExpanded) {
                items(LibraryCatalog.starterRoutines, key = { "sr_${it.id}" }) { rt ->
                    val installed = state.routineRows.any { it.routine.name.equals(rt.name, ignoreCase = true) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !installed) { onInstallRoutine(rt) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                                DaemonIcon(
                                    iconKey = rt.iconKey,
                                    tint = if (installed) palette.dim else palette.ink,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rt.name.lowercase(Locale.ROOT),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (installed) palette.dim else palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rt.templateIds.size} steps · ${rt.description.lowercase(Locale.ROOT)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.dim,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier.width(64.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = if (installed) "[added]" else "[add]",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (installed) FontWeight.Normal else FontWeight.Bold,
                                    color = if (installed) palette.dim else palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                        CliHairline()
                    }
                }
            }

            item(key = "tpl_sec_hdr") {
                CliSectionHeader(
                    title = selectedCategory.lowercase(Locale.ROOT),
                    trailing = "${filteredTemplates.size}"
                )
            }

            if (filteredTemplates.isEmpty()) {
                item(key = "lib_empty") {
                    CliEmptyState(
                        ascii = listOf(
                            "+-------------+",
                            "| 0 matches   |",
                            "+-------------+"
                        ),
                        message = "no templates in '${selectedCategory.lowercase(Locale.ROOT)}' match your filter.",
                        actionLabel = "new custom daemon",
                        onAction = {
                            onAddPrefilledHabit(
                                HabitEntity(
                                    name = "",
                                    category = if (selectedCategory == "Popular") "Health" else selectedCategory,
                                    startDateEpochDay = state.todayEpochDay
                                )
                            )
                        }
                    )
                }
            } else {
                items(filteredTemplates, key = { it.id }) { tpl ->
                    val alreadyAdded = activeHabitNames.contains(tpl.name.trim().lowercase(Locale.ROOT))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAddPrefilledHabit(tpl.toHabitEntity(state.todayEpochDay)) }
                            .testTag("lib_add_${tpl.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                                DaemonIcon(
                                    iconKey = tpl.iconKey,
                                    tint = palette.ink,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tpl.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tpl.tip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.dim,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val defaultLabel = when (tpl.type) {
                                    HabitType.CHECK -> "${tpl.type.label} · ${tpl.scheduleType.label}"
                                    HabitType.QUIT -> "quit · daily clean"
                                    else -> {
                                        val tgt = if (tpl.targetValue % 1.0 == 0.0) tpl.targetValue.toInt().toString() else tpl.targetValue.toString()
                                        "${tpl.type.label} ($tgt ${tpl.unit}) · ${tpl.scheduleType.label}"
                                    }
                                }.lowercase(Locale.ROOT)
                                Text(
                                    text = defaultLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.dim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier.width(64.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = if (alreadyAdded) "[added]" else "[add]",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (alreadyAdded) FontWeight.Normal else FontWeight.Bold,
                                    color = if (alreadyAdded) palette.dim else palette.ink,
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

    if (showCategoryPicker) {
        CliPickerSheet(
            title = "categories",
            items = categoryTabs,
            selected = selectedCategory,
            itemLabel = { it.lowercase(Locale.ROOT) },
            searchable = true,
            extraActionLabel = "new category",
            onExtraAction = {
                showCategoryPicker = false
                showNewCatDialog = true
            },
            onSelect = { cat ->
                selectedCategory = cat
                showCategoryPicker = false
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showNewCatDialog) {
        var catName by remember { mutableStateOf("") }
        CliDialog(
            title = "new category",
            onDismiss = { showNewCatDialog = false }
        ) {
            CliInput(
                value = catName,
                onValueChange = { catName = it },
                placeholder = "category name…",
                singleLine = true
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CliButton(
                    text = "cancel",
                    onClick = { showNewCatDialog = false },
                    modifier = Modifier.weight(1f)
                )
                CliButton(
                    text = "create",
                    primary = true,
                    onClick = {
                        val trimmed = catName.trim()
                        if (trimmed.isNotEmpty()) {
                            onCreateCategory(trimmed)
                            selectedCategory = trimmed
                        }
                        showNewCatDialog = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
