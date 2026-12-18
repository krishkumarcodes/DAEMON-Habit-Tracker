package com.showden.daemon.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.showden.daemon.BuildConfig
import com.showden.daemon.R
import com.showden.daemon.data.db.HabitSessionStyle
import com.showden.daemon.ui.components.CliBottomSheet
import com.showden.daemon.ui.components.CliButton
import com.showden.daemon.ui.components.CliEmptyState
import com.showden.daemon.ui.components.CliHairline
import com.showden.daemon.ui.components.CliInput
import com.showden.daemon.ui.components.CliKeyValueRow
import com.showden.daemon.ui.components.CliSectionHeader
import com.showden.daemon.ui.components.SlideToCompleteTrack
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private const val GITHUB_URL = "https://github.com/krishkumarcodes/DAEMON-Habit-Tracker"

data class HelpTopic(
    val id: String,
    val title: String,
    val summary: String,
    val lines: List<String>
)

private val helpTopics: List<HelpTopic> = listOf(
    HelpTopic(
        id = "today_gestures",
        title = "today & gestures",
        summary = "tap, swipe, long-press, reorder, and date strip",
        lines = listOf(
            "> tap a row's [ ] box to complete or step +1.",
            "> swipe right on a row to complete; swipe left to skip (preserves uptime).",
            "> long-press any row for details, edit, note, pause, archive, or session view.",
            "> press & hold the Core (~1s) on Today to open your 9:16 Flex Card.",
            "> use the top edit icon to drag-reorder rows or nudge with arrows."
        )
    ),
    HelpTopic(
        id = "habit_types",
        title = "habit types",
        summary = "check, count, amount, timer, quit",
        lines = listOf(
            "> check: single daily completion [ ] -> [■].",
            "> count: integer steps toward a target (e.g. 8 glasses, +1 per tap).",
            "> amount: fractional units such as liters, km, or hours.",
            "> timer: launches a dedicated focus countdown screen & background notification.",
            "> quit: tracks clean days since last reset without losing history."
        )
    ),
    HelpTopic(
        id = "session_templates",
        title = "session templates",
        summary = "12 tailored screens: breathe, focus, study, read, workout, stretch, meditate, journal, hydrate, sleep, tidy, code",
        lines = listOf(
            "> pick a session style in the habit editor or auto-assign from Library.",
            "> breathe: animated dot field for box (4-4-4-4), 4-7-8, or custom rhythm.",
            "> focus / study: pomodoro rounds, breaks, optional keep-screen-on & recap note.",
            "> read / hydrate / tidy / code: live page steppers, filling glass, item counter, commit log.",
            "> workout / stretch / meditate / sleep: intervals, guided poses, slow ring, wind-down checklist."
        )
    ),
    HelpTopic(
        id = "quick_actions",
        title = "quick actions",
        summary = "tap-driven command prompt for normal workflows",
        lines = listOf(
            "> open the terminal icon on Today for instant tappable actions.",
            "> pick complete, add, start timer, skip, stats, theme, or backup without typing.",
            "> or type plain phrases like 'done water', 'focus 25', or 'add read' for a live preview."
        )
    ),
    HelpTopic(
        id = "xp_levels_shields",
        title = "xp, levels & shields",
        summary = "level 1-60 evolution curve, 10 Core stages, and uptime shields",
        lines = listOf(
            "> xp awards: +10 daemon run, +15 routine pipeline, +20 daily quest, +25 perfect day.",
            "> xp is earned once per habit per day; undo cleanly reverts it.",
            "> level curve: level n -> n+1 requires 30 + 20*(n-1) xp, capped at level 60.",
            "> shields: earn 1 shield every 7 perfect (100%) days, up to a max of 3 held.",
            "> how shields work: when you miss a scheduled day (with vacation mode off), a shield is automatically spent to protect your uptime streak instead of resetting it."
        )
    ),
    HelpTopic(
        id = "trophies",
        title = "trophies",
        summary = "6 families x 4 tiers on one compact grid",
        lines = listOf(
            "> families: runs, streak, perfect days, routines, focus time, and variety.",
            "> each family scales from tier I to tier IV with 4 tier pips.",
            "> tap any trophy cell to inspect exact counts, unlock date, and CLI quote.",
            "> Core stages evolve through levels and are separate from trophies."
        )
    ),
    HelpTopic(
        id = "flex_card",
        title = "flex card",
        summary = "single-screen 9:16 profile card + 1080x1920 png export",
        lines = listOf(
            "> tap the Core on Me, or press & hold the Core (~1s) on Today.",
            "> toggle name or stats visibility and switch unlocked frame styles.",
            "> tap [save] to store a crisp 1080x1920 PNG in Pictures/DAEMON.",
            "> tap [share] to post directly with zero buttons or system bars."
        )
    ),
    HelpTopic(
        id = "backup",
        title = "backup",
        summary = "json restore with validation preview + csv log export",
        lines = listOf(
            "> json backup saves habits, session configs, logs, notes, routines, categories, XP, trophies, and all settings.",
            "> restore validates the JSON and previews exact record counts before replacing local data.",
            "> csv export writes clean spreadsheet-ready daily completion & note rows."
        )
    )
)

fun LazyListScope.profileHelpSection(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    expandedTopicIds: Set<String>,
    onToggleTopic: (String) -> Unit,
    onOpenFlexCard: () -> Unit,
    onTryHoldCore: () -> Unit,
    onTrySessionDemo: () -> Unit,
    onTrySlideDemo: () -> Unit,
    onReplayGuide: () -> Unit
) {
    item(key = "help_highlights") {
        val palette = DaemonTheme.palette
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "## featured highlights",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.dim
            )

            HelpHighlightCard(
                badge = "FEATURE 01",
                title = "flex card",
                description = "9:16 profile snapshot with live Core, 12w heatmap, top trophies & 1080×1920 PNG export.",
                onTry = onOpenFlexCard,
                testTag = "help_try_flex"
            )
            HelpHighlightCard(
                badge = "FEATURE 02",
                title = "hold the core",
                description = "press & hold the dot-matrix Core on Today for ~1s until the ring loads.",
                onTry = onTryHoldCore,
                testTag = "help_try_hold_core"
            )
            HelpHighlightCard(
                badge = "FEATURE 03",
                title = "session templates",
                description = "12 custom session views including breathe, pomodoro focus, workout, read, hydrate & code.",
                onTry = onTrySessionDemo,
                testTag = "help_try_session"
            )
            HelpHighlightCard(
                badge = "FEATURE 04",
                title = "slide to complete",
                description = "swipe right across the >>> track to finish any focus session cleanly.",
                onTry = onTrySlideDemo,
                testTag = "help_try_slide"
            )

            Spacer(modifier = Modifier.height(4.dp))
            CliInput(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = "search help topics (shields, xp, swipe, backup)...",
                prompt = "/",
                singleLine = true,
                modifier = Modifier.testTag("help_search_input")
            )
        }
        CliHairline()
    }

    val q = searchQuery.trim().lowercase(Locale.ROOT)
    val filteredTopics = if (q.isEmpty()) {
        helpTopics
    } else {
        helpTopics.filter { topic ->
            topic.title.contains(q, ignoreCase = true) ||
                topic.summary.contains(q, ignoreCase = true) ||
                topic.lines.any { it.contains(q, ignoreCase = true) }
        }
    }

    if (filteredTopics.isEmpty()) {
        item(key = "help_empty") {
            CliEmptyState(
                ascii = listOf("[ no match ]"),
                message = "no help topics match \"$searchQuery\"."
            )
        }
    } else {
        items(filteredTopics, key = { "topic_${it.id}" }) { topic ->
            val palette = DaemonTheme.palette
            val isExpanded = q.isNotEmpty() || expandedTopicIds.contains(topic.id)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clickable(role = Role.Button, onClick = { onToggleTopic(topic.id) })
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "## ${topic.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink
                        )
                        Text(
                            text = topic.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.dim
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    DaemonIcon(
                        iconKey = if (isExpanded) "chevron_down" else "chevron_right",
                        tint = palette.dim,
                        modifier = Modifier.size(16.dp)
                    )
                }

                AnimatedVisibility(visible = isExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        topic.lines.forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.ink.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
                CliHairline()
            }
        }
    }

    item(key = "help_replay") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CliButton(
                text = "replay spotlight guide",
                onClick = onReplayGuide,
                modifier = Modifier.fillMaxWidth().testTag("replay_guide_button")
            )
        }
    }
}

@Composable
private fun HelpHighlightCard(
    badge: String,
    title: String,
    description: String,
    onTry: () -> Unit,
    testTag: String
) {
    val palette = DaemonTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(2.dp))
            .border(1.5.dp, palette.ink, RoundedCornerShape(2.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .background(palette.ink, RoundedCornerShape(2.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.bg,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
            }

            CliButton(
                text = "try it",
                primary = true,
                onClick = onTry,
                modifier = Modifier.testTag(testTag)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = palette.dim
        )
    }
}

@Composable
fun HelpSlideSandboxSheet(
    onCompleted: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = DaemonTheme.palette
    CliBottomSheet(
        title = "try: slide to complete",
        onDismiss = onDismiss
    ) {
        Text(
            text = "drag the [>>>] handle all the way right. releasing before 82% springs it back. an accessible confirm option sits right below.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.dim
        )
        Spacer(modifier = Modifier.height(16.dp))
        SlideToCompleteTrack(
            onComplete = {
                onCompleted()
                onDismiss()
            },
            label = ">>> slide to complete",
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun HelpSessionDemoPickerSheet(
    onPickStyle: (HabitSessionStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = DaemonTheme.palette
    val styles = HabitSessionStyle.entries.filter { it != HabitSessionStyle.NONE }
    CliBottomSheet(
        title = "try a session template",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "pick any template to preview its dedicated screen:",
                style = MaterialTheme.typography.bodySmall,
                color = palette.dim
            )
            Spacer(modifier = Modifier.height(10.dp))
            styles.forEach { st ->
                val iconKey = when (st) {
                    HabitSessionStyle.BREATHE -> "wind"
                    HabitSessionStyle.FOCUS -> "focus"
                    HabitSessionStyle.STUDY -> "book_open"
                    HabitSessionStyle.READ -> "book"
                    HabitSessionStyle.WORKOUT -> "dumbbell"
                    HabitSessionStyle.STRETCH -> "stretch_horizontal"
                    HabitSessionStyle.MEDITATE -> "flower_2"
                    HabitSessionStyle.JOURNAL -> "notebook_pen"
                    HabitSessionStyle.HYDRATE -> "glass_water"
                    HabitSessionStyle.SLEEP -> "moon_star"
                    HabitSessionStyle.TIDY -> "sparkles"
                    HabitSessionStyle.CODE -> "code"
                    HabitSessionStyle.NONE -> "timer"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(role = Role.Button, onClick = {
                            onPickStyle(st)
                            onDismiss()
                        })
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DaemonIcon(iconKey = iconKey, tint = palette.ink, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(st.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.ink)
                        Text(st.summary, style = MaterialTheme.typography.bodySmall, color = palette.dim)
                    }
                    Text("[open]", style = MaterialTheme.typography.labelMedium, color = palette.ink)
                }
                CliHairline()
            }
        }
    }
}

fun LazyListScope.profileAboutSection(
    reducedMotion: Boolean,
    onShowNotice: (String) -> Unit
) {
    item(key = "about_hero") {
        val palette = DaemonTheme.palette
        val context = LocalContext.current

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedDotMatrixAppIcon(
                reducedMotion = reducedMotion,
                modifier = Modifier.size(120.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "daemon",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = palette.ink
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.labelMedium,
                color = palette.dim
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_tagline).lowercase(Locale.ROOT),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.ink,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .border(1.dp, palette.ink, RoundedCornerShape(2.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "developer: KRISHKUMARCODES",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            CliButton(
                text = "github ↗",
                primary = true,
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL))
                        )
                    }.onFailure {
                        onShowNotice("open $GITHUB_URL in your browser")
                    }
                },
                modifier = Modifier.testTag("about_github_button")
            )
        }
        CliHairline()
    }

    item(key = "about_specs") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            CliKeyValueRow(key = "app", value = "daemon")
            CliKeyValueRow(key = "version", value = BuildConfig.VERSION_NAME)
            CliKeyValueRow(key = "developer", value = "KRISHKUMARCODES")
            CliKeyValueRow(key = "network", value = "none (100% offline)")
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "no accounts, no ads, no analytics, zero internet permission. every byte stays on your device.",
                style = MaterialTheme.typography.bodySmall,
                color = DaemonTheme.palette.dim
            )
        }
        CliHairline()
    }

    item(key = "about_licenses_hdr") {
        CliSectionHeader(title = "open source licenses")
    }

    item(key = "about_licenses") {
        val palette = DaemonTheme.palette
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "lucide icons — isc license",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "copyright (c) for portions of lucide are held by cole bemis 2013-2022 as part of feather (mit). all other copyright (c) for lucide are held by lucide contributors 2022.\npermission to use, copy, modify, and/or distribute this software for any purpose with or without fee is hereby granted, provided that the above copyright notice and this permission notice appear in all copies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "jetbrains mono — sil open font license 1.1",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "copyright 2020 the jetbrains mono project authors (https://github.com/jetbrains/jetbrainsmono).\nthis font software is licensed under the sil open font license, version 1.1.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim
                )
            }
        }
    }
}

/**
 * Centered animated dot-matrix [▮] app icon that assembles itself from dispersed dots.
 */
@Composable
private fun AnimatedDotMatrixAppIcon(
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    val assemble = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            assemble.snapTo(1f)
        } else {
            assemble.snapTo(0f)
            assemble.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
    }

    val blinkAlpha = if (reducedMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "about_cursor")
        val a by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(620, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "about_cursor_blink"
        )
        a
    }

    Canvas(modifier = modifier) {
        val grid = 13
        val dim = minOf(size.width, size.height)
        val step = dim / (grid + 1)
        val progress = assemble.value.coerceIn(0f, 1f)
        val scatter = (1f - progress) * dim * 0.42f

        for (y in 0 until grid) {
            for (x in 0 until grid) {
                val isBorder = x == 0 || x == grid - 1 || y == 0 || y == grid - 1
                val isLeftBracket = (y in 2..10 && x == 2) || ((y == 2 || y == 10) && x == 3)
                val isRightBracket = (y in 2..10 && x == 10) || ((y == 2 || y == 10) && x == 9)
                val isCursorBlock = (x in 5..7 && y in 3..9)

                if (!isBorder && !isLeftBracket && !isRightBracket && !isCursorBlock) continue

                val targetX = (x + 1) * step
                val targetY = (y + 1) * step
                val angle = ((x * 37 + y * 53) % 360) * (Math.PI / 180.0).toFloat()
                val drawX = targetX + cos(angle) * scatter
                val drawY = targetY + sin(angle) * scatter

                val color = when {
                    isCursorBlock -> palette.ink.copy(alpha = progress * blinkAlpha)
                    isLeftBracket || isRightBracket -> palette.ink.copy(alpha = progress)
                    else -> palette.hairline.copy(alpha = progress * 0.85f)
                }
                val r = if (isCursorBlock || isLeftBracket || isRightBracket) step * 0.34f else step * 0.14f
                drawCircle(color = color, radius = r, center = Offset(drawX, drawY))
            }
        }
    }
}
