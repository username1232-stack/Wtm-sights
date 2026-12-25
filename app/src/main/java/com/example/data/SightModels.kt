package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ReticleStyle(val label: String, val subtitle: String, val shortCode: String) {
    TIGER_I("Tiger I", "TZF 9b inspired pyramid", "TZF-9B"),
    PANTHER("Panther", "TZF 12 inspired stadia", "TZF-12"),
    T34("T-34", "TMFD-7 inspired ladder", "TMFD-7"),
    MODERN_MBT("Modern MBT", "FCS thermal gate", "FCS-M1"),
    MINIMAL_CROSS("Minimal", "Split precision cross", "CRS-01"),
    CHEVRON_MIL("Chevron", "Apex chevron + mils", "CHV-02"),
    IMAGE("Image", "Custom PNG/JPG/WEBP", "IMG-FX");

    companion object {
        fun fromName(name: String): ReticleStyle =
            entries.firstOrNull { it.name == name } ?: TIGER_I
    }
}

enum class BackdropMode(val label: String) {
    RANGE("Range"),
    DARK("Night"),
    SKY("Sky"),
    GRID("Grid")
}

data class ReticleColorSwatch(
    val name: String,
    val argb: Int
)

object ReticlePalette {
    val swatches = listOf(
        ReticleColorSwatch("Amber", 0xFFF5A623.toInt()),
        ReticleColorSwatch("Phosphor", 0xFF52E07A.toInt()),
        ReticleColorSwatch("Red", 0xFFFF4B42.toInt()),
        ReticleColorSwatch("Cyan", 0xFF39D9FF.toInt()),
        ReticleColorSwatch("Yellow", 0xFFFFE135.toInt()),
        ReticleColorSwatch("White", 0xFFF4F7F5.toInt()),
        ReticleColorSwatch("Lime", 0xFFB6FF3B.toInt()),
        ReticleColorSwatch("Black", 0xFF101311.toInt())
    )
}

@Entity(tableName = "sight_presets")
data class SightPreset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val style: String = ReticleStyle.TIGER_I.name,
    val colorArgb: Int = 0xFFF5A623.toInt(),
    val opacity: Float = 0.90f,
    val thicknessDp: Float = 1.6f,
    val scale: Float = 1.0f,
    val showCenterDot: Boolean = true,
    val centerDotSizeDp: Float = 2.6f,
    val showRangeMarkings: Boolean = true,
    val showWindageScale: Boolean = true,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
    val imagePath: String? = null,
    val isBuiltIn: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val reticleStyle: ReticleStyle
        get() = ReticleStyle.fromName(style)

    val isImageMode: Boolean
        get() = reticleStyle == ReticleStyle.IMAGE && !imagePath.isNullOrBlank()
}

object BuiltInPresets {
    fun defaults(): List<SightPreset> = listOf(
        SightPreset(
            id = 1L,
            name = "Tiger I",
            style = ReticleStyle.TIGER_I.name,
            colorArgb = 0xFF101311.toInt(),
            opacity = 0.92f,
            thicknessDp = 1.8f,
            scale = 1.0f,
            showCenterDot = true,
            centerDotSizeDp = 2.2f,
            showRangeMarkings = true,
            showWindageScale = true,
            isBuiltIn = true
        ),
        SightPreset(
            id = 2L,
            name = "Panther",
            style = ReticleStyle.PANTHER.name,
            colorArgb = 0xFFF5A623.toInt(),
            opacity = 0.92f,
            thicknessDp = 1.5f,
            scale = 1.05f,
            showCenterDot = true,
            centerDotSizeDp = 2.0f,
            showRangeMarkings = true,
            showWindageScale = true,
            isBuiltIn = true
        ),
        SightPreset(
            id = 3L,
            name = "T-34",
            style = ReticleStyle.T34.name,
            colorArgb = 0xFFFFE135.toInt(),
            opacity = 0.92f,
            thicknessDp = 1.9f,
            scale = 1.0f,
            showCenterDot = false,
            centerDotSizeDp = 2.5f,
            showRangeMarkings = true,
            showWindageScale = true,
            isBuiltIn = true
        ),
        SightPreset(
            id = 4L,
            name = "Modern MBT",
            style = ReticleStyle.MODERN_MBT.name,
            colorArgb = 0xFF52E07A.toInt(),
            opacity = 0.90f,
            thicknessDp = 1.5f,
            scale = 1.0f,
            showCenterDot = true,
            centerDotSizeDp = 2.2f,
            showRangeMarkings = true,
            showWindageScale = true,
            isBuiltIn = true
        )
    )
}
