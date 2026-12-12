package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AzureMintColorScheme = lightColorScheme(
    primary = AzurePrimary,
    onPrimary = PureWhite,
    primaryContainer = AzureFrost,
    onPrimaryContainer = AzureDeep,
    secondary = AzureVibrant,
    onSecondary = PureWhite,
    secondaryContainer = AzureIce,
    onSecondaryContainer = InkNavy,
    tertiary = CyanGlow,
    onTertiary = AzureDeep,
    tertiaryContainer = AzureIce,
    onTertiaryContainer = AzureDeep,
    background = AzureMist,
    onBackground = InkNavy,
    surface = PureWhite,
    onSurface = InkNavy,
    surfaceVariant = AzureIce,
    onSurfaceVariant = SlateMuted,
    outline = OutlineMist,
    outlineVariant = AzureFrost,
    error = CoralDanger,
    onError = PureWhite,
    errorContainer = CoralSoftBg,
    onErrorContainer = CoralDanger
)

val AzureMintShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AzureMintTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AzureMintColorScheme,
        typography = Typography,
        shapes = AzureMintShapes,
        content = content
    )
}
