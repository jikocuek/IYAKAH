package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HorrorDarkColorScheme = darkColorScheme(
    primary = CryoCyan,
    onPrimary = VoidObsidian,
    primaryContainer = CryoDeep,
    onPrimaryContainer = CryoBright,
    secondary = EmergencyCrimson,
    onSecondary = ClinicalBone,
    secondaryContainer = DriedRust,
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
    extraSmall = CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp),
    small = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
    medium = CutCornerShape(topStart = 9.dp, bottomEnd = 9.dp),
    large = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
    extraLarge = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp),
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
