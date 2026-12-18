package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.MorgueTeal
import com.example.ui.theme.OxidizedIron
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight Compose post-processing layer: atmospheric vignette, optional animated film grain,
 * directional monster threat edge warning, crimson heartbeat/damage pulse, chromatic edge fringes,
 * hiding locker vent slats, and wake-up eyelid fade.
 */
@Composable
fun PostProcessOverlay(
    tension: Float,
    damageFlash: Float,
    blackoutFlash: Float,
    heartbeatPulse: Float,
    wakeFade: Float,
    isHiding: Boolean,
    jumpscareProgress: Float,
    lowBattery: Boolean,
    filmGrainEnabled: Boolean = true,
    monsterRelativeAngle: Float? = null,
    modifier: Modifier = Modifier,
) {
    var grainTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(filmGrainEnabled) {
        if (!filmGrainEnabled) return@LaunchedEffect
        while (true) {
            delay(85)
            grainTick = (grainTick + 1) and 0xFFFF
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val radius = max(w, h) * 0.70f
        val center = Offset(w * 0.5f, h * 0.5f)

        // Cinematic edge vignette tuned for widescreen landscape
        val vigAlpha = (0.54f + tension * 0.24f + (if (lowBattery) 0.14f else 0f)).coerceIn(0f, 0.90f)
        drawRect(
            brush = Brush.radialGradient(
                0.0f to Color.Transparent,
                0.58f to Color.Transparent,
                0.86f to VoidObsidian.copy(alpha = vigAlpha * 0.62f),
                1.0f to VoidObsidian.copy(alpha = vigAlpha),
                center = center,
                radius = radius,
            ),
        )

        // Directional crimson threat glow along left/right edge when creature stalks off-center
        if (monsterRelativeAngle != null && tension > 0.26f) {
            val side = sin(monsterRelativeAngle) // -1 left, +1 right
            val behind = if (abs(monsterRelativeAngle) > 1.85f) 0.22f else 0f
            val strength = ((tension - 0.22f) * 0.55f + heartbeatPulse * 0.18f + behind).coerceIn(0f, 0.55f)
            if (side < -0.22f) {
                val a = (abs(side) * strength).coerceIn(0f, 0.52f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to EmergencyCrimson.copy(alpha = a),
                        0.20f to Color.Transparent,
                    ),
                )
            } else if (side > 0.22f) {
                val a = (side * strength).coerceIn(0f, 0.52f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.80f to Color.Transparent,
                        1.0f to EmergencyCrimson.copy(alpha = a),
                    ),
                )
            }
        }

        // Crimson heartbeat / damage / jumpscare border pulse
        val bloodAmt = max(damageFlash * 0.78f, (tension * 0.30f + heartbeatPulse * 0.22f)).coerceIn(0f, 0.85f)
        if (bloodAmt > 0.04f) {
            drawRect(
                brush = Brush.radialGradient(
                    0.0f to Color.Transparent,
                    0.50f to Color.Transparent,
                    1.0f to EmergencyCrimson.copy(alpha = bloodAmt),
                    center = center,
                    radius = radius * 0.98f,
                ),
            )
        }

        // Subtle chromatic aberration fringe on high tension / damage / jumpscare
        val chroma = max(damageFlash * 0.22f, max((tension - 0.5f) * 0.26f, jumpscareProgress * 0.35f)).coerceIn(0f, 0.30f)
        if (chroma > 0.02f) {
            drawRect(
                color = EmergencyCrimson.copy(alpha = chroma),
                topLeft = Offset.Zero,
                size = Size(w * 0.018f, h),
            )
            drawRect(
                color = MorgueTeal.copy(alpha = chroma),
                topLeft = Offset(w * 0.982f, 0f),
                size = Size(w * 0.018f, h),
            )
        }

        // Subtle analog film grain flecks (tuned for smooth high-FPS rendering)
        if (filmGrainEnabled) {
            val rng = Random(grainTick * 7919)
            val specks = 72
            val alpha = 0.024f + tension * 0.026f
            for (i in 0 until specks) {
                val gx = rng.nextFloat() * w
                val gy = rng.nextFloat() * h
                val bright = rng.nextBoolean()
                drawRect(
                    color = if (bright) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha * 1.35f),
                    topLeft = Offset(gx, gy),
                    size = Size(2.5f, 2.5f),
                )
            }
            if (tension > 0.62f || damageFlash > 0.15f) {
                val tearAlpha = ((tension - 0.55f) * 0.08f + damageFlash * 0.09f).coerceIn(0f, 0.12f)
                for (i in 0 until 8) {
                    val sy = rng.nextFloat() * h
                    drawLine(
                        color = Color.White.copy(alpha = tearAlpha),
                        start = Offset(0f, sy),
                        end = Offset(w, sy),
                        strokeWidth = 1.5f,
                    )
                }
            }
        }

        // Sudden blackout surge blink
        if (blackoutFlash > 0.02f) {
            drawRect(color = VoidObsidian.copy(alpha = (blackoutFlash * 0.82f).coerceIn(0f, 0.88f)))
        }

        // Locker hiding steel vent louvers framed for landscape
        if (isHiding) {
            drawRect(color = VoidObsidian.copy(alpha = 0.36f))
            val slatCount = 5
            val step = h / slatCount
            for (i in 0 until slatCount) {
                val y = i * step
                val barH = step * 0.44f
                drawRect(
                    color = VoidObsidian.copy(alpha = 0.90f),
                    topLeft = Offset(0f, y),
                    size = Size(w, barH),
                )
                drawLine(
                    color = OxidizedIron.copy(alpha = 0.38f),
                    start = Offset(0f, y + barH),
                    end = Offset(w, y + barH),
                    strokeWidth = 1.5f,
                )
            }
            // Side steel pillar framing
            drawRect(color = VoidObsidian.copy(alpha = 0.88f), topLeft = Offset.Zero, size = Size(w * 0.22f, h))
            drawRect(color = VoidObsidian.copy(alpha = 0.88f), topLeft = Offset(w * 0.78f, 0f), size = Size(w * 0.22f, h))
        }

        // Wake-up eyelid fade & opening bars
        if (wakeFade > 0.01f) {
            drawRect(color = VoidObsidian.copy(alpha = (wakeFade * 0.92f).coerceIn(0f, 0.96f)))
            val lidH = h * 0.5f * wakeFade
            drawRect(color = VoidObsidian, topLeft = Offset.Zero, size = Size(w, lidH))
            drawRect(color = VoidObsidian, topLeft = Offset(0f, h - lidH), size = Size(w, lidH))
        }
    }
}
