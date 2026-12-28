package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Identité visuelle officielle JCB — Jeunesse Consciente de Bondoukou
val JcbEmerald = Color(0xFF0D5736)        // Vert institutionnel (identique au logo)
val JcbForestDark = Color(0xFF073A23)     // Vert foncé profond (bannières hero fixes)
val JcbLeafBright = Color(0xFF1B8A56)     // Vert vif d'action
val JcbSageSoft = Color(0xFFEAF3EE)       // Fond vert sauge léger (light)
val JcbSageBorder = Color(0xFFC8E0D2)     // Bordure douce verte (light)
val JcbGold = Color(0xFFD9A419)           // Or institutionnel (soleil & maturité)
val JcbGoldSoft = Color(0xFFFFF6DB)       // Fond doré léger (light)
val JcbGoldDark = Color(0xFF7A5804)       // Texte doré contrasté (light)

val JcbWhite = Color(0xFFFFFFFF)
val JcbBackground = Color(0xFFF6F9F7)
val JcbSurfaceVariant = Color(0xFFEDF3EF)
val JcbInkPrimary = Color(0xFF10241A)
val JcbInkSecondary = Color(0xFF3E5649)
val JcbInkMuted = Color(0xFF5F7569)
val JcbOutline = Color(0xFFCBD8D1)

val JcbError = Color(0xFFB3261E)
val JcbErrorSoft = Color(0xFFFDECEA)
val JcbWarning = Color(0xFF9A4406)
val JcbWarningSoft = Color(0xFFFEF3C7)

// Dark theme tokens — haut contraste garanti en mode nuit
val JcbDarkBackground = Color(0xFF07130D)
val JcbDarkSurface = Color(0xFF0F2118)
val JcbDarkSurfaceVariant = Color(0xFF193225)
val JcbDarkPrimary = Color(0xFF5DD89E)
val JcbDarkOnPrimary = Color(0xFF042616)
val JcbDarkPrimaryContainer = Color(0xFF173D2A)
val JcbDarkOnPrimaryContainer = Color(0xFFC9F2DC)
val JcbDarkSecondary = Color(0xFFF5C443)
val JcbDarkOnSecondary = Color(0xFF1E1602)
val JcbDarkSecondaryContainer = Color(0xFF423206)
val JcbDarkOnSecondaryContainer = Color(0xFFFFE8A3)
val JcbDarkInk = Color(0xFFEDF6F1)
val JcbDarkInkVariant = Color(0xFFB8D1C3)
val JcbDarkOutline = Color(0xFF315441)
val JcbDarkOutlineVariant = Color(0xFF234131)
val JcbDarkError = Color(0xFFFFB4AB)
val JcbDarkErrorContainer = Color(0xFF5E1B16)
val JcbDarkOnErrorContainer = Color(0xFFFFDAD6)

@Immutable
data class JcbExtendedColors(
    val warningContainer: Color,
    val onWarningContainer: Color,
    val neutralContainer: Color,
    val onNeutralContainer: Color,
    val headingColor: Color,
    val accentIcon: Color,
    val headerSurface: Color,
    val onHeaderSurface: Color,
    val liveDot: Color,
    val chartTrack: Color
)

val LightJcbExtendedColors = JcbExtendedColors(
    warningContainer = JcbWarningSoft,
    onWarningContainer = JcbWarning,
    neutralContainer = Color(0xFFE7EEEC),
    onNeutralContainer = JcbInkPrimary,
    headingColor = JcbForestDark,
    accentIcon = JcbEmerald,
    headerSurface = JcbForestDark,
    onHeaderSurface = Color.White,
    liveDot = Color(0xFF19B86B),
    chartTrack = Color(0xFFDCE7E0)
)

val DarkJcbExtendedColors = JcbExtendedColors(
    warningContainer = Color(0xFF4A2E07),
    onWarningContainer = Color(0xFFFFDCA3),
    neutralContainer = Color(0xFF22362C),
    onNeutralContainer = JcbDarkInk,
    headingColor = JcbDarkInk,
    accentIcon = JcbDarkPrimary,
    headerSurface = Color(0xFF061A10),
    onHeaderSurface = Color(0xFFF3FAF6),
    liveDot = Color(0xFF4DF2A2),
    chartTrack = Color(0xFF1E3A2C)
)

val LocalJcbExtendedColors = staticCompositionLocalOf { LightJcbExtendedColors }
