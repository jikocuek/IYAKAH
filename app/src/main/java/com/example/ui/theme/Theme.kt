package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HorrorDarkColorScheme = darkColorScheme(
    primary = TungstenAmber,
    onPrimary = VoidObsidian,
    primaryContainer = DarkAmber,
    onPrimaryContainer = WarmFilament,
    secondary = EmergencyCrimson,
    onSecondary = ClinicalBone,
    secondaryContainer = DriedRust,
    onSecondaryContainer = ClinicalBone,
    tertiary = MorgueTeal,
    onTertiary = VoidObsidian,
    tertiaryContainer = DeepTealContainer,
    onTertiaryContainer = FluorescentMint,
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
    outlineVariant = DimSteel,
    error = BrightBlood,
    onError = VoidObsidian,
    errorContainer = DeepCrimsonVeil,
    onErrorContainer = BrightBlood,
)

private val HorrorShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp),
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
