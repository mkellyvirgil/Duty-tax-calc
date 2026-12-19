package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBg,
    onBackground = DarkOnBg,
    surface = DarkSurface,
    onSurface = DarkOnBg,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBg,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceHigh,
    surfaceContainerHigh = DarkSurfaceHighest,
    surfaceContainerHighest = DarkOutlineVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBg,
    onBackground = LightOnBg,
    surface = LightSurface,
    onSurface = LightOnBg,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = LightSurfaceHighest,
    surfaceContainerHighest = LightOutlineVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

@Immutable
data class DutyCalcExtras(
    val goodsColor: Color,
    val taxesColor: Color,
    val freightColor: Color,
    val localTransportColor: Color,
    val heroGradient: Brush,
    val isDark: Boolean
)

val LocalDutyCalcExtras = staticCompositionLocalOf {
    DutyCalcExtras(
        goodsColor = DarkPrimary,
        taxesColor = DarkSecondary,
        freightColor = DarkTertiary,
        localTransportColor = Color(0xFFA78BFA),
        heroGradient = Brush.linearGradient(listOf(DarkSurfaceHigh, DarkBg)),
        isDark = true
    )
}

private val DutyCalcShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DutyCalcTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extras = if (isDark) {
        DutyCalcExtras(
            goodsColor = DarkPrimary,
            taxesColor = DarkSecondary,
            freightColor = DarkTertiary,
            localTransportColor = Color(0xFFA78BFA),
            heroGradient = Brush.linearGradient(
                colors = listOf(Color(0xFF0E2B26), Color(0xFF101C26), Color(0xFF0D141C))
            ),
            isDark = true
        )
    } else {
        DutyCalcExtras(
            goodsColor = LightPrimary,
            taxesColor = LightSecondary,
            freightColor = LightTertiary,
            localTransportColor = Color(0xFF7C3AED),
            heroGradient = Brush.linearGradient(
                colors = listOf(Color(0xFF0B3B31), Color(0xFF0F2C38), Color(0xFF11212E))
            ),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalDutyCalcExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DutyCalcTypography,
            shapes = DutyCalcShapes,
            content = content
        )
    }
}
