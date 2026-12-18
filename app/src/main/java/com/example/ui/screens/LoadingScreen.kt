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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.LoadingTransition
import com.example.ui.components.HazardStripeBar
import com.example.ui.components.horrorCornerBrackets
import com.example.ui.components.tacticalShape
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.ClinicalBone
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
fun LoadingScreen(
    state: LoadingTransition,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(0f) }

    val tipResIds = remember {
        listOf(
            R.string.loading_tip_1,
            R.string.loading_tip_2,
            R.string.loading_tip_3,
            R.string.loading_tip_4,
        )
    }
    val selectedTipRes = remember(state.seed) {
        tipResIds[(state.seed.coerceAtLeast(0)) % tipResIds.size]
    }

    LaunchedEffect(state) {
        overlayAlpha.animateTo(1f, animationSpec = tween(180, easing = FastOutSlowInEasing))
        progress.animateTo(0.26f, animationSpec = tween(280, easing = FastOutSlowInEasing))
        delay(60)
        progress.animateTo(0.58f, animationSpec = tween(320, easing = FastOutSlowInEasing))
        delay(70)
        progress.animateTo(0.84f, animationSpec = tween(300, easing = FastOutSlowInEasing))
        delay(60)
        progress.animateTo(1.0f, animationSpec = tween(240, easing = FastOutSlowInEasing))
        delay(170)
        overlayAlpha.animateTo(0f, animationSpec = tween(260, easing = LinearEasing))
        onFinished()
    }

    val pct = (progress.value * 100f).toInt().coerceIn(0, 100)
    val stageRes = when {
        pct < 24 -> R.string.loading_stage_1
        pct < 48 -> R.string.loading_stage_2
        pct < 74 -> R.string.loading_stage_3
        pct < 96 -> R.string.loading_stage_4
        else -> R.string.loading_stage_5
    }

    val infinite = rememberInfiniteTransition(label = "loading_anim")
    val radarAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "radar_angle",
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(680, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse_alpha",
    )
    val scanY by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "scan_line",
    )

    val titleText = stringResource(
        if (state.isContinue) R.string.loading_title_continue else R.string.loading_title_new,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .background(
                Brush.radialGradient(
                    0.0f to CryoDeep.copy(alpha = 0.45f),
                    0.55f to VoidObsidian.copy(alpha = 0.96f),
                    1.0f to VoidObsidian,
                ),
            )
            .drawBehind {
                // Subtle surgical grid background
                val step = 40.dp.toPx()
                val gridColor = CryoCyan.copy(alpha = 0.045f)
                var x = step
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                }
                // Moving horizontal CRT telemetry sweep line
                val ly = size.height * scanY
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.5f to CryoCyan.copy(alpha = 0.11f),
                        1f to Color.Transparent,
                    ),
                    topLeft = Offset(0f, ly - 18.dp.toPx()),
                    size = Size(size.width, 36.dp.toPx()),
                )
            }
            .horrorCornerBrackets(
                color = CryoCyan.copy(alpha = 0.42f),
                length = 24.dp,
                strokeWidth = 1.8.dp,
                inset = 12.dp,
            )
            // Absorb taps during loading transition
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .displayCutoutPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 18.dp)
            .testTag("loading_screen"),
    ) {
        // Top header telemetry strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(pulseAlpha)
                        .background(if (pct >= 100) CryoCyan else EmergencyCrimson),
                )
                Text(
                    text = if (pct >= 100) {
                        stringResource(R.string.loading_ready)
                    } else {
                        "RSU ST. JUDE // BANGSAL IV"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp,
                    ),
                    color = if (pct >= 100) CryoCyan else ClinicalBone.copy(alpha = 0.85f),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = null,
                    tint = CryoCyan.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.menu_audio_tip),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                    ),
                    color = MutedAsh,
                )
            }
        }

        // Centerpiece surgical reticle + title + area readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 560.dp)
                .padding(bottom = 26.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(92.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Square)
                    val radius = size.minDimension * 0.44f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Outer dashed-style arc segments
                    drawCircle(
                        color = OxidizedIron.copy(alpha = 0.45f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                    rotate(degrees = radarAngle, pivot = center) {
                        drawArc(
                            color = CryoCyan,
                            startAngle = 0f,
                            sweepAngle = 68f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2f, radius * 2f),
                            style = stroke,
                        )
                        drawArc(
                            color = EmergencyCrimson.copy(alpha = 0.88f),
                            startAngle = 180f,
                            sweepAngle = 44f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2f, radius * 2f),
                            style = stroke,
                        )
                    }
                    // Inner counter-rotating ring
                    val innerR = radius * 0.68f
                    rotate(degrees = -radarAngle * 1.35f, pivot = center) {
                        drawArc(
                            color = TungstenAmber.copy(alpha = 0.55f),
                            startAngle = 90f,
                            sweepAngle = 72f,
                            useCenter = false,
                            topLeft = Offset(center.x - innerR, center.y - innerR),
                            size = Size(innerR * 2f, innerR * 2f),
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                    }
                    // Crosshair ticks
                    val t = 8.dp.toPx()
                    drawLine(CryoCyan.copy(alpha = 0.7f), Offset(center.x - t, center.y), Offset(center.x + t, center.y), 1.2.dp.toPx())
                    drawLine(CryoCyan.copy(alpha = 0.7f), Offset(center.x, center.y - t), Offset(center.x, center.y + t), 1.2.dp.toPx())
                }
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                    ),
                    color = ClinicalBone,
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = titleText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                ),
                color = ClinicalBone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = tacticalShape(4.dp),
                    color = EmergencyCrimson.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, EmergencyCrimson.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = stringResource(R.string.hud_mission_format, state.missionIndex),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = TungstenAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = state.areaName.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        letterSpacing = 1.8.sp,
                    ),
                    color = CryoCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(16.dp))

            // Chamfered Cryo-Tactical Progress Track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(tacticalShape(4.dp))
                    .background(GlassSlate.copy(alpha = 0.85f))
                    .drawBehind {
                        // Subtle progress ticks every 10%
                        for (i in 1..9) {
                            val tx = size.width * (i / 10f)
                            drawLine(
                                color = VoidObsidian.copy(alpha = 0.55f),
                                start = Offset(tx, 0f),
                                end = Offset(tx, size.height),
                                strokeWidth = 1.5f,
                            )
                        }
                    },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(EmergencyCrimson, TungstenAmber, CryoCyan),
                            ),
                        ),
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = stageRes,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "loading_stage_text",
                ) { resId ->
                    Text(
                        text = stringResource(resId),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                        ),
                        color = MutedAsh,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "%03d/100".format(pct),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = CryoCyan,
                )
            }
        }

        // Bottom rotating survival tip dossier card
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 640.dp),
        ) {
            HazardStripeBar(
                color = EmergencyCrimson.copy(alpha = 0.45f),
                height = 3.dp,
                stripeWidth = 6.dp,
                modifier = Modifier.fillMaxWidth(0.32f),
            )
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = tacticalShape(8.dp),
                color = GlassSlate.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, CryoCyan.copy(alpha = 0.34f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = TungstenAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.loading_tip_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                                fontSize = 9.sp,
                            ),
                            color = TungstenAmber,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(selectedTipRes),
                            style = MaterialTheme.typography.bodySmall.copy(
                                lineHeight = 16.sp,
                            ),
                            color = ClinicalBone.copy(alpha = 0.90f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
