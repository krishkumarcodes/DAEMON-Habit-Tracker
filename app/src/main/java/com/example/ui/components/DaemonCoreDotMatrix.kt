package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.domain.CoreStage
import com.example.domain.CoreState
import com.example.ui.theme.DaemonPalette
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pure monochrome dot-matrix / ASCII-style reactor drawn on the bare background.
 * Density increases as daily completion percentage rises.
 */
@Composable
fun DaemonCoreDotMatrix(
    percent: Int,
    stage: CoreStage,
    state: CoreState,
    skinId: String,
    palette: DaemonPalette,
    reducedMotion: Boolean,
    pulseTick: Long,
    ascendedBurstTick: Long = 0L,
    modifier: Modifier = Modifier
) {
    val pulseAnim = remember { Animatable(0f) }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L && !reducedMotion) {
            pulseAnim.snapTo(1f)
            pulseAnim.animateTo(0f, tween(380))
        }
    }

    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "core_matrix")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "matrix_phase"
        )
        p
    }

    val pctNorm = (percent / 100f).coerceIn(0f, 1f)

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "${stage.label} core ${state.label} at $percent percent"
        }
    ) {
        val w = size.width
        val h = size.height
        val dim = minOf(w, h)
        val cx = w / 2f
        val cy = h / 2f

        val grid = when (stage) {
            CoreStage.SPARK -> 11
            CoreStage.ORB -> 13
            CoreStage.DRONE -> 13
            CoreStage.SENTINEL -> 15
            CoreStage.TITAN -> 15
            CoreStage.MYTHIC -> 17
        }
        val step = dim / (grid + 1)
        val maxR = dim * 0.46f
        val pulseBoost = pulseAnim.value * 0.12f

        for (gy in 0 until grid) {
            for (gx in 0 until grid) {
                val px = cx + (gx - (grid - 1) / 2f) * step
                val py = cy + (gy - (grid - 1) / 2f) * step
                val dx = px - cx
                val dy = py - cy
                val dist = hypot(dx, dy)
                val normDist = dist / maxR
                if (normDist > 1.05f) continue

                val angle = atan2(dy, dx)
                val shapeMask = when (skinId) {
                    "void" -> normDist <= 0.92f && (normDist >= 0.45f || ((gx + gy) % 2 == 0))
                    "matrix" -> true
                    else -> when (stage) {
                        CoreStage.SPARK -> normDist <= 0.8f
                        CoreStage.ORB -> normDist <= 0.95f
                        CoreStage.DRONE -> kotlin.math.abs(dx) + kotlin.math.abs(dy) <= maxR * 1.25f
                        CoreStage.SENTINEL -> normDist <= 0.98f
                        CoreStage.TITAN -> true
                        CoreStage.MYTHIC -> normDist <= 1.0f
                    }
                }
                if (!shapeMask) continue

                val wave = if (reducedMotion) 0f else 0.5f + 0.5f * sin(phase - normDist * 4.2f + angle * 2f)
                val fillThreshold = (1f - normDist) * 0.65f + (pctNorm * 0.9f) + pulseBoost

                val active = when {
                    percent == 0 -> normDist < 0.25f || ((gx + gy) % 4 == 0 && normDist > 0.72f)
                    percent >= 100 -> true
                    else -> (normDist < 0.22f) || (fillThreshold + wave * 0.2f > 0.82f)
                }

                val dotColor = when {
                    active -> palette.ink
                    normDist > 0.78f -> palette.hairline
                    else -> palette.dim.copy(alpha = 0.45f)
                }
                val dotRadius = when {
                    active -> step * (0.28f + 0.08f * wave)
                    else -> step * 0.14f
                }

                drawCircle(
                    color = dotColor,
                    radius = dotRadius,
                    center = Offset(px, py)
                )
            }
        }
    }
}
