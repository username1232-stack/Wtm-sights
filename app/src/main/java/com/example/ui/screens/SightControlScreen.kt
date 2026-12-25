package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackdropMode
import com.example.data.SightPreset
import com.example.ui.SightUiState
import com.example.ui.components.ReticlePreviewViewport
import com.example.ui.components.ReticleThumbnail
import com.example.ui.theme.ArmorOutline
import com.example.ui.theme.BallisticAmber
import com.example.ui.theme.BallisticAmberContainer
import com.example.ui.theme.OrdnanceRed
import com.example.ui.theme.OrdnanceRedContainer
import com.example.ui.theme.PhosphorGreen
import com.example.ui.theme.PhosphorGreenContainer
import com.example.ui.theme.PhosphorGreenOnContainer
import com.example.ui.theme.TextSecondary

@Composable
fun SightControlScreen(
    state: SightUiState,
    isLandscape: Boolean,
    onRequestPermission: () -> Unit,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onToggleSight: () -> Unit,
    onBackdropSelected: (BackdropMode) -> Unit,
    onPresetSelected: (SightPreset) -> Unit,
    onOpenEditor: () -> Unit,
    onButtonScaleChange: (Float) -> Unit,
    onResetButtonPos: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ReticlePreviewViewport(
                preset = state.activePreset,
                isSightVisible = state.isSightVisible,
                backdropMode = state.backdropMode,
                onBackdropSelected = onBackdropSelected,
                isDirty = state.isDirty,
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ControlDeckContent(
                    state = state,
                    onRequestPermission = onRequestPermission,
                    onStartOverlay = onStartOverlay,
                    onStopOverlay = onStopOverlay,
                    onToggleSight = onToggleSight,
                    onPresetSelected = onPresetSelected,
                    onOpenEditor = onOpenEditor,
                    onButtonScaleChange = onButtonScaleChange,
                    onResetButtonPos = onResetButtonPos
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ReticlePreviewViewport(
                preset = state.activePreset,
                isSightVisible = state.isSightVisible,
                backdropMode = state.backdropMode,
                onBackdropSelected = onBackdropSelected,
                isDirty = state.isDirty,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            )
            ControlDeckContent(
                state = state,
                onRequestPermission = onRequestPermission,
                onStartOverlay = onStartOverlay,
                onStopOverlay = onStopOverlay,
                onToggleSight = onToggleSight,
                onPresetSelected = onPresetSelected,
                onOpenEditor = onOpenEditor,
                onButtonScaleChange = onButtonScaleChange,
                onResetButtonPos = onResetButtonPos
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ControlDeckContent(
    state: SightUiState,
    onRequestPermission: () -> Unit,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onToggleSight: () -> Unit,
    onPresetSelected: (SightPreset) -> Unit,
    onOpenEditor: () -> Unit,
    onButtonScaleChange: (Float) -> Unit,
    onResetButtonPos: () -> Unit
) {
    // Overlay Permission Banner (when not granted yet)
    if (!state.hasOverlayPermission) {
        Card(
            colors = CardDefaults.cardColors(containerColor = BallisticAmberContainer.copy(alpha = 0.55f)),
            border = BorderStroke(1.dp, BallisticAmber.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = BallisticAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.permission_needed_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = BallisticAmber
                    )
                }
                Text(
                    text = stringResource(R.string.permission_needed_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BallisticAmber,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("grant_overlay_permission_button")
                ) {
                    Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.grant_permission))
                }
            }
        }
    }

    // Primary Overlay Control Card
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ArmorOutline),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (state.isServiceRunning) PhosphorGreen else TextSecondary)
                        )
                        Text(
                            text = if (state.isServiceRunning) {
                                stringResource(R.string.overlay_running)
                            } else {
                                stringResource(R.string.overlay_stopped)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (state.isServiceRunning) PhosphorGreen else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${state.activePreset.name}  •  ${state.activePreset.reticleStyle.subtitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Touch pass-through pill
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ArmorOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TouchApp,
                            contentDescription = null,
                            tint = BallisticAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.touch_passthrough_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.isServiceRunning) {
                    Button(
                        onClick = onStopOverlay,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrdnanceRedContainer,
                            contentColor = OrdnanceRed
                        ),
                        border = BorderStroke(1.dp, OrdnanceRed.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("stop_overlay_button")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.overlay_stop), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Button(
                        onClick = {
                            if (state.hasOverlayPermission) onStartOverlay() else onRequestPermission()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BallisticAmber,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("start_overlay_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.overlay_start), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                // Live SIGHT ON / SIGHT OFF toggle preview button
                Surface(
                    onClick = onToggleSight,
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.isSightVisible) PhosphorGreenContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.5.dp,
                        if (state.isSightVisible) PhosphorGreen else ArmorOutline
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("in_app_sight_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isSightVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = if (state.isSightVisible) PhosphorGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (state.isSightVisible) stringResource(R.string.sight_on) else stringResource(R.string.sight_off),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (state.isSightVisible) PhosphorGreenOnContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Quick preset selector strip
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.presets_builtin),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            OutlinedButton(
                onClick = onOpenEditor,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("quick_customize_button")
            ) {
                Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.nav_editor))
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.presets, key = { it.id }) { preset ->
                val selected = preset.id == state.activePreset.id
                Column(
                    modifier = Modifier
                        .width(92.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) BallisticAmberContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) BallisticAmber else ArmorOutline,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onPresetSelected(preset) }
                        .testTag("quick_preset_${preset.id}")
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReticleThumbnail(
                        preset = preset,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    )
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) BallisticAmber else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Floating Toggle Button Settings Card
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ArmorOutline),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CenterFocusStrong,
                        contentDescription = null,
                        tint = BallisticAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.toggle_button_size),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = String.format("%.1fx", state.buttonScale),
                    style = MaterialTheme.typography.titleSmall,
                    color = BallisticAmber
                )
            }

            Slider(
                value = state.buttonScale,
                onValueChange = onButtonScaleChange,
                valueRange = 0.8f..1.4f,
                colors = SliderDefaults.colors(
                    thumbColor = BallisticAmber,
                    activeTrackColor = BallisticAmber
                ),
                modifier = Modifier.testTag("toggle_button_size_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Live miniature pill preview
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xE6142318),
                    border = BorderStroke(1.5.dp, if (state.isSightVisible) PhosphorGreen else ArmorOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (state.isSightVisible) PhosphorGreen else OrdnanceRed)
                        )
                        Text(
                            text = if (state.isSightVisible) stringResource(R.string.sight_on) else stringResource(R.string.sight_off),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.isSightVisible) PhosphorGreenOnContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(
                    onClick = onResetButtonPos,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reset_button_pos_button")
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.reset_button_pos))
                }
            }
        }
    }

    // Explicit honest note about independent toggle control
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = stringResource(R.string.independent_control_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
