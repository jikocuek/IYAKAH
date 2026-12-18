package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.game.model.HudSnapshot
import com.example.ui.components.HazardStripeBar
import com.example.ui.components.HorrorGlassPanel
import com.example.ui.components.tacticalShape
import com.example.ui.theme.BioGreen
import com.example.ui.theme.CryoCyan
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.VoidObsidian

@Composable
fun PauseMenuOverlay(
    hud: HudSnapshot,
    hasCheckpoint: Boolean,
    onResume: () -> Unit,
    onSave: () -> Unit,
    onLoadCheckpoint: () -> Unit,
    onSettings: () -> Unit,
    onControls: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit,
) {
    OverlayBackdrop(onDismiss = onResume) {
        HorrorGlassPanel(
            shape = tacticalShape(16.dp),
            bracketColor = CryoCyan.copy(alpha = 0.40f),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .testTag("pause_modal"),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                // Left column: title, active mission summary, compact vitals, developer signature
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(0.95f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(22.dp)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Text(
                            text = stringResource(R.string.pause_title),
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    HazardStripeBar(color = CryoCyan.copy(alpha = 0.48f), height = 3.dp)

                    Surface(
                        shape = tacticalShape(10.dp),
                        color = GlassSlate.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${stringResource(R.string.pause_status_label)} • ${stringResource(R.string.hud_mission_format, hud.missionIndex)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = hud.missionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = hud.missionDirective,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = hud.areaName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    ) {
                        PauseStatCell(stringResource(R.string.stat_time), formatRunTime(hud.elapsedSeconds))
                        PauseStatCell(
                            label = stringResource(R.string.stat_health),
                            value = "${hud.health.toInt()}%",
                            highlight = if (hud.health < 50f) MaterialTheme.colorScheme.secondary else BioGreen,
                        )
                        PauseStatCell(
                            label = stringResource(R.string.stat_battery),
                            value = if (hud.hasFlashlight) "${hud.battery.toInt()}%" else "—",
                        )
                    }

                    Text(
                        text = "${stringResource(R.string.developer_credit_inline)} • ${stringResource(R.string.game_version)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }

                // Right column: symmetrical action buttons (all >= 48.dp tall)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1.1f),
                ) {
                    PauseActionButton(
                        label = stringResource(R.string.pause_resume),
                        icon = Icons.Default.PlayArrow,
                        primary = true,
                        onClick = onResume,
                        testTag = "pause_resume_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (hasCheckpoint) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PauseActionButton(
                                label = stringResource(R.string.pause_save),
                                icon = Icons.Default.Save,
                                onClick = onSave,
                                testTag = "pause_save_button",
                                modifier = Modifier.weight(1f),
                            )
                            PauseActionButton(
                                label = stringResource(R.string.pause_load_checkpoint),
                                icon = Icons.Default.Restore,
                                onClick = onLoadCheckpoint,
                                testTag = "pause_load_checkpoint_button",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        PauseActionButton(
                            label = stringResource(R.string.pause_save),
                            icon = Icons.Default.Save,
                            onClick = onSave,
                            testTag = "pause_save_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PauseActionButton(
                            label = stringResource(R.string.menu_settings),
                            icon = Icons.Default.Settings,
                            onClick = onSettings,
                            testTag = "pause_settings_button",
                            modifier = Modifier.weight(1f),
                        )
                        PauseActionButton(
                            label = stringResource(R.string.pause_controls),
                            icon = Icons.Default.SportsEsports,
                            onClick = onControls,
                            testTag = "pause_controls_button",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PauseActionButton(
                            label = stringResource(R.string.pause_restart),
                            icon = Icons.Default.Refresh,
                            onClick = onRestart,
                            testTag = "pause_restart_button",
                            modifier = Modifier.weight(1f),
                        )
                        PauseActionButton(
                            label = stringResource(R.string.pause_main_menu),
                            icon = Icons.Default.Home,
                            onClick = onMainMenu,
                            testTag = "pause_main_menu_button",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseStatCell(
    label: String,
    value: String,
    highlight: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = highlight)
    }
}

@Composable
private fun PauseActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
) {
    Surface(
        onClick = onClick,
        shape = tacticalShape(9.dp),
        color = if (primary) MaterialTheme.colorScheme.primaryContainer else GlassSlate.copy(alpha = 0.76f),
        border = BorderStroke(1.1.dp, if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.78f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SettingsOverlay(
    settings: GameSettings,
    onUpdate: ((GameSettings) -> GameSettings) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
) {
    OverlayBackdrop(onDismiss = onClose) {
        HorrorGlassPanel(
            shape = tacticalShape(16.dp),
            bracketColor = CryoCyan.copy(alpha = 0.40f),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp)
                .fillMaxHeight(0.94f)
                .testTag("settings_modal"),
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                OverlayHeader(title = stringResource(R.string.settings_title), onClose = onClose)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    // Left column: Graphics & camera
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_section_display),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.settings_graphics),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            val opts = listOf(
                                GraphicsQuality.LOW to R.string.settings_quality_low,
                                GraphicsQuality.MEDIUM to R.string.settings_quality_med,
                                GraphicsQuality.HIGH to R.string.settings_quality_high,
                            )
                            for ((q, res) in opts) {
                                val active = settings.graphicsQuality == q
                                Surface(
                                    onClick = { onUpdate { it.copy(graphicsQuality = q) } },
                                    shape = tacticalShape(8.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else GlassSlate.copy(alpha = 0.74f),
                                    border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.78f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("quality_${q.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = stringResource(res),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        SettingsSlider(
                            label = stringResource(R.string.settings_brightness),
                            value = settings.brightness,
                            range = 0.65f..1.65f,
                            valueText = "${(settings.brightness * 100).toInt()}%",
                        ) { v -> onUpdate { it.copy(brightness = v) } }

                        SettingsSlider(
                            label = stringResource(R.string.settings_sensitivity),
                            value = settings.lookSensitivity,
                            range = 0.4f..2.2f,
                            valueText = "${(settings.lookSensitivity * 100).toInt()}%",
                        ) { v -> onUpdate { it.copy(lookSensitivity = v) } }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    )

                    // Right column: Audio & assistive toggles
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_section_audio),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        SettingsSlider(
                            label = stringResource(R.string.settings_master_vol),
                            value = settings.masterVolume,
                            range = 0f..1f,
                            valueText = "${(settings.masterVolume * 100).toInt()}%",
                        ) { v -> onUpdate { it.copy(masterVolume = v) } }
                        SettingsSlider(
                            label = stringResource(R.string.settings_music_vol),
                            value = settings.musicVolume,
                            range = 0f..1f,
                            valueText = "${(settings.musicVolume * 100).toInt()}%",
                        ) { v -> onUpdate { it.copy(musicVolume = v) } }
                        SettingsSlider(
                            label = stringResource(R.string.settings_sfx_vol),
                            value = settings.sfxVolume,
                            range = 0f..1f,
                            valueText = "${(settings.sfxVolume * 100).toInt()}%",
                        ) { v -> onUpdate { it.copy(sfxVolume = v) } }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        SettingsToggle(stringResource(R.string.settings_subtitles), settings.subtitlesEnabled) { v ->
                            onUpdate { it.copy(subtitlesEnabled = v) }
                        }
                        SettingsToggle(stringResource(R.string.settings_compass), settings.showCompass) { v ->
                            onUpdate { it.copy(showCompass = v) }
                        }
                        SettingsToggle(stringResource(R.string.settings_film_grain), settings.filmGrainEnabled) { v ->
                            onUpdate { it.copy(filmGrainEnabled = v) }
                        }
                        SettingsToggle(
                            label = stringResource(R.string.settings_show_fps),
                            checked = settings.showFps,
                            modifier = Modifier.testTag("settings_show_fps_toggle"),
                        ) { v ->
                            onUpdate { it.copy(showFps = v) }
                        }
                        SettingsToggle(stringResource(R.string.settings_invert_y), settings.invertY) { v ->
                            onUpdate { it.copy(invertY = v) }
                        }
                        SettingsToggle(stringResource(R.string.settings_haptics), settings.hapticsEnabled) { v ->
                            onUpdate { it.copy(hapticsEnabled = v) }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onReset,
                        shape = tacticalShape(9.dp),
                        modifier = Modifier
                            .weight(0.42f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_reset_button"),
                    ) {
                        Text(stringResource(R.string.settings_reset), style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onClose,
                        shape = tacticalShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = VoidObsidian),
                        modifier = Modifier
                            .weight(0.58f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_done_button"),
                    ) {
                        Text(stringResource(R.string.action_done), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline,
            ),
        )
    }
}

@Composable
private fun SettingsToggle(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun ConfirmNewGameOverlay(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    OverlayBackdrop(onDismiss = onCancel) {
        HorrorGlassPanel(
            shape = tacticalShape(16.dp),
            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
            bracketColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
            accentRailColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .testTag("confirm_new_game_modal"),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.confirm_new_game_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                HazardStripeBar(color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f), height = 3.dp)
                Text(stringResource(R.string.confirm_new_game_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = tacticalShape(9.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.action_cancel), style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onConfirm,
                        shape = tacticalShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("confirm_new_game_button"),
                    ) {
                        Text(stringResource(R.string.action_confirm), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun ExitChoiceOverlay(
    onBroadcast: () -> Unit,
    onDestroy: () -> Unit,
    onClose: () -> Unit,
) {
    OverlayBackdrop(onDismiss = onClose) {
        HorrorGlassPanel(
            shape = tacticalShape(16.dp),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
            bracketColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .testTag("exit_choice_modal"),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OverlayHeader(title = stringResource(R.string.exit_choice_title), onClose = onClose)
                HazardStripeBar(color = CryoCyan.copy(alpha = 0.50f), height = 3.dp)
                Text(stringResource(R.string.exit_choice_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onBroadcast,
                        shape = tacticalShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = VoidObsidian),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("exit_broadcast_button"),
                    ) {
                        Icon(Icons.Default.CellTower, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.exit_choice_broadcast),
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                    OutlinedButton(
                        onClick = onDestroy,
                        shape = tacticalShape(9.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("exit_destroy_button"),
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.exit_choice_destroy),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
