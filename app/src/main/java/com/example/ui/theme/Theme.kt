package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

private val JcbLightColorScheme = lightColorScheme(
    primary = JcbEmerald,
    onPrimary = JcbWhite,
    primaryContainer = JcbSageSoft,
    onPrimaryContainer = JcbForestDark,
    secondary = JcbGold,
    onSecondary = JcbInkPrimary,
    secondaryContainer = JcbGoldSoft,
    onSecondaryContainer = JcbGoldDark,
    tertiary = JcbLeafBright,
    onTertiary = JcbWhite,
    background = JcbBackground,
    onBackground = JcbInkPrimary,
    surface = JcbWhite,
    onSurface = JcbInkPrimary,
    surfaceVariant = JcbSurfaceVariant,
    onSurfaceVariant = JcbInkSecondary,
    outline = JcbOutline,
    outlineVariant = JcbSageBorder,
    error = JcbError,
    onError = JcbWhite,
    errorContainer = JcbErrorSoft,
    onErrorContainer = JcbError
)

private val JcbDarkColorScheme = darkColorScheme(
    primary = JcbDarkPrimary,
    onPrimary = JcbDarkOnPrimary,
    primaryContainer = JcbDarkPrimaryContainer,
    onPrimaryContainer = JcbDarkOnPrimaryContainer,
    secondary = JcbDarkSecondary,
    onSecondary = JcbDarkOnSecondary,
    secondaryContainer = JcbDarkSecondaryContainer,
    onSecondaryContainer = JcbDarkOnSecondaryContainer,
    tertiary = JcbDarkPrimary,
    onTertiary = JcbDarkOnPrimary,
    background = JcbDarkBackground,
    onBackground = JcbDarkInk,
    surface = JcbDarkSurface,
    onSurface = JcbDarkInk,
    surfaceVariant = JcbDarkSurfaceVariant,
    onSurfaceVariant = JcbDarkInkVariant,
    outline = JcbDarkOutline,
    outlineVariant = JcbDarkOutlineVariant,
    error = JcbDarkError,
    onError = JcbDarkErrorContainer,
    errorContainer = JcbDarkErrorContainer,
    onErrorContainer = JcbDarkOnErrorContainer
)

val JcbShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object JcbThemeTokens {
    val extended: JcbExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalJcbExtendedColors.current
}

@Composable
fun JcbTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) JcbDarkColorScheme else JcbLightColorScheme
    val extendedColors = if (darkTheme) DarkJcbExtendedColors else LightJcbExtendedColors

    CompositionLocalProvider(LocalJcbExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = JcbShapes,
            content = content
        )
    }
}
