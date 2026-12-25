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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SaveAs
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackdropMode
import com.example.data.ReticlePalette
import com.example.data.ReticleStyle
import com.example.data.SightPreset
import com.example.ui.SightUiState
import com.example.ui.components.ReticlePreviewViewport
import com.example.ui.theme.ArmorOutline
import com.example.ui.theme.BallisticAmber
import com.example.ui.theme.BallisticAmberContainer
import com.example.ui.theme.OrdnanceRed
import com.example.ui.theme.PhosphorGreen
import java.io.File

@Composable
fun EditorScreen(
    state: SightUiState,
    isLandscape: Boolean,
    onBackdropSelected: (BackdropMode) -> Unit,
    onUpdatePreset: ((SightPreset) -> SightPreset) -> Unit,
    onImportGallery: () -> Unit,
    onImportFiles: () -> Unit,
    onClearImage: () -> Unit,
    onSaveChanges: () -> Unit,
    onSaveAsNew: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1.0f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReticlePreviewViewport(
                    preset = state.editorPreset,
                    isSightVisible = true,
                    backdropMode = state.backdropMode,
                    onBackdropSelected = onBackdropSelected,
                    isDirty = state.isDirty,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                SaveActionBar(
                    preset = state.editorPreset,
                    isDirty = state.isDirty,
                    onSaveChanges = onSaveChanges,
                    onSaveAsNew = onSaveAsNew
                )
            }
            Column(
                modifier = Modifier
                    .weight(1.0f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EditorControls(
                    state = state,
                    onUpdatePreset = onUpdatePreset,
                    onImportGallery = onImportGallery,
                    onImportFiles = onImportFiles,
                    onClearImage = onClearImage
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReticlePreviewViewport(
                preset = state.editorPreset,
                isSightVisible = true,
                backdropMode = state.backdropMode,
                onBackdropSelected = onBackdropSelected,
                isDirty = state.isDirty,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )
            SaveActionBar(
                preset = state.editorPreset,
                isDirty = state.isDirty,
                onSaveChanges = onSaveChanges,
                onSaveAsNew = onSaveAsNew
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EditorControls(
                    state = state,
                    onUpdatePreset = onUpdatePreset,
                    onImportGallery = onImportGallery,
                    onImportFiles = onImportFiles,
                    onClearImage = onClearImage
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun SaveActionBar(
    preset: SightPreset,
    isDirty: Boolean,
    onSaveChanges: () -> Unit,
    onSaveAsNew: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!preset.isBuiltIn && preset.id > 0L) {
            Button(
                onClick = onSaveChanges,
                enabled = isDirty,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BallisticAmber,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("save_changes_button")
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.save_changes), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        OutlinedButton(
            onClick = onSaveAsNew,
            border = BorderStroke(1.dp, BallisticAmber.copy(alpha = 0.7f)),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("save_as_new_button")
        ) {
            Icon(
                Icons.Outlined.SaveAs,
                contentDescription = null,
                tint = BallisticAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                stringResource(R.string.save_as_new),
                color = BallisticAmber,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditorControls(
    state: SightUiState,
    onUpdatePreset: ((SightPreset) -> SightPreset) -> Unit,
    onImportGallery: () -> Unit,
    onImportFiles: () -> Unit,
    onClearImage: () -> Unit
) {
    val preset = state.editorPreset
    val isImageSelected = preset.reticleStyle == ReticleStyle.IMAGE

    // 1. Reticle Geometry Style Selector
    EditorCard(title = stringResource(R.string.editor_style)) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(ReticleStyle.entries) { style ->
                val selected = preset.reticleStyle == style
                Surface(
                    onClick = { onUpdatePreset { it.copy(style = style.name) } },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) BallisticAmberContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (selected) BallisticAmber else ArmorOutline),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("style_chip_${style.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) BallisticAmber else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = style.shortCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) BallisticAmber.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // 2. Custom Image Import (PNG, JPG, WEBP)
    EditorCard(title = stringResource(R.string.editor_image_section)) {
        Text(
            text = stringResource(R.string.editor_image_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!preset.imagePath.isNullOrBlank()) {
            val fileName = File(preset.imagePath).name
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.labelMedium,
                    color = PhosphorGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onClearImage,
                    modifier = Modifier.testTag("clear_image_button")
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = OrdnanceRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.editor_remove_image), color = OrdnanceRed)
                }
            }
        }

        if (state.isImportingImage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = BallisticAmber,
                    strokeWidth = 2.dp
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onImportGallery,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.dp, ArmorOutline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("import_gallery_button")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.editor_import_gallery), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onImportFiles,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("import_files_button")
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.editor_import_files), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    // 3. Color Swatches (for vector reticles and center dot)
    if (!isImageSelected || preset.showCenterDot) {
        EditorCard(title = stringResource(R.string.editor_color)) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(ReticlePalette.swatches) { swatch ->
                    val selected = preset.colorArgb == swatch.argb
                    val cdText = stringResource(R.string.cd_color_swatch, swatch.name)
                    val isDarkSwatch = android.graphics.Color.luminance(swatch.argb) < 0.2f
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(swatch.argb))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) BallisticAmber else ArmorOutline,
                                shape = CircleShape
                            )
                            .clickable { onUpdatePreset { it.copy(colorArgb = swatch.argb) } }
                            .semantics { contentDescription = cdText }
                            .testTag("color_swatch_${swatch.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = if (isDarkSwatch) Color.White else Color.Black,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // 4. Core Calibration Sliders (Opacity, Size, Thickness)
    EditorCard(title = "OPTICS & CALIBRATION") {
        LabeledSlider(
            label = stringResource(R.string.editor_opacity),
            valueText = "${(preset.opacity * 100).toInt()}%",
            value = preset.opacity,
            range = 0.1f..1.0f,
            testTag = "opacity_slider",
            onValueChange = { v -> onUpdatePreset { it.copy(opacity = v) } }
        )

        LabeledSlider(
            label = stringResource(R.string.editor_size),
            valueText = "${(preset.scale * 100).toInt()}%",
            value = preset.scale,
            range = 0.4f..2.0f,
            testTag = "size_slider",
            onValueChange = { v -> onUpdatePreset { it.copy(scale = v) } }
        )

        if (!isImageSelected) {
            LabeledSlider(
                label = stringResource(R.string.editor_thickness),
                valueText = String.format("%.1f dp", preset.thicknessDp),
                value = preset.thicknessDp,
                range = 0.7f..5.0f,
                testTag = "thickness_slider",
                onValueChange = { v -> onUpdatePreset { it.copy(thicknessDp = v) } }
            )
        }
    }

    // 5. Reticle Markings & Center Dot
    EditorCard(title = "MARKINGS & ALIGNMENT") {
        ToggleRow(
            label = stringResource(R.string.editor_center_dot),
            checked = preset.showCenterDot,
            testTag = "center_dot_switch",
            onCheckedChange = { c -> onUpdatePreset { it.copy(showCenterDot = c) } }
        )

        if (preset.showCenterDot) {
            LabeledSlider(
                label = stringResource(R.string.editor_dot_size),
                valueText = String.format("%.1f dp", preset.centerDotSizeDp),
                value = preset.centerDotSizeDp,
                range = 1.0f..6.0f,
                testTag = "dot_size_slider",
                onValueChange = { v -> onUpdatePreset { it.copy(centerDotSizeDp = v) } }
            )
        }

        if (!isImageSelected) {
            ToggleRow(
                label = stringResource(R.string.editor_range_markings),
                checked = preset.showRangeMarkings,
                testTag = "range_markings_switch",
                onCheckedChange = { c -> onUpdatePreset { it.copy(showRangeMarkings = c) } }
            )
            ToggleRow(
                label = stringResource(R.string.editor_windage),
                checked = preset.showWindageScale,
                testTag = "windage_scale_switch",
                onCheckedChange = { c -> onUpdatePreset { it.copy(showWindageScale = c) } }
            )
        }

        LabeledSlider(
            label = stringResource(R.string.editor_offset_x),
            valueText = String.format("%+.0f dp", preset.offsetXDp),
            value = preset.offsetXDp,
            range = -120f..120f,
            testTag = "offset_x_slider",
            onValueChange = { v -> onUpdatePreset { it.copy(offsetXDp = v) } }
        )
        LabeledSlider(
            label = stringResource(R.string.editor_offset_y),
            valueText = String.format("%+.0f dp", preset.offsetYDp),
            value = preset.offsetYDp,
            range = -120f..120f,
            testTag = "offset_y_slider",
            onValueChange = { v -> onUpdatePreset { it.copy(offsetYDp = v) } }
        )

        if (preset.offsetXDp != 0f || preset.offsetYDp != 0f) {
            TextButton(
                onClick = { onUpdatePreset { it.copy(offsetXDp = 0f, offsetYDp = 0f) } },
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("center_sight_button")
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.editor_reset_offset))
            }
        }
    }
}

@Composable
private fun EditorCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = BallisticAmber
            )
            content()
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = BallisticAmber
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = BallisticAmber,
                activeTrackColor = BallisticAmber
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = BallisticAmber
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
