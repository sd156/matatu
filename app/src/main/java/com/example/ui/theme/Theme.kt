package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MatatuColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = OnBrass,
    primaryContainer = BrassGoldDim,
    onPrimaryContainer = IvoryCream,
    secondary = JadeWin,
    onSecondary = FeltDeep,
    secondaryContainer = JadeContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = IvoryWarm,
    onTertiary = CharcoalSuit,
    background = FeltDeep,
    onBackground = TextPrimary,
    surface = FeltPrimary,
    onSurface = TextPrimary,
    surfaceVariant = FeltSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = FeltDeep,
    surfaceContainerLow = FeltPrimary,
    surfaceContainer = FeltSurface,
    surfaceContainerHigh = FeltSurfaceHigh,
    surfaceContainerHighest = FeltBorder,
    outline = FeltBorder,
    outlineVariant = BrassGoldDim,
    error = CrimsonAlert,
    onError = IvoryCream,
    errorContainer = CrimsonContainer,
    onErrorContainer = IvoryCream
)

val MatatuShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MatatuTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MatatuColorScheme,
        typography = MatatuTypography,
        shapes = MatatuShapes,
        content = content
    )
}
