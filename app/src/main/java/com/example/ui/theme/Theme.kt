package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class MayaThemeMode(val label: String, val subtitle: String) {
    PEARL_WHITE("Pearl White", "Default • Soft 3D Glassmorphism"),
    MIDNIGHT_BLUE("Midnight Blue", "Previous Maya Neon Dark Design")
}

data class MayaExtendedColors(
    val isLight: Boolean = true,
    val backgroundTop: Color = SoftWhite,
    val backgroundMid: Color = PearlWhiteBg,
    val backgroundBottom: Color = LightSilver,
    val glassFill: Color = PearlGlassFill,
    val glassSoft: Color = PearlGlassSoft,
    val glassBorder: Color = PearlCardBorder,
    val innerHighlight: Color = Color.White,
    val shadowAmbient: Color = Color(0x222563EB),
    val shadowSpot: Color = Color(0x28172033),
    val cyanGlow: Color = CyanBlue,
    val electricBlue: Color = SkyBlue,
    val cobaltAccent: Color = DeepBlue,
    val weatherAccent: Color = SkyBlue,
    val dateAccent: Color = CyanBlue,
    val moodAccent: Color = SoftPink,
    val warmWarning: Color = WarmOrange,
    val mintSuccess: Color = FreshGreen,
    val purpleAccent: Color = SoftPurple,
    val textPrimary: Color = InkPrimary,
    val textSecondary: Color = SlateSecondary,
    val textMuted: Color = CoolMuted,
    val onAccent: Color = SoftWhite,
    val userBubbleText: Color = SoftWhite,
    val dockFillTop: Color = Color(0xFAFFFFFF),
    val dockFillBottom: Color = Color(0xF0EDF2FA),
    val inputBarTop: Color = Color(0xFAFFFFFF),
    val inputBarBottom: Color = Color(0xF2EFF4FB),
    val drawerTop: Color = SoftWhite,
    val drawerMid: Color = PearlWhiteBg,
    val drawerBottom: Color = LightSilver,
    val drawerCardFill: Color = Color(0xFFEDF1F8),
    val subtleSurface: Color = Color(0xFFEFF3FA),
    val terminalBg: Color = Color(0xFF0F172A),
    val terminalText: Color = Color(0xFFE2E8F0),
    val scrimColor: Color = Color(0x4D172033)
)

val LocalMayaColors = staticCompositionLocalOf { MayaExtendedColors() }

private val PearlWhiteColorScheme = lightColorScheme(
    primary = CyanBlue,
    onPrimary = SoftWhite,
    primaryContainer = Color(0xFFDDF4FF),
    onPrimaryContainer = DeepBlue,
    secondary = SkyBlue,
    onSecondary = SoftWhite,
    secondaryContainer = LightSilver,
    onSecondaryContainer = InkPrimary,
    tertiary = FreshGreen,
    onTertiary = SoftWhite,
    background = PearlWhiteBg,
    onBackground = InkPrimary,
    surface = SoftWhite,
    onSurface = InkPrimary,
    surfaceVariant = LightSilver,
    onSurfaceVariant = SlateSecondary,
    outline = PearlCardBorder,
    outlineVariant = Color(0xFFE4E9F2),
    error = RoseError,
    onError = SoftWhite
)

private val MidnightBlueColorScheme = darkColorScheme(
    primary = CyanGlow,
    onPrimary = DeepNavyBg,
    primaryContainer = RoyalBlue,
    onPrimaryContainer = IceWhite,
    secondary = ElectricBlue,
    onSecondary = DeepNavyBg,
    secondaryContainer = NavySurfaceElevated,
    onSecondaryContainer = SlateLight,
    tertiary = FreshGreen,
    onTertiary = DeepNavyBg,
    background = DeepNavyBg,
    onBackground = IceWhite,
    surface = NavySurface,
    onSurface = IceWhite,
    surfaceVariant = NavySurfaceElevated,
    onSurfaceVariant = SlateLight,
    outline = NavyGlassBorder,
    outlineVariant = Color(0x33408CFF),
    error = RoseError,
    onError = DeepNavyBg
)

private val PearlWhiteExtended = MayaExtendedColors()

private val MidnightBlueExtended = MayaExtendedColors(
    isLight = false,
    backgroundTop = DeepNavyGradientTop,
    backgroundMid = DeepNavyGradientMid,
    backgroundBottom = DeepNavyGradientBottom,
    glassFill = NavyGlassFill,
    glassSoft = NavyGlassSoft,
    glassBorder = NavyGlassBorder,
    innerHighlight = Color(0x33FFFFFF),
    shadowAmbient = Color(0x3300E5FF),
    shadowSpot = Color(0x5500081A),
    cyanGlow = CyanGlow,
    electricBlue = ElectricBlue,
    cobaltAccent = CobaltBlue,
    weatherAccent = ElectricBlue,
    dateAccent = CyanGlow,
    moodAccent = SoftPink,
    warmWarning = WarmOrange,
    mintSuccess = FreshGreen,
    purpleAccent = SoftPurple,
    textPrimary = IceWhite,
    textSecondary = SlateLight,
    textMuted = SlateMuted,
    onAccent = Color(0xFF021027),
    userBubbleText = IceWhite,
    dockFillTop = Color(0xE60D2150),
    dockFillBottom = Color(0xF2071333),
    inputBarTop = Color(0xD90E2352),
    inputBarBottom = Color(0xE6081538),
    drawerTop = Color(0xFF071330),
    drawerMid = Color(0xFF040B1F),
    drawerBottom = Color(0xFF020715),
    drawerCardFill = Color(0x9912295C),
    subtleSurface = Color(0xFF050F2B),
    terminalBg = Color(0xFF020714),
    terminalText = Color(0xFFD9E8FF),
    scrimColor = Color(0xAA010510)
)

val MayaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MayaTheme(
    themeMode: MayaThemeMode = MayaThemeMode.PEARL_WHITE,
    highContrastGlow: Boolean = false,
    content: @Composable () -> Unit
) {
    val targetScheme = when (themeMode) {
        MayaThemeMode.PEARL_WHITE -> PearlWhiteColorScheme
        MayaThemeMode.MIDNIGHT_BLUE -> MidnightBlueColorScheme
    }

    val rawExtended = when (themeMode) {
        MayaThemeMode.PEARL_WHITE -> PearlWhiteExtended
        MayaThemeMode.MIDNIGHT_BLUE -> MidnightBlueExtended
    }.let { base ->
        if (highContrastGlow) {
            base.copy(
                glassBorder = base.cyanGlow.copy(alpha = if (base.isLight) 0.85f else 0.72f),
                textSecondary = if (base.isLight) InkPrimary.copy(alpha = 0.86f) else IceWhite.copy(alpha = 0.92f)
            )
        } else {
            base
        }
    }

    // Smooth non-janky transitions across theme switches
    val animSpec = tween<Color>(durationMillis = 280)
    val bgTop by animateColorAsState(rawExtended.backgroundTop, animSpec, label = "bg_top")
    val bgMid by animateColorAsState(rawExtended.backgroundMid, animSpec, label = "bg_mid")
    val bgBottom by animateColorAsState(rawExtended.backgroundBottom, animSpec, label = "bg_bottom")
    val gFill by animateColorAsState(rawExtended.glassFill, animSpec, label = "glass_fill")
    val gSoft by animateColorAsState(rawExtended.glassSoft, animSpec, label = "glass_soft")
    val gBorder by animateColorAsState(rawExtended.glassBorder, animSpec, label = "glass_border")
    val tPrimary by animateColorAsState(rawExtended.textPrimary, animSpec, label = "text_primary")
    val tSecondary by animateColorAsState(rawExtended.textSecondary, animSpec, label = "text_secondary")

    val extendedColors = rawExtended.copy(
        backgroundTop = bgTop,
        backgroundMid = bgMid,
        backgroundBottom = bgBottom,
        glassFill = gFill,
        glassSoft = gSoft,
        glassBorder = gBorder,
        textPrimary = tPrimary,
        textSecondary = tSecondary
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = rawExtended.isLight
                controller.isAppearanceLightNavigationBars = rawExtended.isLight
            }
        }
    }

    CompositionLocalProvider(LocalMayaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = targetScheme,
            typography = MayaTypography,
            shapes = MayaShapes,
            content = content
        )
    }
}
