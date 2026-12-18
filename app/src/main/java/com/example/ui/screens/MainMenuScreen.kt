package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SaveSlotSummary
import com.example.ui.components.horrorCornerBrackets
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.ClinicalBone
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.DeepCrimsonVeil
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.WarmFilament
import kotlinx.coroutines.delay

@Composable
fun StudioIntroOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    val lineFraction = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
        lineFraction.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        delay(950)
        contentAlpha.animateTo(0f, animationSpec = tween(420, easing = LinearEasing))
        overlayAlpha.animateTo(0f, animationSpec = tween(320, easing = LinearEasing))
        onFinished()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .background(
                Brush.radialGradient(
                    0.0f to DeepCrimsonVeil.copy(alpha = 0.34f),
                    0.65f to VoidObsidian,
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
                .alpha(contentAlpha.value)
                .padding(horizontal = 32.dp),
        ) {
            Text(
                text = stringResource(R.string.developer_presents),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.developer_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = CinzelFontFamily,
                    fontSize = 38.sp,
                    letterSpacing = 8.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .width((180.dp * lineFraction.value).coerceAtLeast(1.dp))
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.secondary),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.game_title_display),
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 4.sp),
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Text(
            text = stringResource(R.string.intro_tap_skip),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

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
    val flicker by pulse.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "flicker_alpha",
    )
    val recAlpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
        label = "rec_blink",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0.0f to VoidObsidian.copy(alpha = 0.92f),
                    0.38f to VoidObsidian.copy(alpha = 0.74f),
                    0.62f to VoidObsidian.copy(alpha = 0.18f),
                    1.0f to Color.Transparent,
                ),
            )
            .background(
                Brush.radialGradient(
                    0.0f to DeepCrimsonVeil.copy(alpha = 0.42f),
                    0.45f to Color.Transparent,
                    center = Offset(180f, 190f),
                    radius = 520f,
                ),
            )
            .horrorCornerBrackets(
                color = ClinicalBone.copy(alpha = 0.16f),
                length = 18.dp,
                strokeWidth = 1.25.dp,
                inset = 10.dp,
            )
            .displayCutoutPadding()
            .navigationBarsPadding()
            .padding(horizontal = 26.dp, vertical = 16.dp),
    ) {
        // Left anchored widescreen navigation column (zero-scroll on 360dp+ landscape phones)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(328.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top title block
            Column {
                Text(
                    text = stringResource(R.string.game_engine_badge),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.2.sp),
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(60.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        EmergencyCrimson,
                                        CrimsonDeep,
                                        EmergencyCrimson.copy(alpha = 0.35f),
                                    ),
                                ),
                            ),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.alpha(flicker)) {
                        Text(
                            text = stringResource(R.string.game_title_line_1),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 31.sp,
                                lineHeight = 32.sp,
                                letterSpacing = 5.sp,
                                fontWeight = FontWeight.Bold,
                                shadow = Shadow(
                                    color = EmergencyCrimson.copy(alpha = 0.55f),
                                    offset = Offset(0f, 3f),
                                    blurRadius = 18f,
                                ),
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.game_title_line_2),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 21.sp,
                                lineHeight = 23.sp,
                                letterSpacing = 4.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                shadow = Shadow(
                                    color = VoidObsidian.copy(alpha = 0.92f),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 10f,
                                ),
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.game_tagline),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.2.sp),
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(12.dp))

            // Primary & compact 2x2 secondary action stack (all >= 48.dp tall)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (latestSave != null) {
                    MenuPrimaryButton(
                        label = stringResource(R.string.menu_continue),
                        subtitle = stringResource(
                            R.string.menu_save_summary_format,
                            latestSave.missionIndex,
                            latestSave.areaName,
                            formatRunTime(latestSave.elapsedSeconds),
                        ),
                        icon = Icons.Default.Restore,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onContinue,
                        testTag = "menu_continue_button",
                    )
                    MenuSecondaryButton(
                        label = stringResource(R.string.menu_new_game),
                        icon = Icons.Default.PlayArrow,
                        onClick = onPlay,
                        testTag = "menu_play_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    MenuPrimaryButton(
                        label = stringResource(R.string.menu_play),
                        subtitle = null,
                        icon = Icons.Default.PlayArrow,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onPlay,
                        testTag = "menu_play_button",
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuSecondaryButton(
                        label = stringResource(R.string.menu_watch_trailer),
                        icon = Icons.Default.Theaters,
                        onClick = onWatchTrailer,
                        testTag = "menu_trailer_button",
                        modifier = Modifier.weight(1f),
                    )
                    MenuSecondaryButton(
                        label = stringResource(R.string.menu_settings),
                        icon = Icons.Default.Settings,
                        onClick = onSettings,
                        testTag = "menu_settings_button",
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MenuSecondaryButton(
                        label = stringResource(R.string.menu_credits),
                        icon = Icons.Default.Info,
                        onClick = onCredits,
                        testTag = "menu_credits_button",
                        modifier = Modifier.weight(1f),
                    )
                    MenuSecondaryButton(
                        label = stringResource(R.string.menu_quit),
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        onClick = onQuit,
                        testTag = "menu_quit_button",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Footer hairline
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.game_version),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    )
                    Text(
                        text = stringResource(R.string.menu_local_save_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }

        // Top-right camcorder/hospital telemetry bar over open live 3D lobby
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = GlassSlate.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(recAlpha)
                            .background(MaterialTheme.colorScheme.secondary, CircleShape),
                    )
                    Text(
                        text = stringResource(R.string.menu_rec_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
                Text("│", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.menu_audio_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                    )
                }
                Text("│", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Default.BatteryChargingFull,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.menu_battery_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (endingsUnlocked > 0) {
                    Text("│", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.menu_endings_format, endingsUnlocked),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Bottom-right subtle developer signature watermark
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Text(
                text = stringResource(R.string.developer_by_label),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 2.sp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Text(
                text = stringResource(R.string.developer_name),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = CinzelFontFamily,
                    letterSpacing = 3.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            )
            Text(
                text = stringResource(R.string.game_platform_note),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            )
        }
    }
}

@Composable
private fun MenuPrimaryButton(
    label: String,
    subtitle: String?,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.25.dp, accent.copy(alpha = 0.92f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            CrimsonDeep.copy(alpha = 0.94f),
                            EmergencyCrimson.copy(alpha = 0.86f),
                            CrimsonDeep.copy(alpha = 0.88f),
                        ),
                    ),
                )
                .padding(horizontal = 15.dp, vertical = 10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .background(VoidObsidian.copy(alpha = 0.34f), CircleShape),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = WarmFilament,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ClinicalBone,
                    maxLines = 1,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmFilament.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = ClinicalBone.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun MenuSecondaryButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(11.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.82f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            GlassSlate.copy(alpha = 0.82f),
                            VoidObsidian.copy(alpha = 0.88f),
                        ),
                    ),
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
    Box(modifier = modifier.fillMaxSize()) {
        // Slim widescreen cinema letterbox bars
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(VoidObsidian)
                .align(Alignment.TopCenter),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(VoidObsidian)
                .align(Alignment.BottomCenter),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .displayCutoutPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(MaterialTheme.colorScheme.secondary, CircleShape),
            )
            Text(
                text = "TRAILER • ${stringResource(R.string.developer_name)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Soft bottom gradient scrim behind cinematic captions
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, VoidObsidian.copy(alpha = 0.72f), VoidObsidian),
                    ),
                ),
        )

        Surface(
            onClick = onSkip,
            shape = RoundedCornerShape(10.dp),
            color = GlassSlate.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, GlassHighlight),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .displayCutoutPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .heightIn(min = 48.dp)
                .testTag("skip_trailer_button"),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                Text(
                    text = stringResource(R.string.menu_skip_trailer),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 10.dp),
        ) {
            AnimatedContent(
                targetState = caption.orEmpty(),
                transitionSpec = { fadeIn(tween(380)) togetherWith fadeOut(tween(240)) },
                label = "trailer_caption",
            ) { text ->
                if (text.isNotBlank()) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium.copy(
                            letterSpacing = 2.sp,
                            shadow = Shadow(VoidObsidian, Offset(0f, 2f), 10f),
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                } else {
                    Spacer(Modifier.height(22.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(EmergencyCrimson, WarmFilament))),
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
