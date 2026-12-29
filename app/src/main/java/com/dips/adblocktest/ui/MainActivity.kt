package com.dips.adblocktest.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dips.adblocktest.data.ThemeMode
import com.dips.adblocktest.play.PlayUpdateController
import com.dips.adblocktest.probe.BannerSlotHost
import com.dips.adblocktest.probe.LiveCellState
import com.dips.adblocktest.probe.ProbeCatalog
import com.dips.adblocktest.ui.components.BannerPreviewDialog
import com.dips.adblocktest.ui.screens.AuditScreen
import com.dips.adblocktest.ui.screens.HistoryScreen
import com.dips.adblocktest.ui.screens.NetworkDetailSheet
import com.dips.adblocktest.ui.screens.ScopeScreen
import com.dips.adblocktest.ui.screens.SettingsScreen
import com.dips.adblocktest.ui.theme.AppTheme

private enum class TopTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    AUDIT("Audit", Icons.Outlined.Security, Icons.Filled.Security),
    SCOPE("Scope", Icons.Outlined.Tune, Icons.Filled.Tune),
    HISTORY("History", Icons.Outlined.History, Icons.Filled.History),
    SETTINGS("Settings", Icons.Outlined.Settings, Icons.Filled.Settings),
}

class MainActivity : ComponentActivity() {
    private val vm: AuditViewModel by viewModels()
    private lateinit var slotHost: BannerSlotHost
    private lateinit var updateController: PlayUpdateController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        slotHost = BannerSlotHost(this)
        updateController = PlayUpdateController(this)
        updateController.check()

        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val isDark = when (settings.theme) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LaunchedEffect(isDark) {
                val transparent = Color.Transparent.toArgb()
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    },
                )
            }

            AppTheme(mode = settings.theme, dark = isDark) {
                MainShell(
                    vm = vm,
                    updateController = updateController,
                    onStartFullAudit = { vm.startFullAudit(this, slotHost) },
                    onRetestNetwork = { netId -> vm.retestSingleNetwork(this, slotHost, netId) },
                    onPreviewAd = { netId, fmt -> vm.triggerPreview(this, netId, fmt) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshEnvironment()
        updateController.check(promptIfAvailable = false)
    }

    override fun onDestroy() {
        updateController.dispose()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainShell(
    vm: AuditViewModel,
    updateController: PlayUpdateController,
    onStartFullAudit: () -> Unit,
    onRetestNetwork: (String) -> Unit,
    onPreviewAd: (String, com.dips.adblocktest.model.AdFormat) -> Unit,
) {
    val scope by vm.scope.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val runs by vm.runs.collectAsStateWithLifecycle()
    val live by vm.live.collectAsStateWithLifecycle()
    val environment by vm.environment.collectAsStateWithLifecycle()
    val previewKeys by vm.previewKeys.collectAsStateWithLifecycle()
    val bannerPreview by vm.activeBannerPreview.collectAsStateWithLifecycle()
    val selectedNetworkId by vm.selectedNetworkId.collectAsStateWithLifecycle()
    val debugLog by vm.debugLogText.collectAsStateWithLifecycle()
    val runCount by vm.runCount.collectAsStateWithLifecycle()
    val updateReady by updateController.updateDownloaded.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(TopTab.AUDIT) }
    val latestReport = runs.firstOrNull()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "AdBlock Test",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        for (tab in TopTab.entries) {
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.icon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.weight(1f))
                        for (tab in TopTab.entries) {
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.icon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (updateReady) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "An app update is downloaded and ready.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                TextButton(onClick = { updateController.completeUpdate() }) {
                                    Text("Restart")
                                }
                            }
                        }
                    }

                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (currentTab) {
                            TopTab.AUDIT -> AuditScreen(
                                latestReport = latestReport,
                                live = live,
                                scope = scope,
                                settings = settings,
                                environment = environment,
                                previewKeys = previewKeys,
                                onStartAudit = onStartFullAudit,
                                onCancelAudit = vm::cancelAudit,
                                onOpenNetwork = vm::openNetworkDetail,
                                onOpenScope = { currentTab = TopTab.SCOPE },
                                onPreviewAd = onPreviewAd,
                            )
                            TopTab.SCOPE -> ScopeScreen(
                                scope = scope,
                                running = live.running,
                                onToggleNetwork = vm::setNetworkEnabled,
                                onToggleFormat = vm::setFormatEnabled,
                                onApplyPreset = vm::applyScopePreset,
                            )
                            TopTab.HISTORY -> HistoryScreen(
                                runs = runs,
                                onDeleteRun = vm::deleteRun,
                                onClearAll = vm::clearHistory,
                            )
                            TopTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                runCount = runCount,
                                debugLog = debugLog,
                                onSetParallel = vm::setParallel,
                                onSetTimeoutSec = vm::setTimeoutSec,
                                onSetThemeMode = vm::setThemeMode,
                                onReloadLog = vm::reloadDebugLog,
                                onClearLog = vm::clearDebugLog,
                                onCheckUpdates = { updateController.check(promptIfAvailable = true) },
                            )
                        }
                    }
                }
            }
        }
    }

    val detailProbe = selectedNetworkId?.let { ProbeCatalog.byId[it] }
    if (detailProbe != null) {
        val netResults = if (live.running) {
            detailProbe.formats.mapNotNull { fmt ->
                (live.cells[com.dips.adblocktest.model.ProbeResult.key(detailProbe.id, fmt)] as? LiveCellState.Done)?.result
            }
        } else {
            latestReport?.byNetwork?.get(detailProbe.id).orEmpty()
        }
        NetworkDetailSheet(
            probe = detailProbe,
            results = netResults,
            previewKeys = previewKeys,
            running = live.running,
            onRetest = { onRetestNetwork(detailProbe.id) },
            onPreview = { fmt -> onPreviewAd(detailProbe.id, fmt) },
            onDismiss = { vm.openNetworkDetail(null) },
        )
    }

    bannerPreview?.let { preview ->
        BannerPreviewDialog(
            preview = preview,
            onDismiss = vm::dismissBannerPreview,
        )
    }
}
