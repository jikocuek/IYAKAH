package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EndingType
import com.example.game.model.HudSnapshot
import com.example.ui.theme.ClinicalBone
import com.example.ui.theme.DeepCrimsonVeil
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OxidizedIron
import com.example.ui.theme.VoidObsidian
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun GameOverScreen(
    hud: HudSnapshot,
    hasCheckpoint: Boolean,
    onLoadCheckpoint: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit,
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(1f, animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing))
    }

    val pulseAnim = rememberInfiniteTransition(label = "gameover_pulse")
    val vignettePulse by pulseAnim.animateFloat(
        initialValue = 0.72f,
        targetValue = 0.94f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "vignette_pulse",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        0.0f to DeepCrimsonVeil.copy(alpha = vignettePulse),
                        0.65f to VoidObsidian.copy(alpha = 0.96f),
                        1.0f to VoidObsidian,
                    ),
                )
            }
            .displayCutoutPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("game_over_screen"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .graphicsLayer {
                    alpha = reveal.value
                    translationY = (1f - reveal.value) * 18f
                },
        ) {
            Text(
                text = stringResource(R.string.gameover_title),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 42.sp,
                    letterSpacing = 9.sp,
                    shadow = Shadow(EmergencyCrimson.copy(alpha = 0.80f), Offset(0f, 3f), 32f),
                ),
                color = EmergencyCrimson,
                textAlign = TextAlign.Center,
            )
            Box(
                modifier = Modifier
                    .width(210.dp)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, EmergencyCrimson.copy(alpha = 0.85f), Color.Transparent),
                        ),
                    ),
            )
            Text(
                text = stringResource(R.string.gameover_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = ClinicalBone.copy(alpha = 0.84f),
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(
                    R.string.gameover_stats_format,
                    hud.missionIndex,
                    hud.areaName.uppercase(),
                    formatRunTime(hud.elapsedSeconds),
                ),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                color = MutedAsh,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            if (hasCheckpoint) {
                Button(
                    onClick = onLoadCheckpoint,
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmergencyCrimson,
                        contentColor = ClinicalBone,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .heightIn(min = 48.dp)
                        .testTag("gameover_checkpoint_button"),
                ) {
                    Text(
                        text = stringResource(R.string.pause_load_checkpoint),
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            ) {
                OutlinedButton(
                    onClick = onRestart,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, OxidizedIron.copy(alpha = 0.85f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ClinicalBone),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("gameover_restart_button"),
                ) {
                    Text(
                        text = stringResource(R.string.pause_restart),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, OxidizedIron.copy(alpha = 0.85f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MutedAsh),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("gameover_menu_button"),
                ) {
                    Text(
                        text = stringResource(R.string.pause_main_menu),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private data class AshParticle(
    val xFrac: Float,
    val phase: Float,
    val speed: Float,
    val radiusDp: Float,
    val drift: Float,
    val alpha: Float,
)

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

    // Subtle Ken Burns motion on ending artwork + rising ash embers
    val ambient = rememberInfiniteTransition(label = "ending_ambient")
    val kbProgress by ambient.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(24000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "kb_progress",
    )
    val ashTime by ambient.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "ash_time",
    )

    // Staggered editorial entrance
    val artAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val bodyAlpha = remember { Animatable(0f) }
    val footerAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        artAlpha.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(220)
        titleAlpha.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(540)
        bodyAlpha.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(860)
        footerAlpha.animateTo(1f, tween(720, easing = FastOutSlowInEasing))
    }

    val ashParticles = remember {
        List(18) { i ->
            AshParticle(
                xFrac = ((i * 37) % 100) / 100f,
                phase = ((i * 53) % 100) / 100f,
                speed = 0.65f + (i % 4) * 0.22f,
                radiusDp = 1.0f + (i % 3) * 0.65f,
                drift = 0.015f + (i % 3) * 0.008f,
                alpha = 0.14f + (i % 4) * 0.05f,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidObsidian).testTag("ending_screen")) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = stringResource(R.string.cd_ending_art),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = artAlpha.value
                    val scale = 1.03f + kbProgress * 0.07f
                    scaleX = scale
                    scaleY = scale
                    translationX = (kbProgress - 0.5f) * 28f
                },
        )

        // Cinematic dark gradient veil so Indonesian epilogue typography is razor sharp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to VoidObsidian.copy(alpha = 0.90f),
                        0.50f to VoidObsidian.copy(alpha = 0.64f),
                        1.0f to VoidObsidian.copy(alpha = 0.72f),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to VoidObsidian.copy(alpha = 0.34f),
                        0.45f to Color.Transparent,
                        1.0f to VoidObsidian.copy(alpha = 0.94f),
                    ),
                ),
        )

        // Delicate rising dust / ash embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            ashParticles.forEach { p ->
                val yNorm = 1f - ((ashTime * p.speed + p.phase) % 1f)
                val x = (p.xFrac + sin((yNorm + p.phase) * 6.283f).toFloat() * p.drift) * size.width
                val y = yNorm * size.height
                val edgeFade = (yNorm * 4f).coerceIn(0f, 1f) * ((1f - yNorm) * 4f).coerceIn(0f, 1f)
                drawCircle(
                    color = ClinicalBone.copy(alpha = p.alpha * edgeFade * artAlpha.value),
                    radius = p.radiusDp.dp.toPx(),
                    center = Offset(x, y),
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 20.dp),
        ) {
            // Top editorial ending narrative
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) {
                Column(
                    modifier = Modifier.graphicsLayer {
                        alpha = titleAlpha.value
                        translationY = (1f - titleAlpha.value) * 14f
                    },
                ) {
                    Text(
                        text = stringResource(tagRes).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.6.sp),
                        color = EmergencyCrimson.copy(alpha = 0.95f),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 32.sp,
                            lineHeight = 38.sp,
                            letterSpacing = 2.sp,
                            shadow = Shadow(VoidObsidian.copy(alpha = 0.95f), Offset(0f, 3f), 16f),
                        ),
                        color = ClinicalBone,
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(1.5.dp)
                            .background(EmergencyCrimson.copy(alpha = 0.85f)),
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = stringResource(bodyRes),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 22.sp),
                    color = ClinicalBone.copy(alpha = 0.88f),
                    modifier = Modifier.graphicsLayer {
                        alpha = bodyAlpha.value
                        translationY = (1f - bodyAlpha.value) * 10f
                    },
                )
            }

            Spacer(Modifier.height(14.dp))

            // Bottom open hairline stats strip + crisp well-spaced actions
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = footerAlpha.value
                        translationY = (1f - footerAlpha.value) * 12f
                    },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(OxidizedIron.copy(alpha = 0.55f)),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Clean horizontal stats with vertical hairlines (no boxy card clutter)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        EndingStatItem(stringResource(R.string.stat_time), formatRunTime(hud.elapsedSeconds))
                        StatDivider()
                        EndingStatItem(stringResource(R.string.stat_files), "${hud.readDocuments.size}/5")
                        StatDivider()
                        EndingStatItem(stringResource(R.string.stat_tapes), "${hud.playedTapes.size}/4")
                        StatDivider()
                        EndingStatItem(stringResource(R.string.stat_endings), "$totalUnlockedEndings/3")
                    }

                    Spacer(Modifier.width(18.dp))

                    // Action buttons cleanly aligned side-by-side
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onMainMenu,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, OxidizedIron.copy(alpha = 0.90f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ClinicalBone),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ending_menu_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.pause_main_menu),
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                                maxLines = 1,
                            )
                        }
                        Button(
                            onClick = onPlayAgain,
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ClinicalBone,
                                contentColor = VoidObsidian,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ending_play_again_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.menu_new_game),
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(OxidizedIron.copy(alpha = 0.50f)),
    )
}

@Composable
private fun EndingStatItem(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.2.sp),
            color = MutedAsh,
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
            color = ClinicalBone,
            maxLines = 1,
        )
    }
}
