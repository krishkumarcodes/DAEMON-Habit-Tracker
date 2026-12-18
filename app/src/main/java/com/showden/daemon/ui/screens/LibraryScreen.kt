package com.showden.daemon.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.domain.LibraryCatalog
import com.showden.daemon.domain.StarterRoutineTemplate
import com.showden.daemon.ui.DaemonUiState
import com.showden.daemon.ui.components.CliButton
import com.showden.daemon.ui.components.CliDialog
import com.showden.daemon.ui.components.CliEmptyState
import com.showden.daemon.ui.components.CliHairline
import com.showden.daemon.ui.components.CliHeader
import com.showden.daemon.ui.components.CliInput
import com.showden.daemon.ui.components.CliPickerSheet
import com.showden.daemon.ui.components.CliSectionHeader
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import java.util.Locale
import kotlin.math.abs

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
    var expandedRoutineIds by remember { mutableStateOf(setOf<String>()) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showNewCatDialog by remember { mutableStateOf(false) }
    val templateById = remember { LibraryCatalog.templates.associateBy { it.id } }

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
            contentPadding = PaddingValues(bottom = 124.dp)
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

            // Underlined category tab line (48dp shared baseline, fade edge, pinned [all])
            item(key = "cat_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(start = 20.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalScroll(rememberScrollState())
                                .padding(end = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            categoryTabs.forEach { tab ->
                                val selected = tab == selectedCategory
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .clickable { selectedCategory = tab }
                                        .padding(horizontal = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tab.lowercase(Locale.ROOT),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) palette.ink else palette.dim,
                                        maxLines = 1
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 6.dp)
                                            .width(24.dp)
                                            .height(2.dp)
                                            .background(if (selected) palette.ink else Color.Transparent)
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(28.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color.Transparent, palette.bg)
                                    )
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp)
                            .fillMaxHeight()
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
                    val isStepsOpen = expandedRoutineIds.contains(rt.id)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expandedRoutineIds = if (isStepsOpen) expandedRoutineIds - rt.id else expandedRoutineIds + rt.id
                            }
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
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 76.dp, minHeight = 48.dp)
                                    .clickable(enabled = !installed) { onInstallRoutine(rt) },
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                AnimatedContent(
                                    targetState = installed,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "rt_add_morph"
                                ) { done ->
                                    Text(
                                        text = if (done) "[added ✓]" else "[add]",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (done) FontWeight.Normal else FontWeight.Bold,
                                        color = if (done) palette.dim else palette.ink,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (isStepsOpen) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.surface)
                                    .padding(start = 56.dp, end = 20.dp, top = 8.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rt.templateIds.forEachIndexed { idx, tid ->
                                    val stepTpl = templateById[tid]
                                    if (stepTpl != null) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${idx + 1}.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.dim,
                                                modifier = Modifier.width(20.dp)
                                            )
                                            DaemonIcon(
                                                iconKey = stepTpl.iconKey,
                                                tint = palette.ink,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stepTpl.name.lowercase(Locale.ROOT),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = stepTpl.type.label.lowercase(Locale.ROOT),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.dim
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        CliHairline()
                    }
                }
            }

            item(key = "tpl_sec_hdr") {
                val secTitle = if (query.isNotBlank()) "search results" else selectedCategory.lowercase(Locale.ROOT)
                CliSectionHeader(
                    title = secTitle,
                    trailing = "${filteredTemplates.size}"
                )
            }

            if (query.isBlank()) {
                item(key = "cat_dot_art") {
                    CategoryDotMatrixBanner(
                        category = selectedCategory,
                        count = filteredTemplates.size
                    )
                }
            }

            if (filteredTemplates.isEmpty()) {
                item(key = "lib_empty") {
                    CliEmptyState(
                        ascii = listOf(
                            "+-------------+",
                            "| 0 matches   |",
                            "+-------------+"
                        ),
                        message = if (query.isNotBlank()) {
                            "no templates match '${query.trim().lowercase(Locale.ROOT)}'."
                        } else {
                            "no templates in '${selectedCategory.lowercase(Locale.ROOT)}'."
                        },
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
                                modifier = Modifier.width(84.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                AnimatedContent(
                                    targetState = alreadyAdded,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "tpl_add_morph"
                                ) { added ->
                                    Text(
                                        text = if (added) "[added ✓]" else "[add]",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (added) FontWeight.Normal else FontWeight.Bold,
                                        color = if (added) palette.dim else palette.ink,
                                        maxLines = 1
                                    )
                                }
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

@Composable
private fun CategoryDotMatrixBanner(
    category: String,
    count: Int
) {
    val palette = DaemonTheme.palette
    val seed = remember(category) { abs(category.hashCode()) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(
                modifier = Modifier
                    .size(56.dp, 36.dp)
                    .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                    .background(palette.surface)
            ) {
                val cols = 9
                val rows = 5
                val stepX = size.width / (cols + 1)
                val stepY = size.height / (rows + 1)
                for (r in 1..rows) {
                    for (c in 1..cols) {
                        val bit = ((seed shr ((r * 3 + c) % 24)) and 1) == 1 || (r + c + seed) % 3 == 0
                        if (bit) {
                            drawCircle(
                                color = if ((r + c) % 2 == 0) palette.ink else palette.dim,
                                radius = 2.dp.toPx(),
                                center = Offset(c * stepX, r * stepY)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${category.lowercase(Locale.ROOT)} // templates",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                Text(
                    text = "$count curated daemons · tap to customize & spawn",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim
                )
            }
        }
        CliHairline()
    }
}
