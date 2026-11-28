package com.paysaathi.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.paysaathi.app.domain.model.TextScaleMode

private val LightColors = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyPrimaryContainer,
    onPrimaryContainer = NavyPrimary,
    secondary = TealAccent,
    onSecondary = Color.White,
    secondaryContainer = TealAccentContainer,
    onSecondaryContainer = SafeEmerald,
    error = AlertRed,
    onError = Color.White,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = CardLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = MutedTextLight,
    outline = OutlineLight,
)

private val DarkColors = darkColorScheme(
    primary = TrustBlueDark,
    onPrimary = NavyPrimary,
    primaryContainer = TrustBlueContainerDark,
    onPrimaryContainer = TrustBlueDark,
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = SafeEmeraldBgDark,
    onSecondaryContainer = Color(0xFF99F6E4),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A),
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = CardDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = Color(0xFF1E324D),
    onSurfaceVariant = MutedTextDark,
    outline = OutlineDark,
)

val LocalPaySathiDarkTheme = compositionLocalOf { false }

data class PaySathiSemanticColors(
    val safeContent: Color,
    val safeContainer: Color,
    val safeBorder: Color,
    val cautionContent: Color,
    val cautionContainer: Color,
    val cautionBorder: Color,
    val alertContent: Color,
    val alertContainer: Color,
    val alertBorder: Color,
    val navyText: Color,
    val navyContainer: Color,
    val tealText: Color,
    val tealContainer: Color,
)

private val LightSemanticColors = PaySathiSemanticColors(
    safeContent = SafeEmerald,
    safeContainer = SafeEmeraldBg,
    safeBorder = SafeEmeraldBorder,
    cautionContent = Color(0xFF78350F),
    cautionContainer = CautionAmberBg,
    cautionBorder = CautionAmberBorder,
    alertContent = AlertRed,
    alertContainer = AlertRedBg,
    alertBorder = AlertRedBorder,
    navyText = NavyPrimary,
    navyContainer = NavyPrimaryContainer,
    tealText = TealAccent,
    tealContainer = TealAccentContainer,
)

private val DarkSemanticColors = PaySathiSemanticColors(
    safeContent = Color(0xFF6EE7B7),
    safeContainer = SafeEmeraldBgDark,
    safeBorder = Color(0xFF10B981),
    cautionContent = Color(0xFFFDE68A),
    cautionContainer = CautionAmberBgDark,
    cautionBorder = Color(0xFFF59E0B),
    alertContent = Color(0xFFFCA5A5),
    alertContainer = AlertRedBgDark,
    alertBorder = Color(0xFFEF4444),
    navyText = TrustBlueDark,
    navyContainer = TrustBlueContainerDark,
    tealText = Color(0xFF5EEAD4),
    tealContainer = Color(0xFF134E4A),
)

val MaterialTheme.paySathiColors: PaySathiSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = if (LocalPaySathiDarkTheme.current) DarkSemanticColors else LightSemanticColors

@Composable
fun PaySaathiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    textScaleMode: TextScaleMode = TextScaleMode.NORMAL,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val typography = buildPaySaathiTypography(textScaleMode)

    CompositionLocalProvider(LocalPaySathiDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}
