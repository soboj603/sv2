package com.example.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

enum class MayaThemeMode(val label: String) {
    DEEP_NAVY("Maya Deep Navy"),
    OLED_ABYSS("OLED Abyss"),
    ARCTIC_CYAN("Arctic Cyber"),
    DYNAMIC_DARK("System Dynamic Dark")
}

data class MayaExtendedColors(
    val backgroundTop: Color = DeepNavyGradientTop,
    val backgroundMid: Color = DeepNavyGradientMid,
    val backgroundBottom: Color = DeepNavyGradientBottom,
    val glassFill: Color = NavyGlassFill,
    val glassSoft: Color = NavyGlassSoft,
    val glassBorder: Color = NavyGlassBorder,
    val cyanGlow: Color = CyanGlow,
    val electricBlue: Color = ElectricBlue,
    val cobaltAccent: Color = CobaltBlue,
    val mintSuccess: Color = MintGlow,
    val warmWarning: Color = WarmAmber,
    val textPrimary: Color = IceWhite,
    val textSecondary: Color = SlateLight,
    val textMuted: Color = SlateMuted
)

val LocalMayaColors = staticCompositionLocalOf { MayaExtendedColors() }

private val DeepNavyColorScheme = darkColorScheme(
    primary = CyanGlow,
    onPrimary = DeepNavyBg,
    primaryContainer = RoyalBlue,
    onPrimaryContainer = IceWhite,
    secondary = ElectricBlue,
    onSecondary = DeepNavyBg,
    secondaryContainer = NavySurfaceElevated,
    onSecondaryContainer = SlateLight,
    tertiary = MintGlow,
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

private val AbyssColorScheme = DeepNavyColorScheme.copy(
    background = AbyssBg,
    surface = AbyssSurface,
    surfaceVariant = AbyssSurfaceElevated
)

private val ArcticColorScheme = DeepNavyColorScheme.copy(
    primary = ArcticCyan,
    secondary = ArcticBlue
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
    themeMode: MayaThemeMode = MayaThemeMode.DEEP_NAVY,
    highContrastGlow: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when (themeMode) {
        MayaThemeMode.DEEP_NAVY -> DeepNavyColorScheme
        MayaThemeMode.OLED_ABYSS -> AbyssColorScheme
        MayaThemeMode.ARCTIC_CYAN -> ArcticColorScheme
        MayaThemeMode.DYNAMIC_DARK -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicDarkColorScheme(context).copy(
                    background = DeepNavyBg,
                    surface = NavySurface
                )
            } else {
                DeepNavyColorScheme
            }
        }
    }

    val extendedColors = when (themeMode) {
        MayaThemeMode.DEEP_NAVY -> MayaExtendedColors()
        MayaThemeMode.OLED_ABYSS -> MayaExtendedColors(
            backgroundTop = AbyssBg,
            backgroundMid = Color(0xFF040B1C),
            backgroundBottom = Color(0xFF000208),
            glassFill = Color(0xCC060F26)
        )
        MayaThemeMode.ARCTIC_CYAN -> MayaExtendedColors(
            cyanGlow = ArcticCyan,
            electricBlue = ArcticBlue
        )
        MayaThemeMode.DYNAMIC_DARK -> MayaExtendedColors(
            cyanGlow = colorScheme.primary,
            electricBlue = colorScheme.secondary
        )
    }.let { base ->
        if (highContrastGlow) {
            base.copy(
                glassBorder = base.cyanGlow.copy(alpha = 0.72f),
                textSecondary = IceWhite.copy(alpha = 0.92f)
            )
        } else {
            base
        }
    }

    CompositionLocalProvider(LocalMayaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MayaTypography,
            shapes = MayaShapes,
            content = content
        )
    }
}
