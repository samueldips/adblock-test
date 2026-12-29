package com.dips.adblocktest.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dips.adblocktest.BuildConfig
import com.dips.adblocktest.data.Settings
import com.dips.adblocktest.data.ThemeMode
import com.dips.adblocktest.probe.ProbeCatalog
import com.dips.adblocktest.ui.ReferenceContent

private enum class SettingsPage { ROOT, DIAGNOSTICS, METHODOLOGY, PRIVACY, ABOUT }

@Composable
fun SettingsScreen(
    settings: Settings,
    runCount: Int,
    debugLog: String,
    onSetParallel: (Boolean) -> Unit,
    onSetTimeoutSec: (Int) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onReloadLog: () -> Unit,
    onClearLog: () -> Unit,
    onCheckUpdates: () -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.ROOT) }
    val context = LocalContext.current

    if (page != SettingsPage.ROOT) {
        BackHandler { page = SettingsPage.ROOT }
    }

    when (page) {
        SettingsPage.ROOT -> SettingsRoot(
            settings = settings,
            runCount = runCount,
            onSetParallel = onSetParallel,
            onSetTimeoutSec = onSetTimeoutSec,
            onSetThemeMode = onSetThemeMode,
            onOpenPage = { page = it },
            onCheckUpdates = {
                onCheckUpdates()
                Toast.makeText(context, "Checking Play Store for updates…", Toast.LENGTH_SHORT).show()
            },
        )
        SettingsPage.DIAGNOSTICS -> DiagnosticsPage(
            debugLog = debugLog,
            onReloadLog = onReloadLog,
            onClearLog = onClearLog,
            onBack = { page = SettingsPage.ROOT },
        )
        SettingsPage.METHODOLOGY -> TextDocPage(
            title = "Methodology",
            body = ReferenceContent.methodology,
            onBack = { page = SettingsPage.ROOT },
        )
        SettingsPage.PRIVACY -> TextDocPage(
            title = "Privacy Policy",
            body = ReferenceContent.privacyPolicy,
            onBack = { page = SettingsPage.ROOT },
        )
        SettingsPage.ABOUT -> TextDocPage(
            title = "About AdBlock Test",
            body = ReferenceContent.aboutText(),
            showContact = true,
            onBack = { page = SettingsPage.ROOT },
        )
    }
}

@Composable
private fun SettingsRoot(
    settings: Settings,
    runCount: Int,
    onSetParallel: (Boolean) -> Unit,
    onSetTimeoutSec: (Int) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    onCheckUpdates: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "AUDIT ENGINE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Parallel network probing", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Probe all 7 ad networks simultaneously for up to 7× faster audits.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = settings.parallel, onCheckedChange = onSetParallel)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Per-probe watchdog timeout", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Max time to wait for an ad response before classifying a dropped request as Blocked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (sec in listOf(12, 20, 30)) {
                                FilterChip(
                                    selected = settings.probeTimeoutSec == sec,
                                    onClick = { onSetTimeoutSec(sec) },
                                    label = { Text("${sec}s") },
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Appearance", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (mode in ThemeMode.entries) {
                                FilterChip(
                                    selected = settings.theme == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.label) },
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "DOCUMENTATION & DIAGNOSTICS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    NavRow(
                        icon = Icons.Outlined.BugReport,
                        title = "Technical diagnostics & logs",
                        subtitle = "SDK versions, error code reference, and live debug log",
                        onClick = { onOpenPage(SettingsPage.DIAGNOSTICS) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavRow(
                        icon = Icons.Outlined.Science,
                        title = "Methodology",
                        subtitle = "How probes, timeouts, and verdicts are classified",
                        onClick = { onOpenPage(SettingsPage.METHODOLOGY) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavRow(
                        icon = Icons.Outlined.Policy,
                        title = "Privacy policy",
                        subtitle = "What leaves your device during an ad-network test",
                        onClick = { onOpenPage(SettingsPage.PRIVACY) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavRow(
                        icon = Icons.Outlined.Info,
                        title = "About",
                        subtitle = "boofus productions · Contact & app details",
                        onClick = { onOpenPage(SettingsPage.ABOUT) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavRow(
                        icon = Icons.Outlined.SystemUpdate,
                        title = "Check for updates",
                        subtitle = "Query Google Play for a newer release",
                        onClick = onCheckUpdates,
                    )
                }
            }
        }

        item {
            Text(
                text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · Completed audits: $runCount",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun NavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DiagnosticsPage(
    debugLog: String,
    onReloadLog: () -> Unit,
    onClearLog: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var filter by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { onReloadLog() }

    val filteredLog = remember(debugLog, filter) {
        if (filter.isBlank()) debugLog.takeLast(24_000)
        else debugLog.lineSequence()
            .filter { it.contains(filter, ignoreCase = true) }
            .joinToString("\n")
            .takeLast(24_000)
    }

    Column(Modifier.fillMaxSize()) {
        SubPageHeader(title = "Technical Diagnostics", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "INTEGRATED AD SDKS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    for (probe in ProbeCatalog.all) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(probe.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = runCatching { probe.sdkVersion() }.getOrDefault("unknown"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "ON-DEVICE DEBUG LOG",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row {
                            IconButton(onClick = onReloadLog, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh log", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    context.getSystemService(ClipboardManager::class.java)
                                        ?.setPrimaryClip(ClipData.newPlainText("AdBlock Test log", debugLog))
                                    Toast.makeText(context, "Debug log copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy log", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onClearLog, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Clear log",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        placeholder = { Text("Filter log (e.g. admob, INIT-FAIL)…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SelectionContainer {
                            Text(
                                text = filteredLog.ifBlank { "(log is empty)" },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "SDK ERROR CODE REFERENCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = ReferenceContent.errorReference,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TextDocPage(
    title: String,
    body: String,
    showContact: Boolean = false,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        SubPageHeader(title = title, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SelectionContainer {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (showContact) {
                Button(
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_SENDTO,
                            Uri.parse("mailto:${ReferenceContent.DEVELOPER_EMAIL}"),
                        ).putExtra(Intent.EXTRA_SUBJECT, "AdBlock Test feedback")
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                Toast.makeText(context, "No email app installed.", Toast.LENGTH_SHORT).show()
                            }
                    },
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Contact Developer")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SubPageHeader(title: String, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        TextButton(onClick = onBack, modifier = Modifier.clip(RoundedCornerShape(10.dp))) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            Spacer(Modifier.width(6.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
    }
}
