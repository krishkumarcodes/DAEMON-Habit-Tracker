package com.showden.daemon.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.showden.daemon.domain.AchievementFamily
import com.showden.daemon.domain.CoreState
import com.showden.daemon.service.SoundEffects
import com.showden.daemon.ui.CelebrationEvent
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonPalette
import com.showden.daemon.ui.theme.DaemonTheme
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CelebrationOverlay(
    event: CelebrationEvent,
    username: String,
    skinId: String,
    soundPack: String,
    soundsEnabled: Boolean,
    hapticsEnabled: Boolean,
    reducedMotion: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val fullCliLine = remember(event) {
        when (event) {
            is CelebrationEvent.Trophy -> event.def.flavorMessage
            is CelebrationEvent.LevelUp -> when {
                event.isNewStage -> "> core evolved: stage %02d ${event.stage.label.lowercase(Locale.ROOT)}.".format(event.stage.stageNumber)
                event.unlockedItems.isNotEmpty() -> "> level ${event.newLevel} reached · unlocked ${event.unlockedItems.first().name.lowercase(Locale.ROOT)}."
                else -> "> level ${event.newLevel} compiled. system steady."
            }
        }
    }

    val tierOrLevelScale = when (event) {
        is CelebrationEvent.Trophy -> event.def.tier.coerceIn(1, 4)
        is CelebrationEvent.LevelUp -> if (event.isNewStage) 4 else 2
    }

    val slamScale = remember(event) { Animatable(if (reducedMotion) 1f else 1.85f) }
    val shockwave = remember(event) { Animatable(if (reducedMotion) 1f else 0f) }
    var visibleChars by remember(event) { mutableIntStateOf(if (reducedMotion) fullCliLine.length else 0) }

    LaunchedEffect(event, reducedMotion) {
        if (hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        if (soundsEnabled) {
            SoundEffects.playAscended(soundPack)
        }
        if (reducedMotion) {
            slamScale.snapTo(1f)
            shockwave.snapTo(1f)
            visibleChars = fullCliLine.length
        } else {
            slamScale.snapTo(1.85f)
            shockwave.snapTo(0f)
            slamScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            shockwave.animateTo(1f, tween(680))
        }
    }

    LaunchedEffect(event, reducedMotion) {
        if (reducedMotion) {
            visibleChars = fullCliLine.length
        } else {
            visibleChars = 0
            for (i in 1..fullCliLine.length) {
                visibleChars = i
                delay(16L)
            }
        }
    }

    val headerTag = when (event) {
        is CelebrationEvent.Trophy -> "${event.def.family.label} · tier ${event.def.tier}/4"
        is CelebrationEvent.LevelUp -> if (event.isNewStage) "core evolution · stage %02d".format(event.stage.stageNumber) else "level up · lv ${event.newLevel}"
    }
    val mainTitle = when (event) {
        is CelebrationEvent.Trophy -> event.def.title.lowercase(Locale.ROOT)
        is CelebrationEvent.LevelUp -> if (event.isNewStage) event.stage.label.lowercase(Locale.ROOT) else "level ${event.newLevel}"
    }
    val subLine = when (event) {
        is CelebrationEvent.Trophy -> event.def.description.lowercase(Locale.ROOT)
        is CelebrationEvent.LevelUp -> event.unlockedItems.joinToString(" · ") { it.name.lowercase(Locale.ROOT) }
            .ifBlank { event.stage.description.lowercase(Locale.ROOT) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg.copy(alpha = 0.88f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(24.dp)
            .testTag("celebration_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Family / stage shockwave Canvas behind dialog card
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = minOf(size.width, size.height) * 0.46f
            val p = shockwave.value.coerceIn(0f, 1f)
            val layers = tierOrLevelScale
            for (layer in 0 until layers) {
                val lp = ((p * 1.15f) - layer * 0.14f).coerceIn(0f, 1f)
                if (lp <= 0.02f) continue
                val radius = maxR * (0.28f + 0.72f * lp)
                val dotsCount = when (event) {
                    is CelebrationEvent.Trophy -> when (event.def.family) {
                        AchievementFamily.RUNS -> 16 + layer * 4
                        AchievementFamily.STREAK -> 12 + layer * 6
                        AchievementFamily.PERFECT_DAYS -> 8 + layer * 8
                        AchievementFamily.ROUTINES -> 20 + layer * 4
                        AchievementFamily.FOCUS_TIME -> 12 + layer * 4
                        AchievementFamily.VARIETY -> 6 * (layer + 1)
                    }
                    is CelebrationEvent.LevelUp -> 18 + layer * 6
                }
                val alpha = (1f - lp * 0.65f).coerceIn(0.12f, 0.9f)
                for (i in 0 until dotsCount) {
                    val angle = (2.0 * PI * i / dotsCount).toFloat() + layer * 0.22f
                    val radialJitter = when (event) {
                        is CelebrationEvent.Trophy -> when (event.def.family) {
                            AchievementFamily.STREAK -> if (i % 2 == 0) 1.08f else 0.92f
                            AchievementFamily.PERFECT_DAYS -> if (i % 2 == 0) 1.14f else 0.86f
                            else -> 1f
                        }
                        is CelebrationEvent.LevelUp -> 1f
                    }
                    val px = cx + cos(angle) * radius * radialJitter
                    val py = cy + sin(angle) * radius * radialJitter
                    drawCircle(
                        color = palette.ink.copy(alpha = alpha),
                        radius = (4.5f - layer * 0.6f).coerceAtLeast(2f),
                        center = Offset(px, py)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .background(palette.bg, RoundedCornerShape(2.dp))
                .border(1.5.dp, palette.ink, RoundedCornerShape(2.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {} // Consume taps inside card without falling through accidentally unless button
                )
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .background(palette.ink, RoundedCornerShape(2.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = headerTag,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.bg,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        scaleX = slamScale.value
                        scaleY = slamScale.value
                    }
                    .border(1.dp, palette.ink, RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                when (event) {
                    is CelebrationEvent.Trophy -> {
                        DaemonIcon(
                            iconKey = event.def.iconKey,
                            tint = palette.ink,
                            modifier = Modifier.size(44.dp),
                            contentDescription = event.def.title
                        )
                    }
                    is CelebrationEvent.LevelUp -> {
                        DaemonCoreDotMatrix(
                            percent = 100,
                            stage = event.stage,
                            state = CoreState.ASCENDED,
                            skinId = skinId,
                            palette = palette,
                            reducedMotion = reducedMotion,
                            pulseTick = 1L,
                            modifier = Modifier.size(84.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = mainTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = palette.ink,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subLine,
                style = MaterialTheme.typography.bodySmall,
                color = palette.dim,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = fullCliLine.take(visibleChars),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.ink
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CliButton(
                    text = "share",
                    onClick = {
                        shareMilestoneCard(
                            context = context,
                            palette = palette,
                            username = username,
                            header = headerTag,
                            title = mainTitle,
                            cliLine = fullCliLine,
                            detail = subLine
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("celebration_share")
                )
                CliButton(
                    text = "continue",
                    primary = true,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).testTag("celebration_dismiss")
                )
            }
        }
    }
}

private fun shareMilestoneCard(
    context: Context,
    palette: DaemonPalette,
    username: String,
    header: String,
    title: String,
    cliLine: String,
    detail: String
) {
    val shareText = "$username@daemon // $header\n$title\n$cliLine\n$detail"
    runCatching {
        val size = 1080
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        canvas.drawColor(palette.bg.toArgb())

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRect(48f, 48f, size - 48f, size - 48f, borderPaint)

        val mono = Typeface.MONOSPACE
        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.dim.toArgb()
            typeface = mono
            textSize = 34f
        }
        val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            typeface = Typeface.create(mono, Typeface.BOLD)
            textSize = 62f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            typeface = mono
            textSize = 38f
        }

        canvas.drawText("$username@daemon // milestone", 96f, 140f, dimPaint)
        canvas.drawText(header.uppercase(Locale.ROOT), 96f, 220f, dimPaint)
        canvas.drawText(title, 96f, 460f, inkPaint)
        canvas.drawText(cliLine, 96f, 560f, bodyPaint)
        canvas.drawText(detail.take(44), 96f, 640f, dimPaint)
        canvas.drawText("daemon · 100% offline", 96f, size - 96f, dimPaint)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "daemon_milestone.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share DAEMON milestone"))
    }.onFailure {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(fallback, "Share DAEMON milestone"))
    }
}
