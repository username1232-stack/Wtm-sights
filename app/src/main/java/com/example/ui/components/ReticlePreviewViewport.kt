package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BackdropMode
import com.example.data.ImageStorageHelper
import com.example.data.SightPreset
import com.example.overlay.ReticleDrawer
import com.example.ui.theme.ArmorOutline
import com.example.ui.theme.ArmorSurfaceElevated
import com.example.ui.theme.BallisticAmber
import com.example.ui.theme.OrdnanceRed
import com.example.ui.theme.PhosphorGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ReticlePreviewViewport(
    preset: SightPreset,
    isSightVisible: Boolean,
    backdropMode: BackdropMode,
    onBackdropSelected: (BackdropMode) -> Unit,
    modifier: Modifier = Modifier,
    showBackdropChips: Boolean = true,
    isDirty: Boolean = false
) {
    val drawer = remember { ReticleDrawer() }
    val density = LocalDensity.current.density
    val cdPreview = stringResource(R.string.cd_reticle_preview)

    var importedBitmap by remember(preset.imagePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(preset.imagePath, preset.style) {
        importedBitmap = if (preset.isImageMode && !preset.imagePath.isNullOrBlank()) {
            withContext(Dispatchers.IO) { ImageStorageHelper.decodeBitmap(preset.imagePath) }
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, ArmorOutline, RoundedCornerShape(16.dp))
            .background(Color(0xFF0C100D))
            .semantics { contentDescription = cdPreview }
    ) {
        // Backdrop layer
        when (backdropMode) {
            BackdropMode.RANGE -> {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_range_backdrop)
                } else {
                    null
                }
                AsyncImage(
                    model = R.drawable.img_range_backdrop,
                    contentDescription = stringResource(R.string.cd_preview_backdrop),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Subtle vignette for optical scope depth
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color(0x88080A08))
                            )
                        )
                )
            }
            BackdropMode.DARK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF0C110E), Color(0xFF141B16))
                            )
                        )
                )
            }
            BackdropMode.SKY -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF9EB3C2), Color(0xFFD6DEE0))
                            )
                        )
                )
            }
            BackdropMode.GRID -> {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF101512))
                ) {
                    val step = 28.dp.toPx()
                    val minorColor = Color(0xFF1D2821)
                    val majorColor = Color(0xFF2E4235)
                    var x = 0f
                    var i = 0
                    while (x <= size.width) {
                        drawLine(if (i % 4 == 0) majorColor else minorColor, Offset(x, 0f), Offset(x, size.height), 1f)
                        x += step
                        i++
                    }
                    var y = 0f
                    var j = 0
                    while (y <= size.height) {
                        drawLine(if (j % 4 == 0) majorColor else minorColor, Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                        j++
                    }
                    drawLine(Color(0xFF3E5947), Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1.2f)
                    drawLine(Color(0xFF3E5947), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.2f)
                }
            }
        }

        // Reticle Canvas layer (identical renderer to floating overlay!)
        if (isSightVisible) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawIntoCanvas { canvas ->
                    drawer.draw(
                        canvas = canvas.nativeCanvas,
                        width = size.width,
                        height = size.height,
                        density = density,
                        preset = preset,
                        importedBitmap = importedBitmap,
                        thumbnailMode = false,
                        previewScaleFactor = 1.0f
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color(0xCC131715),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(1.dp, OrdnanceRed.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = stringResource(R.string.sight_off),
                        style = MaterialTheme.typography.titleSmall,
                        color = OrdnanceRed,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Optical corner viewfinder brackets
        Canvas(modifier = Modifier.fillMaxSize()) {
            val len = 18.dp.toPx()
            val inset = 10.dp.toPx()
            val c = Color(0x88E7EDE8)
            val sw = 1.5.dp.toPx()
            // Top-left
            drawLine(c, Offset(inset, inset), Offset(inset + len, inset), sw)
            drawLine(c, Offset(inset, inset), Offset(inset, inset + len), sw)
            // Top-right
            drawLine(c, Offset(size.width - inset, inset), Offset(size.width - inset - len, inset), sw)
            drawLine(c, Offset(size.width - inset, inset), Offset(size.width - inset, inset + len), sw)
            // Bottom-left
            drawLine(c, Offset(inset, size.height - inset), Offset(inset + len, size.height - inset), sw)
            drawLine(c, Offset(inset, size.height - inset), Offset(inset, size.height - inset - len), sw)
            // Bottom-right
            drawLine(c, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - len, size.height - inset), sw)
            drawLine(c, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - len), sw)
        }

        // Top HUD status strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color(0xBB0F1411),
                shape = RoundedCornerShape(6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isSightVisible) PhosphorGreen else OrdnanceRed)
                    )
                    Text(
                        text = buildString {
                            append(preset.reticleStyle.shortCode)
                            if (isDirty) append(" *")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFE7EDE8)
                    )
                }
            }

            Surface(
                color = Color(0xBB0F1411),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "${(preset.opacity * 100).toInt()}% • ${String.format("%.1fx", preset.scale)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = BallisticAmber,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Bottom backdrop selector pills
        if (showBackdropChips) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xC20E1210))
                    .border(1.dp, Color(0x33E7EDE8), RoundedCornerShape(24.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                BackdropMode.entries.forEach { mode ->
                    val selected = mode == backdropMode
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(32.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) BallisticAmber.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable { onBackdropSelected(mode) }
                            .testTag("backdrop_${mode.name.lowercase()}")
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) BallisticAmber else Color(0xFFC5D0C8)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReticleThumbnail(
    preset: SightPreset,
    modifier: Modifier = Modifier
) {
    val drawer = remember { ReticleDrawer() }
    val density = LocalDensity.current.density
    var importedBitmap by remember(preset.imagePath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(preset.imagePath, preset.style) {
        importedBitmap = if (preset.isImageMode && !preset.imagePath.isNullOrBlank()) {
            withContext(Dispatchers.IO) { ImageStorageHelper.decodeBitmap(preset.imagePath) }
        } else {
            null
        }
    }

    // Use a brighter neutral backdrop if the preset reticle color is very dark (e.g. classic Tiger I black)
    val isDarkReticle = android.graphics.Color.luminance(preset.colorArgb) < 0.16f
    val bgBrush = if (isDarkReticle) {
        Brush.verticalGradient(listOf(Color(0xFF9DA79F), Color(0xFF838F86)))
    } else {
        Brush.verticalGradient(listOf(ArmorSurfaceElevated, Color(0xFF101512)))
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgBrush)
            .border(1.dp, ArmorOutline.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawIntoCanvas { canvas ->
                drawer.draw(
                    canvas = canvas.nativeCanvas,
                    width = size.width,
                    height = size.height,
                    density = density,
                    preset = preset.copy(offsetXDp = 0f, offsetYDp = 0f),
                    importedBitmap = importedBitmap,
                    thumbnailMode = true,
                    previewScaleFactor = 1.0f
                )
            }
        }
    }
}
