package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.game.model.ScareVariant
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-impact photorealistic jumpscare & dynamic micro-scare overlay.
 * Renders multi-variant choreography (violent lunge zoom, RGB glitch snap, double-flash fakeout,
 * and feathered left/right edge peeks) using the bundled photorealistic ghost portraits.
 */
@Composable
fun JumpscareOverlay(
    isFatal: Boolean,
    fatalProgress: Float,
    fatalVariant: ScareVariant,
    microVariant: ScareVariant,
    microProgress: Float,
    modifier: Modifier = Modifier,
) {
    val active = isFatal || (microVariant != ScareVariant.NONE && microVariant != ScareVariant.CORRIDOR_FLASH)
    if (!active) return

    val p = (if (isFatal) fatalProgress else microProgress).coerceIn(0f, 1f)
    val variant = if (isFatal) fatalVariant else microVariant

    val resId = when (variant) {
        ScareVariant.SIDE_PEEK_LEFT, ScareVariant.SIDE_PEEK_RIGHT -> R.drawable.img_ghost_lunge_1797608437290
        else -> R.drawable.img_ghost_jumpscare_1797608437181
    }

    // Visibility envelope per variant so timing and rhythm stay unpredictable
    val alphaEnv = when (variant) {
        ScareVariant.DOUBLE_FLASH -> when {
            p < 0.08f -> p / 0.08f
            p < 0.30f -> 0.96f
            p < 0.44f -> 0.06f // brutal brief blackout fakeout
            p < 0.78f -> 1.0f
            else -> ((1f - p) / 0.22f).coerceIn(0f, 1f)
        }
        ScareVariant.GLITCH_SNAP -> {
            val chop = if (((p * 18f).toInt() % 3) == 1 && !isFatal) 0.35f else 1.0f
            val env = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            (env * 1.4f * chop).coerceIn(0f, 1f)
        }
        ScareVariant.SIDE_PEEK_LEFT, ScareVariant.SIDE_PEEK_RIGHT -> {
            val snapIn = (p / 0.16f).coerceIn(0f, 1f)
            val snapOut = ((1f - p) / 0.32f).coerceIn(0f, 1f)
            (snapIn * snapOut).coerceIn(0f, 0.96f)
        }
        else -> {
            val rise = (p / 0.10f).coerceIn(0f, 1f)
            val fall = if (p > 0.84f) ((1f - p) / 0.16f) else 1f
            (rise * fall).coerceIn(0f, 1f)
        }
    }

    val shakeX = sin(p * 145f) * (if (isFatal) 28f else 18f) * (1f - p * 0.35f)
    val shakeY = cos(p * 172f) * (if (isFatal) 22f else 14f) * (1f - p * 0.35f)
    val tiltDeg = sin(p * 88f) * (if (isFatal) 6.5f else 4.2f)
    val strobe = if (((p * 32f).toInt() % 2) == 0) 1f else 0f

    val isSidePeek = variant == ScareVariant.SIDE_PEEK_LEFT || variant == ScareVariant.SIDE_PEEK_RIGHT

    Box(modifier = modifier.fillMaxSize()) {
        if (!isSidePeek) {
            // Sudden pitch-black / crimson-strobe backdrop for lethal or glitch/double-flash scares
            val bgAlpha = if (isFatal) 0.96f else (alphaEnv * 0.86f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = bgAlpha)),
            )

            val scale = when (variant) {
                ScareVariant.DOUBLE_FLASH -> if (p > 0.44f) 1.24f + (p - 0.44f) * 0.42f else 1.04f + p * 0.25f
                ScareVariant.GLITCH_SNAP -> 1.12f + p * 0.38f
                else -> 0.98f + p * 0.54f
            }
            val splitPx = if (variant == ScareVariant.GLITCH_SNAP || strobe > 0.5f) (if (isFatal) 22f else 16f) else 9f
            val painter = painterResource(resId)

            // Chromatic aberration RGB ghost split layers
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(Color(0xFFFF2424), BlendMode.Modulate),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = shakeX - splitPx
                        translationY = shakeY
                        rotationZ = tiltDeg
                        alpha = alphaEnv * 0.42f
                    },
            )
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(Color(0xFF3CEBFF), BlendMode.Modulate),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = shakeX + splitPx
                        translationY = -shakeY * 0.4f
                        rotationZ = tiltDeg
                        alpha = alphaEnv * 0.30f
                    },
            )
            // Main ultra-sharp photorealistic ghost face
            Image(
                painter = painter,
                contentDescription = stringResource(R.string.cd_ghost_scare),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = shakeX
                        translationY = shakeY
                        rotationZ = tiltDeg
                        alpha = alphaEnv
                    },
            )
        } else {
            // Sudden feathered side-peek snapping in from the left or right shadow edge
            val fromLeft = variant == ScareVariant.SIDE_PEEK_LEFT
            val slide = sin((p * 1.15f).coerceAtMost(1f) * (PI.toFloat() * 0.5f))
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = alphaEnv * 0.34f)),
            )
            Image(
                painter = painterResource(resId),
                contentDescription = stringResource(R.string.cd_ghost_scare),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxHeight(0.96f)
                    .fillMaxWidth(0.56f)
                    .align(if (fromLeft) Alignment.BottomStart else Alignment.BottomEnd)
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        scaleX = (if (fromLeft) 1.08f else -1.08f)
                        scaleY = 1.08f + p * 0.08f
                        translationX = (if (fromLeft) -160f * (1f - slide) else 160f * (1f - slide)) + shakeX * 0.6f
                        translationY = shakeY * 0.6f
                        rotationZ = if (fromLeft) 7f + tiltDeg else -7f + tiltDeg
                        alpha = alphaEnv
                    }
                    .drawWithContent {
                        drawContent()
                        // Soft radial fade mask so the black portrait edge melts invisibly into the 3D hospital
                        drawRect(
                            brush = Brush.radialGradient(
                                0.0f to Color.White,
                                0.55f to Color.White,
                                0.92f to Color.Transparent,
                                center = Offset(size.width * 0.48f, size.height * 0.46f),
                                radius = maxOf(size.width, size.height) * 0.62f,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            )
        }

        // Scanline VHS tear + harsh crimson/white strobe flash
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineStep = 6f
            var y = (p * 37f) % lineStep
            while (y < size.height) {
                drawLine(Color.Black.copy(alpha = 0.24f * alphaEnv), Offset(0f, y), Offset(size.width, y), 2f)
                y += lineStep
            }
            if (isFatal) {
                if (p < 0.08f) {
                    drawRect(Color.White.copy(alpha = (1f - p / 0.08f) * 0.58f))
                }
                drawRect(Color(0xFFD91E18).copy(alpha = strobe * 0.24f * alphaEnv))
                if (p > 0.86f) {
                    drawRect(Color.Black.copy(alpha = ((p - 0.86f) / 0.14f).coerceIn(0f, 1f)))
                }
            } else if (p < 0.14f && !isSidePeek) {
                drawRect(Color(0xFFFF382E).copy(alpha = (1f - p / 0.14f) * 0.32f))
            }
        }
    }
}
