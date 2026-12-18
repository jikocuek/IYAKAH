package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.HospitalLore
import com.example.ui.components.HazardStripeBar
import com.example.ui.components.HorrorGlassPanel
import com.example.ui.components.tacticalShape
import com.example.ui.theme.BioGreen
import com.example.ui.theme.CryoCyan
import com.example.ui.theme.EtherViolet
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.SalinePale
import com.example.ui.theme.VoidObsidian

@Composable
fun KeypadPuzzleOverlay(
    onBeep: () -> Unit,
    onSubmit: (String) -> Boolean,
    onClose: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var statusError by remember { mutableStateOf(false) }

    OverlayBackdrop(onDismiss = onClose) {
        HorrorGlassPanel(
            shape = tacticalShape(16.dp),
            bracketColor = CryoCyan.copy(alpha = 0.40f),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .testTag("keypad_puzzle_modal"),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OverlayHeader(title = stringResource(R.string.puzzle_keypad_title), onClose = onClose)
                HazardStripeBar(color = CryoCyan.copy(alpha = 0.45f), height = 3.dp)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Left: hint, status badge, LED code display
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(0.95f),
                    ) {
                        Text(
                            text = stringResource(R.string.puzzle_keypad_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            color = if (statusError) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                            border = BorderStroke(
                                1.dp,
                                if (statusError) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                            ),
                            shape = tacticalShape(6.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    if (statusError) R.string.puzzle_keypad_denied else R.string.puzzle_keypad_status_ready,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (statusError) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            color = VoidObsidian,
                            border = BorderStroke(
                                1.5.dp,
                                if (statusError) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                            ),
                            shape = tacticalShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = code.padEnd(4, '_').toCharArray().joinToString("  "),
                                style = MaterialTheme.typography.displayMedium.copy(fontSize = 28.sp, letterSpacing = 4.sp),
                                color = if (statusError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 8.dp),
                            )
                        }
                    }

                    // Right: 3x4 tactile keypad (every key >= 48.dp tall)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1.05f),
                    ) {
                        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
                        for (row in rows) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                for (digit in row) {
                                    KeypadKey(
                                        label = digit,
                                        onClick = {
                                            onBeep()
                                            statusError = false
                                            if (code.length < 4) code += digit
                                        },
                                        modifier = Modifier.weight(1f).testTag("keypad_key_$digit"),
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                onClick = { onBeep(); statusError = false; if (code.isNotEmpty()) code = code.dropLast(1) },
                                shape = tacticalShape(8.dp),
                                color = GlassSlate.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("keypad_backspace"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = stringResource(R.string.cd_keypad_backspace),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            KeypadKey(
                                label = "0",
                                onClick = { onBeep(); statusError = false; if (code.length < 4) code += "0" },
                                modifier = Modifier.weight(1f).testTag("keypad_key_0"),
                            )
                            Surface(
                                onClick = {
                                    if (!onSubmit(code)) {
                                        statusError = true
                                        code = ""
                                    }
                                },
                                shape = tacticalShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("keypad_submit"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = stringResource(R.string.cd_keypad_submit),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadKey(label: String, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClick,
        shape = tacticalShape(8.dp),
        color = GlassSlate.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.82f)),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun GeneratorPuzzleOverlay(
    onBeep: () -> Unit,
    onSubmit: (Set<Int>) -> Boolean,
    onClose: () -> Unit,
) {
    var selected by remember { mutableStateOf(emptySet<Int>()) }
    var errorMsg by remember { mutableStateOf(false) }
    val breakers = HospitalLore.GENERATOR_BREAKERS_KW
    val target = HospitalLore.GENERATOR_TARGET_KW
    val total = selected.sumOf { breakers[it] }
    val exact = total == target

    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
    val fillColor = when {
        exact -> BioGreen
        total > target -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }
    val notchColor = MaterialTheme.colorScheme.onBackground

    OverlayBackdrop(onDismiss = onClose) {
        HorrorGlassPanel(
            shape = tacticalShape(16.dp),
            bracketColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.40f),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .testTag("generator_puzzle_modal"),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OverlayHeader(title = stringResource(R.string.puzzle_gen_title), onClose = onClose)
                HazardStripeBar(
                    color = if (total > target) MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f),
                    height = 3.dp,
                )
                Text(
                    text = stringResource(R.string.puzzle_gen_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Load readout with target notch indicator at 110 / 160 kW
                Surface(
                    color = VoidObsidian,
                    border = BorderStroke(
                        1.dp,
                        when {
                            exact -> BioGreen
                            total > target -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.outline
                        },
                    ),
                    shape = tacticalShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$total / $target kW",
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
                                color = when {
                                    exact -> BioGreen
                                    total > target -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.primary
                                },
                            )
                            Text(
                                text = when {
                                    errorMsg -> stringResource(R.string.puzzle_gen_overload)
                                    exact -> stringResource(R.string.puzzle_gen_balanced)
                                    total > target -> stringResource(R.string.puzzle_gen_overload)
                                    else -> stringResource(R.string.puzzle_gen_target_label)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    exact -> BioGreen
                                    errorMsg || total > target -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                            val barTop = 3.dp.toPx()
                            val barH = size.height - 6.dp.toPx()
                            drawRect(trackColor, topLeft = Offset(0f, barTop), size = Size(size.width, barH))
                            val frac = (total.toFloat() / 160f).coerceIn(0f, 1f)
                            drawRect(fillColor, topLeft = Offset(0f, barTop), size = Size(size.width * frac, barH))
                            val targetX = size.width * (target.toFloat() / 160f)
                            drawLine(
                                color = notchColor,
                                start = Offset(targetX, 0f),
                                end = Offset(targetX, size.height),
                                strokeWidth = 2.dp.toPx(),
                            )
                        }
                    }
                }

                // 5 relay switches
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    breakers.forEachIndexed { idx, kw ->
                        val on = idx in selected
                        Surface(
                            onClick = {
                                onBeep()
                                errorMsg = false
                                selected = if (on) selected - idx else selected + idx
                            },
                            shape = tacticalShape(9.dp),
                            color = if (on) MaterialTheme.colorScheme.primaryContainer else GlassSlate.copy(alpha = 0.76f),
                            border = BorderStroke(1.5.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 68.dp)
                                .testTag("breaker_$idx"),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .background(if (on) BioGreen else MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text("+$kw kW", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = stringResource(if (on) R.string.puzzle_gen_on else R.string.puzzle_gen_off),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { if (!onSubmit(selected)) errorMsg = true },
                    shape = tacticalShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (exact) BioGreen else MaterialTheme.colorScheme.primary,
                        contentColor = VoidObsidian,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("generator_ignite_button"),
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  " + stringResource(R.string.puzzle_gen_ignite), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun LabReagentPuzzleOverlay(
    labNoteFound: Boolean,
    onBeep: () -> Unit,
    onSubmit: (List<String>) -> Boolean,
    onClose: () -> Unit,
) {
    var sequence by remember { mutableStateOf(emptyList<String>()) }
    var errorMsg by remember { mutableStateOf(false) }

    val vials: List<Pair<String, Color>> = listOf(
        "CRYO-4" to CryoCyan,
        "SALINE-B" to SalinePale,
        "ETHER-7" to EtherViolet,
        "NEUTRAL-9" to BioGreen,
    )

    OverlayBackdrop(onDismiss = onClose) {
        HorrorGlassPanel(
            shape = tacticalShape(16.dp),
            bracketColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.44f),
            accentRailColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.78f),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 700.dp)
                .testTag("lab_puzzle_modal"),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OverlayHeader(title = stringResource(R.string.puzzle_lab_title), onClose = onClose)
                HazardStripeBar(color = CryoCyan.copy(alpha = 0.48f), height = 3.dp)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Left: hint, lab note, 3 loaded chamber slots
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1.05f),
                    ) {
                        Text(
                            text = stringResource(R.string.puzzle_lab_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            color = if (labNoteFound) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (labNoteFound) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                            ),
                            shape = tacticalShape(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(if (labNoteFound) R.string.puzzle_lab_note_found else R.string.puzzle_lab_note_missing),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (labNoteFound) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(9.dp),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            for (i in 0 until 3) {
                                val loaded = sequence.getOrNull(i)
                                val tint = vials.firstOrNull { it.first == loaded }?.second ?: MaterialTheme.colorScheme.outline
                                Surface(
                                    color = VoidObsidian,
                                    border = BorderStroke(1.5.dp, tint),
                                    shape = tacticalShape(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.puzzle_lab_slot_format, i + 1),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = loaded ?: stringResource(R.string.puzzle_lab_slot_empty),
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                            color = if (loaded != null) tint else MaterialTheme.colorScheme.outlineVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        if (errorMsg) {
                            Text(
                                text = stringResource(R.string.puzzle_lab_error),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    // Right: 2x2 vial grid + flush/synthesize buttons
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(0.95f),
                    ) {
                        val vialRows = vials.chunked(2)
                        for (pair in vialRows) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                for ((name, tint) in pair) {
                                    val used = name in sequence
                                    Surface(
                                        onClick = {
                                            onBeep()
                                            errorMsg = false
                                            if (sequence.size < 3 && !used) sequence = sequence + name
                                        },
                                        shape = tacticalShape(9.dp),
                                        color = tint.copy(alpha = if (used) 0.30f else 0.14f),
                                        border = BorderStroke(if (used) 1.8.dp else 1.dp, tint),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp)
                                            .testTag("vial_$name"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        ) {
                                            Icon(Icons.Default.Science, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.size(6.dp))
                                            Text(name, style = MaterialTheme.typography.labelMedium, color = tint, textAlign = TextAlign.Center)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onBeep(); sequence = emptyList(); errorMsg = false },
                                shape = tacticalShape(9.dp),
                                modifier = Modifier
                                    .weight(0.4f)
                                    .heightIn(min = 48.dp)
                                    .testTag("lab_flush_button"),
                            ) {
                                Text(stringResource(R.string.puzzle_lab_clear), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    if (!onSubmit(sequence)) {
                                        errorMsg = true
                                        sequence = emptyList()
                                    }
                                },
                                enabled = sequence.size == 3,
                                shape = tacticalShape(9.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = VoidObsidian),
                                modifier = Modifier
                                    .weight(0.6f)
                                    .heightIn(min = 48.dp)
                                    .testTag("lab_synthesize_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.puzzle_lab_synthesize),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
