package com.showden.daemon.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CliHairline(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = DaemonTheme.palette.hairline
    )
}

@Composable
fun CliHeader(
    path: String,
    username: String = "user",
    reducedMotion: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val palette = DaemonTheme.palette
    val cursorVisible = if (reducedMotion) {
        true
    } else {
        val transition = rememberInfiniteTransition(label = "cli_cursor")
        val alpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(550, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cursor_blink"
        )
        alpha > 0.4f
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$username@daemon ~/$path $",
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(16.dp)
                    .background(if (cursorVisible) palette.ink else Color.Transparent)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = actions
        )
    }
}

@Composable
fun CliCheckbox(
    checked: Boolean,
    skipped: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    val fillFraction by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "cli_checkbox_fill"
    )
    val baseModifier = if (onClick != null) {
        modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(role = Role.Checkbox, onClick = onClick)
    } else {
        modifier.width(32.dp)
    }

    Box(
        modifier = baseModifier,
        contentAlignment = if (onClick != null) Alignment.Center else Alignment.CenterStart
    ) {
        if (skipped) {
            Text(
                text = "[-]",
                style = MaterialTheme.typography.titleMedium,
                color = palette.dim
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("[", style = MaterialTheme.typography.titleMedium, color = palette.dim)
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .padding(1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(10.dp)) {
                        if (fillFraction > 0.02f) {
                            val h = size.height * fillFraction
                            drawRect(
                                color = palette.ink,
                                topLeft = Offset(0f, size.height - h),
                                size = Size(size.width, h)
                            )
                        }
                    }
                }
                Text("]", style = MaterialTheme.typography.titleMedium, color = palette.dim)
            }
        }
    }
}

@Composable
fun CliToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val palette = DaemonTheme.palette
    val mod = modifier
        .defaultMinSize(minHeight = 48.dp)
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .clip(RoundedCornerShape(2.dp))
        .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
        .background(palette.bg)
        .padding(2.dp)

    Row(
        modifier = mod,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 46.dp, minHeight = 44.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (!checked) palette.ink else Color.Transparent)
                .clickable { if (checked) onCheckedChange(false) }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "off",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (!checked) FontWeight.Bold else FontWeight.Normal,
                color = if (!checked) palette.bg else palette.dim,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(2.dp))
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(22.dp)
                .background(palette.hairline)
        )
        Spacer(modifier = Modifier.width(2.dp))
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 46.dp, minHeight = 44.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (checked) palette.ink else Color.Transparent)
                .clickable { if (!checked) onCheckedChange(true) }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "on",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
                color = if (checked) palette.bg else palette.dim,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CliSegmentedPicker(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(2.dp))
            .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
            .background(palette.bg)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (selected) palette.ink else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) palette.bg else palette.dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (idx < options.lastIndex) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 1.dp)
                        .width(1.dp)
                        .height(22.dp)
                        .background(palette.hairline)
                )
            }
        }
    }
}

@Composable
fun CliButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    testTag: String? = null
) {
    val palette = DaemonTheme.palette
    val mod = modifier
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .then(
            if (primary) {
                Modifier
                    .background(if (enabled) palette.ink else palette.hairline, RoundedCornerShape(2.dp))
            } else {
                Modifier
                    .border(1.dp, if (enabled) palette.hairline else palette.hairline.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                    .background(palette.bg)
            }
        )
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 12.dp)

    Box(modifier = mod, contentAlignment = Alignment.Center) {
        val label = if (primary) text else "[ $text ]"
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = when {
                !enabled -> palette.dim
                primary -> palette.bg
                else -> palette.ink
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CliHoldDestructiveButton(
    text: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    var holding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var confirmedThisHold by remember { mutableStateOf(false) }

    LaunchedEffect(holding) {
        if (holding) {
            confirmedThisHold = false
            val steps = 25
            for (i in 1..steps) {
                if (!holding) break
                progress = i.toFloat() / steps
                delay(32L)
            }
            if (holding && !confirmedThisHold) {
                confirmedThisHold = true
                onConfirm()
                holding = false
                progress = 0f
            }
        } else {
            progress = 0f
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .border(1.dp, palette.ink, RoundedCornerShape(2.dp))
            .background(palette.bg)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        tryAwaitRelease()
                        holding = false
                    }
                )
            }
            .semantics {
                role = Role.Button
                contentDescription = "Hold to $text"
            },
        contentAlignment = Alignment.Center
    ) {
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(palette.bg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(palette.ink)
                )
            }
        }
        val label = if (holding) "! hold… ${(progress * 100).toInt()}%" else "! hold to $text"
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (progress > 0.5f) palette.bg else palette.ink,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

@Composable
fun CliInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    prompt: String = ">",
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 3,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    testTag: String? = null
) {
    val palette = DaemonTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (prompt.isNotEmpty()) {
                Text(
                    text = "$prompt ",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.dim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    maxLines = maxLines,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.ink),
                    cursorBrush = SolidColor(palette.ink),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                )
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = if (value.isNotEmpty()) palette.ink else palette.hairline
        )
    }
}

@Composable
fun CliProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    segments: Int = 10,
    showPercent: Boolean = true
) {
    val palette = DaemonTheme.palette
    val clamped = progress.coerceIn(0f, 1f)
    val filledCount = (clamped * segments + 0.01f).toInt().coerceIn(0, segments)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("[", style = MaterialTheme.typography.bodyMedium, color = palette.dim)
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(14.dp)
                .padding(horizontal = 4.dp)
        ) {
            val gap = 2.dp.toPx()
            val totalGap = gap * (segments - 1)
            val segW = ((size.width - totalGap) / segments).coerceAtLeast(2f)
            val blockH = size.height * 0.72f
            val topY = (size.height - blockH) / 2f
            for (i in 0 until segments) {
                val x = i * (segW + gap)
                drawRect(
                    color = if (i < filledCount) palette.ink else palette.hairline,
                    topLeft = Offset(x, topY),
                    size = Size(segW, blockH)
                )
            }
        }
        Text("]", style = MaterialTheme.typography.bodyMedium, color = palette.dim)
        if (showPercent) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${(clamped * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = palette.ink
            )
        }
    }
}

@Composable
fun CliBrailleSpinner(
    modifier: Modifier = Modifier,
    label: String? = null
) {
    val palette = DaemonTheme.palette
    val frames = remember { listOf("⠋", "⠙", "⠹", "⠸", "⠼", "⠴", "⠦", "⠧", "⠇", "⠏") }
    var idx by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(90L)
            idx = (idx + 1) % frames.size
        }
    }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = frames[idx],
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = palette.ink
        )
        if (!label.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.dim
            )
        }
    }
}

@Composable
fun CliSectionHeader(
    title: String,
    trailing: String? = null,
    expanded: Boolean? = null,
    onToggle: (() -> Unit)? = null
) {
    val palette = DaemonTheme.palette
    val mod = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .then(if (onToggle != null) Modifier.clickable(onClick = onToggle) else Modifier)
        .padding(horizontal = 20.dp, vertical = 10.dp)

    Row(
        modifier = mod,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "## ${title.lowercase()}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = palette.ink,
            maxLines = 1
        )
        Text(
            text = " ········································",
            style = MaterialTheme.typography.labelSmall,
            color = palette.hairline,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.weight(1f)
        )
        if (!trailing.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelLarge,
                color = palette.dim,
                maxLines = 1
            )
        }
        if (onToggle != null || expanded != null) {
            Spacer(modifier = Modifier.width(6.dp))
            DaemonIcon(
                iconKey = if (expanded != false) "chevron_down" else "chevron_right",
                tint = palette.dim,
                modifier = Modifier.size(16.dp),
                contentDescription = if (expanded != false) "Collapse section" else "Expand section"
            )
        }
    }
}

@Composable
fun CliKeyValueRow(
    key: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = key.lowercase(),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.dim,
            maxLines = 1
        )
        Text(
            text = " .................................................. ",
            style = MaterialTheme.typography.bodySmall,
            color = palette.hairline,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = palette.ink,
            maxLines = 1
        )
    }
}

@Composable
fun CliMenuRow(
    label: String,
    detail: String? = null,
    trailing: String? = ">",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val palette = DaemonTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!detail.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.dim,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!trailing.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.dim,
                    maxLines = 1
                )
            }
        }
        CliHairline()
    }
}

@Composable
fun CliEmptyState(
    ascii: List<String>,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        ascii.forEach { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.dim
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.ink
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(12.dp))
            CliButton(text = actionLabel, onClick = onAction, primary = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CliBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    onBack: (() -> Unit)? = null,
    headerAction: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = DaemonTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var revealedCount by remember(title) { mutableIntStateOf(0) }
    LaunchedEffect(title) {
        if (title.isEmpty()) return@LaunchedEffect
        revealedCount = 1
        val stepMs = (120L / title.length.coerceAtLeast(1)).coerceIn(8L, 22L)
        for (i in 1..title.length) {
            revealedCount = i
            kotlinx.coroutines.delay(stepMs)
        }
    }
    val displayTitle = title.take(revealedCount.coerceIn(0, title.length))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bg,
        contentColor = palette.ink,
        shape = RoundedCornerShape(0.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bg)
                .imePadding()
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.ink)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(2.dp)
                        .background(palette.hairline)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(role = Role.Button, onClick = onBack),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "[←]",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = "$ $displayTitle",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (headerAction != null) {
                    headerAction()
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = "[x]",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.ink
                    )
                }
            }
            CliHairline()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                content = content
            )
        }
    }
}

@Composable
fun CliDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = DaemonTheme.palette
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .border(1.dp, palette.ink)
                .background(palette.bg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$ $title",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("[x]", style = MaterialTheme.typography.labelLarge, color = palette.ink)
                }
            }
            CliHairline()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                content = content
            )
        }
    }
}
