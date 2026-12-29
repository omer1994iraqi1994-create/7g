package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val ShabakatiLightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = BrandPrimaryContainer,
    onPrimaryContainer = BrandOnPrimaryContainer,
    secondary = BrandSecondary,
    onSecondary = Color.White,
    secondaryContainer = BrandSecondaryContainer,
    onSecondaryContainer = BrandText,
    tertiary = SignalFair,
    onTertiary = Color.White,
    tertiaryContainer = SignalFairContainer,
    onTertiaryContainer = BrandText,
    background = BrandBackground,
    onBackground = BrandText,
    surface = BrandSurface,
    onSurface = BrandText,
    surfaceVariant = BrandSecondaryContainer,
    onSurfaceVariant = BrandTextMuted,
    outline = BrandOutline,
    outlineVariant = BrandOutlineSubtle,
    error = SignalWeak,
    onError = Color.White,
    errorContainer = SignalWeakContainer,
    onErrorContainer = Color(0xFF6A160E),
)

private val ShabakatiDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkText,
    secondary = Color(0xFF9AC6B9),
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkText,
    tertiary = Color(0xFFF3BA6B),
    onTertiary = Color(0xFF3E2600),
    tertiaryContainer = Color(0xFF4C330D),
    onTertiaryContainer = Color(0xFFFFDFB5),
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF20332E),
    error = Color(0xFFF28B82),
    onError = Color(0xFF4A0D07),
    errorContainer = Color(0xFF5F1F18),
    onErrorContainer = Color(0xFFFDD8D4),
)

val ShabakatiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun ShabakatiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Keep exact brand palette (disable dynamic wallpaper override so #0B6B53 / #EDF3F1 always render faithfully)
    val colorScheme = if (darkTheme) ShabakatiDarkColorScheme else ShabakatiLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ShabakatiTypography,
            shapes = ShabakatiShapes,
            content = content,
        )
    }
}
