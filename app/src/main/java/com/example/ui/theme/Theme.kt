package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

data class BhavishyaExtendedColors(
    val glassFill: Color,
    val glassBorder: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val cyanGlow: Color,
    val violetGlow: Color,
    val tealGlow: Color,
    val codeSurface: Color,
    val isDark: Boolean,
)

val LocalBhavishyaColors = staticCompositionLocalOf {
    BhavishyaExtendedColors(
        glassFill = GlassFillDark,
        glassBorder = GlassBorderDark,
        success = EmeraldSafe,
        warning = SolarAmber,
        danger = RoseAlert,
        cyanGlow = ElectricCyan,
        violetGlow = CosmicViolet,
        tealGlow = AuroraTeal,
        codeSurface = ObsidianVoid,
        isDark = true,
    )
}

private val BhavishyaDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = CosmicViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3B1E78),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = AuroraTeal,
    onTertiary = ObsidianVoid,
    tertiaryContainer = Color(0xFF115E59),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = ObsidianVoid,
    onBackground = TextPrimaryDark,
    surface = ObsidianDeep,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianDeep,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianCard,
    surfaceContainerHighest = ObsidianElevated,
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = RoseAlert,
    onError = Color.White,
    errorContainer = Color(0xFF4C0519),
    onErrorContainer = Color(0xFFFFE4E6),
)

private val BhavishyaLightColorScheme = lightColorScheme(
    primary = ElectricCyanDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = CosmicVioletDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF3B0764),
    tertiary = AuroraTealDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF134E4A),
    background = PearlBackground,
    onBackground = TextPrimaryLight,
    surface = PearlSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = PearlCard,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = PearlSurface,
    surfaceContainerLow = PearlBackground,
    surfaceContainer = PearlCard,
    surfaceContainerHigh = PearlElevated,
    surfaceContainerHighest = Color(0xFFD5DEF5),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
)

val BhavishyaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun BhavishyaAITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) BhavishyaDarkColorScheme else BhavishyaLightColorScheme
    val extendedColors = if (darkTheme) {
        BhavishyaExtendedColors(
            glassFill = GlassFillDark,
            glassBorder = GlassBorderDark,
            success = EmeraldSafe,
            warning = SolarAmber,
            danger = RoseAlert,
            cyanGlow = ElectricCyan,
            violetGlow = CosmicViolet,
            tealGlow = AuroraTeal,
            codeSurface = Color(0xFF0A0F1E),
            isDark = true,
        )
    } else {
        BhavishyaExtendedColors(
            glassFill = GlassFillLight,
            glassBorder = GlassBorderLight,
            success = Color(0xFF059669),
            warning = Color(0xFFD97706),
            danger = Color(0xFFE11D48),
            cyanGlow = ElectricCyanDark,
            violetGlow = CosmicVioletDeep,
            tealGlow = AuroraTealDark,
            codeSurface = Color(0xFF0F172A),
            isDark = false,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalBhavishyaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BhavishyaTypography,
            shapes = BhavishyaShapes,
            content = content,
        )
    }
}
