package com.showden.daemon.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme

private data class SpotlightStep(
    val title: String,
    val iconKey: String,
    val diagram: String,
    val body: String,
    val zoneHint: String
)

private val spotlightSteps = listOf(
    SpotlightStep(
        title = "complete a habit",
        iconKey = "circle_check",
        diagram = "[ ] drink water  ───▶  [■] drink water   +10 xp",
        body = "tap the [ ] box on any row to log a completion or increment a count target.",
        zoneHint = "today list"
    ),
    SpotlightStep(
        title = "hold the core",
        iconKey = "sparkles",
        diagram = "( ◉ )  hold 1s  ──▶  [████░░]  ──▶  9:16 flex card",
        body = "press & hold the dot-matrix Core for 1 second to open your shareable 1080×1920 Flex Card.",
        zoneHint = "top reactor"
    ),
    SpotlightStep(
        title = "swipe a row",
        iconKey = "arrow_right",
        diagram = "← skip (uptime safe)  |  row  |  complete →",
        body = "swipe right to finish a habit quickly, swipe left to skip without breaking uptime, or long-press for sessions & notes.",
        zoneHint = "any daemon row"
    ),
    SpotlightStep(
        title = "+ button",
        iconKey = "plus",
        diagram = "[ habit ]   [ routine ]   ▲   [ + ]",
        body = "tap + in the bottom bar to spawn a new habit or assemble a multi-step routine pipeline.",
        zoneHint = "bottom bar center"
    ),
    SpotlightStep(
        title = "library",
        iconKey = "book_open",
        diagram = "[all] · [health] · [focus] · ## starter routines",
        body = "browse 70+ templates with pre-wired 12 session styles (breathe, focus, workout, read, hydrate, code).",
        zoneHint = "lib tab"
    ),
    SpotlightStep(
        title = "me & evolution",
        iconKey = "user",
        diagram = "lv 1 spark ─▶ lv 60 mythic · 6×4 trophies · backup",
        body = "tap me to explore your 60-level Core path, compact trophy grid, themes, and verified JSON backup.",
        zoneHint = "me tab"
    )
)

@Composable
fun SpotlightGuideOverlay(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onFinish() }

    val palette = DaemonTheme.palette
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = spotlightSteps[stepIndex]
    val isLast = stepIndex == spotlightSteps.lastIndex

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg.copy(alpha = 0.88f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("spotlight_guide_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .background(palette.bg, RoundedCornerShape(2.dp))
                .border(1.5.dp, palette.ink, RoundedCornerShape(2.dp))
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(palette.ink, RoundedCornerShape(2.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "guide [${stepIndex + 1}/${spotlightSteps.size}]",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.bg
                    )
                }

                Text(
                    text = step.zoneHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.dim
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .border(1.dp, palette.ink, RoundedCornerShape(2.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    DaemonIcon(
                        iconKey = step.iconKey,
                        tint = palette.ink,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface, RoundedCornerShape(2.dp))
                    .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = step.diagram,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.ink
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = step.body,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.ink.copy(alpha = 0.9f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Step pips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                spotlightSteps.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(if (idx <= stepIndex) palette.ink else palette.hairline)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CliButton(
                    text = "skip",
                    onClick = onFinish,
                    modifier = Modifier.weight(1f).testTag("guide_skip_button")
                )
                CliButton(
                    text = if (isLast) "done" else "next",
                    primary = true,
                    onClick = {
                        if (isLast) onFinish() else stepIndex += 1
                    },
                    modifier = Modifier.weight(1f).testTag("guide_next_button")
                )
            }
        }
    }
}
