package com.dips.adblocktest.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dips.adblocktest.data.Scope
import com.dips.adblocktest.model.AdFormat
import com.dips.adblocktest.probe.ProbeCatalog
import com.dips.adblocktest.ui.components.PillBadge
import com.dips.adblocktest.ui.theme.LocalStatusColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScopeScreen(
    scope: Scope,
    running: Boolean,
    onToggleNetwork: (String, Boolean) -> Unit,
    onToggleFormat: (String, AdFormat, Boolean) -> Unit,
    onApplyPreset: (Set<AdFormat>) -> Unit,
) {
    val statusColors = LocalStatusColors.current
    val total = ProbeCatalog.totalFormatsCount
    val active = scope.activeCount

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Audit Scope", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Choose which ad networks and formats to probe.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        PillBadge(
                            text = "$active / $total active",
                            fg = if (active > 0) statusColors.blocked else statusColors.warning,
                            bg = if (active > 0) statusColors.blockedContainer else statusColors.warningContainer,
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val allSet = AdFormat.entries.toSet()
                        val bannersOnly = setOf(AdFormat.BANNER)
                        val fullscreenOnly = setOf(AdFormat.INTERSTITIAL, AdFormat.REWARDED)

                        FilterChip(
                            selected = active == total,
                            enabled = !running,
                            onClick = { onApplyPreset(allSet) },
                            label = { Text("All ($total)") },
                        )
                        FilterChip(
                            selected = ProbeCatalog.all.all { scope.formatsFor(it.id) == bannersOnly },
                            enabled = !running,
                            onClick = { onApplyPreset(bannersOnly) },
                            label = { Text("Banners only") },
                        )
                        FilterChip(
                            selected = ProbeCatalog.all.all { scope.formatsFor(it.id) == fullscreenOnly },
                            enabled = !running,
                            onClick = { onApplyPreset(fullscreenOnly) },
                            label = { Text("Fullscreen only") },
                        )
                        FilterChip(
                            selected = active == 0,
                            enabled = !running,
                            onClick = { onApplyPreset(emptySet()) },
                            label = { Text("Clear all") },
                        )
                    }
                }
            }
        }

        items(ProbeCatalog.all, key = { it.id }) { probe ->
            val enabledFormats = scope.formatsFor(probe.id)
            val netEnabled = enabledFormats.isNotEmpty()

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                text = "${probe.subtitle} · ${enabledFormats.size}/${probe.formats.size} formats",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = netEnabled,
                            enabled = !running,
                            onCheckedChange = { checked -> onToggleNetwork(probe.id, checked) },
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        for (format in probe.formats) {
                            val selected = format in enabledFormats
                            FilterChip(
                                selected = selected,
                                enabled = !running,
                                onClick = { onToggleFormat(probe.id, format, !selected) },
                                label = { Text(format.label) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
