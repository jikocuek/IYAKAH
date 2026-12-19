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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OxidizedIron
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TungstenAmber
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay

/**
 * Minimal, chilling survival horror loading screen: pure pitch charcoal with creeping crimson
 * vignette, imposing Cinzel serif chapter title, hairline bleeding progress bar, and quiet tip.
 */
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
        overlayAlpha.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing))
        progress.animateTo(0.28f, animationSpec = tween(280, easing = FastOutSlowInEasing))
        delay(60)
        progress.animateTo(0.60f, animationSpec = tween(320, easing = FastOutSlowInEasing))
        delay(70)
        progress.animateTo(0.86f, animationSpec = tween(300, easing = FastOutSlowInEasing))
        delay(60)
        progress.animateTo(1.0f, animationSpec = tween(240, easing = FastOutSlowInEasing))
        delay(180)
        overlayAlpha.animateTo(0f, animationSpec = tween(280, easing = LinearEasing))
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

    val pulse = rememberInfiniteTransition(label = "loading_horror_pulse")
    val mistAlpha by pulse.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mist_alpha",
    )
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dot_alpha",
    )

    val titleText = stringResource(
        if (state.isContinue) R.string.loading_title_continue else R.string.loading_title_new,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .background(VoidObsidian)
            // Soft creeping crimson mist near bottom edge
            .background(
                Brush.radialGradient(
                    0.0f to DeepCrimsonVeil.copy(alpha = mistAlpha),
                    0.68f to VoidObsidian.copy(alpha = 0.96f),
                    1.0f to VoidObsidian,
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .displayCutoutPadding()
            .navigationBarsPadding()
            .padding(horizontal = 36.dp, vertical = 22.dp)
            .testTag("loading_screen"),
    ) {
        // Subtle center location & chapter title
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 520.dp)
                .padding(bottom = 18.dp),
        ) {
            Text(
                text = "${titleText} · ${stringResource(R.string.hud_mission_format, state.missionIndex)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 3.2.sp,
                ),
                color = EmergencyCrimson.copy(alpha = 0.90f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.areaName.uppercase(),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = CinzelFontFamily,
                    fontSize = 30.sp,
                    letterSpacing = 6.sp,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = EmergencyCrimson.copy(alpha = 0.42f),
                        offset = Offset(0f, 3f),
                        blurRadius = 22f,
                    ),
                ),
                color = ClinicalBone,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(22.dp))

            // Thin bleeding crimson-to-bone progress hairline
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(2.5.dp)
                    .background(OxidizedIron.copy(alpha = 0.36f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(EmergencyCrimson.copy(alpha = 0.72f), EmergencyCrimson, ClinicalBone),
                            ),
                        ),
                )
            }
            Spacer(Modifier.height(10.dp))
            AnimatedContent(
                targetState = stageRes,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "loading_stage_text",
            ) { resId ->
                Text(
                    text = stringResource(resId),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 0.6.sp,
                    ),
                    color = MutedAsh.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Classic bottom survival tip separated by delicate fading bone hairline
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(0.8.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, OxidizedIron.copy(alpha = 0.75f), Color.Transparent),
                        ),
                    ),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.loading_tip_label),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = CinzelFontFamily,
                    fontSize = 9.sp,
                    letterSpacing = 2.8.sp,
                ),
                color = TungstenAmber.copy(alpha = 0.80f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(selectedTipRes),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                ),
                color = ClinicalBone.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Minimal bottom-right pulsing crimson dot + percent
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(dotAlpha)
                    .background(if (pct >= 100) ClinicalBone else EmergencyCrimson, CircleShape),
            )
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.4.sp,
                ),
                color = MutedAsh.copy(alpha = 0.85f),
            )
        }
    }
}
