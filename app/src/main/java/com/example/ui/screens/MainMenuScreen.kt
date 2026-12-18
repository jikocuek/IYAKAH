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
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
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
import androidx.compose.ui.draw.drawBehind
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
import com.example.ui.components.HazardStripeBar
import com.example.ui.components.horrorCornerBrackets
import com.example.ui.components.tacticalShape
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.ClinicalBone
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CryoCyan
import com.example.ui.theme.CryoDeep
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OxidizedIron
import com.example.ui.theme.TungstenAmber
import com.example.ui.theme.VoidObsidian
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
        contentAlpha.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
        lineFraction.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        delay(900)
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
                    0.0f to CryoDeep.copy(alpha = 0.42f),
                    0.62f to VoidObsidian,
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
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    letterSpacing = 5.sp,
                ),
                color = CryoCyan.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(10.dp))
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.developer_name),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 44.sp,
                        letterSpacing = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = EmergencyCrimson.copy(alpha = 0.40f),
                    modifier = Modifier.offset(x = 2.dp, y = 1.dp),
                )
                Text(
                    text = stringResource(R.string.developer_name),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 44.sp,
                        letterSpacing = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ClinicalBone,
                )
            }
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .width((210.dp * lineFraction.value).coerceAtLeast(1.dp))
                    .height(2.5.dp)
                    .background(Brush.horizontalGradient(listOf(EmergencyCrimson, CryoCyan))),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.game_title_display),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = ChakraPetchFontFamily,
                    letterSpacing = 4.5.sp,
                ),
                color = CryoCyan,
            )
        }

        Text(
            text = stringResource(R.string.intro_tap_skip),
            style = MaterialTheme.typography.labelSmall,
            color = MutedAsh.copy(alpha = 0.72f),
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
        initialValue = 0.90f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing), RepeatMode.Reverse),
        label = "flicker_alpha",
    )
    val recAlpha by pulse.animateFloat(
        initialValue = 0.22f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(720, easing = LinearEasing), RepeatMode.Reverse),
        label = "rec_blink",
    )
    val sweepFrac by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart),
        label = "cam_sweep",
    )
    val accentGlow by pulse.animateFloat(
        initialValue = 0.50f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "accent_glow",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0.0f to VoidObsidian.copy(alpha = 0.90f),
                    0.34f to VoidObsidian.copy(alpha = 0.68f),
                    0.56f to VoidObsidian.copy(alpha = 0.08f),
                    1.0f to Color.Transparent,
                ),
            )
            .drawBehind {
                // Subtle tactical cryo grid lines behind left menu column
                val step = 36.dp.toPx()
                val gridColor = CryoCyan.copy(alpha = 0.036f)
                val maxW = size.width * 0.42f
                var x = step
                while (x < maxW) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(maxW, y), 1f)
                    y += step
                }
                // Delicate top & bottom cinema edge vignette
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to VoidObsidian.copy(alpha = 0.42f),
                        0.16f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1.0f to VoidObsidian.copy(alpha = 0.52f),
                    ),
                )
                // Animated bodycam sweep beam across live 3D lobby
                val sy = size.height * sweepFrac
                drawLine(
                    color = CryoCyan.copy(alpha = 0.12f),
                    start = Offset(size.width * 0.42f, sy),
                    end = Offset(size.width, sy),
                    strokeWidth = 1.6.dp.toPx(),
                )
                // Right-side bodycam center-horizon reticle ticks
                val rx = size.width * 0.72f
                val cy = size.height * 0.48f
                val tickCol = CryoCyan.copy(alpha = 0.24f)
                drawLine(tickCol, Offset(rx - 28.dp.toPx(), cy), Offset(rx - 10.dp.toPx(), cy), 1.6f)
                drawLine(tickCol, Offset(rx + 10.dp.toPx(), cy), Offset(rx + 28.dp.toPx(), cy), 1.6f)
                drawLine(tickCol, Offset(rx, cy - 20.dp.toPx()), Offset(rx, cy - 7.dp.toPx()), 1.6f)
                drawLine(tickCol, Offset(rx, cy + 7.dp.toPx()), Offset(rx, cy + 20.dp.toPx()), 1.6f)
                drawCircle(CryoCyan.copy(alpha = 0.14f), radius = 3.dp.toPx(), center = Offset(rx, cy))
            }
            .horrorCornerBrackets(
                color = CryoCyan.copy(alpha = 0.36f),
                length = 22.dp,
                strokeWidth = 1.6.dp,
                inset = 10.dp,
            )
            .displayCutoutPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        // Left-anchored Surgical Cryo-Tactical Navigation Deck
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(336.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Header & Asymmetric Chromatic Title Block
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp, 12.dp)
                            .background(CryoCyan),
                    )
                    Text(
                        text = stringResource(R.string.game_engine_badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            letterSpacing = 1.8.sp,
                        ),
                        color = CryoCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                HazardStripeBar(
                    color = EmergencyCrimson.copy(alpha = 0.62f),
                    height = 4.dp,
                    stripeWidth = 6.dp,
                    modifier = Modifier.fillMaxWidth(0.76f),
                )
                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(66.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(CryoCyan, EmergencyCrimson, CryoCyan.copy(alpha = 0.3f)),
                                ),
                            ),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.alpha(flicker)) {
                        Box {
                            Text(
                                text = stringResource(R.string.game_title_line_1),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontSize = 36.sp,
                                    lineHeight = 35.sp,
                                    letterSpacing = 5.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = EmergencyCrimson.copy(alpha = 0.42f),
                                modifier = Modifier.offset(x = 2.dp, y = 1.dp),
                            )
                            Text(
                                text = stringResource(R.string.game_title_line_1),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontSize = 36.sp,
                                    lineHeight = 35.sp,
                                    letterSpacing = 5.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    shadow = Shadow(
                                        color = CryoCyan.copy(alpha = 0.42f),
                                        offset = Offset(-1f, 0f),
                                        blurRadius = 14f,
                                    ),
                                ),
                                color = ClinicalBone,
                            )
                        }
                        Text(
                            text = stringResource(R.string.game_title_line_2),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontSize = 21.sp,
                                lineHeight = 23.sp,
                                letterSpacing = 6.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = CryoCyan,
                        )
                    }
                }
                Spacer(Modifier.height(7.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = tacticalShape(5.dp),
                        color = EmergencyCrimson.copy(alpha = 0.18f),
                        border = BorderStroke(0.9.dp, EmergencyCrimson.copy(alpha = 0.62f)),
                    ) {
                        Text(
                            text = stringResource(R.string.game_tagline),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.4.sp,
                            ),
                            color = TungstenAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .alpha(recAlpha)
                                .background(EmergencyCrimson),
                        )
                        Text(
                            text = stringResource(R.string.menu_status_quarantine),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                letterSpacing = 0.8.sp,
                            ),
                            color = CryoCyan.copy(alpha = 0.88f),
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Primary & 2x2 Chamfered Tactical Action Stack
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
                        glowAlpha = accentGlow,
                        onClick = onContinue,
                        testTag = "menu_continue_button",
                    )
                    MenuSecondaryButton(
                        label = stringResource(R.string.menu_new_game),
                        icon = Icons.Default.PlayArrow,
                        onClick = onPlay,
                        testTag = "menu_play_button",
                        highlight = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    MenuPrimaryButton(
                        label = stringResource(R.string.menu_play),
                        subtitle = stringResource(R.string.menu_dossier_hint),
                        icon = Icons.Default.PlayArrow,
                        glowAlpha = accentGlow,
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

            Spacer(Modifier.height(8.dp))

            // Footer telemetry bar
            Column {
                HorizontalDivider(color = CryoCyan.copy(alpha = 0.28f))
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.game_version),
                        style = MaterialTheme.typography.labelSmall,
                        color = CryoCyan.copy(alpha = 0.85f),
                    )
                    Text(
                        text = stringResource(R.string.menu_local_save_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedAsh.copy(alpha = 0.80f),
                    )
                }
            }
        }

        // Top-right Bodycam CAM-04 Live Telemetry Strip
        Surface(
            shape = tacticalShape(8.dp),
            color = VoidObsidian.copy(alpha = 0.82f),
            border = BorderStroke(1.dp, CryoCyan.copy(alpha = 0.42f)),
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(recAlpha)
                            .background(EmergencyCrimson),
                    )
                    Text(
                        text = stringResource(R.string.menu_rec_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ClinicalBone,
                        maxLines = 1,
                    )
                }
                Text("│", style = MaterialTheme.typography.labelSmall, color = OxidizedIron)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = null,
                        tint = CryoCyan,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.menu_audio_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = CryoCyan,
                        maxLines = 1,
                    )
                }
                Text("│", style = MaterialTheme.typography.labelSmall, color = OxidizedIron)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Default.BatteryChargingFull,
                        contentDescription = null,
                        tint = TungstenAmber,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.menu_battery_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedAsh,
                        maxLines = 1,
                    )
                }
                if (endingsUnlocked > 0) {
                    Text("│", style = MaterialTheme.typography.labelSmall, color = OxidizedIron)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = TungstenAmber,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.menu_endings_format, endingsUnlocked),
                            style = MaterialTheme.typography.labelSmall,
                            color = TungstenAmber,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Bottom-right Compact Dossier Status Card + Creator Watermark
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Surface(
                shape = tacticalShape(8.dp),
                color = VoidObsidian.copy(alpha = 0.72f),
                border = BorderStroke(0.9.dp, CryoCyan.copy(alpha = 0.34f)),
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(if (latestSave != null) TungstenAmber else CryoCyan),
                        )
                        Text(
                            text = if (latestSave != null) {
                                stringResource(R.string.menu_dossier_label)
                            } else {
                                stringResource(R.string.menu_dossier_empty)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (latestSave != null) TungstenAmber else CryoCyan,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (latestSave != null) {
                            stringResource(
                                R.string.menu_save_summary_format,
                                latestSave.missionIndex,
                                latestSave.areaName,
                                formatRunTime(latestSave.elapsedSeconds),
                            )
                        } else {
                            stringResource(R.string.menu_audio_tip)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                        ),
                        color = ClinicalBone.copy(alpha = 0.88f),
                        maxLines = 1,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "CAM-04 • SECTOR IV • LIVE FEED",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        letterSpacing = 1.6.sp,
                    ),
                    color = CryoCyan.copy(alpha = 0.72f),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${stringResource(R.string.developer_by_label)} ${stringResource(R.string.developer_name)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = ChakraPetchFontFamily,
                        letterSpacing = 3.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ClinicalBone.copy(alpha = 0.90f),
                )
                Text(
                    text = stringResource(R.string.game_platform_note),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MutedAsh.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
private fun MenuPrimaryButton(
    label: String,
    subtitle: String?,
    icon: ImageVector,
    glowAlpha: Float,
    onClick: () -> Unit,
    testTag: String,
) {
    val shape = tacticalShape(12.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.4.dp, EmergencyCrimson.copy(alpha = 0.95f)),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            CrimsonDeep.copy(alpha = 0.96f),
                            EmergencyCrimson.copy(alpha = 0.88f),
                            Color(0xFF3A0C10).copy(alpha = 0.96f),
                        ),
                    ),
                )
                .drawBehind {
                    // Pulsing phosphor cyan highlight notch along top-left
                    drawLine(
                        color = CryoCyan.copy(alpha = 0.90f * glowAlpha),
                        start = Offset(14.dp.toPx(), 1.dp.toPx()),
                        end = Offset(size.width * 0.42f, 1.dp.toPx()),
                        strokeWidth = 2.4.dp.toPx(),
                    )
                    drawLine(
                        color = TungstenAmber.copy(alpha = 0.45f * glowAlpha),
                        start = Offset(size.width * 0.72f, size.height - 1.dp.toPx()),
                        end = Offset(size.width - 14.dp.toPx(), size.height - 1.dp.toPx()),
                        strokeWidth = 1.6.dp.toPx(),
                    )
                }
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .background(VoidObsidian.copy(alpha = 0.48f), CutCornerShape(topStart = 5.dp, bottomEnd = 5.dp)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CryoCyan,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 15.sp,
                        letterSpacing = 2.4.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ClinicalBone,
                    maxLines = 1,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = ClinicalBone.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = CryoCyan,
                modifier = Modifier.size(22.dp),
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
    highlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shape = tacticalShape(8.dp)
    val borderCol = if (highlight) CryoCyan.copy(alpha = 0.78f) else OxidizedIron.copy(alpha = 0.88f)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderCol),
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
                            if (highlight) CryoDeep.copy(alpha = 0.78f) else GlassSlate.copy(alpha = 0.86f),
                            VoidObsidian.copy(alpha = 0.92f),
                        ),
                    ),
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlight) CryoCyan else CryoCyan.copy(alpha = 0.82f),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                ),
                color = ClinicalBone,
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
        // Slim widescreen cinema letterbox bars with subtle cyan hairlines
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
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
                .padding(horizontal = 20.dp, vertical = 9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(EmergencyCrimson),
            )
            Text(
                text = "CAM-04 • TRAILER • ${stringResource(R.string.developer_name)}",
                style = MaterialTheme.typography.labelSmall,
                color = CryoCyan.copy(alpha = 0.85f),
            )
        }

        // Bottom caption gradient scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, VoidObsidian.copy(alpha = 0.78f), VoidObsidian),
                    ),
                ),
        )

        Surface(
            onClick = onSkip,
            shape = tacticalShape(8.dp),
            color = VoidObsidian.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, CryoCyan.copy(alpha = 0.65f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .displayCutoutPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .heightIn(min = 48.dp)
                .testTag("skip_trailer_button"),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                Text(
                    text = stringResource(R.string.menu_skip_trailer),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ChakraPetchFontFamily,
                        letterSpacing = 1.6.sp,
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
                .padding(horizontal = 32.dp, vertical = 10.dp),
        ) {
            AnimatedContent(
                targetState = caption.orEmpty(),
                transitionSpec = { fadeIn(tween(340)) togetherWith fadeOut(tween(220)) },
                label = "trailer_caption",
            ) { text ->
                if (text.isNotBlank()) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.2.sp,
                            shadow = Shadow(VoidObsidian, Offset(0f, 2f), 10f),
                        ),
                        color = ClinicalBone,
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
                    .fillMaxWidth(0.58f)
                    .height(4.dp)
                    .background(OxidizedIron.copy(alpha = 0.45f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(EmergencyCrimson, TungstenAmber, CryoCyan))),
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
