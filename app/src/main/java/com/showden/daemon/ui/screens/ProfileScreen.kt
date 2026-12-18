package com.showden.daemon.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.daemon.BuildConfig
import com.showden.daemon.R
import com.showden.daemon.data.db.HabitSessionStyle
import com.showden.daemon.data.prefs.RowDensity
import com.showden.daemon.data.prefs.UnitSystem
import com.showden.daemon.data.prefs.WeekStartDay
import com.showden.daemon.domain.AchievementDef
import com.showden.daemon.domain.AchievementEngine
import com.showden.daemon.domain.BackupManager
import com.showden.daemon.domain.CoreStage
import com.showden.daemon.domain.DaemonBackupPayload
import com.showden.daemon.domain.XpAndLevelCalculator
import com.showden.daemon.service.ReminderScheduler
import com.showden.daemon.ui.DaemonUiState
import com.showden.daemon.ui.DaemonViewModel
import com.showden.daemon.ui.components.CliBottomSheet
import com.showden.daemon.ui.components.CliButton
import com.showden.daemon.ui.components.CliDialog
import com.showden.daemon.ui.components.CliEmptyState
import com.showden.daemon.ui.components.CliHairline
import com.showden.daemon.ui.components.CliHeader
import com.showden.daemon.ui.components.CliHoldDestructiveButton
import com.showden.daemon.ui.components.CliInput
import com.showden.daemon.ui.components.CliMenuRow
import com.showden.daemon.ui.components.CliPickerSheet
import com.showden.daemon.ui.components.CliProgressBar
import com.showden.daemon.ui.components.CliSectionHeader
import com.showden.daemon.ui.components.CliSegmentedPicker
import com.showden.daemon.ui.components.CliToggle
import com.showden.daemon.ui.components.DaemonCoreDotMatrix
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import com.showden.daemon.ui.theme.DaemonThemeId
import com.showden.daemon.ui.theme.FontSizeStep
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
    onOpenFlexCard: () -> Unit,
    onNavigateToToday: () -> Unit,
    onLaunchDemoSession: (HabitSessionStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DaemonTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeSection by rememberSaveable { mutableStateOf<MeSection?>(null) }
    var showArchivedSheet by remember { mutableStateOf(false) }
    var showStagePicker by remember { mutableStateOf(false) }
    var showResetHourPicker by remember { mutableStateOf(false) }
    var previewStage by remember(state.coreStage) { mutableStateOf(state.coreStage) }
    var coreTapTick by remember { mutableLongStateOf(0L) }
    var selectedTrophyDef by remember { mutableStateOf<AchievementDef?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Pair<String, DaemonBackupPayload>?>(null) }
    var helpSearchQuery by remember { mutableStateOf("") }
    var expandedHelpTopics by remember { mutableStateOf(setOf("xp_levels_shields")) }
    var showSlideSandbox by remember { mutableStateOf(false) }
    var showSessionDemoPicker by remember { mutableStateOf(false) }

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
                val decoded = BackupManager.decodeAndValidate(raw)
                decoded.onSuccess { payload ->
                    pendingRestore = raw to payload
                }.onFailure { err ->
                    viewModel.showNotice("restore failed: ${(err.message ?: "invalid json").lowercase(Locale.ROOT)}")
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
        val section = activeSection
        if (section == null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(bottom = 124.dp)
            ) {
                item(key = "me_header") {
                    CliHeader(
                        path = "me",
                        username = state.prefs.username,
                        reducedMotion = state.prefs.reducedMotion
                    )
                }

                // Clean $ whoami readout: only Core (tap for Flex Card), name, XP, and one-line trophy count
                item(key = "whoami") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable(role = Role.Button, onClick = onOpenFlexCard)
                                    .testTag("me_core_flex_trigger")
                            ) {
                                DaemonCoreDotMatrix(
                                    percent = state.corePercent,
                                    stage = state.coreStage,
                                    state = state.coreState,
                                    skinId = state.prefs.selectedCoreSkin,
                                    palette = palette,
                                    reducedMotion = state.prefs.reducedMotion,
                                    pulseTick = 0L,
                                    modifier = Modifier.size(72.dp)
                                )
                                Text(
                                    text = "flex ↗",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.dim
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${state.prefs.username}@daemon",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable(role = Role.Button) { showRenameDialog = true }
                                )
                                Text(
                                    text = "lv ${state.levelProgress.level} ${state.coreStage.label.lowercase(Locale.ROOT)} · ${state.levelProgress.currentLevelXp}/${state.levelProgress.xpForNextLevel} xp",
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
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "$unlockedCount / ${AchievementEngine.catalog.size} trophies unlocked",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.dim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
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
                        detail = "$unlockedCount / ${AchievementEngine.catalog.size} unlocked",
                        onClick = { activeSection = MeSection.TROPHIES }
                    )
                    CliMenuRow(
                        label = "appearance",
                        detail = "${currentTheme.label} · text ${fontStep.label.lowercase(Locale.ROOT)} · rows ${rowDensity.label.lowercase(Locale.ROOT)}",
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(bottom = 124.dp)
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
                        profileCoreSection(
                            state = state,
                            viewModel = viewModel,
                            previewStage = previewStage,
                            tapReactionTick = coreTapTick,
                            onTapCorePreview = { coreTapTick = System.currentTimeMillis() },
                            onSelectPreviewStage = { previewStage = it },
                            onOpenStagePicker = { showStagePicker = true }
                        )
                    }

                    MeSection.TROPHIES -> {
                        profileTrophiesSection(
                            achievementMap = achievementMap,
                            unlockedCount = unlockedCount,
                            onSelectTrophy = { selectedTrophyDef = it }
                        )
                    }

                    MeSection.APPEARANCE -> {
                        item(key = "app_theme") {
                            var usernameDraft by remember(state.prefs.username) { mutableStateOf(state.prefs.username) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                            ) {
                                Text("handle", style = MaterialTheme.typography.bodySmall, color = palette.dim)
                                Spacer(modifier = Modifier.height(8.dp))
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

                                Spacer(modifier = Modifier.height(16.dp))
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
                        profileHelpSection(
                            searchQuery = helpSearchQuery,
                            onSearchChange = { helpSearchQuery = it },
                            expandedTopicIds = expandedHelpTopics,
                            onToggleTopic = { id ->
                                expandedHelpTopics = if (expandedHelpTopics.contains(id)) {
                                    expandedHelpTopics - id
                                } else {
                                    expandedHelpTopics + id
                                }
                            },
                            onOpenFlexCard = onOpenFlexCard,
                            onTryHoldCore = {
                                activeSection = null
                                onNavigateToToday()
                                viewModel.showNotice("press & hold the core on today for 1s")
                            },
                            onTrySessionDemo = { showSessionDemoPicker = true },
                            onTrySlideDemo = { showSlideSandbox = true },
                            onReplayGuide = {
                                activeSection = null
                                viewModel.resetV3GuideForReplay()
                                onNavigateToToday()
                            }
                        )
                    }

                    MeSection.ABOUT -> {
                        profileAboutSection(
                            reducedMotion = state.prefs.reducedMotion,
                            onShowNotice = { viewModel.showNotice(it) }
                        )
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
            itemLabel = { "stage %02d · ${it.label.lowercase(Locale.ROOT)}".format(it.stageNumber) },
            itemMeta = { "lv ${it.minLevel}+" },
            searchable = false,
            onSelect = { stage ->
                previewStage = stage
                showStagePicker = false
            },
            onDismiss = { showStagePicker = false }
        )
    }

    selectedTrophyDef?.let { trophyDef ->
        TrophyDetailSheet(
            def = trophyDef,
            entity = achievementMap[trophyDef.id],
            onDismiss = { selectedTrophyDef = null }
        )
    }

    if (showRenameDialog) {
        var handleDraft by remember(state.prefs.username) { mutableStateOf(state.prefs.username) }
        CliDialog(
            title = "set handle",
            onDismiss = { showRenameDialog = false }
        ) {
            CliInput(
                value = handleDraft,
                onValueChange = { handleDraft = it },
                placeholder = "handle",
                prompt = ">",
                singleLine = true
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CliButton(
                    text = "cancel",
                    onClick = { showRenameDialog = false },
                    modifier = Modifier.weight(1f)
                )
                CliButton(
                    text = "save",
                    primary = true,
                    onClick = {
                        viewModel.updateUsername(handleDraft)
                        viewModel.showNotice("handle updated")
                        showRenameDialog = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    pendingRestore?.let { (rawJson, payload) ->
        val restoredLevel = XpAndLevelCalculator.calculateLevelProgress(payload.stats.totalXp).level
        val notesCount = payload.logs.count { it.note.isNotBlank() }
        val trophiesUnlocked = payload.achievements.count { it.unlockedAtMillis != null }
        CliDialog(
            title = "confirm backup restore",
            onDismiss = { pendingRestore = null }
        ) {
            Text(
                text = "this will replace current local data with:",
                style = MaterialTheme.typography.bodySmall,
                color = palette.dim
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text("· habits: ${payload.habits.size}", style = MaterialTheme.typography.bodySmall, color = palette.ink)
            Text("· logs: ${payload.logs.size} (notes: $notesCount)", style = MaterialTheme.typography.bodySmall, color = palette.ink)
            Text("· routines: ${payload.routines.size}", style = MaterialTheme.typography.bodySmall, color = palette.ink)
            Text("· xp: ${payload.stats.totalXp} (lv $restoredLevel · shields ${payload.stats.shields})", style = MaterialTheme.typography.bodySmall, color = palette.ink)
            Text("· trophies unlocked: $trophiesUnlocked", style = MaterialTheme.typography.bodySmall, color = palette.ink)
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CliButton(
                    text = "cancel",
                    onClick = { pendingRestore = null },
                    modifier = Modifier.weight(1f)
                )
                CliButton(
                    text = "restore",
                    primary = true,
                    onClick = {
                        pendingRestore = null
                        scope.launch {
                            viewModel.suppressLevelCelebrationOnce()
                            val res = viewModel.repo.restoreJsonBackup(rawJson)
                            if (res.isSuccess) {
                                viewModel.showNotice("backup validated and restored")
                            } else {
                                viewModel.showNotice("restore failed: ${(res.exceptionOrNull()?.message ?: "error").lowercase(Locale.ROOT)}")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showSlideSandbox) {
        HelpSlideSandboxSheet(
            onCompleted = { viewModel.showNotice("slide to complete verified") },
            onDismiss = { showSlideSandbox = false }
        )
    }

    if (showSessionDemoPicker) {
        HelpSessionDemoPickerSheet(
            onPickStyle = { style -> onLaunchDemoSession(style) },
            onDismiss = { showSessionDemoPicker = false }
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                ) {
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
