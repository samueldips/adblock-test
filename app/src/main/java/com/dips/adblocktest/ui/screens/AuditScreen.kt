package com.dips.adblocktest.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dips.adblocktest.data.Scope
import com.dips.adblocktest.data.Settings
import com.dips.adblocktest.model.AdFormat
import com.dips.adblocktest.model.ProbeResult
import com.dips.adblocktest.model.ProbeStatus
import com.dips.adblocktest.model.Protection
import com.dips.adblocktest.model.RunReport
import com.dips.adblocktest.model.Verdict
import com.dips.adblocktest.net.NetworkEnvironment
import com.dips.adblocktest.probe.AdProbe
import com.dips.adblocktest.probe.LiveAuditState
import com.dips.adblocktest.probe.LiveCellState
import com.dips.adblocktest.probe.ProbeCatalog
import com.dips.adblocktest.ui.ReportExporter
import com.dips.adblocktest.ui.components.EnvironmentStrip
import com.dips.adblocktest.ui.components.MetricTile
import com.dips.adblocktest.ui.components.PillBadge
import com.dips.adblocktest.ui.components.ProtectionGauge
import com.dips.adblocktest.ui.components.protectionAccent
import com.dips.adblocktest.ui.components.statusAccent
import com.dips.adblocktest.ui.components.verdictAccent
import com.dips.adblocktest.ui.theme.LocalStatusColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AuditScreen(
    latestReport: RunReport?,
    live: LiveAuditState,
    scope: Scope,
    settings: Settings,
    environment: NetworkEnvironment,
    previewKeys: Set<String>,
    onStartAudit: () -> Unit,
    onCancelAudit: () -> Unit,
    onOpenNetwork: (String) -> Unit,
    onOpenScope: () -> Unit,
    onPreviewAd: (String, AdFormat) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HeroSummaryCard(
                        latestReport = latestReport,
                        live = live,
                        scope = scope,
                        settings = settings,
                        environment = environment,
                        onStartAudit = onStartAudit,
                        onCancelAudit = onCancelAudit,
                        onOpenScope = onOpenScope,
                    )
                    EnvironmentStrip(environment)
                }
                LazyColumn(
                    modifier = Modifier.weight(1.15f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    item {
                        SectionHeader(
                            running = live.running,
                            activeCount = scope.activeCount,
                            totalCount = ProbeCatalog.totalFormatsCount,
                        )
                    }
                    items(ProbeCatalog.all, key = { it.id }) { probe ->
                        NetworkProbeCard(
                            probe = probe,
                            latestReport = latestReport,
                            live = live,
                            scope = scope,
                            previewKeys = previewKeys,
                            onClick = { onOpenNetwork(probe.id) },
                            onPreview = { fmt -> onPreviewAd(probe.id, fmt) },
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    HeroSummaryCard(
                        latestReport = latestReport,
                        live = live,
                        scope = scope,
                        settings = settings,
                        environment = environment,
                        onStartAudit = onStartAudit,
                        onCancelAudit = onCancelAudit,
                        onOpenScope = onOpenScope,
                    )
                }
                item { EnvironmentStrip(environment) }
                item {
                    SectionHeader(
                        running = live.running,
                        activeCount = scope.activeCount,
                        totalCount = ProbeCatalog.totalFormatsCount,
                    )
                }
                items(ProbeCatalog.all, key = { it.id }) { probe ->
                    NetworkProbeCard(
                        probe = probe,
                        latestReport = latestReport,
                        live = live,
                        scope = scope,
                        previewKeys = previewKeys,
                        onClick = { onOpenNetwork(probe.id) },
                        onPreview = { fmt -> onPreviewAd(probe.id, fmt) },
                    )
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun HeroSummaryCard(
    latestReport: RunReport?,
    live: LiveAuditState,
    scope: Scope,
    settings: Settings,
    environment: NetworkEnvironment,
    onStartAudit: () -> Unit,
    onCancelAudit: () -> Unit,
    onOpenScope: () -> Unit,
) {
    val context = LocalContext.current
    val statusColors = LocalStatusColors.current
    val protection = Protection.of(latestReport)
    val accent = if (live.running) statusColors.info else protectionAccent(protection)

    val liveResults = if (live.running) {
        live.cells.values.mapNotNull { (it as? LiveCellState.Done)?.result }
    } else {
        latestReport?.results.orEmpty()
    }
    val blockedCount = liveResults.count { it.status == ProbeStatus.BLOCKED }
    val leakedCount = liveResults.count { it.status == ProbeStatus.AD_LOADED }
    val otherCount = liveResults.count { !it.status.isConclusive && it.status != ProbeStatus.SKIPPED }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ProtectionGauge(
                    score = latestReport?.protectionScore,
                    running = live.running,
                    progress = live.progress,
                    accent = accent,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (live.running) "Testing ad networks…" else protection.title,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f),
                        )
                        if (!live.running && latestReport != null) {
                            IconButton(
                                onClick = {
                                    val reportText = ReportExporter.toPlainText(latestReport, environment)
                                    context.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND)
                                                .setType("text/plain")
                                                .putExtra(Intent.EXTRA_TEXT, reportText),
                                            "Share AdBlock Test report",
                                        )
                                    )
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Share,
                                    contentDescription = "Share report",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = if (live.running) live.phase else protection.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!live.running && latestReport != null) {
                        val timeFmt = SimpleDateFormat("MMM d, h:mm a", Locale.US)
                        Text(
                            text = "Last run ${timeFmt.format(Date(latestReport.startedAt))} · ${"%.1f".format(Locale.US, latestReport.durationMs / 1000f)}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (live.running) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { live.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    )
                    Text(
                        text = "${live.completedProbes} of ${live.totalActiveProbes} probes finished",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                MetricTile(
                    label = "Blocked",
                    value = blockedCount.toString(),
                    accent = statusColors.blocked,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Ad Loaded",
                    value = leakedCount.toString(),
                    accent = if (leakedCount > 0) statusColors.leaked else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "No Fill / Err",
                    value = otherCount.toString(),
                    accent = if (otherCount > 0) statusColors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }

            if (live.running) {
                OutlinedButton(
                    onClick = onCancelAudit,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Icon(Icons.Outlined.Stop, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Stop Audit")
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = onStartAudit,
                        enabled = scope.activeCount > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        val modeLabel = if (settings.parallel) "Parallel" else "Sequential"
                        Text(
                            text = if (scope.activeCount == 0) "Select networks in Scope"
                            else "Run Audit (${scope.activeCount} · $modeLabel)",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenScope,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Configure Scope")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(running: Boolean, activeCount: Int, totalCount: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
    ) {
        Text(
            text = if (running) "LIVE NETWORK PROBES (7)" else "AD NETWORKS (7)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "$activeCount / $totalCount formats enabled",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NetworkProbeCard(
    probe: AdProbe,
    latestReport: RunReport?,
    live: LiveAuditState,
    scope: Scope,
    previewKeys: Set<String>,
    onClick: () -> Unit,
    onPreview: (AdFormat) -> Unit,
) {
    val statusColors = LocalStatusColors.current
    val resultsForNet: List<ProbeResult> = if (live.running) {
        probe.formats.mapNotNull { fmt ->
            (live.cells[ProbeResult.key(probe.id, fmt)] as? LiveCellState.Done)?.result
        }
    } else {
        latestReport?.byNetwork?.get(probe.id).orEmpty()
    }

    val anyActiveCell = live.running && probe.formats.any { fmt ->
        val c = live.cells[ProbeResult.key(probe.id, fmt)]
        c is LiveCellState.Initializing || c is LiveCellState.Loading
    }

    val verdict = when {
        !scope.isNetworkEnabled(probe.id) && !live.running && resultsForNet.isEmpty() -> Verdict.DISABLED
        else -> Verdict.of(resultsForNet)
    }
    val (vFg, vBg) = verdictAccent(verdict)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (anyActiveCell) statusColors.info.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = probe.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = probe.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (anyActiveCell) {
                    PillBadge(
                        text = "Probing…",
                        fg = statusColors.info,
                        bg = statusColors.infoContainer,
                        dot = true,
                    )
                } else {
                    PillBadge(text = verdict.label, fg = vFg, bg = vBg, dot = true)
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = "Details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val savedByFmt = latestReport?.byNetwork?.get(probe.id).orEmpty().associateBy { it.format }
                for (format in probe.formats) {
                    val key = ProbeResult.key(probe.id, format)
                    val cellState = if (live.running) live.cells[key] else savedByFmt[format]?.let { LiveCellState.Done(it) }
                    FormatCell(
                        format = format,
                        state = cellState,
                        enabledInScope = scope.isEnabled(probe.id, format),
                        canPreview = !live.running && key in previewKeys,
                        onPreview = { onPreview(format) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatCell(
    format: AdFormat,
    state: LiveCellState?,
    enabledInScope: Boolean,
    canPreview: Boolean,
    onPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColors = LocalStatusColors.current
    val (fg, bg, statusText, subText) = when (state) {
        is LiveCellState.Initializing -> Quad(
            statusColors.info,
            statusColors.infoContainer.copy(alpha = 0.55f),
            "Init SDK",
            "starting…",
        )
        is LiveCellState.Loading -> Quad(
            statusColors.info,
            statusColors.infoContainer.copy(alpha = 0.55f),
            "Loading",
            "requesting…",
        )
        is LiveCellState.Queued -> Quad(
            statusColors.neutral,
            MaterialTheme.colorScheme.surfaceContainerLow,
            "Queued",
            "waiting",
        )
        is LiveCellState.Done -> {
            val (sFg, sBg) = statusAccent(state.result.status)
            val sub = if (state.result.latencyMs > 0) "${state.result.latencyMs} ms" else state.result.errorCode ?: ""
            Quad(sFg, sBg.copy(alpha = 0.7f), state.result.status.label, sub)
        }
        null -> Quad(
            statusColors.neutral,
            MaterialTheme.colorScheme.surfaceContainerLow,
            if (enabledInScope) "Ready" else "Off",
            "",
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.22f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = format.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state is LiveCellState.Initializing || state is LiveCellState.Loading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = fg,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (canPreview) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onPreview)
                        .padding(vertical = 2.dp),
                ) {
                    Icon(
                        Icons.Outlined.Visibility,
                        contentDescription = null,
                        tint = statusColors.info,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColors.info,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else if (subText.isNotEmpty()) {
                Text(
                    text = subText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
