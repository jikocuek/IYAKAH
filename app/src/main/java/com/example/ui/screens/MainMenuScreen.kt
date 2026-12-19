package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SaveSlotSummary
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.ClinicalBone
import com.example.ui.theme.DeepCrimsonVeil
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OxidizedIron
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TungstenAmber
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay

/** Eased 0..1 entrance value that starts after [delayMs]; read it inside graphicsLayer {} only. */
@Composable
private fun rememberEntrance(delayMs: Int, durationMs: Int = 700): State<Float> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        progress.animateTo(1f, animationSpec = tween(durationMs, easing = FastOutSlowInEasing))
    }
    return progress.asState()
}

@Composable
fun StudioIntroOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    val lineFraction = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(1f, animationSpec = tween(720, easing = FastOutSlowInEasing))
        lineFraction.animateTo(1f, animationSpec = tween(560, easing = FastOutSlowInEasing))
        delay(860)
        contentAlpha.animateTo(0f, animationSpec = tween(420, easing = LinearEasing))
        overlayAlpha.animateTo(0f, animationSpec = tween(320, easing = LinearEasing))
        onFinished()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(
                Brush.radialGradient(
                    0.0f to DeepCrimsonVeil.copy(alpha = 0.42f),
                    0.58f to VoidObsidian,
                    1.0f to VoidObsidian,
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            )
            .testTag("studio_intro_overlay"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .graphicsLayer {
                    alpha = contentAlpha.value
                    val s = 0.96f + 0.04f * contentAlpha.value
                    scaleX = s
                    scaleY = s
                }
                .padding(horizontal = 32.dp),
        ) {
            Text(
                text = stringResource(R.string.developer_presents),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    letterSpacing = 5.sp,
                ),
                color = MutedAsh.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.developer_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = CinzelFontFamily,
                    fontSize = 46.sp,
                    letterSpacing = 14.sp,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = EmergencyCrimson.copy(alpha = 0.55f),
                        offset = Offset(0f, 3f),
                        blurRadius = 24f,
                    ),
                ),
                color = ClinicalBone,
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .width(190.dp)
                    .height(1.5.dp)
                    .graphicsLayer { scaleX = lineFraction.value.coerceAtLeast(0.005f) }
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, EmergencyCrimson, Color.Transparent),
                        ),
                    ),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.game_title_display),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = CinzelFontFamily,
                    letterSpacing = 5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = ClinicalBone.copy(alpha = 0.72f),
            )
        }

        Text(
            text = stringResource(R.string.intro_tap_skip),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = SpaceGroteskFontFamily),
            color = MutedAsh.copy(alpha = 0.60f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

/**
 * Classic AAA survival horror lobby (inspired by Resident Evil / Silent Hill / Outlast):
 * full-bleed live 3D hospital view behind a soft dark-smoke scrim, imposing Cinzel serif title,
 * weathered crimson divider, and frameless left-aligned vertical menu list.
 */
@Composable
fun MainMenuScreen(
    latestSave: SaveSlotSummary?,
    endingsUnlocked: Int,
    onPlay: () -> Unit,
    onContinue: () -> Unit,
    onWatchTrailer: () -> Unit,
    onSettings: () -> Unit,
    onCredits: () -> Unit,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulse = rememberInfiniteTransition(label = "menu_anim")
    val breath by pulse.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "title_breath",
    )
    val recAlpha by pulse.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rec_pulse",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            // Organic horizontal smoke scrim: deep pitch-black left fading smoothly into live 3D hospital
            .background(
                Brush.horizontalGradient(
                    0.0f to VoidObsidian.copy(alpha = 0.92f),
                    0.28f to VoidObsidian.copy(alpha = 0.78f),
                    0.50f to VoidObsidian.copy(alpha = 0.28f),
                    0.72f to Color.Transparent,
                    1.0f to VoidObsidian.copy(alpha = 0.26f),
                ),
            )
            // Soft cinema top/bottom atmospheric vignette
            .background(
                Brush.verticalGradient(
                    0.0f to VoidObsidian.copy(alpha = 0.45f),
                    0.18f to Color.Transparent,
                    0.78f to Color.Transparent,
                    1.0f to VoidObsidian.copy(alpha = 0.68f),
                ),
            )
            .displayCutoutPadding()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp, vertical = 14.dp),
    ) {
        val compactHeight = maxHeight < 400.dp

        // Left-aligned frameless Survival Horror Title & Navigation List
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(if (compactHeight) 320.dp else 348.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Title block — imposing Cinzel serif with dried-blood drop shadow & hairline rule
            val titleIn = rememberEntrance(delayMs = 60, durationMs = 900)
            Column(
                modifier = Modifier
                    .padding(top = if (compactHeight) 0.dp else 6.dp)
                    .graphicsLayer {
                        alpha = titleIn.value
                        translationY = (1f - titleIn.value) * -16f * density
                    },
            ) {
                Text(
                    text = stringResource(R.string.game_engine_badge),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = if (compactHeight) 8.5.sp else 9.5.sp,
                        letterSpacing = 3.0.sp,
                    ),
                    color = MutedAsh.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(if (compactHeight) 3.dp else 6.dp))
                Column(modifier = Modifier.graphicsLayer { alpha = breath }) {
                    Text(
                        text = stringResource(R.string.game_title_line_1),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = CinzelFontFamily,
                            fontSize = if (compactHeight) 32.sp else 40.sp,
                            lineHeight = if (compactHeight) 32.sp else 38.sp,
                            letterSpacing = if (compactHeight) 6.sp else 8.sp,
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(
                                color = EmergencyCrimson.copy(alpha = 0.62f),
                                offset = Offset(0f, 3f),
                                blurRadius = 22f,
                            ),
                        ),
                        color = ClinicalBone,
                    )
                    Text(
                        text = stringResource(R.string.game_title_line_2),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = CinzelFontFamily,
                            fontSize = if (compactHeight) 16.sp else 19.sp,
                            lineHeight = if (compactHeight) 19.sp else 22.sp,
                            letterSpacing = if (compactHeight) 7.sp else 9.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = Shadow(
                                color = VoidObsidian,
                                offset = Offset(0f, 2f),
                                blurRadius = 10f,
                            ),
                        ),
                        color = EmergencyCrimson,
                    )
                }
                Spacer(Modifier.height(if (compactHeight) 5.dp else 10.dp))
                Box(
                    modifier = Modifier
                        .width(if (compactHeight) 168.dp else 210.dp)
                        .height(1.2.dp)
                        .background(
                            Brush.horizontalGradient(
                                0.0f to EmergencyCrimson.copy(alpha = 0.90f),
                                0.6f to EmergencyCrimson.copy(alpha = 0.35f),
                                1.0f to Color.Transparent,
                            ),
                        ),
                )
                if (!compactHeight) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.game_tagline),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = 3.8.sp,
                        ),
                        color = TungstenAmber.copy(alpha = 0.85f),
                    )
                }
            }

            Spacer(Modifier.height(if (compactHeight) 4.dp else 10.dp))

            // Frameless cinematic vertical menu list (no heavy card boxes!)
            Column(verticalArrangement = Arrangement.spacedBy(if (compactHeight) 0.dp else 2.dp)) {
                if (latestSave != null) {
                    HorrorMenuItem(
                        entranceDelayMs = 260,
                        label = stringResource(R.string.menu_continue),
                        subtitle = stringResource(
                            R.string.menu_save_summary_format,
                            latestSave.missionIndex,
                            latestSave.areaName,
                            formatRunTime(latestSave.elapsedSeconds),
                        ),
                        primary = true,
                        onClick = onContinue,
                        testTag = "menu_continue_button",
                    )
                    HorrorMenuItem(
                        entranceDelayMs = 330,
                        label = stringResource(R.string.menu_new_game),
                        onClick = onPlay,
                        testTag = "menu_play_button",
                    )
                } else {
                    HorrorMenuItem(
                        entranceDelayMs = 400,
                        label = stringResource(R.string.menu_play),
                        primary = true,
                        onClick = onPlay,
                        testTag = "menu_play_button",
                    )
                }
                HorrorMenuItem(
                    entranceDelayMs = 470,
                    label = stringResource(R.string.menu_watch_trailer),
                    onClick = onWatchTrailer,
                    testTag = "menu_trailer_button",
                )
                HorrorMenuItem(
                    entranceDelayMs = 540,
                    label = stringResource(R.string.menu_settings),
                    onClick = onSettings,
                    testTag = "menu_settings_button",
                )
                HorrorMenuItem(
                    entranceDelayMs = 610,
                    label = stringResource(R.string.menu_credits),
                    onClick = onCredits,
                    testTag = "menu_credits_button",
                )
                HorrorMenuItem(
                    entranceDelayMs = 680,
                    label = stringResource(R.string.menu_quit),
                    onClick = onQuit,
                    testTag = "menu_quit_button",
                    muted = true,
                )
            }

            Spacer(Modifier.height(4.dp))

            // Subtle bottom-left version & save status
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.game_version),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 9.5.sp,
                    ),
                    color = MutedAsh.copy(alpha = 0.70f),
                )
                Text(
                    text = "·",
                    color = OxidizedIron,
                    style = MaterialTheme.typography.labelSmall,
                )
                Text(
                    text = stringResource(R.string.menu_audio_tip),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                    ),
                    color = MutedAsh.copy(alpha = 0.65f),
                )
            }
        }

        // Minimal top-right live indicator (quiet & atmospheric, zero clutter)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            if (endingsUnlocked > 0) {
                Text(
                    text = stringResource(R.string.menu_endings_format, endingsUnlocked),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        letterSpacing = 1.4.sp,
                    ),
                    color = TungstenAmber.copy(alpha = 0.88f),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = null,
                    tint = ClinicalBone.copy(alpha = 0.65f),
                    modifier = Modifier.size(13.dp),
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .graphicsLayer { alpha = recAlpha }
                        .background(EmergencyCrimson, CircleShape),
                )
                Text(
                    text = stringResource(R.string.menu_status_quarantine),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 9.sp,
                        letterSpacing = 1.1.sp,
                    ),
                    color = ClinicalBone.copy(alpha = 0.72f),
                    maxLines = 1,
                )
            }
        }

        // Quiet bottom-right creator watermark
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Text(
                text = "${stringResource(R.string.developer_by_label)} ${stringResource(R.string.developer_name).uppercase()}",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = CinzelFontFamily,
                    letterSpacing = 3.2.sp,
                    fontWeight = FontWeight.SemiBold,
                    shadow = Shadow(VoidObsidian, Offset(0f, 1f), 8f),
                ),
                color = ClinicalBone.copy(alpha = 0.76f),
            )
            Text(
                text = stringResource(R.string.game_platform_note),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 9.sp,
                ),
                color = MutedAsh.copy(alpha = 0.56f),
            )
        }
    }
}

/**
 * Clean frameless survival horror menu row — minimum 48.dp touch height,
 * glowing dried-blood left accent bar and smoky red fade on the primary choice.
 */
@Composable
private fun HorrorMenuItem(
    label: String,
    onClick: () -> Unit,
    testTag: String,
    subtitle: String? = null,
    primary: Boolean = false,
    muted: Boolean = false,
    entranceDelayMs: Int = 0,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "menu_item_scale",
    )
    val nudge by animateFloatAsState(
        targetValue = if (pressed) 6f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "menu_item_nudge",
    )
    val entrance = rememberEntrance(delayMs = entranceDelayMs, durationMs = 620)

    val bgBrush = if (primary || pressed) {
        Brush.horizontalGradient(
            0.0f to EmergencyCrimson.copy(alpha = if (primary) 0.34f else 0.18f),
            0.55f to DeepCrimsonVeil.copy(alpha = if (primary) 0.24f else 0.12f),
            1.0f to Color.Transparent,
        )
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = entrance.value
                translationX = nudge * density + (1f - entrance.value) * -28f * density
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .clip(RoundedCornerShape(2.dp))
            .background(bgBrush)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = if (subtitle != null) 5.dp else 7.dp)
            .testTag(testTag),
    ) {
        // Vertical crimson bar marks primary choice
        Box(
            modifier = Modifier
                .width(if (primary) 3.dp else 1.5.dp)
                .height(if (primary) 26.dp else 14.dp)
                .background(
                    when {
                        primary -> EmergencyCrimson
                        muted -> OxidizedIron.copy(alpha = 0.45f)
                        else -> ClinicalBone.copy(alpha = 0.22f)
                    },
                ),
        )
        Spacer(Modifier.width(if (primary) 14.dp else 15.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = CinzelFontFamily,
                    fontSize = if (primary) 17.5.sp else 14.5.sp,
                    letterSpacing = if (primary) 3.6.sp else 3.0.sp,
                    fontWeight = if (primary) FontWeight.Bold else FontWeight.Medium,
                    shadow = Shadow(
                        color = if (primary) EmergencyCrimson.copy(alpha = 0.45f) else VoidObsidian,
                        offset = Offset(0f, 1.5f),
                        blurRadius = if (primary) 12f else 6f,
                    ),
                ),
                color = when {
                    primary -> ClinicalBone
                    muted -> MutedAsh.copy(alpha = 0.72f)
                    else -> ClinicalBone.copy(alpha = 0.84f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp,
                    ),
                    color = TungstenAmber.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (primary) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = EmergencyCrimson.copy(alpha = 0.90f),
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(20.dp),
            )
        }
    }
}

@Composable
fun TrailerOverlay(
    caption: String?,
    progress: Float,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120, easing = LinearEasing),
        label = "trailer_progress",
    )
    val barsIn = rememberEntrance(delayMs = 0, durationMs = 520)
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .graphicsLayer { translationY = -(1f - barsIn.value) * 34.dp.toPx() }
                .background(VoidObsidian)
                .align(Alignment.TopCenter),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .graphicsLayer { translationY = (1f - barsIn.value) * 54.dp.toPx() }
                .background(VoidObsidian)
                .align(Alignment.BottomCenter),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .displayCutoutPadding()
                .padding(horizontal = 22.dp, vertical = 9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(EmergencyCrimson, CircleShape),
            )
            Text(
                text = "TRAILER · ${stringResource(R.string.developer_name).uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = CinzelFontFamily,
                    letterSpacing = 2.sp,
                ),
                color = ClinicalBone.copy(alpha = 0.78f),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, VoidObsidian.copy(alpha = 0.80f), VoidObsidian),
                    ),
                ),
        )

        Surface(
            onClick = onSkip,
            shape = RoundedCornerShape(3.dp),
            color = VoidObsidian.copy(alpha = 0.72f),
            border = BorderStroke(0.9.dp, ClinicalBone.copy(alpha = 0.35f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .displayCutoutPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .heightIn(min = 48.dp)
                .testTag("skip_trailer_button"),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                Text(
                    text = stringResource(R.string.menu_skip_trailer),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = CinzelFontFamily,
                        letterSpacing = 2.4.sp,
                    ),
                    color = ClinicalBone,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 12.dp),
        ) {
            AnimatedContent(
                targetState = caption.orEmpty(),
                transitionSpec = { fadeIn(tween(360)) togetherWith fadeOut(tween(240)) },
                label = "trailer_caption",
            ) { text ->
                if (text.isNotBlank()) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.2.sp,
                            shadow = Shadow(VoidObsidian, Offset(0f, 2f), 12f),
                        ),
                        color = ClinicalBone,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                } else {
                    Spacer(Modifier.height(22.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .height(2.dp)
                    .background(OxidizedIron.copy(alpha = 0.45f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = smoothProgress
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(
                            Brush.horizontalGradient(listOf(EmergencyCrimson, ClinicalBone.copy(alpha = 0.85f))),
                        ),
                )
            }
        }
    }
}

internal fun formatRunTime(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "%02d:%02d".format(m, s)
}
