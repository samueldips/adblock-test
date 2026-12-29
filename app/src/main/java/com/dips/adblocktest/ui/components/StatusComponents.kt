package com.dips.adblocktest.ui.components

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.SignalWifiOff
import androidx.compose.material.icons.outlined.VpnLock
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.dips.adblocktest.model.ProbeStatus
import com.dips.adblocktest.model.Protection
import com.dips.adblocktest.model.Verdict
import com.dips.adblocktest.net.NetworkEnvironment
import com.dips.adblocktest.probe.AdPreview
import com.dips.adblocktest.ui.theme.LocalStatusColors

@Composable
fun statusAccent(status: ProbeStatus): Pair<Color, Color> {
    val c = LocalStatusColors.current
    return when (status) {
        ProbeStatus.BLOCKED -> c.blocked to c.blockedContainer
        ProbeStatus.AD_LOADED -> c.leaked to c.leakedContainer
        ProbeStatus.NO_FILL, ProbeStatus.TIMEOUT -> c.warning to c.warningContainer
        ProbeStatus.INIT_FAILED, ProbeStatus.ERROR -> c.warning to c.warningContainer
        ProbeStatus.SKIPPED -> c.neutral to c.neutralContainer
    }
}

@Composable
fun verdictAccent(verdict: Verdict): Pair<Color, Color> {
    val c = LocalStatusColors.current
    return when (verdict) {
        Verdict.BLOCKED -> c.blocked to c.blockedContainer
        Verdict.PARTIAL -> c.warning to c.warningContainer
        Verdict.LEAKING -> c.leaked to c.leakedContainer
        Verdict.NO_FILL, Verdict.ERRORS -> c.warning to c.warningContainer
        Verdict.DISABLED, Verdict.NOT_TESTED -> c.neutral to c.neutralContainer
    }
}

@Composable
fun protectionAccent(protection: Protection): Color {
    val c = LocalStatusColors.current
    return when (protection) {
        Protection.STRONG -> c.blocked
        Protection.PARTIAL -> c.warning
        Protection.NONE -> c.leaked
        Protection.UNKNOWN -> c.warning
        Protection.NOT_RUN -> c.info
    }
}

@Composable
fun PillBadge(
    text: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    dot: Boolean = false,
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            if (dot) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun ProtectionGauge(
    score: Int?,
    running: Boolean,
    progress: Float,
    accent: Color,
    size: Dp = 112.dp,
) {
    val target = when {
        running -> progress.coerceIn(0.04f, 1f)
        score != null -> (score / 100f).coerceIn(0.02f, 1f)
        else -> 0f
    }
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "gauge",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Canvas(Modifier.size(size)) {
            val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = stroke,
            )
            if (animated > 0f) {
                drawArc(
                    color = accent,
                    startAngle = 135f,
                    sweepAngle = 270f * animated,
                    useCenter = false,
                    style = stroke,
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val mainText = when {
                running -> "${(progress * 100).toInt()}%"
                score != null -> "$score%"
                else -> "—"
            }
            Text(
                text = mainText,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (running) "SCANNING" else "BLOCKED",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun EnvironmentStrip(env: NetworkEnvironment, modifier: Modifier = Modifier) {
    val colors = LocalStatusColors.current
    Surface(
        color = if (!env.internetReachable) colors.warningContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (!env.internetReachable) colors.warning.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = when {
                    !env.internetReachable -> Icons.Outlined.SignalWifiOff
                    env.vpnActive -> Icons.Outlined.VpnLock
                    !env.privateDnsHost.isNullOrBlank() -> Icons.Outlined.Dns
                    else -> Icons.Outlined.Wifi
                },
                contentDescription = null,
                tint = when {
                    !env.internetReachable -> colors.warning
                    env.vpnActive || !env.privateDnsHost.isNullOrBlank() -> colors.blocked
                    else -> colors.info
                },
                modifier = Modifier.size(18.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (!env.internetReachable) {
                        "No internet connectivity detected"
                    } else {
                        "${env.transport} · ${env.blockerHint}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (!env.internetReachable) colors.warning else MaterialTheme.colorScheme.onSurface,
                )
                if (!env.internetReachable) {
                    Text(
                        text = "Ad failures while offline reflect missing internet, not ad blocking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun BannerPreviewDialog(
    preview: AdPreview.Banner,
    onDismiss: () -> Unit,
) {
    val density = LocalDensity.current
    val widthPx = with(density) { 320.dp.roundToPx() }
    val heightPx = with(density) { 50.dp.roundToPx() }

    DisposableEffect(preview) {
        val originalParent = preview.view.parent as? ViewGroup
        onDispose {
            (preview.view.parent as? ViewGroup)?.removeView(preview.view)
            if (originalParent != null && preview.view.parent == null) {
                runCatching {
                    originalParent.addView(
                        preview.view,
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        ),
                    )
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(preview.title) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Loaded test banner creative (320×50 dp):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    AndroidView(
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                val v = preview.view
                                (v.parent as? ViewGroup)?.removeView(v)
                                v.visibility = View.VISIBLE
                                v.minimumWidth = widthPx
                                v.minimumHeight = heightPx
                                addView(v, FrameLayout.LayoutParams(widthPx, heightPx, Gravity.CENTER))
                            }
                        },
                        modifier = Modifier
                            .padding(8.dp)
                            .size(320.dp, 50.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
