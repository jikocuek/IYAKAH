package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.LoadingTransition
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
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** Total length of the cinematic loading sequence. */
private const val LOADING_TOTAL_MS = 3900

private const val TWO_PI = 6.2831855f
private const val BAR_FRACTION = 0.14f

private val EaseOutQuint: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val EaseInOutCubic: Easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

/** Maps master timeline [t] (0..1) to a clamped, eased 0..1 value between [from] and [to]. */
private fun seg(t: Float, from: Float, to: Float, easing: Easing = EaseOutQuint): Float {
    if (t <= from) return 0f
    if (t >= to) return 1f
    return easing.transform((t - from) / (to - from))
}

/** Global fade of every foreground element while the whole sequence dissolves into gameplay. */
private fun outroFade(t: Float): Float = 1f - seg(t, 0.86f, 0.96f, LinearEasing)

/** Short, hard film-projector flickers right after the title hits. */
private fun titleFlicker(t: Float): Float = when {
    t in 0.455f..0.470f -> 0.25f
    t in 0.490f..0.502f -> 0.55f
    t in 0.620f..0.628f -> 0.72f
    else -> 1f
}

private fun Modifier.timelineReveal(
    t: () -> Float,
    from: Float,
    to: Float,
    riseDp: Float = 12f,
): Modifier = graphicsLayer {
    val time = t()
    val p = seg(time, from, to)
    alpha = p * outroFade(time)
    translationY = (1f - p) * riseDp * density
}

/**
 * Trailer-style loading sequence. One master timeline drives everything (letterbox bars sliding in,
 * ash drifting through the scene, a slow camera push-in, the chapter title slamming in with a
 * projector flicker and a crimson light sweep, then a dissolve into gameplay).
 *
 * All animated values are read inside draw / graphicsLayer lambdas, so the screen never
 * recomposes per frame and stays smooth on top of the live 3D viewport.
 */
@Composable
fun LoadingScreen(
    state: LoadingTransition,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeline = remember(state) { Animatable(0f) }
    val currentOnFinished by rememberUpdatedState(onFinished)

    LaunchedEffect(state) {
        timeline.animateTo(1f, animationSpec = tween(LOADING_TOTAL_MS, easing = LinearEasing))
        currentOnFinished()
    }

    val t: () -> Float = remember(timeline) { { timeline.value } }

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
    val dust = remember(state.seed) {
        val rnd = Random(state.seed)
        List(34) {
            DustMote(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                radiusDp = 0.5f + rnd.nextFloat() * 1.4f,
                speed = 0.20f + rnd.nextFloat() * 0.55f,
                phase = rnd.nextFloat() * TWO_PI,
                alpha = 0.12f + rnd.nextFloat() * 0.30f,
            )
        }
    }

    val titleText = stringResource(
        if (state.isContinue) R.string.loading_title_continue else R.string.loading_title_new,
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .testTag("loading_screen"),
    ) {
        val barHeight = maxHeight * BAR_FRACTION

        // 1. Backdrop: fades from black to a darkened live 3D scene, crimson veil, vignette.
        Box(Modifier.fillMaxSize().drawBehind { drawBackdrop(t()) })

        // 2. Drifting ash / dust motes + crimson light sweep.
        Box(Modifier.fillMaxSize().drawBehind { drawDust(t(), dust, density) })

        // 3. Centered chapter title with slow camera push-in.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    val s = 0.93f + 0.12f * t()
                    scaleX = s
                    scaleY = s
                },
        ) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 4.sp,
                ),
                color = EmergencyCrimson.copy(alpha = 0.95f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.timelineReveal(t, 0.14f, 0.30f, riseDp = 10f),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = state.areaName.uppercase(),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = CinzelFontFamily,
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    letterSpacing = 6.sp,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = EmergencyCrimson.copy(alpha = 0.50f),
                        offset = Offset(0f, 3f),
                        blurRadius = 24f,
                    ),
                ),
                color = ClinicalBone,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    val time = t()
                    val p = seg(time, 0.20f, 0.42f)
                    alpha = p * titleFlicker(time) * outroFade(time)
                    scaleX = 1.10f - 0.10f * p
                    translationY = (1f - p) * 14f * density
                },
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(1.5.dp)
                    .graphicsLayer {
                        val time = t()
                        val p = seg(time, 0.32f, 0.54f)
                        scaleX = p
                        alpha = p * outroFade(time)
                    }
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, EmergencyCrimson, Color.Transparent),
                        ),
                    ),
            )
        }

        // 4. Survival tip above the bottom letterbox bar.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 32.dp)
                .padding(bottom = barHeight + 12.dp)
                .timelineReveal(t, 0.50f, 0.66f, riseDp = 8f),
        ) {
            Text(
                text = stringResource(R.string.loading_tip_label),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = CinzelFontFamily,
                    fontSize = 9.sp,
                    letterSpacing = 3.sp,
                ),
                color = TungstenAmber.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(selectedTipRes),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                ),
                color = ClinicalBone.copy(alpha = 0.84f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 5. Cinematic letterbox bars.
        Box(Modifier.fillMaxSize().drawBehind { drawLetterbox(t()) })

        // 6. Top bar content: studio mark + chapter counter.
        TopBarContent(
            t = t,
            missionIndex = state.missionIndex,
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(barHeight),
        )

        // 7. Bottom bar content: progress timeline, stage line, counter.
        BottomBarContent(
            t = t,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(barHeight),
        )
    }
}

@Composable
private fun TopBarContent(
    t: () -> Float,
    missionIndex: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .displayCutoutPadding()
            .padding(horizontal = 24.dp)
            .timelineReveal(t, 0.12f, 0.26f, riseDp = -6f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .graphicsLayer {
                        // Camera "REC" blink, 2 blinks per second of the sequence.
                        val blink = if (((t() * LOADING_TOTAL_MS / 1000f) * 2f).toInt() % 2 == 0) 1f else 0.25f
                        alpha = blink
                    }
                    .background(EmergencyCrimson, CircleShape),
            )
            Text(
                text = "${stringResource(R.string.developer_name).uppercase()} · ${stringResource(R.string.game_title_display)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = CinzelFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 2.6.sp,
                ),
                color = ClinicalBone.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = stringResource(R.string.hud_mission_format, missionIndex),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = IbmPlexMonoFontFamily,
                fontSize = 10.sp,
                letterSpacing = 2.sp,
            ),
            color = MutedAsh.copy(alpha = 0.90f),
            maxLines = 1,
        )
    }
}

@Composable
private fun BottomBarContent(
    t: () -> Float,
    modifier: Modifier = Modifier,
) {
    // Integer percent and stage only change ~100x / 5x, so only this small subtree recomposes.
    val pct by remember(t) {
        derivedStateOf { (seg(t(), 0.10f, 0.88f, EaseInOutCubic) * 100f).toInt().coerceIn(0, 100) }
    }
    val stageRes by remember(t) {
        derivedStateOf {
            when {
                pct < 24 -> R.string.loading_stage_1
                pct < 48 -> R.string.loading_stage_2
                pct < 74 -> R.string.loading_stage_3
                pct < 96 -> R.string.loading_stage_4
                else -> R.string.loading_stage_5
            }
        }
    }

    Box(modifier = modifier) {
        // Film-timeline hairline along the top edge of the bottom bar.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(2.dp)
                .timelineReveal(t, 0.10f, 0.22f, riseDp = 0f)
                .drawBehind {
                    drawRect(OxidizedIron.copy(alpha = 0.40f))
                    val p = seg(t(), 0.10f, 0.88f, EaseInOutCubic)
                    if (p > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    EmergencyCrimson.copy(alpha = 0.70f),
                                    EmergencyCrimson,
                                    ClinicalBone,
                                ),
                                startX = 0f,
                                endX = size.width,
                            ),
                            size = Size(size.width * p, size.height),
                        )
                    }
                },
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .timelineReveal(t, 0.12f, 0.26f, riseDp = 6f),
        ) {
            Crossfade(
                targetState = stageRes,
                animationSpec = tween(260),
                label = "loading_stage_text",
                modifier = Modifier.weight(1f, fill = false),
            ) { resId ->
                Text(
                    text = stringResource(resId),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 11.sp,
                        letterSpacing = 0.6.sp,
                    ),
                    color = MutedAsh.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.size(16.dp))
            Text(
                text = "%03d%%".format(Locale.US, pct),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                ),
                color = if (pct >= 100) ClinicalBone else MutedAsh.copy(alpha = 0.92f),
                maxLines = 1,
            )
        }
    }
}

private class DustMote(
    val x: Float,
    val y: Float,
    val radiusDp: Float,
    val speed: Float,
    val phase: Float,
    val alpha: Float,
)

private fun DrawScope.drawBackdrop(t: Float) {
    val out = seg(t, 0.90f, 1.0f, LinearEasing)
    val intro = seg(t, 0.04f, 0.30f)

    // Black -> darkened live 3D scene -> fully transparent (dissolve into gameplay).
    val darkness = (1f - 0.42f * intro) * (1f - out)
    drawRect(VoidObsidian.copy(alpha = darkness.coerceIn(0f, 1f)))

    // Breathing crimson veil in the middle.
    val breathe = 0.26f + 0.08f * sin(t * TWO_PI * 3f)
    val veilAlpha = (breathe * intro * (1f - out)).coerceIn(0f, 1f)
    drawRect(
        Brush.radialGradient(
            colors = listOf(DeepCrimsonVeil.copy(alpha = veilAlpha), Color.Transparent),
            center = center,
            radius = size.maxDimension * 0.6f,
        ),
    )

    // Dark reading band behind the title so it stays legible over the 3D scene.
    val bandAlpha = 0.50f * intro * (1f - out)
    drawRect(
        Brush.verticalGradient(
            0.18f to Color.Transparent,
            0.50f to VoidObsidian.copy(alpha = bandAlpha),
            0.82f to Color.Transparent,
        ),
    )

    // Edge vignette.
    drawRect(
        Brush.radialGradient(
            0.55f to Color.Transparent,
            1.0f to VoidObsidian.copy(alpha = 0.85f * (1f - out)),
            center = center,
            radius = size.maxDimension * 0.75f,
        ),
    )
}

private fun DrawScope.drawDust(t: Float, motes: List<DustMote>, density: Float) {
    val fade = seg(t, 0.08f, 0.28f) * outroFade(t)
    if (fade > 0f) {
        for (m in motes) {
            val yy = (((m.y - t * m.speed * 0.6f) % 1f) + 1f) % 1f
            val xx = m.x + sin(t * 6f + m.phase) * 0.012f
            drawCircle(
                color = ClinicalBone.copy(alpha = (m.alpha * fade).coerceIn(0f, 1f)),
                radius = m.radiusDp * density,
                center = Offset(xx * size.width, yy * size.height),
            )
        }
    }

    // Crimson light sweep crossing the frame right as the title lands.
    val sweepT = ((t - 0.40f) / 0.20f).coerceIn(0f, 1f)
    if (sweepT in 0.001f..0.999f) {
        val w = size.width * 0.34f
        val x = -w + (size.width + 2f * w) * EaseInOutCubic.transform(sweepT)
        val peak = sin(sweepT * (TWO_PI / 2f)) * 0.20f * outroFade(t)
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, EmergencyCrimson.copy(alpha = peak), Color.Transparent),
                startX = x - w / 2f,
                endX = x + w / 2f,
            ),
            topLeft = Offset(x - w / 2f, 0f),
            size = Size(w, size.height),
        )
    }

    // Impact flash at the moment of the title hit.
    val impact = (1f - abs(t - 0.44f) / 0.025f).coerceIn(0f, 1f)
    if (impact > 0f) {
        drawRect(EmergencyCrimson.copy(alpha = 0.16f * impact))
    }
}

private fun DrawScope.drawLetterbox(t: Float) {
    val open = seg(t, 0.0f, 0.14f) * (1f - seg(t, 0.90f, 1.0f))
    val h = size.height * BAR_FRACTION * open
    if (h <= 0f) return
    drawRect(VoidObsidian, topLeft = Offset.Zero, size = Size(size.width, h))
    drawRect(VoidObsidian, topLeft = Offset(0f, size.height - h), size = Size(size.width, h))
}
