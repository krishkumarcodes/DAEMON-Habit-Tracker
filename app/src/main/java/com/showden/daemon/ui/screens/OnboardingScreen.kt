package com.showden.daemon.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.daemon.domain.CoreStage
import com.showden.daemon.domain.CoreState
import com.showden.daemon.domain.LibraryCatalog
import com.showden.daemon.domain.LibraryTemplate
import com.showden.daemon.service.ReminderScheduler
import com.showden.daemon.ui.components.CliButton
import com.showden.daemon.ui.components.CliCheckbox
import com.showden.daemon.ui.components.CliHairline
import com.showden.daemon.ui.components.CliInput
import com.showden.daemon.ui.components.DaemonCoreDotMatrix
import com.showden.daemon.ui.icons.DaemonIcon
import com.showden.daemon.ui.theme.DaemonTheme
import java.util.Locale

@Composable
fun OnboardingScreen(
    onComplete: (username: String, selectedTemplates: List<LibraryTemplate>) -> Unit
) {
    val palette = DaemonTheme.palette
    val context = LocalContext.current

    var step by remember { mutableIntStateOf(0) } // 0=handle, 1=starter picks, 2=reminders
    var username by remember { mutableStateOf("user") }
    val popular = remember { LibraryCatalog.popularTemplates() }
    var selectedIds by remember { mutableStateOf(popular.take(3).map { it.id }.toSet()) }
    var notifMessage by remember { mutableStateOf<String?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onComplete(username, popular.filter { selectedIds.contains(it.id) })
        } else {
            notifMessage = "notifications denied. you can enable them anytime in me > notifications."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            // Top terminal step bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "> daemon init [${step + 1}/3]",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink
                )
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(role = Role.Button) {
                            onComplete(username, popular.filter { selectedIds.contains(it.id) })
                        }
                        .testTag("onboarding_skip"),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = "[skip]",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.dim
                    )
                }
            }
            CliHairline()

            when (step) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.Top
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            DaemonCoreDotMatrix(
                                percent = 64,
                                stage = CoreStage.SPARK,
                                state = CoreState.RUNNING,
                                skinId = "default",
                                palette = palette,
                                reducedMotion = false,
                                pulseTick = 0L,
                                modifier = Modifier.size(104.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "daemon",
                            style = MaterialTheme.typography.displayLarge,
                            color = palette.ink
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "your habits, running in the background.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.dim
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "terminal handle",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.dim
                        )
                        CliInput(
                            value = username,
                            onValueChange = { username = it },
                            placeholder = "user",
                            prompt = ">",
                            singleLine = true
                        )
                    }
                    CliHairline()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        CliButton(
                            text = "next",
                            primary = true,
                            onClick = { step = 1 },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                1 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                            Text(
                                text = "starter daemons",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.ink
                            )
                            Text(
                                text = "pick a few habits to initialize your core.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.dim
                            )
                        }
                        CliHairline()
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(popular, key = { it.id }) { tpl ->
                                val checked = selectedIds.contains(tpl.id)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (checked) palette.surface else palette.bg)
                                        .clickable {
                                            selectedIds = if (checked) selectedIds - tpl.id else selectedIds + tpl.id
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 56.dp)
                                            .padding(horizontal = 20.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CliCheckbox(
                                            checked = checked,
                                            onClick = null,
                                            modifier = Modifier.width(32.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Box(
                                            modifier = Modifier.size(24.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            DaemonIcon(
                                                iconKey = tpl.iconKey,
                                                tint = palette.ink,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tpl.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = tpl.tip.lowercase(Locale.ROOT),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.dim,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    CliHairline()
                                }
                            }
                        }
                    }
                    CliHairline()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        CliButton(
                            text = "next (${selectedIds.size} selected)",
                            primary = true,
                            onClick = { step = 2 },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.Top
                    ) {
                        DaemonIcon(
                            iconKey = "bell",
                            tint = palette.ink,
                            modifier = Modifier.size(36.dp),
                            contentDescription = "Notifications"
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "reminder pings",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "allow notifications so daemon can ping you for scheduled habits and active focus timers. completely offline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.dim
                        )
                        notifMessage?.let { msg ->
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "> $msg",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.ink
                            )
                        }
                    }
                    CliHairline()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CliButton(
                            text = "not now",
                            onClick = {
                                onComplete(username, popular.filter { selectedIds.contains(it.id) })
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CliButton(
                            text = "allow & boot",
                            primary = true,
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ReminderScheduler.hasNotificationPermission(context)
                                ) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onComplete(username, popular.filter { selectedIds.contains(it.id) })
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
