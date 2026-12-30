package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestTeal,
    onPrimary = Color.White,
    primaryContainer = MintSoft,
    onPrimaryContainer = ForestTealDark,
    secondary = ForestPine,
    onSecondary = Color.White,
    secondaryContainer = SageSurface,
    onSecondaryContainer = ForestTealDark,
    tertiary = HolidayAmber,
    onTertiary = Color.White,
    tertiaryContainer = HolidayCream,
    onTertiaryContainer = HolidayOnCream,
    background = PorcelainBg,
    onBackground = InkPrimary,
    surface = SurfaceCard,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    outline = HairlineOutline,
    outlineVariant = HairlineVariant,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainer,
    onErrorContainer = Color(0xFF55110C),
)

private val DarkColorScheme = darkColorScheme(
    primary = MintBright,
    onPrimary = Color(0xFF042722),
    primaryContainer = Color(0xFF14423E),
    onPrimaryContainer = MintSoft,
    secondary = Color(0xFF86C5BC),
    onSecondary = Color(0xFF082927),
    secondaryContainer = Color(0xFF1A3432),
    onSecondaryContainer = Color(0xFFD5ECE6),
    tertiary = HolidayAmberBright,
    onTertiary = Color(0xFF3E2200),
    tertiaryContainer = Color(0xFF4B2F04),
    onTertiaryContainer = HolidayCream,
    background = NightBg,
    onBackground = NightInk,
    surface = NightCard,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = NightInkMuted,
    outline = NightOutline,
    outlineVariant = Color(0xFF1F3030),
    error = ErrorDark,
    onError = Color(0xFF430C0A),
    errorContainer = ErrorDarkContainer,
    onErrorContainer = ErrorContainer,
)

val ShiftLedgerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ShiftLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ShiftLedgerTypography,
        shapes = ShiftLedgerShapes,
        content = content,
    )
}
