package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OyinMakerColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = CobaltOnContainer,
    secondary = EmeraldSecondary,
    onSecondary = SurfaceWhite,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldOnContainer,
    tertiary = AmberTertiary,
    onTertiary = SurfaceWhite,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberOnContainer,
    error = RoseError,
    onError = SurfaceWhite,
    errorContainer = RoseContainer,
    onErrorContainer = RoseOnContainer,
    background = BgLight,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSoft,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = SurfaceWhite,
    surfaceContainerLow = BgLight,
    surfaceContainer = SurfaceSoft,
    surfaceContainerHigh = SurfaceHigh,
    outline = OutlineStrong,
    outlineVariant = OutlineSubtle
)

val OyinMakerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OyinMakerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OyinMakerColorScheme,
        typography = OyinMakerTypography,
        shapes = OyinMakerShapes,
        content = content
    )
}
