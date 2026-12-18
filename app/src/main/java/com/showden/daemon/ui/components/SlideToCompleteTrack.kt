package com.showden.daemon.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.showden.daemon.ui.theme.DaemonTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Monochrome swipe-right completion track (`>>> slide to complete`).
 * Springs back if released before 82% travel; includes an accessible tap-and-confirm action.
 */
@Composable
fun SlideToCompleteTrack(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = ">>> slide to complete",
    reducedMotion: Boolean = false
) {
    val palette = DaemonTheme.palette
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var completed by remember { mutableStateOf(false) }
    var confirmArmed by remember { mutableStateOf(false) }

    LaunchedEffect(confirmArmed) {
        if (confirmArmed) {
            delay(3500L)
            confirmArmed = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(palette.surface, RoundedCornerShape(2.dp))
                .border(1.5.dp, palette.ink, RoundedCornerShape(2.dp))
                .semantics { contentDescription = "Slide right to complete session" }
                .testTag("slide_to_complete_track")
        ) {
            val thumbWidthDp = 64.dp
            val maxOffsetPx = with(density) { (maxWidth - thumbWidthDp - 4.dp).toPx().coerceAtLeast(1f) }
            val offsetX = remember { Animatable(0f) }

            val progress = (offsetX.value / maxOffsetPx).coerceIn(0f, 1f)

            // Subtle progress fill behind thumb
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress)
                    .background(palette.ink.copy(alpha = 0.14f))
            )

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (completed) "[✓] completed" else label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.dim
                )
            }

            Box(
                modifier = Modifier
                    .padding(2.dp)
                    .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                    .width(thumbWidthDp)
                    .fillMaxHeight()
                    .background(palette.ink, RoundedCornerShape(2.dp))
                    .pointerInput(maxOffsetPx, completed) {
                        if (completed) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (offsetX.value >= maxOffsetPx * 0.82f) {
                                        completed = true
                                        offsetX.snapTo(maxOffsetPx)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onComplete()
                                    } else {
                                        if (reducedMotion) {
                                            offsetX.snapTo(0f)
                                        } else {
                                            offsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.65f,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    offsetX.animateTo(0f)
                                }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                scope.launch {
                                    val next = (offsetX.value + dragAmount).coerceIn(0f, maxOffsetPx)
                                    offsetX.snapTo(next)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (completed) "✓" else ">>>",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.bg
                )
            }
        }

        // Accessibility tap-and-confirm control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .border(
                    width = 1.dp,
                    color = if (confirmArmed) palette.ink else palette.hairline,
                    shape = RoundedCornerShape(2.dp)
                )
                .background(if (confirmArmed) palette.ink else palette.bg, RoundedCornerShape(2.dp))
                .clickable(role = Role.Button, enabled = !completed) {
                    if (!confirmArmed) {
                        confirmArmed = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else {
                        completed = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onComplete()
                    }
                }
                .padding(horizontal = 12.dp)
                .testTag("accessible_complete_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (confirmArmed) "[tap again to confirm complete ✓]" else "[tap to confirm complete]",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (confirmArmed) FontWeight.Bold else FontWeight.Normal,
                color = if (confirmArmed) palette.bg else palette.dim
            )
        }
    }
}
