package com.example.overlay

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.data.ReticleStyle
import com.example.data.SightPreset
import kotlin.math.min

/**
 * Shared high-precision tank gunsight renderer used identically by:
 * 1) Live Jetpack Compose viewport preview & preset thumbnails
 * 2) Native WindowManager floating overlay service
 */
class ReticleDrawer {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.SQUARE
        strokeJoin = Paint.Join.MITER
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
    }

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val path = Path()
    private val destRect = RectF()

    /**
     * @param canvas Target canvas (transparent overlay or Compose preview)
     * @param width Canvas width in px
     * @param height Canvas height in px
     * @param density Screen density for dp-to-px conversion
     * @param preset Active sight configuration
     * @param importedBitmap Optional pre-decoded bitmap for [ReticleStyle.IMAGE]
     * @param thumbnailMode Slightly simplifies tiny range numerals for small cards
     * @param previewScaleFactor Optional multiplier for fitting in preview containers
     */
    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        density: Float,
        preset: SightPreset,
        importedBitmap: Bitmap? = null,
        thumbnailMode: Boolean = false,
        previewScaleFactor: Float = 1f
    ) {
        if (width <= 0f || height <= 0f) return

        val baseRadius = min(width, height) * (if (thumbnailMode) 0.42f else 0.34f) * previewScaleFactor
        val scale = preset.scale.coerceIn(0.35f, 2.5f)
        val cx = width * 0.5f + preset.offsetXDp * density * (if (thumbnailMode) 0.25f else 1f)
        val cy = height * 0.5f + preset.offsetYDp * density * (if (thumbnailMode) 0.25f else 1f)
        val alphaInt = (preset.opacity.coerceIn(0.05f, 1f) * 255f).toInt()

        // Image reticle mode
        if (preset.reticleStyle == ReticleStyle.IMAGE && importedBitmap != null && !importedBitmap.isRecycled) {
            drawImportedBitmap(canvas, cx, cy, baseRadius * 1.4f * scale, importedBitmap, alphaInt)
            if (preset.showCenterDot) {
                configurePaints(preset.colorArgb, alphaInt, preset.thicknessDp * density)
                val dotR = preset.centerDotSizeDp * density * (if (thumbnailMode) 0.6f else 1f)
                canvas.drawCircle(cx, cy, dotR, fillPaint)
            }
            return
        }

        val strokePx = (preset.thicknessDp * density * (if (thumbnailMode) 0.65f else 1f)).coerceAtLeast(1f)
        configurePaints(preset.colorArgb, alphaInt, strokePx)
        textPaint.color = preset.colorArgb
        textPaint.alpha = alphaInt
        textPaint.textSize = (baseRadius * 0.088f * scale).coerceIn(10f, 34f)

        val unit = baseRadius * scale

        when (preset.reticleStyle) {
            ReticleStyle.TIGER_I -> drawTigerI(canvas, cx, cy, unit, strokePx, preset, thumbnailMode)
            ReticleStyle.PANTHER -> drawPanther(canvas, cx, cy, unit, strokePx, preset, thumbnailMode)
            ReticleStyle.T34 -> drawT34(canvas, cx, cy, unit, strokePx, preset, thumbnailMode)
            ReticleStyle.MODERN_MBT -> drawModernMbt(canvas, cx, cy, unit, strokePx, preset, thumbnailMode)
            ReticleStyle.MINIMAL_CROSS -> drawMinimalCross(canvas, cx, cy, unit, strokePx, preset, thumbnailMode)
            ReticleStyle.CHEVRON_MIL -> drawChevronMil(canvas, cx, cy, unit, strokePx, preset, thumbnailMode)
            ReticleStyle.IMAGE -> {
                // Fallback placeholder crosshair if image path is missing
                drawMinimalCross(canvas, cx, cy, unit, strokePx, preset, thumbnailMode)
            }
        }

        if (preset.showCenterDot) {
            val dotRadius = (preset.centerDotSizeDp * density * (if (thumbnailMode) 0.55f else 0.85f)).coerceAtLeast(1.5f)
            canvas.drawCircle(cx, cy, dotRadius, fillPaint)
        }
    }

    private fun configurePaints(colorArgb: Int, alphaInt: Int, strokePx: Float) {
        val rgb = Color.argb(alphaInt, Color.red(colorArgb), Color.green(colorArgb), Color.blue(colorArgb))
        strokePaint.color = rgb
        strokePaint.strokeWidth = strokePx
        fillPaint.color = rgb
    }

    private fun drawImportedBitmap(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        targetSize: Float,
        bitmap: Bitmap,
        alphaInt: Int
    ) {
        val bw = bitmap.width.toFloat().coerceAtLeast(1f)
        val bh = bitmap.height.toFloat().coerceAtLeast(1f)
        val aspect = bw / bh
        val drawW: Float
        val drawH: Float
        if (aspect >= 1f) {
            drawW = targetSize * 1.4f
            drawH = drawW / aspect
        } else {
            drawH = targetSize * 1.4f
            drawW = drawH * aspect
        }
        destRect.set(cx - drawW * 0.5f, cy - drawH * 0.5f, cx + drawW * 0.5f, cy + drawH * 0.5f)
        bitmapPaint.alpha = alphaInt
        canvas.drawBitmap(bitmap, null, destRect, bitmapPaint)
    }

    /**
     * German TZF 9b inspired reticle (Tiger I):
     * Tall central aiming triangle + 6 flanking smaller triangles + horizontal mil ticks + range drop line.
     */
    private fun drawTigerI(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        u: Float,
        strokePx: Float,
        preset: SightPreset,
        thumb: Boolean
    ) {
        // Central aiming triangle (tip at cy)
        val triH = u * 0.145f
        val triW = u * 0.085f
        drawFilledTriangle(canvas, cx, cy, triW, triH)

        // Subtle vertical stem beneath central triangle
        if (preset.showRangeMarkings) {
            canvas.drawLine(cx, cy + triH * 1.15f, cx, cy + u * 0.92f, strokePaint)
            val ranges = if (thumb) listOf(0.26f, 0.50f, 0.74f) else listOf(0.24f, 0.38f, 0.52f, 0.66f, 0.80f)
            val labels = listOf("4", "8", "12", "16", "20")
            ranges.forEachIndexed { idx, frac ->
                val y = cy + u * frac
                val halfTick = if (idx % 2 == 0) u * 0.055f else u * 0.032f
                canvas.drawLine(cx - halfTick, y, cx + halfTick, y, strokePaint)
                if (!thumb && idx % 2 == 0) {
                    canvas.drawText(labels[idx], cx + halfTick + u * 0.065f, y + textPaint.textSize * 0.35f, textPaint)
                }
            }
        }

        // Flank German triangles (3 per side)
        val flankOffsets = listOf(0.18f, 0.34f, 0.50f)
        val smallH = u * 0.08f
        val smallW = u * 0.048f
        flankOffsets.forEach { offset ->
            drawFilledTriangle(canvas, cx - u * offset, cy + u * 0.008f, smallW, smallH)
            drawFilledTriangle(canvas, cx + u * offset, cy + u * 0.008f, smallW, smallH)
        }

        // Horizontal mil bars + windage ticks
        if (preset.showWindageScale) {
            val innerGap = u * 0.09f
            val outer = u * 0.98f
            canvas.drawLine(cx - outer, cy, cx - innerGap, cy, strokePaint)
            canvas.drawLine(cx + innerGap, cy, cx + outer, cy, strokePaint)
            for (i in 1..10) {
                val frac = i * 0.08f + 0.10f
                if (frac > 0.94f) break
                val tickH = if (i % 2 == 0) u * 0.06f else u * 0.032f
                canvas.drawLine(cx - u * frac, cy - tickH * 0.35f, cx - u * frac, cy + tickH, strokePaint)
                canvas.drawLine(cx + u * frac, cy - tickH * 0.35f, cx + u * frac, cy + tickH, strokePaint)
                if (!thumb && i % 4 == 0) {
                    val label = (i * 2).toString()
                    canvas.drawText(label, cx - u * frac, cy - u * 0.065f, textPaint)
                    canvas.drawText(label, cx + u * frac, cy - u * 0.065f, textPaint)
                }
            }
        }

        // Outer optical reference ring (subtle thin arc frame)
        if (!thumb) {
            val prevWidth = strokePaint.strokeWidth
            strokePaint.strokeWidth = (strokePx * 0.65f).coerceAtLeast(1f)
            canvas.drawCircle(cx, cy, u * 1.03f, strokePaint)
            strokePaint.strokeWidth = prevWidth
        }
    }

    /**
     * German TZF 12 inspired reticle (Panther):
     * Sleek outlined primary apex chevron, precision sub-triangles, dual horizontal & stadia markings.
     */
    private fun drawPanther(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        u: Float,
        strokePx: Float,
        preset: SightPreset,
        thumb: Boolean
    ) {
        // Primary hollow chevron apex
        val apexH = u * 0.16f
        val apexW = u * 0.095f
        path.reset()
        path.moveTo(cx - apexW, cy + apexH)
        path.lineTo(cx, cy)
        path.lineTo(cx + apexW, cy + apexH)
        canvas.drawPath(path, strokePaint)

        // Small crisp inner peak
        drawFilledTriangle(canvas, cx, cy, u * 0.036f, u * 0.062f)

        // Flank hollow-pointed German prisms
        val offsets = listOf(0.20f, 0.38f, 0.56f, 0.74f)
        offsets.forEachIndexed { idx, off ->
            val h = if (idx % 2 == 0) u * 0.09f else u * 0.055f
            val w = if (idx % 2 == 0) u * 0.05f else u * 0.032f
            drawFilledTriangle(canvas, cx - u * off, cy, w, h)
            drawFilledTriangle(canvas, cx + u * off, cy, w, h)
        }

        if (preset.showWindageScale) {
            val gap = u * 0.12f
            val outer = u * 1.04f
            canvas.drawLine(cx - outer, cy, cx - gap, cy, strokePaint)
            canvas.drawLine(cx + gap, cy, cx + outer, cy, strokePaint)
            // Fine top compass marks
            for (i in 1..6) {
                val xOff = u * (0.14f * i)
                if (xOff > outer) break
                val t = if (i % 2 == 0) u * 0.05f else u * 0.025f
                canvas.drawLine(cx - xOff, cy - t, cx - xOff, cy + t * 0.4f, strokePaint)
                canvas.drawLine(cx + xOff, cy - t, cx + xOff, cy + t * 0.4f, strokePaint)
            }
        }

        if (preset.showRangeMarkings) {
            // Vertical drop ladder with crisp cross-bars
            val yStart = cy + u * 0.18f
            val yEnd = cy + u * 0.96f
            canvas.drawLine(cx, yStart, cx, yEnd, strokePaint)
            val steps = if (thumb) 4 else 7
            val labels = listOf("4", "6", "8", "10", "12", "16", "20")
            for (i in 1..steps) {
                val y = cy + u * (0.18f + i * (0.76f / steps))
                val hw = if (i % 2 == 0) u * 0.075f else u * 0.04f
                canvas.drawLine(cx - hw, y, cx + hw, y, strokePaint)
                if (!thumb && i % 2 == 0) {
                    canvas.drawText(labels.getOrElse(i - 1) { "" }, cx + hw + u * 0.075f, y + textPaint.textSize * 0.35f, textPaint)
                }
            }
        }

        // Curved optical rangefinder corner arcs
        val arcRect = RectF(cx - u * 0.98f, cy - u * 0.98f, cx + u * 0.98f, cy + u * 0.98f)
        val prevW = strokePaint.strokeWidth
        strokePaint.strokeWidth = (strokePx * 0.7f).coerceAtLeast(1f)
        canvas.drawArc(arcRect, -135f, 90f, false, strokePaint)
        canvas.drawArc(arcRect, 45f, 90f, false, strokePaint)
        strokePaint.strokeWidth = prevW
    }

    /**
     * Soviet TMFD-7 inspired reticle (T-34):
     * Inverted central aiming chevron, heavy lateral posts, stepped elevation ladder.
     */
    private fun drawT34(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        u: Float,
        strokePx: Float,
        preset: SightPreset,
        thumb: Boolean
    ) {
        // Bold central aiming chevron (apex at cy)
        val chevW = u * 0.095f
        val chevH = u * 0.145f
        val prevW = strokePaint.strokeWidth
        strokePaint.strokeWidth = strokePx * 1.15f
        path.reset()
        path.moveTo(cx - chevW, cy + chevH)
        path.lineTo(cx, cy)
        path.lineTo(cx + chevW, cy + chevH)
        canvas.drawPath(path, strokePaint)
        strokePaint.strokeWidth = prevW

        // Heavy side framing bars + fine inner lead lines
        if (preset.showWindageScale) {
            val innerGap = u * 0.10f
            val midBreak = u * 0.60f
            val outer = u * 1.02f
            canvas.drawLine(cx - midBreak, cy, cx - innerGap, cy, strokePaint)
            canvas.drawLine(cx + innerGap, cy, cx + midBreak, cy, strokePaint)

            // Thick outer Soviet stadia posts
            strokePaint.strokeWidth = strokePx * 2.1f
            canvas.drawLine(cx - outer, cy, cx - midBreak, cy, strokePaint)
            canvas.drawLine(cx + midBreak, cy, cx + outer, cy, strokePaint)
            strokePaint.strokeWidth = prevW

            // Lower lead tick marks
            val ticks = if (thumb) 4 else 8
            for (i in 1..ticks) {
                val tx = u * (0.09f * i)
                if (tx > u * 0.58f) break
                val th = if (i % 2 == 0) u * 0.075f else u * 0.04f
                canvas.drawLine(cx - tx, cy, cx - tx, cy + th, strokePaint)
                canvas.drawLine(cx + tx, cy, cx + tx, cy + th, strokePaint)
            }
        }

        // Stepped vertical elevation scale
        if (preset.showRangeMarkings) {
            val ticks = listOf(0.22f, 0.34f, 0.46f, 0.58f, 0.70f, 0.82f, 0.94f)
            val labels = listOf("4", "8", "12", "16", "20", "24", "28")
            canvas.drawLine(cx, cy + u * 0.16f, cx, cy + u * 0.98f, strokePaint)
            ticks.forEachIndexed { idx, frac ->
                if (thumb && idx % 2 != 0) return@forEachIndexed
                val y = cy + u * frac
                val leftLen = if (idx % 2 == 0) u * 0.09f else u * 0.045f
                val rightLen = if (idx % 2 == 0) u * 0.09f else u * 0.045f
                canvas.drawLine(cx - leftLen, y, cx + rightLen, y, strokePaint)
                if (!thumb && idx % 2 == 0) {
                    canvas.drawText(labels[idx], cx - leftLen - u * 0.08f, y + textPaint.textSize * 0.35f, textPaint)
                }
            }
            // Top framing line
            canvas.drawLine(cx, cy - u * 0.90f, cx, cy - u * 0.20f, strokePaint)
        }
    }

    /**
     * Modern MBT FCS inspired reticle:
     * Hollow aiming box gate with crisp corner brackets, fine ballistic mil-dot crosshairs,
     * laser rangefinder indicator frame, and clean drop notches.
     */
    private fun drawModernMbt(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        u: Float,
        strokePx: Float,
        preset: SightPreset,
        thumb: Boolean
    ) {
        // Central aiming gate brackets (hollow center)
        val g = u * 0.11f
        val arm = u * 0.045f
        path.reset()
        // Top-left bracket
        path.moveTo(cx - g, cy - g + arm)
        path.lineTo(cx - g, cy - g)
        path.lineTo(cx - g + arm, cy - g)
        // Top-right bracket
        path.moveTo(cx + g - arm, cy - g)
        path.lineTo(cx + g, cy - g)
        path.lineTo(cx + g, cy - g + arm)
        // Bottom-left bracket
        path.moveTo(cx - g, cy + g - arm)
        path.lineTo(cx - g, cy + g)
        path.lineTo(cx - g + arm, cy + g)
        // Bottom-right bracket
        path.moveTo(cx + g - arm, cy + g)
        path.lineTo(cx + g, cy + g)
        path.lineTo(cx + g, cy + g - arm)
        canvas.drawPath(path, strokePaint)

        // Wide thermal outer frame corners
        val fg = u * 0.86f
        val fa = u * 0.15f
        path.reset()
        path.moveTo(cx - fg, cy - fg + fa); path.lineTo(cx - fg, cy - fg); path.lineTo(cx - fg + fa, cy - fg)
        path.moveTo(cx + fg - fa, cy - fg); path.lineTo(cx + fg, cy - fg); path.lineTo(cx + fg, cy - fg + fa)
        path.moveTo(cx - fg, cy + fg - fa); path.lineTo(cx - fg, cy + fg); path.lineTo(cx - fg + fa, cy + fg)
        path.moveTo(cx + fg - fa, cy + fg); path.lineTo(cx + fg, cy + fg); path.lineTo(cx + fg, cy + fg - fa)
        canvas.drawPath(path, strokePaint)

        // Crosshair axes with hollow center gap
        val innerGap = u * 0.14f
        val outer = u * 0.96f
        if (preset.showWindageScale) {
            canvas.drawLine(cx - outer, cy, cx - innerGap, cy, strokePaint)
            canvas.drawLine(cx + innerGap, cy, cx + outer, cy, strokePaint)
            // Fine mil-dots horizontally
            for (i in 1..4) {
                val off = u * (0.20f + i * 0.14f)
                canvas.drawLine(cx - off, cy - u * 0.03f, cx - off, cy + u * 0.03f, strokePaint)
                canvas.drawLine(cx + off, cy - u * 0.03f, cx + off, cy + u * 0.03f, strokePaint)
            }
        }

        // Top vertical stadia
        canvas.drawLine(cx, cy - u * 0.72f, cx, cy - innerGap, strokePaint)

        // Ballistic drop ticks
        if (preset.showRangeMarkings) {
            canvas.drawLine(cx, cy + innerGap, cx, cy + u * 0.92f, strokePaint)
            val drops = listOf(0.28f, 0.44f, 0.60f, 0.76f)
            val labels = listOf("500", "1000", "1500", "2000")
            drops.forEachIndexed { idx, frac ->
                val y = cy + u * frac
                val hw = if (idx % 2 == 0) u * 0.07f else u * 0.045f
                canvas.drawLine(cx - hw, y, cx + hw, y, strokePaint)
                if (!thumb && idx % 2 == 1) {
                    canvas.drawText(labels[idx], cx + hw + u * 0.11f, y + textPaint.textSize * 0.35f, textPaint)
                }
            }
            if (!thumb) {
                val prevSize = textPaint.textSize
                textPaint.textSize = (prevSize * 0.85f).coerceAtLeast(10f)
                canvas.drawText("FCS LRF", cx, cy - u * 0.80f, textPaint)
                textPaint.textSize = prevSize
            }
        }
    }

    /**
     * Minimal split crosshair for low-clutter arcade/realistic play.
     */
    private fun drawMinimalCross(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        u: Float,
        strokePx: Float,
        preset: SightPreset,
        thumb: Boolean
    ) {
        val gap = u * 0.09f
        val arm = u * 0.78f
        if (preset.showWindageScale) {
            canvas.drawLine(cx - arm, cy, cx - gap, cy, strokePaint)
            canvas.drawLine(cx + gap, cy, cx + arm, cy, strokePaint)
            for (i in 1..3) {
                val off = u * (0.20f + i * 0.15f)
                canvas.drawLine(cx - off, cy - u * 0.032f, cx - off, cy + u * 0.032f, strokePaint)
                canvas.drawLine(cx + off, cy - u * 0.032f, cx + off, cy + u * 0.032f, strokePaint)
            }
        }
        canvas.drawLine(cx, cy - arm * 0.82f, cx, cy - gap, strokePaint)
        canvas.drawLine(cx, cy + gap, cx, cy + arm * 0.96f, strokePaint)
        if (preset.showRangeMarkings) {
            for (i in 1..4) {
                val y = cy + u * (0.20f + i * 0.14f)
                val hw = if (i % 2 == 0) u * 0.06f else u * 0.032f
                canvas.drawLine(cx - hw, y, cx + hw, y, strokePaint)
                if (!thumb && i % 2 == 0) {
                    canvas.drawText("${i * 400}", cx + hw + u * 0.11f, y + textPaint.textSize * 0.35f, textPaint)
                }
            }
        }
    }

    /**
     * Precision apex chevron with angled stadiametric lead ticks.
     */
    private fun drawChevronMil(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        u: Float,
        strokePx: Float,
        preset: SightPreset,
        thumb: Boolean
    ) {
        val cw = u * 0.14f
        val ch = u * 0.14f
        val prevW = strokePaint.strokeWidth
        strokePaint.strokeWidth = strokePx * 1.25f
        path.reset()
        path.moveTo(cx - cw, cy + ch)
        path.lineTo(cx, cy)
        path.lineTo(cx + cw, cy + ch)
        canvas.drawPath(path, strokePaint)
        strokePaint.strokeWidth = prevW

        if (preset.showWindageScale) {
            canvas.drawLine(cx - u * 0.86f, cy, cx - u * 0.22f, cy, strokePaint)
            canvas.drawLine(cx + u * 0.22f, cy, cx + u * 0.86f, cy, strokePaint)
            for (i in 1..3) {
                val x = u * (0.32f + i * 0.16f)
                val h = u * 0.045f
                canvas.drawLine(cx - x, cy - h, cx - x, cy + h, strokePaint)
                canvas.drawLine(cx + x, cy - h, cx + x, cy + h, strokePaint)
            }
        }
        if (preset.showRangeMarkings) {
            val steps = listOf(0.28f, 0.44f, 0.60f, 0.78f)
            steps.forEachIndexed { idx, frac ->
                val y = cy + u * frac
                val hw = u * (0.045f + idx * 0.018f)
                canvas.drawLine(cx - hw, y, cx + hw, y, strokePaint)
                if (!thumb) {
                    canvas.drawText("${(idx + 1) * 4}", cx + hw + u * 0.065f, y + textPaint.textSize * 0.35f, textPaint)
                }
            }
        }
    }

    private fun drawFilledTriangle(
        canvas: Canvas,
        apexX: Float,
        apexY: Float,
        halfWidth: Float,
        height: Float
    ) {
        path.reset()
        path.moveTo(apexX, apexY)
        path.lineTo(apexX - halfWidth, apexY + height)
        path.lineTo(apexX + halfWidth, apexY + height)
        path.close()
        canvas.drawPath(path, fillPaint)
    }
}
