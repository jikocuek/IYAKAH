package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AirlineSeatReclineNormal
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BioGreen
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.VoidObsidian
import kotlin.math.hypot

@Composable
fun FirstPersonTouchControls(
    hasFlashlight: Boolean,
    flashlightOn: Boolean,
    flashlightFocused: Boolean,
    crouching: Boolean,
    sprinting: Boolean,
    isHiding: Boolean,
    health: Float,
    battery: Float,
    medkitCount: Int,
    batteryCount: Int,
    onMove: (Float, Float) -> Unit,
    onLookDrag: (Float, Float) -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleBeam: () -> Unit,
    onToggleCrouch: () -> Unit,
    onSprintChanged: (Boolean) -> Unit,
    onQuickTurn: () -> Unit,
    onQuickHeal: () -> Unit,
    onQuickRecharge: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Full-screen touch-look drag surface (handles whichever pointer touches outside buttons/joystick)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) break
                            val delta = change.positionChange()
                            if (delta != Offset.Zero) {
                                onLookDrag(delta.x, delta.y)
                                change.consume()
                            }
                        }
                    }
                },
        )

        // Bottom-left virtual joystick (landscape thumb ergonomics, cutout & nav-bar safe)
        if (!isHiding) {
            VirtualJoystick(
                sprinting = sprinting,
                onMove = onMove,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .displayCutoutPadding()
                    .navigationBarsPadding()
                    .padding(start = 22.dp, bottom = 18.dp),
            )
        }

        // Bottom-right ergonomic FPS action cluster (all >= 48.dp touch targets)
        if (!isHiding) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .displayCutoutPadding()
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 18.dp),
            ) {
                // Contextual quick-use consumables when health/battery gets low
                val showMed = medkitCount > 0 && health < 80f
                val showBat = hasFlashlight && batteryCount > 0 && battery < 45f
                AnimatedVisibility(
                    visible = showMed || showBat,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showMed) {
                            QuickConsumableChip(
                                icon = Icons.Default.MedicalServices,
                                label = stringResource(R.string.hud_quick_medkit, medkitCount),
                                contentDescription = stringResource(R.string.cd_quick_medkit),
                                accent = if (health < 50f) MaterialTheme.colorScheme.secondary else BioGreen,
                                onClick = onQuickHeal,
                                testTag = "quick_medkit_button",
                            )
                        }
                        if (showBat) {
                            QuickConsumableChip(
                                icon = Icons.Default.BatteryChargingFull,
                                label = stringResource(R.string.hud_quick_battery, batteryCount),
                                contentDescription = stringResource(R.string.cd_quick_battery),
                                accent = MaterialTheme.colorScheme.primary,
                                onClick = onQuickRecharge,
                                testTag = "quick_battery_button",
                            )
                        }
                    }
                }

                // Flashlight controls row
                if (hasFlashlight) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onToggleBeam,
                            shape = RoundedCornerShape(10.dp),
                            color = if (flashlightFocused) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
                            else GlassSlate.copy(alpha = 0.78f),
                            border = BorderStroke(
                                1.1.dp,
                                if (flashlightFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("beam_mode_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ZoomIn,
                                    contentDescription = stringResource(R.string.cd_beam_mode),
                                    tint = if (flashlightFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(if (flashlightFocused) R.string.hud_beam_focus else R.string.hud_beam_wide),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (flashlightFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        TactileCircleButton(
                            icon = if (flashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                            contentDescription = stringResource(R.string.cd_flashlight),
                            active = flashlightOn,
                            activeColor = MaterialTheme.colorScheme.primary,
                            onClick = onToggleFlashlight,
                            testTag = "flashlight_button",
                            buttonSize = 54.dp,
                        )
                    }
                }

                // Bottom row: 180° Quick-Turn, Crouch, Sprint (hold)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Surface(
                        onClick = onQuickTurn,
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("quick_turn_button"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(GlassSlate.copy(alpha = 0.82f), VoidObsidian.copy(alpha = 0.88f)),
                                    ),
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.cd_quick_turn),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = stringResource(R.string.hud_quick_turn),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 9.sp, letterSpacing = 0.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    TactileCircleButton(
                        icon = if (crouching) Icons.Default.AirlineSeatReclineNormal else Icons.Default.AccessibilityNew,
                        contentDescription = stringResource(R.string.cd_crouch),
                        active = crouching,
                        activeColor = MaterialTheme.colorScheme.tertiary,
                        onClick = onToggleCrouch,
                        testTag = "crouch_button",
                        buttonSize = 52.dp,
                    )

                    TactileHoldButton(
                        icon = Icons.Default.DirectionsRun,
                        contentDescription = stringResource(R.string.cd_sprint),
                        active = sprinting,
                        activeColor = MaterialTheme.colorScheme.primary,
                        onHeldChanged = onSprintChanged,
                        testTag = "sprint_button",
                        buttonSize = 58.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickConsumableChip(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = GlassSlate.copy(alpha = 0.88f),
        border = BorderStroke(1.25.dp, accent),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    sprinting: Boolean,
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizeDp = 122.dp
    val maxRadiusPx = with(LocalDensity.current) { 42.dp.toPx() }
    var knob by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }

    val ringColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)
    val sprintArcColor = if (sprinting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f)
    val knobColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
    else MaterialTheme.colorScheme.primary.copy(alpha = 0.58f)
    val bgColor = MaterialTheme.colorScheme.surface.copy(alpha = if (active) 0.54f else 0.36f)
    val cd = stringResource(R.string.cd_joystick)

    Box(
        modifier = modifier
            .size(sizeDp)
            .testTag("virtual_joystick")
            .semantics { contentDescription = cd }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    active = true
                    var cur = clampOffset(down.position - center, maxRadiusPx)
                    knob = cur
                    onMove(cur.x / maxRadiusPx, -cur.y / maxRadiusPx)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (!change.pressed) break
                            cur = clampOffset(change.position - center, maxRadiusPx)
                            knob = cur
                            onMove(cur.x / maxRadiusPx, -cur.y / maxRadiusPx)
                        }
                    } finally {
                        active = false
                        knob = Offset.Zero
                        onMove(0f, 0f)
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.45f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(GlassSlate.copy(alpha = if (active) 0.64f else 0.44f), VoidObsidian.copy(alpha = if (active) 0.82f else 0.60f)),
                    center = c,
                    radius = r,
                ),
                radius = r,
                center = c,
            )
            drawCircle(color = ringColor, radius = r, center = c, style = Stroke(width = 1.6.dp.toPx()))
            // Inner guide ring
            drawCircle(
                color = ringColor.copy(alpha = 0.25f),
                radius = r * 0.55f,
                center = c,
                style = Stroke(width = 1.dp.toPx()),
            )
            // Soft outer glow arc when sprinting
            val arcR = r + 4.dp.toPx()
            if (sprinting) {
                drawArc(
                    color = sprintArcColor.copy(alpha = 0.34f),
                    startAngle = -130f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(c.x - arcR, c.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            // Auto-sprint threshold arc at top
            drawArc(
                color = sprintArcColor,
                startAngle = -126f,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(c.x - arcR, c.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
            // Directional cross hairlines
            val tick = 9.dp.toPx()
            val inset = 4.dp.toPx()
            drawLine(ringColor, Offset(c.x, c.y - r + inset), Offset(c.x, c.y - r + inset + tick), strokeWidth = 2f)
            drawLine(ringColor, Offset(c.x, c.y + r - inset - tick), Offset(c.x, c.y + r - inset), strokeWidth = 2f)
            drawLine(ringColor, Offset(c.x - r + inset, c.y), Offset(c.x - r + inset + tick, c.y), strokeWidth = 2f)
            drawLine(ringColor, Offset(c.x + r - inset - tick, c.y), Offset(c.x + r - inset, c.y), strokeWidth = 2f)
            // 3D radial-gradient thumb knob + glowing core dot
            val knobCenter = c + knob
            val knobR = 20.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = if (active) 0.52f else 0.28f), knobColor, bgColor.copy(alpha = 0.90f)),
                    center = knobCenter - Offset(knobR * 0.25f, knobR * 0.28f),
                    radius = knobR * 1.15f,
                ),
                radius = knobR,
                center = knobCenter,
            )
            drawCircle(
                color = GlassHighlight,
                radius = knobR,
                center = knobCenter,
                style = Stroke(width = 1.4.dp.toPx()),
            )
            drawCircle(
                color = if (active) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.42f),
                radius = 3.2.dp.toPx(),
                center = knobCenter,
            )
        }
    }
}

private fun clampOffset(o: Offset, maxR: Float): Offset {
    val d = hypot(o.x, o.y)
    return if (d <= maxR || d < 0.001f) o else Offset(o.x / d * maxR, o.y / d * maxR)
}

@Composable
private fun TactileCircleButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String,
    buttonSize: Dp = 54.dp,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(if (active) 1.75.dp else 1.25.dp, if (active) activeColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
        modifier = Modifier
            .size(buttonSize)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        if (active) {
                            listOf(activeColor.copy(alpha = 0.36f), GlassSlate.copy(alpha = 0.86f))
                        } else {
                            listOf(GlassSlate.copy(alpha = 0.80f), VoidObsidian.copy(alpha = 0.88f))
                        },
                    ),
                ),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) activeColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                modifier = Modifier.size(23.dp),
            )
        }
    }
}

@Composable
private fun TactileHoldButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    onHeldChanged: (Boolean) -> Unit,
    testTag: String,
    buttonSize: Dp = 58.dp,
) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(if (active) 1.85.dp else 1.35.dp, if (active) activeColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
        modifier = Modifier
            .size(buttonSize)
            .testTag(testTag)
            .semantics { this.contentDescription = contentDescription }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    onHeldChanged(true)
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            ch.consume()
                            if (!ch.pressed) break
                        }
                    } finally {
                        onHeldChanged(false)
                    }
                }
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        if (active) {
                            listOf(activeColor.copy(alpha = 0.40f), GlassSlate.copy(alpha = 0.86f))
                        } else {
                            listOf(GlassSlate.copy(alpha = 0.80f), VoidObsidian.copy(alpha = 0.88f))
                        },
                    ),
                ),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) activeColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                modifier = Modifier.size(25.dp),
            )
        }
    }
}
