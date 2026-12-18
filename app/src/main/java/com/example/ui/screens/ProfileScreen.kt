package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.prefs.RowDensity
import com.example.data.prefs.UnitSystem
import com.example.data.prefs.WeekStartDay
import com.example.domain.AchievementEngine
import com.example.domain.CoreStage
import com.example.domain.CoreState
import com.example.domain.UnlockKind
import com.example.domain.XpAndLevelCalculator
import com.example.service.ReminderScheduler
import com.example.ui.DaemonUiState
import com.example.ui.DaemonViewModel
import com.example.ui.components.CliBottomSheet
import com.example.ui.components.CliButton
import com.example.ui.components.CliEmptyState
import com.example.ui.components.CliHairline
import com.example.ui.components.CliHeader
import com.example.ui.components.CliHoldDestructiveButton
import com.example.ui.components.CliInput
import com.example.ui.components.CliKeyValueRow
import com.example.ui.components.CliMenuRow
import com.example.ui.components.CliPickerSheet
import com.example.ui.components.CliProgressBar
import com.example.ui.components.CliSectionHeader
import com.example.ui.components.CliSegmentedPicker
import com.example.ui.components.CliToggle
import com.example.ui.components.DaemonCoreDotMatrix
import com.example.ui.icons.DaemonIcon
import com.example.ui.theme.DaemonTheme
import com.example.ui.theme.DaemonThemeId
import com.example.ui.theme.FontSizeStep
import kotlinx.coroutines.launch
import java.util.Locale

private enum class MeSection(val title: String) {
    CORE("core"),
    TROPHIES("trophies"),
    APPEARANCE("appearance"),
    DISPLAY("display"),
    NOTIFICATIONS("notifications"),
    CALENDAR("calendar"),
    DATA("data"),
    HELP("help"),
    ABOUT("about")
}

@Composable
fun ProfileScreen(
    state: DaemonUiState,
    viewModel: DaemonViewModel,
    triggerExportSignal: Long,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeSection by remember { mutableStateOf<MeSection?>(null) }
    var showArchivedSheet by remember { mutableStateOf(false) }
    var showStagePicker by remember { mutableStateOf(false) }
    var showResetHourPicker by remember { mutableStateOf(false) }
    var previewStage by remember(state.coreStage) { mutableStateOf(state.coreStage) }

    BackHandler(enabled = activeSection != null) {
        activeSection = null
    }

    var hasNotifPermission by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (!granted) {
            viewModel.showNotice("notification permission denied")
        }
        viewModel.updateNotificationsEnabled(granted)
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = viewModel.repo.createJsonBackup()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
                viewModel.showNotice("json backup saved")
            }
        }
    }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val res = viewModel.repo.restoreJsonBackup(raw)
                if (res.isSuccess) {
                    viewModel.showNotice("backup validated and restored")
                } else {
                    viewModel.showNotice("restore failed: ${(res.exceptionOrNull()?.message ?: "invalid json").lowercase(Locale.ROOT)}")
                }
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.repo.createCsvExport()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
                viewModel.showNotice("csv exported")
            }
        }
    }

    LaunchedEffect(triggerExportSignal) {
        if (triggerExportSignal > 0L) {
            jsonExportLauncher.launch("daemon_backup_${System.currentTimeMillis()}.json")
        }
    }

    val currentTheme = DaemonThemeId.fromId(state.prefs.themeId)
    val fontStep = FontSizeStep.fromStep(state.prefs.fontSizeStep)
    val rowDensity = RowDensity.fromName(state.prefs.rowDensity)
    val weekStart = WeekStartDay.fromName(state.prefs.weekStart)
    val unitSystem = UnitSystem.fromName(state.prefs.unitSystem)
    val achievementMap = remember(state.achievements) { state.achievements.associateBy { it.id } }
    val unlockedCount = state.achievements.count { it.unlockedAtMillis != null }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentAlignment = Alignment.TopCenter
    ) {
        if (activeSection == null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(bottom = 108.dp)
            ) {
                item(key = "me_header") {
                    CliHeader(
                        path = "me",
                        username = state.prefs.username,
                        reducedMotion = state.prefs.reducedMotion
                    )
                }

                // $ whoami readout
                item(key = "whoami") {
                    var usernameDraft by remember(state.prefs.username) { mutableStateOf(state.prefs.username) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "$ whoami",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.dim
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DaemonCoreDotMatrix(
                                percent = state.corePercent,
                                stage = state.coreStage,
                                state = state.coreState,
                                skinId = state.prefs.selectedCoreSkin,
                                palette = palette,
                                reducedMotion = state.prefs.reducedMotion,
                                pulseTick = 0L,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${state.prefs.username}@daemon",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "lv ${state.levelProgress.level} ${state.coreStage.label.lowercase(Locale.ROOT)} · ${state.levelProgress.totalXp} xp · ${state.shields}/3 sh",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.dim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                CliProgressBar(
                                    progress = state.levelProgress.progressFraction,
                                    segments = 10,
                                    showPercent = true
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CliInput(
                                value = usernameDraft,
                                onValueChange = { usernameDraft = it },
                                placeholder = "handle",
                                prompt = ">",
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            CliButton(
                                text = "set",
                                onClick = {
                                    viewModel.updateUsername(usernameDraft)
                                    viewModel.showNotice("handle updated")
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    CliHairline()
                }

                item(key = "menu_hdr") {
                    CliSectionHeader(title = "system menu")
                }

                item(key = "menu_rows") {
                    CliMenuRow(
                        label = "core",
                        detail = "${state.coreStage.label.lowercase(Locale.ROOT)} · skin ${state.prefs.selectedCoreSkin}",
                        onClick = { activeSection = MeSection.CORE }
                    )
                    CliMenuRow(
                        label = "trophies",
                        detail = "$unlockedCount / 30 unlocked",
                        onClick = { activeSection = MeSection.TROPHIES }
                    )
                    CliMenuRow(
                        label = "appearance",
                        detail = "${currentTheme.label} · font ${fontStep.label.lowercase(Locale.ROOT)} · ${rowDensity.label.lowercase(Locale.ROOT)}",
                        onClick = { activeSection = MeSection.APPEARANCE }
                    )
                    CliMenuRow(
                        label = "display",
                        detail = "sounds ${if (state.prefs.soundsEnabled) "on" else "off"} · haptics ${if (state.prefs.hapticsEnabled) "on" else "off"} · ${unitSystem.label.lowercase(Locale.ROOT)}",
                        onClick = { activeSection = MeSection.DISPLAY }
                    )
                    CliMenuRow(
                        label = "notifications",
                        detail = if (state.prefs.notificationsEnabled) "enabled" else "disabled",
                        onClick = { activeSection = MeSection.NOTIFICATIONS }
                    )
                    CliMenuRow(
                        label = "calendar",
                        detail = "week ${weekStart.label.lowercase(Locale.ROOT)} · reset ${"%02d:00".format(state.prefs.dayResetHour)}",
                        onClick = { activeSection = MeSection.CALENDAR }
                    )
                    CliMenuRow(
                        label = "data",
                        detail = "backup, restore, csv, archived (${state.pausedOrArchivedHabits.size})",
                        onClick = { activeSection = MeSection.DATA }
                    )
                    CliMenuRow(
                        label = "help",
                        detail = "gestures, xp, shields, cli commands",
                        onClick = { activeSection = MeSection.HELP }
                    )
                    CliMenuRow(
                        label = "about",
                        detail = "daemon · 100% offline",
                        onClick = { activeSection = MeSection.ABOUT }
                    )
                }
            }
        } else {
            val section = activeSection!!
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(bottom = 108.dp)
            ) {
                item(key = "sub_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activeSection = null }) {
                            DaemonIcon(
                                iconKey = "arrow_left",
                                tint = palette.ink,
                                modifier = Modifier.size(20.dp),
                                contentDescription = "Back to me menu"
                            )
                        }
                        Text(
                            text = "${state.prefs.username}@daemon ~/me/${section.title} $",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CliHairline()
                }

                when (section) {
                    MeSection.CORE -> {
                        item(key = "core_preview") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                DaemonCoreDotMatrix(
                                    percent = 100,
                                    stage = previewStage,
                                    state = CoreState.ASCENDED,
                                    skinId = state.prefs.selectedCoreSkin,
                                    palette = palette,
                                    reducedMotion = state.prefs.reducedMotion,
                                    pulseTick = 0L,
                                    modifier = Modifier.size(140.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "${previewStage.label.lowercase(Locale.ROOT)} (lv ${previewStage.minLevel}+)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.ink
                                )
                                Text(
                                    text = previewStage.description.lowercase(Locale.ROOT),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.dim
                                )
                            }
                            CliHairline()
                            CliMenuRow(
                                label = "preview stage",
                                detail = previewStage.label.lowercase(Locale.ROOT),
                                trailing = "[pick]",
                                onClick = { showStagePicker = true }
                            )
                        }

                        item(key = "core_skins_hdr") {
                            CliSectionHeader(title = "core skins")
                        }
                        val lv = state.levelProgress.level
                        items(
                            XpAndLevelCalculator.allUnlockables.filter { it.kind == UnlockKind.CORE_SKIN },
                            key = { "skin_${it.id}" }
                        ) { item ->
                            val unlocked = lv >= item.requiredLevel
                            val selected = state.prefs.selectedCoreSkin == item.id
                            CliMenuRow(
                                label = item.name.lowercase(Locale.ROOT),
                                detail = if (unlocked) "unlocked" else "requires lv ${item.requiredLevel}",
                                trailing = when {
                                    selected -> "[active]"
                                    unlocked -> "[use]"
                                    else -> "[lv ${item.requiredLevel}]"
                                },
                                onClick = {
                                    if (unlocked) viewModel.updateSelectedCoreSkin(item.id)
                                    else viewModel.showNotice("reach lv ${item.requiredLevel} to unlock ${item.name.lowercase(Locale.ROOT)}")
                                }
                            )
                        }

                        item(key = "sound_packs_hdr") {
                            CliSectionHeader(title = "sound packs")
                        }
                        items(
                            XpAndLevelCalculator.allUnlockables.filter { it.kind == UnlockKind.SOUND_PACK },
                            key = { "snd_${it.id}" }
                        ) { item ->
                            val unlocked = lv >= item.requiredLevel
                            val selected = state.prefs.selectedSoundPack == item.id
                            CliMenuRow(
                                label = item.name.lowercase(Locale.ROOT),
                                detail = if (unlocked) "unlocked" else "requires lv ${item.requiredLevel}",
                                trailing = when {
                                    selected -> "[active]"
                                    unlocked -> "[use]"
                                    else -> "[lv ${item.requiredLevel}]"
                                },
                                onClick = {
                                    if (unlocked) viewModel.updateSelectedSoundPack(item.id)
                                    else viewModel.showNotice("reach lv ${item.requiredLevel} to unlock ${item.name.lowercase(Locale.ROOT)}")
                                }
                            )
                        }

                        item(key = "badges_hdr") {
                            CliSectionHeader(title = "header emblems")
                        }
                        items(
                            XpAndLevelCalculator.allUnlockables.filter { it.kind == UnlockKind.APP_BADGE },
                            key = { "bdg_${it.id}" }
                        ) { item ->
                            val unlocked = lv >= item.requiredLevel
                            val selected = state.prefs.selectedAppBadge == item.id
                            CliMenuRow(
                                label = item.name.lowercase(Locale.ROOT),
                                detail = if (unlocked) "unlocked" else "requires lv ${item.requiredLevel}",
                                trailing = when {
                                    selected -> "[active]"
                                    unlocked -> "[use]"
                                    else -> "[lv ${item.requiredLevel}]"
                                },
                                onClick = {
                                    if (unlocked) viewModel.updateSelectedAppBadge(item.id)
                                    else viewModel.showNotice("reach lv ${item.requiredLevel} to unlock ${item.name.lowercase(Locale.ROOT)}")
                                }
                            )
                        }
                    }

                    MeSection.TROPHIES -> {
                        item(key = "trophies_hdr") {
                            CliSectionHeader(title = "trophies", trailing = "$unlockedCount/30")
                        }
                        items(AchievementEngine.catalog, key = { it.id }) { def ->
                            val ent = achievementMap[def.id]
                            val unlocked = ent?.unlockedAtMillis != null
                            val prog = ent?.progress ?: 0
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                                        DaemonIcon(
                                            iconKey = def.iconKey,
                                            tint = if (unlocked) palette.ink else palette.dim,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = def.title.lowercase(Locale.ROOT),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                                            color = if (unlocked) palette.ink else palette.dim
                                        )
                                        Text(
                                            text = def.description.lowercase(Locale.ROOT),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.dim
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        CliProgressBar(
                                            progress = (prog.toFloat() / def.target.coerceAtLeast(1)).coerceIn(0f, 1f),
                                            segments = 10,
                                            showPercent = false
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "$prog/${def.target}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                                        color = if (unlocked) palette.ink else palette.dim
                                    )
                                }
                                CliHairline()
                            }
                        }
                    }

                    MeSection.APPEARANCE -> {
                        item(key = "app_theme") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                            ) {
                                Text("theme", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                                Spacer(modifier = Modifier.height(8.dp))
                                val themes = DaemonThemeId.entries
                                CliSegmentedPicker(
                                    options = listOf("dark", "light", "system"),
                                    selectedIndex = themes.indexOf(currentTheme).coerceAtLeast(0),
                                    onSelect = { viewModel.updateTheme(themes[it]) }
                                )

                                Spacer(modifier = Modifier.height(16.dp))
                                Text("font size", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                                Spacer(modifier = Modifier.height(8.dp))
                                val steps = FontSizeStep.entries
                                CliSegmentedPicker(
                                    options = steps.map { it.label.lowercase(Locale.ROOT) },
                                    selectedIndex = steps.indexOfFirst { it.step == state.prefs.fontSizeStep }.coerceAtLeast(0),
                                    onSelect = { viewModel.updateFontSizeStep(steps[it].step) }
                                )

                                Spacer(modifier = Modifier.height(16.dp))
                                Text("row density", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                                Spacer(modifier = Modifier.height(8.dp))
                                val densities = RowDensity.entries
                                CliSegmentedPicker(
                                    options = densities.map { it.label.lowercase(Locale.ROOT) },
                                    selectedIndex = densities.indexOf(rowDensity).coerceAtLeast(0),
                                    onSelect = { viewModel.updateRowDensity(densities[it]) }
                                )
                            }
                            CliHairline()
                        }
                    }

                    MeSection.DISPLAY -> {
                        item(key = "disp_toggles") {
                            ToggleSettingRow("sounds", state.prefs.soundsEnabled) {
                                viewModel.updateSoundsEnabled(it)
                            }
                            ToggleSettingRow("haptics", state.prefs.hapticsEnabled) {
                                viewModel.updateHapticsEnabled(it)
                            }
                            ToggleSettingRow("reduced motion", state.prefs.reducedMotion) {
                                viewModel.updateReducedMotion(it)
                            }
                            ToggleSettingRow("24-hour clock", state.prefs.use24Hour) {
                                viewModel.updateUse24Hour(it)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                            ) {
                                Text("units", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                                Spacer(modifier = Modifier.height(8.dp))
                                val units = UnitSystem.entries
                                CliSegmentedPicker(
                                    options = units.map { it.label.lowercase(Locale.ROOT) },
                                    selectedIndex = units.indexOf(unitSystem).coerceAtLeast(0),
                                    onSelect = { viewModel.updateUnitSystem(units[it]) }
                                )
                            }
                            CliHairline()
                        }
                    }

                    MeSection.NOTIFICATIONS -> {
                        item(key = "notif_body") {
                            ToggleSettingRow("reminder notifications", state.prefs.notificationsEnabled) { enabled ->
                                if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.updateNotificationsEnabled(enabled)
                                }
                            }
                            if (!hasNotifPermission) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 14.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.notification_permission_denied).lowercase(Locale.ROOT),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.dim
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    CliButton(
                                        text = "open app notification settings",
                                        onClick = {
                                            context.startActivity(
                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                }
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                CliHairline()
                            }
                        }
                    }

                    MeSection.CALENDAR -> {
                        item(key = "cal_body") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                            ) {
                                Text("week starts on", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                                Spacer(modifier = Modifier.height(8.dp))
                                val days = WeekStartDay.entries
                                CliSegmentedPicker(
                                    options = days.map { it.label.lowercase(Locale.ROOT).take(3) },
                                    selectedIndex = days.indexOf(weekStart).coerceAtLeast(0),
                                    onSelect = { viewModel.updateWeekStart(days[it]) }
                                )
                            }
                            CliHairline()
                            CliMenuRow(
                                label = "day reset hour",
                                detail = "cycles roll over after midnight",
                                trailing = "%02d:00 >".format(state.prefs.dayResetHour),
                                onClick = { showResetHourPicker = true }
                            )
                            ToggleSettingRow("vacation mode (freeze uptime)", state.prefs.vacationMode) {
                                viewModel.updateVacationMode(it)
                            }
                        }
                    }

                    MeSection.DATA -> {
                        item(key = "data_body") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CliButton(
                                    text = "export json backup",
                                    primary = true,
                                    onClick = { jsonExportLauncher.launch("daemon_backup.json") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                CliButton(
                                    text = "restore json backup",
                                    onClick = { jsonRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                CliButton(
                                    text = "export csv logs",
                                    onClick = { csvExportLauncher.launch("daemon_logs.csv") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                CliButton(
                                    text = "paused & archived (${state.pausedOrArchivedHabits.size})",
                                    onClick = { showArchivedSheet = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                CliHoldDestructiveButton(
                                    text = "reset all data",
                                    onConfirm = {
                                        viewModel.resetAllData()
                                        viewModel.showNotice("all data wiped")
                                    }
                                )
                            }
                        }
                    }

                    MeSection.HELP -> {
                        item(key = "help_body") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("> tap a daemon to complete or step +1.", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                                Text("> swipe right to complete, swipe left to skip (uptime preserved).", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                                Text("> long-press any daemon for edit, note, pause, archive, delete.", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                                Text("> xp: +10 run, +15 routine, +20 quest, +25 perfect day.", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                                Text("> shields: earn 1 per 7 perfect days (max 3). auto-protects missed days.", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                                Text("> cli: add, done, skip, focus, stats, theme, export, help.", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                            }
                            CliHairline()
                        }
                    }

                    MeSection.ABOUT -> {
                        item(key = "about_body") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                            ) {
                                CliKeyValueRow(key = "app", value = "daemon")
                                CliKeyValueRow(key = "version", value = "1.1")
                                CliKeyValueRow(key = "network", value = "none (offline)")
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.app_tagline).lowercase(Locale.ROOT),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.ink
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "100% offline-first. no accounts, no ads, no analytics, zero internet permission. all habit data stays on your device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.dim
                                )
                            }
                            CliHairline()
                        }
                    }
                }
            }
        }
    }

    if (showStagePicker) {
        CliPickerSheet(
            title = "core stage",
            items = CoreStage.entries,
            selected = previewStage,
            itemLabel = { it.label.lowercase(Locale.ROOT) },
            itemMeta = { "lv ${it.minLevel}+" },
            searchable = false,
            onSelect = { stage ->
                previewStage = stage
                showStagePicker = false
            },
            onDismiss = { showStagePicker = false }
        )
    }

    if (showResetHourPicker) {
        val hours = (0..5).toList()
        CliPickerSheet(
            title = "day reset hour",
            items = hours,
            selected = state.prefs.dayResetHour,
            itemLabel = { "%02d:00".format(it) },
            searchable = false,
            onSelect = { hr ->
                viewModel.updateDayResetHour(hr)
                showResetHourPicker = false
            },
            onDismiss = { showResetHourPicker = false }
        )
    }

    if (showArchivedSheet) {
        CliBottomSheet(
            title = "paused & archived",
            onDismiss = { showArchivedSheet = false }
        ) {
            if (state.pausedOrArchivedHabits.isEmpty()) {
                CliEmptyState(
                    ascii = listOf("[ empty ]"),
                    message = "no paused or archived daemons."
                )
            } else {
                state.pausedOrArchivedHabits.forEach { h ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = h.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CliButton(
                            text = "restore",
                            onClick = { viewModel.unarchiveHabit(h) }
                        )
                    }
                    CliHairline()
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = DaemonTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink,
                modifier = Modifier.weight(1f).padding(end = 12.dp)
            )
            CliToggle(checked = checked, onCheckedChange = onCheckedChange)
        }
        CliHairline()
    }
}
