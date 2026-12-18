package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirlineSeatReclineNormal
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.DocumentDef
import com.example.game.model.HospitalLore
import com.example.ui.components.HazardStripeBar
import com.example.ui.components.HorrorGlassPanel
import com.example.ui.components.horrorCornerBrackets
import com.example.ui.components.tacticalShape
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CryoCyan
import com.example.ui.theme.DeepCrimsonVeil
import com.example.ui.theme.GlassSlate
import com.example.ui.theme.VoidObsidian

private data class ControlGuideItem(
    val icon: ImageVector,
    val titleRes: Int,
    val descRes: Int,
)

@Composable
fun ControlsOverlay(onClose: () -> Unit) {
    val items = listOf(
        ControlGuideItem(Icons.Default.OpenWith, R.string.controls_move_title, R.string.controls_move_desc),
        ControlGuideItem(Icons.Default.PanTool, R.string.controls_look_title, R.string.controls_look_desc),
        ControlGuideItem(Icons.Default.TouchApp, R.string.controls_interact_title, R.string.controls_interact_desc),
        ControlGuideItem(Icons.Default.FlashlightOn, R.string.controls_flash_title, R.string.controls_flash_desc),
        ControlGuideItem(Icons.Default.AirlineSeatReclineNormal, R.string.controls_crouch_title, R.string.controls_crouch_desc),
        ControlGuideItem(Icons.Default.DirectionsRun, R.string.controls_sprint_title, R.string.controls_sprint_desc),
        ControlGuideItem(Icons.Default.MedicalServices, R.string.controls_quick_title, R.string.controls_quick_desc),
        ControlGuideItem(Icons.Default.MeetingRoom, R.string.controls_hide_title, R.string.controls_hide_desc),
    )

    OverlayBackdrop(onDismiss = onClose) {
        HorrorGlassPanel(
            shape = tacticalShape(16.dp),
            bracketColor = CryoCyan.copy(alpha = 0.40f),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 740.dp)
                .fillMaxHeight(0.92f)
                .testTag("controls_modal"),
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                OverlayHeader(title = stringResource(R.string.controls_title), onClose = onClose)
                Text(
                    text = stringResource(R.string.controls_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(10.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    items.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { item ->
                                ControlGuideCard(item = item, modifier = Modifier.weight(1f))
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlGuideCard(item: ControlGuideItem, modifier: Modifier = Modifier) {
    Surface(
        shape = tacticalShape(9.dp),
        color = GlassSlate.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(11.dp),
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(item.titleRes),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(item.descRes),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun CreditsOverlay(onClose: () -> Unit) {
    OverlayBackdrop(onDismiss = onClose) {
        HorrorGlassPanel(
            shape = tacticalShape(16.dp),
            bracketColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f),
            accentRailColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .fillMaxHeight(0.90f)
                .testTag("credits_modal"),
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                OverlayHeader(title = stringResource(R.string.credits_title), onClose = onClose)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    // Left spotlight card for jiko
                    Surface(
                        shape = tacticalShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(0.82f)
                            .fillMaxHeight()
                            .horrorCornerBrackets(
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                                length = 10.dp,
                                inset = 5.dp,
                            ),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to DeepCrimsonVeil.copy(alpha = 0.65f),
                                        1.0f to VoidObsidian,
                                    ),
                                )
                                .padding(16.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.developer_by_label),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.developer_name),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontSize = 24.sp,
                                    letterSpacing = 4.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(10.dp))
                            HazardStripeBar(
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f),
                                height = 4.dp,
                                modifier = Modifier.width(96.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.game_title_display),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "${stringResource(R.string.game_version)} • ${stringResource(R.string.game_platform_note)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.credits_dev_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    // Right scrollable credits list
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1.18f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = stringResource(R.string.credits_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                        HospitalLore.creditsEntries.forEachIndexed { idx, (role, value) ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(role, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                            if (idx < HospitalLore.creditsEntries.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentOverlay(
    document: DocumentDef,
    onClose: () -> Unit,
) {
    OverlayBackdrop(onDismiss = onClose) {
        HorrorGlassPanel(
            shape = tacticalShape(16.dp),
            borderColor = CryoCyan.copy(alpha = 0.65f),
            bracketColor = CryoCyan.copy(alpha = 0.42f),
            accentRailColor = CryoCyan.copy(alpha = 0.85f),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .fillMaxHeight(0.94f)
                .testTag("document_modal"),
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                OverlayHeader(title = document.title, onClose = onClose)
                Text(document.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(6.dp))
                HazardStripeBar(color = CryoCyan.copy(alpha = 0.45f), height = 3.dp)
                Spacer(Modifier.height(10.dp))

                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val splitXray = document.hasXrayImage && maxWidth >= 460.dp
                    if (splitXray) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(R.drawable.img_dossier_xray_1797601381172),
                                contentDescription = stringResource(R.string.cd_xray_art),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(0.82f)
                                    .fillMaxHeight()
                                    .clip(tacticalShape(10.dp)),
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1.18f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                Text(
                                    text = document.body,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            if (document.hasXrayImage) {
                                Image(
                                    painter = painterResource(R.drawable.img_dossier_xray_1797601381172),
                                    contentDescription = stringResource(R.string.cd_xray_art),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(tacticalShape(10.dp)),
                                )
                            }
                            Text(
                                text = document.body,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onClose,
                    shape = tacticalShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = VoidObsidian),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("document_close_button"),
                ) {
                    Text(stringResource(R.string.action_back), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
