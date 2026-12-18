package com.showden.daemon.ui.components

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
import com.showden.daemon.domain.CoreStage
import com.showden.daemon.domain.CoreState
import com.showden.daemon.ui.theme.DaemonPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure monochrome dot-matrix Core rendered on Compose Canvas.
 * Supports 10 original evolution stages, skins, 0%/50%/100% visual states,
 * Automaton periodic blinking + tap reactivity, and 1-second hold-to-open ring gather.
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
    tapReactionTick: Long = 0L,
    holdProgress: Float = 0f,
    modifier: Modifier = Modifier
) {
    val pulseAnim = remember { Animatable(0f) }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L && !reducedMotion) {
            pulseAnim.snapTo(1f)
            pulseAnim.animateTo(0f, tween(380))
        }
    }

    val burstAnim = remember { Animatable(0f) }
    LaunchedEffect(ascendedBurstTick) {
        if (ascendedBurstTick > 0L && !reducedMotion) {
            burstAnim.snapTo(1f)
            burstAnim.animateTo(0f, tween(650))
        }
    }

    val tapAnim = remember { Animatable(0f) }
    LaunchedEffect(tapReactionTick) {
        if (tapReactionTick > 0L && !reducedMotion) {
            tapAnim.snapTo(1f)
            tapAnim.animateTo(0f, tween(520))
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
    val holdNorm = holdProgress.coerceIn(0f, 1f)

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

        val pulseBoost = pulseAnim.value * 0.16f + burstAnim.value * 0.25f
        val tapBoost = tapAnim.value

        // When MYTHIC stage and not holding into ring, render morphing 3D dot lattice!
        if (stage == CoreStage.MYTHIC && holdNorm < 0.7f) {
            drawMythic3DLattice(
                cx = cx,
                cy = cy,
                dim = dim,
                pctNorm = pctNorm,
                phase = phase,
                reducedMotion = reducedMotion,
                pulseBoost = pulseBoost,
                holdNorm = holdNorm,
                palette = palette
            )
            if (holdNorm > 0.02f) {
                drawHoldGatherRing(cx, cy, dim, holdNorm, palette)
            }
            return@Canvas
        }

        val grid = when (stage) {
            CoreStage.SPARK -> 11
            CoreStage.ORB, CoreStage.DRONE -> 13
            CoreStage.FUSION, CoreStage.SENTINEL, CoreStage.AUTOMATON, CoreStage.TITAN -> 15
            CoreStage.ARCANE, CoreStage.PHOENIX, CoreStage.MYTHIC -> 17
        }
        val step = dim / (grid + 1)
        val maxR = dim * 0.45f
        val centerIdx = (grid - 1) / 2f

        // Periodic blink for Automaton (~once per 4200ms cycle)
        val isBlinking = stage == CoreStage.AUTOMATON && !reducedMotion &&
            (phase > 5.75f || (tapBoost > 0.25f && tapBoost < 0.65f))
        val hoverOffset = if (stage == CoreStage.DRONE && !reducedMotion) sin(phase * 2f) * step * 0.42f else 0f

        for (gy in 0 until grid) {
            for (gx in 0 until grid) {
                var px = cx + (gx - centerIdx) * step
                var py = cy + (gy - centerIdx) * step + hoverOffset
                val dx = px - cx
                val dy = py - (cy + hoverOffset)
                val dist = hypot(dx, dy)
                val normDist = dist / maxR
                if (normDist > 1.06f && stage != CoreStage.PHOENIX && stage != CoreStage.TITAN) continue

                val angle = atan2(dy, dx)

                // Hold-to-open ring gather: pull dots toward outer circle smoothly
                if (holdNorm > 0.02f) {
                    val targetR = maxR * 0.88f
                    val ringX = cx + cos(angle) * targetR
                    val ringY = cy + sin(angle) * targetR
                    px += (ringX - px) * holdNorm
                    py += (ringY - py) * holdNorm
                }

                // Evaluate per-stage dot intensity [0f..1f] or null to skip dot
                val stageDot = evaluateStageDot(
                    stage = stage,
                    gx = gx,
                    gy = gy,
                    grid = grid,
                    dx = dx,
                    dy = dy,
                    maxR = maxR,
                    normDist = normDist,
                    angle = angle,
                    pctNorm = pctNorm,
                    phase = phase,
                    reducedMotion = reducedMotion,
                    pulseBoost = pulseBoost,
                    tapBoost = tapBoost,
                    isBlinking = isBlinking
                )

                // Apply optional skin silhouette filter
                val skinVisible = when (skinId) {
                    "void" -> normDist <= 0.94f && (normDist >= 0.42f || (gx + gy) % 2 == 0)
                    "voxel" -> true
                    "prism" -> (abs(dx) + abs(dy)) <= maxR * 1.32f
                    "nebula" -> normDist <= 1.02f
                    "singularity" -> normDist <= 0.98f
                    "monolith" -> abs(dx) <= maxR * 0.84f && abs(dy) <= maxR * 0.96f
                    "quantum" -> normDist <= 1.0f
                    "matrix" -> true
                    else -> stageDot != null
                }

                if (!skinVisible && stageDot == null) continue

                val wave = if (reducedMotion) 0.5f else 0.5f + 0.5f * sin(phase - normDist * 4.0f + angle * 2f)
                val baseWeight = stageDot ?: run {
                    // Skin fallback fill for extra matrix dots
                    val threshold = (1f - normDist) * 0.55f + pctNorm * 0.85f + pulseBoost
                    when {
                        percent == 0 -> if (normDist > 0.78f && (gx + gy) % 3 == 0) 0.25f else 0.08f
                        percent >= 100 -> 0.85f
                        threshold + wave * 0.15f > 0.82f -> 0.8f
                        else -> 0.15f
                    }
                }

                val effectiveWeight = when (skinId) {
                    "singularity" -> if (normDist < 0.34f && percent > 0) 0.12f else baseWeight
                    "quantum" -> (baseWeight + if (!reducedMotion) 0.15f * sin(phase * 2f + gx * 0.7f - gy * 0.7f) else 0f).coerceIn(0f, 1f)
                    "voxel" -> if ((gx + gy) % 2 == 1 && baseWeight < 0.6f) baseWeight * 0.5f else baseWeight
                    else -> baseWeight
                }

                val dotColor: Color
                val dotRadius: Float
                when {
                    holdNorm > 0.05f -> {
                        val ringProgressAngle = ((angle + PI.toFloat()) / (2f * PI.toFloat()))
                        val litByHold = ringProgressAngle <= holdNorm
                        dotColor = if (litByHold) palette.ink else palette.dim.copy(alpha = 0.35f)
                        dotRadius = step * (if (litByHold) 0.30f else 0.15f)
                    }
                    effectiveWeight >= 0.72f -> {
                        dotColor = palette.ink
                        dotRadius = step * (0.27f + 0.07f * wave + tapBoost * 0.04f)
                    }
                    effectiveWeight >= 0.38f -> {
                        dotColor = palette.ink.copy(alpha = 0.65f)
                        dotRadius = step * (0.21f + 0.04f * wave)
                    }
                    effectiveWeight >= 0.16f -> {
                        dotColor = palette.dim.copy(alpha = 0.5f)
                        dotRadius = step * 0.14f
                    }
                    else -> {
                        dotColor = palette.hairline
                        dotRadius = step * 0.10f
                    }
                }

                drawCircle(
                    color = dotColor,
                    radius = dotRadius.coerceAtLeast(1.1f),
                    center = Offset(px, py)
                )
            }
        }

        if (holdNorm > 0.02f) {
            drawHoldGatherRing(cx, cy, dim, holdNorm, palette)
        }
    }
}

private fun evaluateStageDot(
    stage: CoreStage,
    gx: Int,
    gy: Int,
    grid: Int,
    dx: Float,
    dy: Float,
    maxR: Float,
    normDist: Float,
    angle: Float,
    pctNorm: Float,
    phase: Float,
    reducedMotion: Boolean,
    pulseBoost: Float,
    tapBoost: Float,
    isBlinking: Boolean
): Float? {
    val c = (grid - 1) / 2f
    val rx = (gx - c) / c.coerceAtLeast(1f) // -1..1
    val ry = (gy - c) / c.coerceAtLeast(1f) // -1..1

    return when (stage) {
        CoreStage.SPARK -> {
            if (normDist > 0.85f) return null
            val flicker = if (reducedMotion) 0f else 0.18f * sin(phase * 3f + gx * 1.7f + gy * 2.3f)
            when {
                pctNorm <= 0.01f -> if (normDist < 0.22f) 0.78f else if (normDist > 0.62f && (gx + gy) % 3 == 0) 0.22f else 0.06f
                pctNorm >= 0.99f -> (0.92f - normDist * 0.18f + flicker).coerceIn(0f, 1f)
                else -> ((1f - normDist) * 0.7f + pctNorm * 0.65f + flicker + pulseBoost).coerceIn(0f, 1f)
            }
        }

        CoreStage.ORB -> {
            if (normDist > 0.98f) return null
            val breath = if (reducedMotion) 0f else 0.08f * sin(phase * 1.5f)
            val orbRadius = 0.35f + pctNorm * 0.32f + breath
            val onOrbit = abs(normDist - (0.82f + breath * 0.5f)) < 0.13f
            val orbitSpark = !reducedMotion && onOrbit && cos(angle - phase) > 0.4f
            when {
                pctNorm <= 0.01f -> if (onOrbit) 0.45f else if (normDist < 0.20f) 0.6f else 0.08f
                orbitSpark -> 0.95f
                onOrbit -> 0.55f + pctNorm * 0.35f
                normDist <= orbRadius -> (0.88f - normDist * 0.2f + pulseBoost).coerceIn(0f, 1f)
                else -> 0.10f
            }
        }

        CoreStage.DRONE -> {
            val absX = abs(rx)
            val absY = abs(ry)
            val isFin = absY <= 0.22f && absX in 0.65f..0.98f
            val isChassis = absX <= 0.62f && absY <= 0.55f
            if (!isFin && !isChassis) return null
            val scanX = if (reducedMotion) 0f else 0.42f * sin(phase * 2f)
            val isEye = abs(ry + 0.08f) <= 0.16f && abs(rx - scanX) <= 0.18f
            when {
                isEye -> 1.0f
                isFin -> if (pctNorm >= 0.99f) 0.9f else if (pctNorm >= 0.45f) 0.65f else 0.22f
                pctNorm <= 0.01f -> if (abs(absX - 0.55f) < 0.14f || abs(absY - 0.48f) < 0.14f) 0.35f else 0.08f
                pctNorm >= 0.99f -> 0.85f
                else -> if (ry > (0.5f - pctNorm * 1.05f)) 0.82f else 0.18f
            }
        }

        CoreStage.FUSION -> {
            if (normDist > 0.98f) return null
            val rotAngle = angle - (if (reducedMotion) 0f else phase * 1.2f)
            val blade = abs(sin(rotAngle * 3f)) > 0.72f
            val hub = normDist < 0.28f
            val rim = abs(normDist - 0.88f) < 0.11f
            when {
                hub -> 0.95f
                pctNorm <= 0.01f -> if (rim && (gx + gy) % 2 == 0) 0.30f else if (blade) 0.25f else 0.06f
                pctNorm >= 0.99f -> if (blade || rim) 0.92f else 0.42f
                blade -> (0.45f + pctNorm * 0.55f + pulseBoost).coerceIn(0f, 1f)
                rim -> 0.35f + pctNorm * 0.45f
                else -> 0.10f
            }
        }

        CoreStage.SENTINEL -> {
            if (normDist > 1.0f) return null
            val gap = (1f - pctNorm) * 0.24f
            val innerCore = normDist < 0.32f
            val inPlate = (abs(rx) > 0.22f + gap * 0.5f && abs(ry) > 0.22f + gap * 0.5f) &&
                normDist in (0.46f + gap * 0.3f)..0.95f
            val crossBeam = (abs(rx) < 0.15f || abs(ry) < 0.15f) && normDist < 0.78f
            val assemblePulse = if (reducedMotion) 0f else 0.12f * sin(phase * 2f - normDist * 3f)
            when {
                innerCore -> 0.95f
                inPlate -> (0.78f + pctNorm * 0.22f + assemblePulse + pulseBoost).coerceIn(0f, 1f)
                pctNorm >= 0.99f && crossBeam -> 0.85f
                pctNorm >= 0.45f && crossBeam -> 0.48f
                else -> 0.10f
            }
        }

        CoreStage.AUTOMATON -> {
            // Crisp original robot visor head with periodic blinking & tap reaction
            val inHead = abs(rx) <= 0.86f && abs(ry) <= 0.78f &&
                !(abs(rx) > 0.74f && abs(ry) > 0.66f)
            val isAntenna = abs(rx) <= 0.10f && ry < -0.78f
            if (!inHead && !isAntenna) return null

            val isHeadOutline = (abs(rx) >= 0.72f || abs(ry) >= 0.64f) && inHead
            val leftEyeX = abs(rx + 0.34f) <= 0.16f
            val rightEyeX = abs(rx - 0.34f) <= 0.16f
            val eyeY = if (isBlinking) abs(ry + 0.14f) <= 0.08f else abs(ry + 0.16f) <= 0.17f
            val isEye = (leftEyeX || rightEyeX) && eyeY
            // Cheerful raised ^ ^ eyes when tapped!
            val isTapSmileEye = tapBoost > 0.2f && (leftEyeX || rightEyeX) && ry in -0.32f..-0.05f
            val mouthFill = rx in (-0.42f)..(-0.42f + 0.84f * pctNorm.coerceAtLeast(0.18f))
            val isMouth = abs(ry - 0.28f) <= 0.10f && abs(rx) <= 0.42f

            when {
                isAntenna -> if (tapBoost > 0.1f || pctNorm >= 0.5f) 0.95f else 0.4f
                isTapSmileEye -> 1.0f
                isEye -> if (isBlinking) 0.35f else 1.0f
                isMouth -> if (mouthFill && (pctNorm > 0.05f || tapBoost > 0.1f)) 0.92f else 0.25f
                isHeadOutline -> if (pctNorm >= 0.99f) 0.95f else if (pctNorm >= 0.45f) 0.75f else 0.45f
                else -> if (pctNorm >= 0.99f) 0.25f else 0.08f
            }
        }

        CoreStage.TITAN -> {
            val inFrame = abs(rx) <= 0.94f && abs(ry) <= 0.94f
            if (!inFrame) return null
            val heavyCross = abs(rx) <= 0.30f || abs(ry) <= 0.30f
            val pylons = abs(rx) >= 0.65f && abs(ry) >= 0.65f
            val pulseWave = if (reducedMotion) 0f else 0.5f + 0.5f * sin(phase * 1.4f - normDist * 5.0f)
            when {
                pctNorm <= 0.01f -> if (pylons || normDist < 0.22f) 0.55f else 0.08f
                pctNorm >= 0.99f -> (0.76f + 0.24f * pulseWave).coerceIn(0f, 1f)
                heavyCross -> (0.58f + pctNorm * 0.40f + pulseWave * 0.15f).coerceIn(0f, 1f)
                pylons -> 0.85f
                else -> 0.14f + pctNorm * 0.32f
            }
        }

        CoreStage.ARCANE -> {
            if (normDist > 1.04f) return null
            val rot = angle + (if (reducedMotion) 0f else phase)
            val outerRing = abs(normDist - 0.86f) < 0.10f
            val innerRune = abs(normDist - 0.52f) < 0.10f && cos(rot * 4f) > -0.1f
            val glyphOrbit = normDist > 0.74f && cos(rot * 4f) > 0.82f
            val centerSigil = normDist < 0.24f
            when {
                glyphOrbit -> 1.0f
                centerSigil -> 0.95f
                pctNorm <= 0.01f -> if (outerRing && (gx + gy) % 2 == 0) 0.36f else 0.06f
                outerRing -> 0.45f + pctNorm * 0.55f
                innerRune -> 0.35f + pctNorm * 0.62f
                pctNorm >= 0.99f -> 0.52f
                else -> 0.10f
            }
        }

        CoreStage.PHOENIX -> {
            val inWing = abs(rx) > 0.15f && abs(ry - (0.35f - abs(rx) * 0.75f)) < (0.25f + pctNorm * 0.25f)
            val spine = abs(rx) <= 0.16f && abs(ry) <= 0.75f
            if (!inWing && !spine) return null
            val rise = if (reducedMotion) 0.5f else 0.5f + 0.5f * sin(phase * 2.4f + ry * 4.5f)
            when {
                spine -> 0.95f
                pctNorm <= 0.01f -> if (abs(rx) < 0.45f) 0.28f else 0.06f
                pctNorm >= 0.99f -> (0.72f + rise * 0.28f).coerceIn(0f, 1f)
                inWing -> if (abs(rx) <= 0.32f + pctNorm * 0.68f) (0.45f + pctNorm * 0.45f + rise * 0.2f).coerceIn(0f, 1f) else 0.12f
                else -> 0.08f
            }
        }

        CoreStage.MYTHIC -> 0.85f // Handled by drawMythic3DLattice above
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMythic3DLattice(
    cx: Float,
    cy: Float,
    dim: Float,
    pctNorm: Float,
    phase: Float,
    reducedMotion: Boolean,
    pulseBoost: Float,
    holdNorm: Float,
    palette: DaemonPalette
) {
    val yaw = if (reducedMotion) 0.55f else phase
    val pitch = if (reducedMotion) 0.45f else 0.42f + 0.25f * sin(phase * 0.5f)
    val scale = dim * (0.27f - holdNorm * 0.04f) * (1f + pulseBoost * 0.2f)

    val cosY = cos(yaw)
    val sinY = sin(yaw)
    val cosP = cos(pitch)
    val sinP = sin(pitch)

    data class Pt3(val x: Float, val y: Float, val z: Float, val core: Boolean = false)

    val pts = mutableListOf<Pt3>()
    val subDiv = when {
        pctNorm >= 0.99f -> 4
        pctNorm >= 0.45f -> 3
        else -> 1
    }

    // Cube corners & edges
    val corners = listOf(-1f, 1f)
    for (xi in corners) {
        for (yi in corners) {
            for (zi in corners) {
                pts.add(Pt3(xi, yi, zi, core = true))
            }
        }
    }

    if (subDiv > 1) {
        for (s in 1 until subDiv) {
            val t = -1f + 2f * s / subDiv
            for (a in corners) {
                for (b in corners) {
                    pts.add(Pt3(t, a, b))
                    pts.add(Pt3(a, t, b))
                    pts.add(Pt3(a, b, t))
                }
            }
        }
    }

    // Inner octahedron lattice at 50%+
    if (pctNorm >= 0.45f) {
        val innerR = 0.55f
        pts.add(Pt3(innerR, 0f, 0f, core = true))
        pts.add(Pt3(-innerR, 0f, 0f, core = true))
        pts.add(Pt3(0f, innerR, 0f, core = true))
        pts.add(Pt3(0f, -innerR, 0f, core = true))
        pts.add(Pt3(0f, 0f, innerR, core = true))
        pts.add(Pt3(0f, 0f, -innerR, core = true))
        pts.add(Pt3(0f, 0f, 0f, core = true))
    }

    val projected = pts.map { p ->
        val x1 = p.x * cosY - p.z * sinY
        val z1 = p.x * sinY + p.z * cosY
        val y2 = p.y * cosP - z1 * sinP
        val z2 = p.y * sinP + z1 * cosP
        val persp = 3.2f / (3.2f - z2)
        Triple(cx + x1 * scale * persp, cy + y2 * scale * persp, z2 to p.core)
    }.sortedBy { it.third.first }

    val baseR = (dim * 0.020f).coerceAtLeast(2.2f)
    projected.forEach { (sx, sy, meta) ->
        val (z, isNode) = meta
        val depthAlpha = ((z + 1.5f) / 3.0f).coerceIn(0.28f, 1.0f)
        val radius = baseR * (0.75f + 0.55f * depthAlpha) * (if (isNode) 1.25f else 0.9f)
        val col = if (isNode || pctNorm >= 0.99f) {
            palette.ink.copy(alpha = depthAlpha)
        } else {
            palette.dim.copy(alpha = depthAlpha * 0.9f)
        }
        drawCircle(
            color = col,
            radius = radius,
            center = Offset(sx, sy)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHoldGatherRing(
    cx: Float,
    cy: Float,
    dim: Float,
    holdNorm: Float,
    palette: DaemonPalette
) {
    val ringR = dim * 0.42f
    val totalDots = 24
    for (i in 0 until totalDots) {
        val frac = i.toFloat() / totalDots
        val angle = -PI.toFloat() / 2f + frac * 2f * PI.toFloat()
        val lit = frac <= holdNorm
        drawCircle(
            color = if (lit) palette.ink else palette.hairline,
            radius = if (lit) dim * 0.022f else dim * 0.011f,
            center = Offset(cx + cos(angle) * ringR, cy + sin(angle) * ringR)
        )
    }
}
