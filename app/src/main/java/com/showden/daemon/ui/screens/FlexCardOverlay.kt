package com.showden.daemon.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.showden.daemon.domain.AchievementDef
import com.showden.daemon.domain.AchievementEngine
import com.showden.daemon.domain.CoreStage
import com.showden.daemon.domain.UnlockKind
import com.showden.daemon.domain.XpAndLevelCalculator
import com.showden.daemon.ui.DaemonUiState
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.icons.resolveLucideDrawable
import com.showden.daemon.ui.theme.DaemonPalette
import com.showden.daemon.ui.theme.DaemonTheme
import com.showden.daemon.ui.components.DaemonCoreDotMatrix
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FlexCardOverlay(
    state: DaemonUiState,
    onSelectFrame: (String) -> Unit,
    onToggleHideName: (Boolean) -> Unit,
    onToggleHideStats: (Boolean) -> Unit,
    onShowNotice: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    val palette = DaemonTheme.palette
    val context = LocalContext.current
    val density = LocalDensity.current
    val level = state.levelProgress.level
    val frameId = state.prefs.selectedCardFrame
    val hideName = state.prefs.flexHideName
    val hideStats = state.prefs.flexHideStats

    val unlockedTrophies = remember(state.achievements) {
        val unlockedIds = state.achievements.filter { it.unlockedAtMillis != null }.map { it.id }.toSet()
        AchievementEngine.catalog
            .filter { unlockedIds.contains(it.id) }
            .sortedByDescending { it.tier }
            .take(8)
    }

    val bestUptime = remember(state.allActiveHabits, state.totalUptimeDisplay) {
        maxOf(
            state.totalUptimeDisplay,
            state.allActiveHabits.maxOfOrNull { it.streak.bestUptime } ?: 0
        )
    }
    val completionRate = state.statsSummary?.completionPercent ?: state.corePercent
    val totalRuns = remember(state.statsSummary, state.achievements) {
        state.statsSummary?.totalCompletions ?: 0
    }
    val heatmap84 = remember(state.todayEpochDay, state.statsSummary) {
        val ratios = state.statsSummary?.dayCells?.associate { it.epochDay to it.fillRatio }.orEmpty()
        (83 downTo 0).map { offset -> ratios[state.todayEpochDay - offset] ?: 0f }
    }
    val todayDateStr = remember(state.todayEpochDay) {
        LocalDate.ofEpochDay(state.todayEpochDay).toString()
    }

    val availableFrames = remember {
        XpAndLevelCalculator.allUnlockables.filter { it.kind == UnlockKind.CARD_FRAME }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("flex_card_overlay")
    ) {
        // Top minimal controls bar (excluded from exported PNG)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("flex_card_close")
            ) {
                DaemonIcon(
                    iconKey = "x",
                    tint = palette.ink,
                    modifier = Modifier.size(20.dp),
                    contentDescription = "Close flex card"
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactToggleChip(
                    label = if (hideName) "name: off" else "name: on",
                    active = !hideName,
                    onClick = { onToggleHideName(!hideName) },
                    testTag = "flex_toggle_name"
                )
                CompactToggleChip(
                    label = if (hideStats) "stats: off" else "stats: on",
                    active = !hideStats,
                    onClick = { onToggleHideStats(!hideStats) },
                    testTag = "flex_toggle_stats"
                )
            }
        }

        // Strict non-scrolling 9:16 card preview fitted to available viewport
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxW = maxWidth
            val maxH = maxHeight
            val cardW = minOf(maxW, maxH * (9f / 16f))
            val cardH = cardW * (16f / 9f)
            // Keep typography independent of OS font scale inside the fixed 9:16 snapshot canvas
            val scale = cardW / 320.dp
            val fontScaleDivisor = density.fontScale.coerceAtLeast(1f)
            fun cardSp(base: Float) = ((base * scale) / fontScaleDivisor).sp

            Box(
                modifier = Modifier
                    .size(width = cardW, height = cardH)
                    .background(palette.bg)
                    .testTag("flex_card_9_16")
            ) {
                // Frame backdrop + border vector Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    when (frameId) {
                        "blueprint" -> {
                            drawRect(palette.ink, style = Stroke(width = 2.dp.toPx()))
                            drawRect(
                                palette.hairline,
                                topLeft = Offset(10.dp.toPx(), 10.dp.toPx()),
                                size = Size(w - 20.dp.toPx(), h - 20.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                            val c = 16.dp.toPx()
                            listOf(
                                Offset(c, c), Offset(w - c, c),
                                Offset(c, h - c), Offset(w - c, h - c)
                            ).forEach { pt ->
                                drawLine(palette.ink, Offset(pt.x - 6.dp.toPx(), pt.y), Offset(pt.x + 6.dp.toPx(), pt.y), 1.5.dp.toPx())
                                drawLine(palette.ink, Offset(pt.x, pt.y - 6.dp.toPx()), Offset(pt.x, pt.y + 6.dp.toPx()), 1.5.dp.toPx())
                            }
                        }
                        "hairline" -> {
                            drawRect(palette.hairline, style = Stroke(width = 1.5.dp.toPx()))
                        }
                        "circuit_frame" -> {
                            drawRect(palette.ink, style = Stroke(width = 2.dp.toPx()))
                            val notch = 18.dp.toPx()
                            listOf(
                                Offset(notch, 0f) to Offset(0f, notch),
                                Offset(w - notch, 0f) to Offset(w, notch),
                                Offset(0f, h - notch) to Offset(notch, h),
                                Offset(w, h - notch) to Offset(w - notch, h)
                            ).forEach { (a, b) -> drawLine(palette.ink, a, b, 2.dp.toPx()) }
                        }
                        "radar_frame" -> {
                            drawRect(palette.ink, style = Stroke(width = 2.dp.toPx()))
                            drawCircle(
                                palette.hairline,
                                radius = w * 0.34f,
                                center = Offset(w / 2f, h * 0.27f),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        "prestige" -> {
                            drawRect(palette.ink, style = Stroke(width = 3.dp.toPx()))
                            drawRect(
                                palette.ink,
                                topLeft = Offset(8.dp.toPx(), 8.dp.toPx()),
                                size = Size(w - 16.dp.toPx(), h - 16.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        else -> {
                            drawRect(palette.ink, style = Stroke(width = 2.5.dp.toPx()))
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp * scale, vertical = 16.dp * scale),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Header: small daemon mark + name + date
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hideName) "[▮] daemon" else "[▮] ${state.prefs.username}@daemon",
                            fontSize = cardSp(11f),
                            fontWeight = FontWeight.Bold,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = todayDateStr,
                            fontSize = cardSp(10f),
                            color = palette.dim,
                            maxLines = 1
                        )
                    }

                    // Core + Stage + Level + XP bar
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DaemonCoreDotMatrix(
                            percent = state.corePercent,
                            stage = state.coreStage,
                            state = state.coreState,
                            skinId = state.prefs.selectedCoreSkin,
                            palette = palette,
                            reducedMotion = state.prefs.reducedMotion,
                            pulseTick = 0L,
                            modifier = Modifier.size(116.dp * scale)
                        )
                        Spacer(modifier = Modifier.height(6.dp * scale))
                        Text(
                            text = "lv $level · ${state.coreStage.label.lowercase(Locale.ROOT)}",
                            fontSize = cardSp(15f),
                            fontWeight = FontWeight.Bold,
                            color = palette.ink,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp * scale))
                        Row(
                            modifier = Modifier.fillMaxWidth(0.86f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp * scale)
                                    .border(1.dp, palette.ink)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(state.levelProgress.progressFraction)
                                        .height(5.dp * scale)
                                        .background(palette.ink)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp * scale))
                            Text(
                                text = if (state.levelProgress.isMaxLevel) "max" else "${state.levelProgress.currentLevelXp}/${state.levelProgress.xpForNextLevel}",
                                fontSize = cardSp(9f),
                                color = palette.dim,
                                maxLines = 1
                            )
                        }
                    }

                    // Stats block (hideable)
                    if (!hideStats) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                                .padding(horizontal = 10.dp * scale, vertical = 8.dp * scale),
                            verticalArrangement = Arrangement.spacedBy(6.dp * scale)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                FlexStatCell("uptime", "${state.totalUptimeDisplay}d", palette, cardSp(9f), cardSp(13f), Modifier.weight(1f))
                                FlexStatCell("best", "${bestUptime}d", palette, cardSp(9f), cardSp(13f), Modifier.weight(1f))
                                FlexStatCell("rate", "${completionRate}%", palette, cardSp(9f), cardSp(13f), Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                FlexStatCell("ascended", "${state.stats.perfectDaysCount}", palette, cardSp(9f), cardSp(13f), Modifier.weight(1f))
                                FlexStatCell("runs", "$totalRuns", palette, cardSp(9f), cardSp(13f), Modifier.weight(1f))
                                FlexStatCell("shields", "${state.shields}", palette, cardSp(9f), cardSp(13f), Modifier.weight(1f))
                            }
                        }
                    }

                    // 12-week compact Canvas mini heatmap
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("12w activity", fontSize = cardSp(9f), color = palette.dim)
                            Text("today ${state.corePercent}%", fontSize = cardSp(9f), color = palette.dim)
                        }
                        Spacer(modifier = Modifier.height(4.dp * scale))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp * scale)
                        ) {
                            val cols = 12
                            val rows = 7
                            val gap = 2.dp.toPx()
                            val cellW = (size.width - gap * (cols - 1)) / cols
                            val cellH = (size.height - gap * (rows - 1)) / rows
                            val cell = minOf(cellW, cellH)
                            val totalGridW = cols * cell + (cols - 1) * gap
                            val startX = (size.width - totalGridW) / 2f

                            for (c in 0 until cols) {
                                for (r in 0 until rows) {
                                    val idx = c * rows + r
                                    val ratio = heatmap84.getOrElse(idx) { 0f }
                                    val x = startX + c * (cell + gap)
                                    val y = r * (cell + gap)
                                    val col = when {
                                        ratio >= 0.99f -> palette.ink
                                        ratio >= 0.5f -> palette.ink.copy(alpha = 0.55f)
                                        ratio > 0f -> palette.ink.copy(alpha = 0.25f)
                                        else -> palette.hairline.copy(alpha = 0.45f)
                                    }
                                    drawRect(
                                        color = col,
                                        topLeft = Offset(x, y),
                                        size = Size(cell, cell)
                                    )
                                }
                            }
                        }
                    }

                    // Top trophy icons (max 8)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (unlockedTrophies.isEmpty()) {
                            Text(
                                text = "[ 0 trophies compiled ]",
                                fontSize = cardSp(9f),
                                color = palette.dim
                            )
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                unlockedTrophies.forEach { def ->
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp * scale)
                                            .border(1.dp, palette.ink, RoundedCornerShape(2.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        DaemonIcon(
                                            iconKey = def.iconKey,
                                            tint = palette.ink,
                                            modifier = Modifier.size(14.dp * scale),
                                            contentDescription = def.title
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Footer daemon mark
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "daemon",
                            fontSize = cardSp(10f),
                            fontWeight = FontWeight.Bold,
                            color = palette.ink
                        )
                        Text(
                            text = "${state.coreState.label.lowercase(Locale.ROOT)} · offline",
                            fontSize = cardSp(9f),
                            color = palette.dim
                        )
                    }
                }
            }
        }

        // Bottom frame picker + [save] + [share] actions (excluded from PNG)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableFrames.forEach { item ->
                    val unlocked = level >= item.requiredLevel
                    val selected = frameId == item.id
                    val label = if (unlocked) item.name.lowercase(Locale.ROOT) else "${item.name.lowercase(Locale.ROOT)} (lv ${item.requiredLevel})"
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .background(if (selected) palette.ink else palette.bg, RoundedCornerShape(2.dp))
                            .border(1.dp, if (unlocked) palette.ink else palette.hairline, RoundedCornerShape(2.dp))
                            .clickable(role = Role.Button) {
                                if (unlocked) onSelectFrame(item.id)
                                else onShowNotice("reach lv ${item.requiredLevel} to unlock ${item.name.lowercase(Locale.ROOT)}")
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) palette.bg else if (unlocked) palette.ink else palette.dim,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                com.showden.daemon.ui.components.CliButton(
                    text = "save",
                    onClick = {
                        val bmp = renderFlexCard1080x1920(
                            context = context,
                            palette = palette,
                            state = state,
                            bestUptime = bestUptime,
                            completionRate = completionRate,
                            totalRuns = totalRuns,
                            heatmap84 = heatmap84,
                            todayDateStr = todayDateStr,
                            unlockedTrophies = unlockedTrophies,
                            frameId = frameId,
                            hideName = hideName,
                            hideStats = hideStats
                        )
                        val saved = saveFlexCardToGallery(context, bmp)
                        bmp.recycle()
                        onShowNotice(if (saved) "flex card saved to gallery" else "could not save image")
                    },
                    modifier = Modifier.weight(1f).testTag("flex_save_button")
                )
                com.showden.daemon.ui.components.CliButton(
                    text = "share",
                    primary = true,
                    onClick = {
                        val bmp = renderFlexCard1080x1920(
                            context = context,
                            palette = palette,
                            state = state,
                            bestUptime = bestUptime,
                            completionRate = completionRate,
                            totalRuns = totalRuns,
                            heatmap84 = heatmap84,
                            todayDateStr = todayDateStr,
                            unlockedTrophies = unlockedTrophies,
                            frameId = frameId,
                            hideName = hideName,
                            hideStats = hideStats
                        )
                        shareFlexCardPng(context, bmp)
                        bmp.recycle()
                    },
                    modifier = Modifier.weight(1f).testTag("flex_share_button")
                )
            }
        }
    }
}

@Composable
private fun CompactToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = DaemonTheme.palette
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .background(if (active) palette.ink else palette.bg, RoundedCornerShape(2.dp))
                .border(1.dp, palette.ink, RoundedCornerShape(2.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (active) palette.bg else palette.ink,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FlexStatCell(
    label: String,
    value: String,
    palette: DaemonPalette,
    labelSize: androidx.compose.ui.unit.TextUnit,
    valueSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontSize = valueSize, fontWeight = FontWeight.Bold, color = palette.ink, maxLines = 1)
        Text(text = label, fontSize = labelSize, color = palette.dim, maxLines = 1)
    }
}

private fun renderFlexCard1080x1920(
    context: Context,
    palette: DaemonPalette,
    state: DaemonUiState,
    bestUptime: Int,
    completionRate: Int,
    totalRuns: Int,
    heatmap84: List<Float>,
    todayDateStr: String,
    unlockedTrophies: List<AchievementDef>,
    frameId: String,
    hideName: Boolean,
    hideStats: Boolean
): Bitmap {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    val bgInt = palette.bg.toArgb()
    val inkInt = palette.ink.toArgb()
    val dimInt = palette.dim.toArgb()
    val hairInt = palette.hairline.toArgb()

    c.drawColor(bgInt)

    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkInt
        style = Paint.Style.STROKE
        strokeWidth = 7f
    }
    val hairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = hairInt
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    val fillInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkInt
        style = Paint.Style.FILL
    }
    val fillDim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dimInt
        style = Paint.Style.FILL
    }
    val fillHair = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = hairInt
        style = Paint.Style.FILL
    }

    // Frame border
    when (frameId) {
        "blueprint" -> {
            c.drawRect(36f, 36f, w - 36f, h - 36f, stroke)
            c.drawRect(66f, 66f, w - 66f, h - 66f, hairPaint)
        }
        "hairline" -> c.drawRect(36f, 36f, w - 36f, h - 36f, hairPaint)
        "circuit_frame" -> {
            c.drawRect(36f, 36f, w - 36f, h - 36f, stroke)
            c.drawLine(90f, 36f, 36f, 90f, stroke)
            c.drawLine(w - 90f, 36f, w - 36f, 90f, stroke)
            c.drawLine(36f, h - 90f, 90f, h - 36f, stroke)
            c.drawLine(w - 36f, h - 90f, w - 90f, h - 36f, stroke)
        }
        "radar_frame" -> {
            c.drawRect(36f, 36f, w - 36f, h - 36f, stroke)
            c.drawCircle(w / 2f, 520f, 340f, hairPaint)
        }
        "prestige" -> {
            c.drawRect(36f, 36f, w - 36f, h - 36f, stroke)
            stroke.strokeWidth = 3f
            c.drawRect(62f, 62f, w - 62f, h - 62f, stroke)
        }
        else -> c.drawRect(36f, 36f, w - 36f, h - 36f, stroke)
    }

    val mono = Typeface.MONOSPACE
    val bold = Typeface.create(mono, Typeface.BOLD)
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkInt; typeface = bold; textSize = 36f
    }
    val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkInt; typeface = bold; textSize = 52f; textAlign = Paint.Align.CENTER
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dimInt; typeface = mono; textSize = 30f
    }
    val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkInt; typeface = bold; textSize = 44f; textAlign = Paint.Align.CENTER
    }
    val statLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dimInt; typeface = mono; textSize = 26f; textAlign = Paint.Align.CENTER
    }

    // Header
    val handleText = if (hideName) "[▮] daemon" else "[▮] ${state.prefs.username}@daemon"
    c.drawText(handleText, 92f, 136f, titlePaint)
    subPaint.textAlign = Paint.Align.RIGHT
    c.drawText(todayDateStr, w - 92f, 136f, subPaint)
    subPaint.textAlign = Paint.Align.LEFT

    // Static dot-matrix Core artwork centered at (540, 470)
    drawBitmapCoreDots(
        canvas = c,
        cx = w / 2f,
        cy = 480f,
        dim = 400f,
        stage = state.coreStage,
        pctNorm = (state.corePercent / 100f).coerceIn(0f, 1f),
        fillInk = fillInk,
        fillDim = fillDim,
        fillHair = fillHair
    )

    c.drawText("lv ${state.levelProgress.level} · ${state.coreStage.label.lowercase(Locale.ROOT)}", w / 2f, 770f, bigPaint)

    // XP Bar
    val barLeft = 140f
    val barRight = w - 140f
    val barTop = 815f
    val barBottom = 842f
    c.drawRect(barLeft, barTop, barRight, barBottom, hairPaint)
    val fillW = (barRight - barLeft) * state.levelProgress.progressFraction
    c.drawRect(barLeft, barTop, barLeft + fillW, barBottom, fillInk)
    val xpText = if (state.levelProgress.isMaxLevel) "max level 60" else "${state.levelProgress.currentLevelXp}/${state.levelProgress.xpForNextLevel} xp"
    statLblPaint.textAlign = Paint.Align.CENTER
    c.drawText(xpText, w / 2f, 886f, statLblPaint)

    // Stats Box
    if (!hideStats) {
        val boxTop = 945f
        val boxBottom = 1230f
        c.drawRect(92f, boxTop, w - 92f, boxBottom, hairPaint)
        val col1 = 270f
        val col2 = 540f
        val col3 = 810f
        c.drawText("${state.totalUptimeDisplay}d", col1, 1025f, statValPaint)
        c.drawText("uptime", col1, 1065f, statLblPaint)
        c.drawText("${bestUptime}d", col2, 1025f, statValPaint)
        c.drawText("best", col2, 1065f, statLblPaint)
        c.drawText("$completionRate%", col3, 1025f, statValPaint)
        c.drawText("rate", col3, 1065f, statLblPaint)

        c.drawText("${state.stats.perfectDaysCount}", col1, 1155f, statValPaint)
        c.drawText("ascended", col1, 1195f, statLblPaint)
        c.drawText("$totalRuns", col2, 1155f, statValPaint)
        c.drawText("runs", col2, 1195f, statLblPaint)
        c.drawText("${state.shields}", col3, 1155f, statValPaint)
        c.drawText("shields", col3, 1195f, statLblPaint)
    }

    // 12-week heatmap
    val hmTop = if (hideStats) 1040f else 1310f
    c.drawText("12w activity", 92f, hmTop - 22f, subPaint)
    val cols = 12
    val rows = 7
    val gap = 10f
    val cell = 36f
    val totalGridW = cols * cell + (cols - 1) * gap
    val startX = (w - totalGridW) / 2f
    for (colIdx in 0 until cols) {
        for (rowIdx in 0 until rows) {
            val idx = colIdx * rows + rowIdx
            val ratio = heatmap84.getOrElse(idx) { 0f }
            val x = startX + colIdx * (cell + gap)
            val y = hmTop + rowIdx * (cell + gap)
            val p = when {
                ratio >= 0.99f -> fillInk
                ratio >= 0.45f -> fillDim
                ratio > 0f -> fillDim
                else -> fillHair
            }
            c.drawRect(RectF(x, y, x + cell, y + cell), p)
        }
    }

    // Top 8 unlocked trophy icons
    val trophyY = hmTop + rows * (cell + gap) + 76f
    if (unlockedTrophies.isEmpty()) {
        c.drawText("[ 0 trophies compiled ]", w / 2f, trophyY + 40f, statLblPaint)
    } else {
        val boxSz = 78f
        val boxGap = 24f
        val rowW = unlockedTrophies.size * boxSz + (unlockedTrophies.size - 1) * boxGap
        val txStart = (w - rowW) / 2f
        unlockedTrophies.forEachIndexed { idx, def ->
            val left = txStart + idx * (boxSz + boxGap)
            c.drawRect(left, trophyY, left + boxSz, trophyY + boxSz, hairPaint)
            val resId = resolveLucideDrawable(def.iconKey)
            val d = ContextCompat.getDrawable(context, resId)?.mutate()
            if (d != null) {
                d.colorFilter = PorterDuffColorFilter(inkInt, PorterDuff.Mode.SRC_IN)
                val pad = 16
                d.setBounds(left.toInt() + pad, trophyY.toInt() + pad, (left + boxSz).toInt() - pad, (trophyY + boxSz).toInt() - pad)
                d.draw(c)
            }
        }
    }

    // Footer
    c.drawText("daemon", 92f, h - 92f, titlePaint)
    subPaint.textAlign = Paint.Align.RIGHT
    c.drawText("${state.coreState.label.lowercase(Locale.ROOT)} · offline", w - 92f, h - 92f, subPaint)

    return bmp
}

private fun drawBitmapCoreDots(
    canvas: AndroidCanvas,
    cx: Float,
    cy: Float,
    dim: Float,
    stage: CoreStage,
    pctNorm: Float,
    fillInk: Paint,
    fillDim: Paint,
    fillHair: Paint
) {
    val grid = 15
    val step = dim / (grid + 1)
    val cIdx = (grid - 1) / 2f
    for (gy in 0 until grid) {
        for (gx in 0 until grid) {
            val px = cx + (gx - cIdx) * step
            val py = cy + (gy - cIdx) * step
            val rx = (gx - cIdx) / cIdx
            val ry = (gy - cIdx) / cIdx
            val dist = kotlin.math.hypot(rx, ry)
            if (dist > 1.02f) continue
            val weight = when (stage) {
                CoreStage.AUTOMATON -> {
                    val head = kotlin.math.abs(rx) <= 0.85f && kotlin.math.abs(ry) <= 0.78f
                    val eye = (kotlin.math.abs(rx + 0.34f) <= 0.16f || kotlin.math.abs(rx - 0.34f) <= 0.16f) && kotlin.math.abs(ry + 0.16f) <= 0.16f
                    val outline = head && (kotlin.math.abs(rx) >= 0.72f || kotlin.math.abs(ry) >= 0.64f)
                    when {
                        eye -> 1f
                        outline -> 0.85f
                        head -> 0.12f
                        else -> 0f
                    }
                }
                CoreStage.ORB -> if (kotlin.math.abs(dist - 0.82f) < 0.14f || dist < 0.55f) 0.9f else 0.1f
                CoreStage.ARCANE -> if (kotlin.math.abs(dist - 0.86f) < 0.12f || kotlin.math.abs(dist - 0.45f) < 0.12f || dist < 0.22f) 0.9f else 0.12f
                CoreStage.PHOENIX -> if (kotlin.math.abs(rx) <= 0.16f || kotlin.math.abs(ry - (0.35f - kotlin.math.abs(rx) * 0.75f)) < 0.32f) 0.9f else 0f
                else -> if (dist < 0.32f + pctNorm * 0.55f) 0.9f else if (dist > 0.78f && (gx + gy) % 2 == 0) 0.4f else 0.12f
            }
            if (weight <= 0f) continue
            val paint = if (weight >= 0.7f) fillInk else if (weight >= 0.3f) fillDim else fillHair
            val r = if (weight >= 0.7f) step * 0.28f else step * 0.15f
            canvas.drawCircle(px, py, r, paint)
        }
    }
}

private fun saveFlexCardToGallery(context: Context, bmp: Bitmap): Boolean {
    return runCatching {
        val fileName = "DAEMON_flex_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/DAEMON")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: return false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            true
        } else {
            @Suppress("DEPRECATION")
            val inserted = MediaStore.Images.Media.insertImage(
                context.contentResolver,
                bmp,
                fileName,
                "DAEMON Flex Card"
            )
            inserted != null
        }
    }.getOrDefault(false)
}

private fun shareFlexCardPng(context: Context, bmp: Bitmap) {
    runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "daemon_flex_card.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share DAEMON Flex Card"))
    }
}
