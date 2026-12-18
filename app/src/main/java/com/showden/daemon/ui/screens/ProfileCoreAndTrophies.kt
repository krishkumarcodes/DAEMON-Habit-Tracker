package com.showden.daemon.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.daemon.data.db.AchievementEntity
import com.showden.daemon.domain.AchievementDef
import com.showden.daemon.domain.AchievementEngine
import com.showden.daemon.domain.AchievementFamily
import com.showden.daemon.domain.CoreStage
import com.showden.daemon.domain.CoreState
import com.showden.daemon.domain.UnlockKind
import com.showden.daemon.domain.XpAndLevelCalculator
import com.showden.daemon.service.SoundEffects
import com.showden.daemon.ui.DaemonUiState
import com.showden.daemon.ui.DaemonViewModel
import com.showden.daemon.ui.components.CliBottomSheet
import com.showden.daemon.ui.components.CliHairline
import com.showden.daemon.ui.components.CliMenuRow
import com.showden.daemon.ui.components.CliProgressBar
import com.showden.daemon.ui.components.CliSectionHeader
import com.showden.daemon.ui.components.DaemonCoreDotMatrix
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun LazyListScope.profileCoreSection(
    state: DaemonUiState,
    viewModel: DaemonViewModel,
    previewStage: CoreStage,
    tapReactionTick: Long,
    expandedGroups: Set<String>,
    onToggleGroup: (String) -> Unit,
    onTapCorePreview: () -> Unit,
    onSelectPreviewStage: (CoreStage) -> Unit,
    onOpenStagePicker: () -> Unit
) {
    item(key = "core_preview") {
        val palette = DaemonTheme.palette
        val stageUnlocked = state.levelProgress.level >= previewStage.minLevel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .clickable(role = Role.Button, onClick = {
                        onTapCorePreview()
                        if (state.prefs.soundsEnabled) {
                            SoundEffects.playComplete(state.prefs.selectedSoundPack)
                        }
                    })
                    .testTag("core_preview_canvas"),
                contentAlignment = Alignment.Center
            ) {
                DaemonCoreDotMatrix(
                    percent = if (stageUnlocked) 100 else 50,
                    stage = previewStage,
                    state = if (stageUnlocked) CoreState.ASCENDED else CoreState.RUNNING,
                    skinId = state.prefs.selectedCoreSkin,
                    palette = palette,
                    reducedMotion = state.prefs.reducedMotion,
                    pulseTick = tapReactionTick,
                    tapReactionTick = tapReactionTick,
                    modifier = Modifier
                        .size(136.dp)
                        .alpha(if (stageUnlocked) 1f else 0.65f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "stage %02d · ${previewStage.label.lowercase(Locale.ROOT)} (lv ${previewStage.minLevel}+)".format(previewStage.stageNumber),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.ink
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = previewStage.description.lowercase(Locale.ROOT),
                style = MaterialTheme.typography.bodySmall,
                color = palette.dim
            )
        }
        CliHairline()
        CliMenuRow(
            label = "preview stage",
            detail = "stage %02d · ${previewStage.label.lowercase(Locale.ROOT)}".format(previewStage.stageNumber),
            trailing = "pick",
            onClick = onOpenStagePicker
        )
    }

    val lv = state.levelProgress.level
    val skinsExpanded = expandedGroups.contains("skins")
    val soundsExpanded = expandedGroups.contains("sounds")
    val badgesExpanded = expandedGroups.contains("badges")
    val framesExpanded = expandedGroups.contains("frames")
    val levelPathExpanded = expandedGroups.contains("level_path")

    item(key = "core_skins_hdr") {
        CliSectionHeader(
            title = "core skins",
            trailing = state.prefs.selectedCoreSkin,
            expanded = skinsExpanded,
            onToggle = { onToggleGroup("skins") }
        )
    }
    if (skinsExpanded) {
        items(
            XpAndLevelCalculator.allUnlockables.filter { it.kind == UnlockKind.CORE_SKIN },
            key = { "skin_${it.id}" }
        ) { item ->
            val unlocked = lv >= item.requiredLevel
            val selected = state.prefs.selectedCoreSkin == item.id
            CliMenuRow(
                label = item.name.lowercase(Locale.ROOT),
                detail = if (unlocked) item.description.lowercase(Locale.ROOT) else "requires lv ${item.requiredLevel}",
                trailing = when {
                    selected -> "active"
                    unlocked -> "use"
                    else -> "lv ${item.requiredLevel}"
                },
                onClick = {
                    if (unlocked) viewModel.updateSelectedCoreSkin(item.id)
                    else viewModel.showNotice("reach lv ${item.requiredLevel} to unlock ${item.name.lowercase(Locale.ROOT)}")
                }
            )
        }
    } else {
        item(key = "core_skins_div") { CliHairline() }
    }

    item(key = "sound_packs_hdr") {
        CliSectionHeader(
            title = "sound packs",
            trailing = state.prefs.selectedSoundPack,
            expanded = soundsExpanded,
            onToggle = { onToggleGroup("sounds") }
        )
    }
    if (soundsExpanded) {
        items(
            XpAndLevelCalculator.allUnlockables.filter { it.kind == UnlockKind.SOUND_PACK },
            key = { "snd_${it.id}" }
        ) { item ->
            val unlocked = lv >= item.requiredLevel
            val selected = state.prefs.selectedSoundPack == item.id
            CliMenuRow(
                label = item.name.lowercase(Locale.ROOT),
                detail = if (unlocked) item.description.lowercase(Locale.ROOT) else "requires lv ${item.requiredLevel}",
                trailing = when {
                    selected -> "active"
                    unlocked -> "use"
                    else -> "lv ${item.requiredLevel}"
                },
                onClick = {
                    if (unlocked) {
                        viewModel.updateSelectedSoundPack(item.id)
                        if (state.prefs.soundsEnabled) SoundEffects.playComplete(item.id)
                    } else {
                        viewModel.showNotice("reach lv ${item.requiredLevel} to unlock ${item.name.lowercase(Locale.ROOT)}")
                    }
                }
            )
        }
    } else {
        item(key = "sound_packs_div") { CliHairline() }
    }

    item(key = "badges_hdr") {
        CliSectionHeader(
            title = "header emblems",
            trailing = state.prefs.selectedAppBadge,
            expanded = badgesExpanded,
            onToggle = { onToggleGroup("badges") }
        )
    }
    if (badgesExpanded) {
        items(
            XpAndLevelCalculator.allUnlockables.filter { it.kind == UnlockKind.APP_BADGE },
            key = { "bdg_${it.id}" }
        ) { item ->
            val unlocked = lv >= item.requiredLevel
            val selected = state.prefs.selectedAppBadge == item.id
            CliMenuRow(
                label = item.name.lowercase(Locale.ROOT),
                detail = if (unlocked) item.description.lowercase(Locale.ROOT) else "requires lv ${item.requiredLevel}",
                trailing = when {
                    selected -> "active"
                    unlocked -> "use"
                    else -> "lv ${item.requiredLevel}"
                },
                onClick = {
                    if (unlocked) viewModel.updateSelectedAppBadge(item.id)
                    else viewModel.showNotice("reach lv ${item.requiredLevel} to unlock ${item.name.lowercase(Locale.ROOT)}")
                }
            )
        }
    } else {
        item(key = "badges_div") { CliHairline() }
    }

    item(key = "frames_hdr") {
        CliSectionHeader(
            title = "flex card frames",
            trailing = state.prefs.selectedCardFrame,
            expanded = framesExpanded,
            onToggle = { onToggleGroup("frames") }
        )
    }
    if (framesExpanded) {
        items(
            XpAndLevelCalculator.allUnlockables.filter { it.kind == UnlockKind.CARD_FRAME },
            key = { "frm_${it.id}" }
        ) { item ->
            val unlocked = lv >= item.requiredLevel
            val selected = state.prefs.selectedCardFrame == item.id
            CliMenuRow(
                label = item.name.lowercase(Locale.ROOT),
                detail = if (unlocked) item.description.lowercase(Locale.ROOT) else "requires lv ${item.requiredLevel}",
                trailing = when {
                    selected -> "active"
                    unlocked -> "use"
                    else -> "lv ${item.requiredLevel}"
                },
                onClick = {
                    if (unlocked) viewModel.updateSelectedCardFrame(item.id)
                    else viewModel.showNotice("reach lv ${item.requiredLevel} to unlock ${item.name.lowercase(Locale.ROOT)}")
                }
            )
        }
    } else {
        item(key = "frames_div") { CliHairline() }
    }

    item(key = "level_path_hdr") {
        val xpToCap = (XpAndLevelCalculator.totalXpForLevel(XpAndLevelCalculator.MAX_LEVEL) - state.levelProgress.totalXp)
            .coerceAtLeast(0)
        CliSectionHeader(
            title = "level path 1–60",
            trailing = if (state.levelProgress.isMaxLevel) "max lv 60" else "lv $lv · ${xpToCap}xp left",
            expanded = levelPathExpanded,
            onToggle = { onToggleGroup("level_path") }
        )
    }

    val stageByLevel = CoreStage.entries.associateBy { it.minLevel }
    val unlockablesByLevel = XpAndLevelCalculator.allUnlockables.groupBy { it.requiredLevel }
    val levels = if (levelPathExpanded) (1..XpAndLevelCalculator.MAX_LEVEL).toList() else emptyList()

    items(levels, key = { "lv_path_$it" }) { pathLv ->
        val palette = DaemonTheme.palette
        val stageAtLevel = stageByLevel[pathLv]
        val rewards = unlockablesByLevel[pathLv].orEmpty()
        val isUnlocked = lv >= pathLv
        val isCurrent = lv == pathLv
        val requiredTotal = XpAndLevelCalculator.totalXpForLevel(pathLv)
        val xpRemaining = (requiredTotal - state.levelProgress.totalXp).coerceAtLeast(0)

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clickable(
                        enabled = stageAtLevel != null,
                        onClick = { stageAtLevel?.let(onSelectPreviewStage) }
                    )
                    .background(if (isCurrent) palette.surface else palette.bg)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            if (isCurrent) palette.ink else palette.bg,
                            RoundedCornerShape(2.dp)
                        )
                        .border(
                            1.dp,
                            if (isUnlocked) palette.ink else palette.hairline,
                            RoundedCornerShape(2.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            isCurrent -> "▶"
                            isUnlocked -> "✓"
                            else -> "░"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrent) palette.bg else if (isUnlocked) palette.ink else palette.dim
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "lv %02d".format(pathLv),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isUnlocked) FontWeight.Bold else FontWeight.Normal,
                            color = if (isUnlocked) palette.ink else palette.dim
                        )
                        if (stageAtLevel != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isUnlocked) palette.ink else palette.bg,
                                        RoundedCornerShape(2.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isUnlocked) palette.ink else palette.hairline,
                                        RoundedCornerShape(2.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = if (isUnlocked) stageAtLevel.label.lowercase(Locale.ROOT) else "silhouette",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUnlocked) palette.bg else palette.dim
                                )
                            }
                        }
                    }

                    val rewardLine = rewards.joinToString(" · ") {
                        "${it.kind.label}: ${it.name.lowercase(Locale.ROOT)}"
                    }.ifBlank { "core stability increment" }
                    Text(
                        text = rewardLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isUnlocked) palette.ink.copy(alpha = 0.8f) else palette.dim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = when {
                        isCurrent && state.levelProgress.isMaxLevel -> "max"
                        isCurrent -> "${state.levelProgress.currentLevelXp}/${state.levelProgress.xpForNextLevel}"
                        isUnlocked -> "done"
                        else -> "+$xpRemaining xp"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = if (isUnlocked) palette.ink else palette.dim
                )
            }
            CliHairline()
        }
    }
}

fun LazyListScope.profileTrophiesSection(
    achievementMap: Map<String, AchievementEntity>,
    unlockedCount: Int,
    onSelectTrophy: (AchievementDef) -> Unit
) {
    item(key = "trophies_hdr") {
        CliSectionHeader(
            title = "trophies (6 × 4)",
            trailing = "$unlockedCount/${AchievementEngine.catalog.size}"
        )
    }

    items(AchievementFamily.entries, key = { "fam_${it.id}" }) { family ->
        val palette = DaemonTheme.palette
        val familyDefs = AchievementEngine.byFamily(family)
        val familyUnlocked = familyDefs.count { achievementMap[it.id]?.unlockedAtMillis != null }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DaemonIcon(
                        iconKey = family.iconKey,
                        tint = palette.dim,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = family.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.dim
                    )
                }
                Text(
                    text = "$familyUnlocked/4",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.dim
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                familyDefs.forEach { def ->
                    val ent = achievementMap[def.id]
                    val unlocked = ent?.unlockedAtMillis != null
                    val prog = ent?.progress ?: 0
                    val roman = when (def.tier) {
                        1 -> "I"
                        2 -> "II"
                        3 -> "III"
                        else -> "IV"
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 76.dp)
                            .background(
                                if (unlocked) palette.surface else palette.bg,
                                RoundedCornerShape(4.dp)
                            )
                            .border(
                                if (unlocked) 1.dp else 1.dp,
                                if (unlocked) palette.ink else palette.hairline.copy(alpha = 0.55f),
                                RoundedCornerShape(4.dp)
                            )
                            .clickable(role = Role.Button, onClick = { onSelectTrophy(def) })
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .testTag("trophy_cell_${def.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DaemonIcon(
                                iconKey = def.iconKey,
                                tint = if (unlocked) palette.ink else palette.dim,
                                modifier = Modifier.size(16.dp),
                                contentDescription = def.title
                            )
                            Text(
                                text = roman,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                                color = if (unlocked) palette.ink else palette.dim
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // 4 tier pips
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (pip in 1..4) {
                                val lit = unlocked && pip <= def.tier
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(
                                            if (lit) palette.ink else palette.bg,
                                            RoundedCornerShape(1.dp)
                                        )
                                        .border(
                                            1.dp,
                                            if (pip <= def.tier) palette.ink.copy(alpha = if (unlocked) 1f else 0.35f) else palette.hairline,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "$prog/${def.target}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                            color = if (unlocked) palette.ink else palette.dim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        CliHairline()
    }
}

@Composable
fun TrophyDetailSheet(
    def: AchievementDef,
    entity: AchievementEntity?,
    onDismiss: () -> Unit
) {
    val palette = DaemonTheme.palette
    val unlocked = entity?.unlockedAtMillis != null
    val prog = entity?.progress ?: 0
    val dateLabel = entity?.unlockedAtMillis?.let { millis ->
        DateTimeFormatter.ofPattern("yyyy-MM-dd")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(millis))
    }

    CliBottomSheet(
        title = "${def.family.label} · tier ${def.tier}/4",
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .border(
                        if (unlocked) 1.5.dp else 1.dp,
                        if (unlocked) palette.ink else palette.hairline,
                        RoundedCornerShape(2.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                DaemonIcon(
                    iconKey = def.iconKey,
                    tint = if (unlocked) palette.ink else palette.dim,
                    modifier = Modifier.size(24.dp),
                    contentDescription = def.title
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = def.title.lowercase(Locale.ROOT),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                Text(
                    text = def.description.lowercase(Locale.ROOT),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        CliProgressBar(
            progress = (prog.toFloat() / def.target.coerceAtLeast(1)).coerceIn(0f, 1f),
            segments = 10,
            showPercent = true
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "progress: $prog / ${def.target}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.ink
            )
            Text(
                text = if (unlocked) "unlocked ${dateLabel ?: ""}" else "${(def.target - prog).coerceAtLeast(0)} remaining",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                color = if (unlocked) palette.ink else palette.dim
            )
        }

        if (unlocked) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.hairline, RoundedCornerShape(2.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = def.flavorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.ink
                )
            }
        }
    }
}
