package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EndingType
import com.example.game.model.HudSnapshot
import com.example.ui.components.HazardStripeBar
import com.example.ui.components.HorrorGlassPanel
import com.example.ui.components.horrorCornerBrackets
import com.example.ui.components.tacticalShape
import com.example.ui.theme.CryoCyan
import com.example.ui.theme.DeepCrimsonVeil
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.VoidObsidian

@Composable
fun GameOverScreen(
    hud: HudSnapshot,
    hasCheckpoint: Boolean,
    onLoadCheckpoint: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    0.0f to DeepCrimsonVeil.copy(alpha = 0.86f),
                    1.0f to VoidObsidian.copy(alpha = 0.97f),
                ),
            )
            .horrorCornerBrackets(
                color = EmergencyCrimson.copy(alpha = 0.28f),
                length = 20.dp,
                strokeWidth = 1.4.dp,
                inset = 12.dp,
            )
            .displayCutoutPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("game_over_screen"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.gameover_title),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 38.sp,
                    letterSpacing = 8.sp,
                    shadow = Shadow(EmergencyCrimson.copy(alpha = 0.7f), Offset(0f, 3f), 22f),
                ),
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center,
            )
            HazardStripeBar(
                color = EmergencyCrimson.copy(alpha = 0.72f),
                height = 4.dp,
                modifier = Modifier.width(220.dp),
            )
            Text(
                text = stringResource(R.string.gameover_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(
                    R.string.gameover_stats_format,
                    hud.missionIndex,
                    hud.areaName.uppercase(),
                    formatRunTime(hud.elapsedSeconds),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outlineVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            if (hasCheckpoint) {
                Button(
                    onClick = onLoadCheckpoint,
                    shape = tacticalShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp)
                        .heightIn(min = 48.dp)
                        .testTag("gameover_checkpoint_button"),
                ) {
                    Text(stringResource(R.string.pause_load_checkpoint), style = MaterialTheme.typography.labelLarge)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
            ) {
                OutlinedButton(
                    onClick = onRestart,
                    shape = tacticalShape(9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("gameover_restart_button"),
                ) {
                    Text(stringResource(R.string.pause_restart), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    shape = tacticalShape(9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("gameover_menu_button"),
                ) {
                    Text(stringResource(R.string.pause_main_menu), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun EndingScreen(
    ending: EndingType,
    hud: HudSnapshot,
    totalUnlockedEndings: Int,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit,
) {
    val imageRes = if (ending == EndingType.TRUTH_REVEALED) {
        R.drawable.img_ending_truth_1797601374808
    } else {
        R.drawable.img_ending_escape_1797601374122
    }
    val (titleRes, tagRes, bodyRes) = when (ending) {
        EndingType.TRUTH_REVEALED -> Triple(R.string.ending_truth_title, R.string.ending_truth_tag, R.string.ending_truth_body)
        EndingType.SILENT_WITNESS -> Triple(R.string.ending_coverup_title, R.string.ending_coverup_tag, R.string.ending_coverup_body)
        EndingType.ESCAPED_ALONE -> Triple(R.string.ending_alone_title, R.string.ending_alone_tag, R.string.ending_alone_body)
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidObsidian).testTag("ending_screen")) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = stringResource(R.string.cd_ending_art),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to VoidObsidian.copy(alpha = 0.88f),
                        0.55f to VoidObsidian.copy(alpha = 0.62f),
                        1.0f to VoidObsidian.copy(alpha = 0.82f),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to VoidObsidian.copy(alpha = 0.25f),
                        1.0f to VoidObsidian.copy(alpha = 0.86f),
                    ),
                ),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.Center)
                .displayCutoutPadding()
                .navigationBarsPadding()
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 24.dp, vertical = 18.dp),
        ) {
            // Left: ending tag, display title, scrollable epilogue
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1.25f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(tagRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 31.sp,
                        lineHeight = 36.sp,
                        shadow = Shadow(VoidObsidian.copy(alpha = 0.9f), Offset(0f, 3f), 14f),
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(10.dp))
                HazardStripeBar(
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.78f),
                    height = 4.dp,
                    modifier = Modifier.width(128.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(bodyRes),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            // Right: 2x2 stats panel, jiko signature, stacked actions
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(0.85f)
                    .verticalScroll(rememberScrollState()),
            ) {
                HorrorGlassPanel(
                    shape = tacticalShape(14.dp),
                    bracketColor = CryoCyan.copy(alpha = 0.42f),
                    accentRailColor = CryoCyan.copy(alpha = 0.78f),
                    alpha = 0.88f,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell(stringResource(R.string.stat_time), formatRunTime(hud.elapsedSeconds), Modifier.weight(1f))
                            StatCell(stringResource(R.string.stat_files), "${hud.readDocuments.size}/5", Modifier.weight(1f))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell(stringResource(R.string.stat_tapes), "${hud.playedTapes.size}/4", Modifier.weight(1f))
                            StatCell(stringResource(R.string.stat_endings), "$totalUnlockedEndings/3", Modifier.weight(1f))
                        }
                    }
                }

                Text(
                    text = "${stringResource(R.string.developer_credit_inline)} • ${stringResource(R.string.game_version)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Button(
                    onClick = onPlayAgain,
                    shape = tacticalShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = VoidObsidian),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ending_play_again_button"),
                ) {
                    Text(stringResource(R.string.menu_new_game), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    shape = tacticalShape(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ending_menu_button"),
                ) {
                    Text(stringResource(R.string.pause_main_menu), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}
