package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NusaTaksiColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldBright,
    secondary = AmberBeacon,
    onSecondary = AsphaltVoid,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberGlow,
    tertiary = CyanNav,
    onTertiary = AsphaltVoid,
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = CyanBright,
    background = AsphaltVoid,
    onBackground = TextPrimary,
    surface = AsphaltSurface,
    onSurface = TextPrimary,
    surfaceVariant = AsphaltElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = AsphaltCard,
    outline = AsphaltBorder,
    error = CoralAlert,
    onError = TextPrimary,
    errorContainer = CoralContainer,
    onErrorContainer = TextPrimary
)

val NusaTaksiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun NusaTaksiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NusaTaksiColorScheme,
        typography = NusaTaksiTypography,
        shapes = NusaTaksiShapes,
        content = content
    )
}
