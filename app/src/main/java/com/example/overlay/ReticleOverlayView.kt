package com.example.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import com.example.data.BuiltInPresets
import com.example.data.ImageStorageHelper
import com.example.data.SightPreset

/**
 * Transparent non-interactive View drawn inside the WindowManager overlay.
 * Passes all touch events through to the underlying game.
 */
class ReticleOverlayView(context: Context) : View(context) {

    private val drawer = ReticleDrawer()
    private var currentPreset: SightPreset = BuiltInPresets.defaults()[1]
    private var cachedBitmapPath: String? = null
    private var cachedBitmap: Bitmap? = null
    private var sightVisible: Boolean = true

    init {
        setWillNotDraw(false)
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        isClickable = false
        isFocusable = false
    }

    fun updatePreset(preset: SightPreset) {
        currentPreset = preset
        val path = preset.imagePath
        if (path != cachedBitmapPath) {
            cachedBitmap?.recycle()
            cachedBitmap = null
            cachedBitmapPath = path
            if (preset.isImageMode && !path.isNullOrBlank()) {
                cachedBitmap = ImageStorageHelper.decodeBitmap(path)
            }
        }
        invalidate()
    }

    fun setSightVisible(visible: Boolean) {
        sightVisible = visible
        visibility = if (visible) VISIBLE else INVISIBLE
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!sightVisible) return
        drawer.draw(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            density = resources.displayMetrics.density,
            preset = currentPreset,
            importedBitmap = cachedBitmap,
            thumbnailMode = false,
            previewScaleFactor = 1f
        )
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        cachedBitmap?.recycle()
        cachedBitmap = null
        cachedBitmapPath = null
    }
}
