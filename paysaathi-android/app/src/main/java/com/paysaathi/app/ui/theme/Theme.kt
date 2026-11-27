package com.paysaathi.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.paysaathi.app.domain.model.TextScaleMode

private val LightColors = lightColorScheme(
    primary = TrustBlue,
    onPrimary = Color.White,
    primaryContainer = TrustBlueContainer,
    onPrimaryContainer = TrustBlue,
    secondary = SafeEmerald,
    onSecondary = Color.White,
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
    onPrimary = Color(0xFF0F172A),
    primaryContainer = TrustBlueContainerDark,
    onPrimaryContainer = TrustBlueDark,
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042F2E),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A),
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = CardDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = MutedTextDark,
    outline = OutlineDark,
)

@Composable
fun PaySaathiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    textScaleMode: TextScaleMode = TextScaleMode.NORMAL,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val typography = buildPaySaathiTypography(textScaleMode)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        content = content,
    )
}
