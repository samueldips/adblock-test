package com.dips.adblocktest.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dips.adblocktest.data.ThemeMode

@Immutable
data class StatusColors(
    val blocked: Color,
    val blockedContainer: Color,
    val leaked: Color,
    val leakedContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val neutral: Color,
    val neutralContainer: Color,
)

val LocalStatusColors = staticCompositionLocalOf {
    StatusColors(
        blocked = Color(0xFF10E88A),
        blockedContainer = Color(0xFF073624),
        leaked = Color(0xFFFF4D6A),
        leakedContainer = Color(0xFF42101B),
        warning = Color(0xFFFFB938),
        warningContainer = Color(0xFF3E2B07),
        info = Color(0xFF38BDF8),
        infoContainer = Color(0xFF0A2D42),
        neutral = Color(0xFF8B97A8),
        neutralContainer = Color(0xFF1C2432),
    )
}

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF10E88A),
    onPrimary = Color(0xFF042113),
    primaryContainer = Color(0xFF0A3D27),
    onPrimaryContainer = Color(0xFF9DF8CB),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF032336),
    secondaryContainer = Color(0xFF0D3349),
    onSecondaryContainer = Color(0xFFB9E7FE),
    tertiary = Color(0xFFFFB938),
    onTertiary = Color(0xFF2B1B00),
    error = Color(0xFFFF4D6A),
    onError = Color(0xFF33020B),
    errorContainer = Color(0xFF4C0F1C),
    onErrorContainer = Color(0xFFFFD9DE),
    background = Color(0xFF0B0F17),
    onBackground = Color(0xFFE6ECF5),
    surface = Color(0xFF111723),
    onSurface = Color(0xFFE6ECF5),
    surfaceVariant = Color(0xFF1A2232),
    onSurfaceVariant = Color(0xFF95A2B8),
    surfaceContainerLowest = Color(0xFF080B11),
    surfaceContainerLow = Color(0xFF101621),
    surfaceContainer = Color(0xFF151C2A),
    surfaceContainerHigh = Color(0xFF1C2536),
    surfaceContainerHighest = Color(0xFF243045),
    outline = Color(0xFF2B374D),
    outlineVariant = Color(0xFF1F293B),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF067A4B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD0FAE5),
    onPrimaryContainer = Color(0xFF022C1A),
    secondary = Color(0xFF0369A1),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF082F49),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF450A0A),
    background = Color(0xFFF6F8FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEEF2F7),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE7EEF5),
    surfaceContainerHighest = Color(0xFFDCE5EF),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
)

private val DarkStatus = StatusColors(
    blocked = Color(0xFF10E88A),
    blockedContainer = Color(0xFF093523),
    leaked = Color(0xFFFF4D6A),
    leakedContainer = Color(0xFF42101B),
    warning = Color(0xFFFFB938),
    warningContainer = Color(0xFF3E2B07),
    info = Color(0xFF38BDF8),
    infoContainer = Color(0xFF0A2D42),
    neutral = Color(0xFF8B97A8),
    neutralContainer = Color(0xFF1C2432),
)

private val LightStatus = StatusColors(
    blocked = Color(0xFF047857),
    blockedContainer = Color(0xFFD1FAE5),
    leaked = Color(0xFFBE123C),
    leakedContainer = Color(0xFFFFE4E6),
    warning = Color(0xFFB45309),
    warningContainer = Color(0xFFFEF3C7),
    info = Color(0xFF0369A1),
    infoContainer = Color(0xFFE0F2FE),
    neutral = Color(0xFF475569),
    neutralContainer = Color(0xFFE2E8F0),
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 14.sp),
)

@Composable
fun AppTheme(
    mode: ThemeMode = ThemeMode.DARK,
    dark: Boolean = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    },
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalStatusColors provides if (dark) DarkStatus else LightStatus) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
