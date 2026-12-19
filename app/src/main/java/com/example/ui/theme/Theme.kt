package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HorrorDarkColorScheme = darkColorScheme(
    primary = ClinicalBone,
    onPrimary = VoidObsidian,
    primaryContainer = DriedRust,
    onPrimaryContainer = ClinicalBone,
    secondary = EmergencyCrimson,
    onSecondary = ClinicalBone,
    secondaryContainer = DeepCrimsonVeil,
    onSecondaryContainer = ClinicalBone,
    tertiary = TungstenAmber,
    onTertiary = VoidObsidian,
    tertiaryContainer = DarkAmber,
    onTertiaryContainer = WarmFilament,
    background = VoidObsidian,
    onBackground = ClinicalBone,
    surface = MoldedSlate,
    onSurface = ClinicalBone,
    surfaceVariant = DampPlaster,
    onSurfaceVariant = MutedAsh,
    surfaceContainerLowest = VoidObsidian,
    surfaceContainerLow = MoldedSlate,
    surfaceContainer = DampPlaster,
    surfaceContainerHigh = CorrodedPanel,
    surfaceContainerHighest = OxidizedIron,
    outline = OxidizedIron,
    outlineVariant = TacticalLine,
    error = BrightBlood,
    onError = VoidObsidian,
    errorContainer = DeepCrimsonVeil,
    onErrorContainer = BrightBlood,
)

private val HorrorShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

@Composable
fun HorrorEscapeTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = HorrorDarkColorScheme,
        typography = HorrorTypography,
        shapes = HorrorShapes,
        content = content,
    )
}
