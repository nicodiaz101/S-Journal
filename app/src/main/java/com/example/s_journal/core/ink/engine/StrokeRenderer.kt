package com.example.s_journal.core.ink.engine

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.example.s_journal.core.ink.model.SpenTool
import com.example.s_journal.core.ink.model.Stroke
import com.example.s_journal.core.ink.model.StrokePoint
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class StrokeRenderer {

    companion object {
        const val ADAPTIVE_INK_DARK_ARGB: Int = 0xFF18181B.toInt()
        const val ADAPTIVE_INK_LIGHT_ARGB: Int = 0xFFF2F2F7.toInt()

        private const val PURE_BLACK_ARGB: Int = 0xFF000000.toInt()
        private const val PURE_WHITE_ARGB: Int = 0xFFFFFFFF.toInt()
        private const val LEGACY_DARK_INK_ARGB: Int = 0xFF1C1B1F.toInt()
        private const val LEGACY_LIGHT_INK_ARGB: Int = 0xFFEDEDF0.toInt()

        private const val MAX_PATH_CACHE_ENTRIES = 512

        /**
         * Samsung Notes-style adaptive neutral ink:
         * Default monochrome strokes (black/white) automatically invert between Light and Dark
         * paper backgrounds so handwritten journal entries never become invisible on theme switch.
         * Chromatic colors (blue, red, green, etc.) are preserved verbatim.
         */
        fun resolveDisplayColor(
            color: Int,
            isDarkCanvas: Boolean,
            adaptDarkInk: Boolean = true
        ): Int {
            if (!adaptDarkInk) return color
            val isNeutralMonochrome = color == PURE_BLACK_ARGB ||
                color == PURE_WHITE_ARGB ||
                color == ADAPTIVE_INK_DARK_ARGB ||
                color == ADAPTIVE_INK_LIGHT_ARGB ||
                color == LEGACY_DARK_INK_ARGB ||
                color == LEGACY_LIGHT_INK_ARGB

            return if (isNeutralMonochrome) {
                if (isDarkCanvas) ADAPTIVE_INK_LIGHT_ARGB else ADAPTIVE_INK_DARK_ARGB
            } else {
                color
            }
        }
    }

    private val fillPaint = Paint().apply {
        isAntiAlias = true
        isDither = true
        style = Paint.Style.FILL
    }

    private val highlighterPaint = Paint().apply {
        isAntiAlias = true
        isDither = true
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    // Reusable scratch Path and ribbon vertex arrays — zero allocations during onDraw
    private val scratchPath = Path().apply {
        fillType = Path.FillType.WINDING
    }
    private var leftX = FloatArray(256)
    private var leftY = FloatArray(256)
    private var rightX = FloatArray(256)
    private var rightY = FloatArray(256)

    // Bounded LRU cache of pre-tessellated Paths for committed strokes
    private val committedPathCache = object : LinkedHashMap<String, Path>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Path>?): Boolean {
            return size > MAX_PATH_CACHE_ENTRIES
        }
    }

    fun clearCache() {
        committedPathCache.clear()
    }

    fun renderStrokes(
        canvas: Canvas,
        strokes: List<Stroke>,
        isDarkCanvas: Boolean = false,
        adaptDarkInk: Boolean = true
    ) {
        for (i in strokes.indices) {
            renderStroke(canvas, strokes[i], isDarkCanvas, adaptDarkInk)
        }
    }

    fun renderStroke(
        canvas: Canvas,
        stroke: Stroke,
        isDarkCanvas: Boolean = false,
        adaptDarkInk: Boolean = true
    ) {
        if (stroke.tool == SpenTool.ERASER || stroke.points.isEmpty()) return

        val displayColor = resolveDisplayColor(stroke.color, isDarkCanvas, adaptDarkInk)

        if (stroke.points.size == 1) {
            renderSingleDot(canvas, stroke.points[0], displayColor, stroke.baseWidth, stroke.tool)
            return
        }

        val cached = committedPathCache[stroke.id]
        val pathToDraw = if (cached != null) {
            cached
        } else {
            val built = Path().apply { fillType = Path.FillType.WINDING }
            when (stroke.tool) {
                SpenTool.HIGHLIGHTER -> buildHighlighterPath(built, stroke.points, emptyList())
                SpenTool.PEN, SpenTool.PENCIL -> buildRibbonPath(
                    outPath = built,
                    points = stroke.points,
                    predictedPoints = emptyList(),
                    baseWidth = stroke.baseWidth,
                    tool = stroke.tool,
                    applyEndTaper = true
                )
                SpenTool.ERASER -> return
            }
            committedPathCache[stroke.id] = built
            built
        }

        drawPreparedPath(canvas, pathToDraw, displayColor, stroke.baseWidth, stroke.tool)
    }

    fun renderPoints(
        canvas: Canvas,
        points: List<StrokePoint>,
        color: Int,
        baseWidth: Float,
        tool: SpenTool,
        isDarkCanvas: Boolean = false,
        adaptDarkInk: Boolean = true,
        predictedPoints: List<StrokePoint> = emptyList()
    ) {
        if (tool == SpenTool.ERASER) return
        val totalSize = points.size + predictedPoints.size
        if (totalSize == 0) return

        val displayColor = resolveDisplayColor(color, isDarkCanvas, adaptDarkInk)

        if (totalSize == 1) {
            val single = if (points.isNotEmpty()) points[0] else predictedPoints[0]
            renderSingleDot(canvas, single, displayColor, baseWidth, tool)
            return
        }

        scratchPath.rewind()
        when (tool) {
            SpenTool.HIGHLIGHTER -> buildHighlighterPath(scratchPath, points, predictedPoints)
            SpenTool.PEN, SpenTool.PENCIL -> buildRibbonPath(
                outPath = scratchPath,
                points = points,
                predictedPoints = predictedPoints,
                baseWidth = baseWidth,
                tool = tool,
                applyEndTaper = false
            )
            SpenTool.ERASER -> return
        }

        drawPreparedPath(canvas, scratchPath, displayColor, baseWidth, tool)
    }

    private fun renderSingleDot(
        canvas: Canvas,
        point: StrokePoint,
        displayColor: Int,
        baseWidth: Float,
        tool: SpenTool
    ) {
        val radius = calculateStrokeWidth(baseWidth, point.pressure, point.tilt, 0f, tool) / 2f
        fillPaint.color = displayColor
        fillPaint.alpha = when (tool) {
            SpenTool.HIGHLIGHTER -> 92
            SpenTool.PENCIL -> 205
            else -> (displayColor ushr 24)
        }
        canvas.drawCircle(point.x, point.y, max(radius, 0.75f), fillPaint)
    }

    private fun drawPreparedPath(
        canvas: Canvas,
        path: Path,
        displayColor: Int,
        baseWidth: Float,
        tool: SpenTool
    ) {
        when (tool) {
            SpenTool.HIGHLIGHTER -> {
                highlighterPaint.color = displayColor
                highlighterPaint.alpha = 92
                highlighterPaint.strokeWidth = baseWidth * 2.6f
                canvas.drawPath(path, highlighterPaint)
            }
            SpenTool.PEN -> {
                fillPaint.color = displayColor
                fillPaint.alpha = (displayColor ushr 24)
                canvas.drawPath(path, fillPaint)
            }
            SpenTool.PENCIL -> {
                fillPaint.color = displayColor
                fillPaint.alpha = 205
                canvas.drawPath(path, fillPaint)
            }
            SpenTool.ERASER -> Unit
        }
    }

    private fun buildHighlighterPath(
        outPath: Path,
        points: List<StrokePoint>,
        predictedPoints: List<StrokePoint>
    ) {
        val total = points.size + predictedPoints.size
        if (total < 2) return

        val first = pointAt(points, predictedPoints, 0)
        outPath.moveTo(first.x, first.y)

        for (i in 1 until total) {
            val p0 = pointAt(points, predictedPoints, i - 1)
            val p1 = pointAt(points, predictedPoints, i)
            val midX = (p0.x + p1.x) * 0.5f
            val midY = (p0.y + p1.y) * 0.5f
            outPath.quadTo(p0.x, p0.y, midX, midY)
        }
        val last = pointAt(points, predictedPoints, total - 1)
        outPath.lineTo(last.x, last.y)
    }

    /**
     * Builds a smooth, single closed variable-width filled ribbon Path along the stroke centerline.
     * Uses smoothed tangent normals, quadratic Bézier curve edges, pressure + velocity + tilt
     * modulation, and natural end-of-stroke tapering.
     */
    private fun buildRibbonPath(
        outPath: Path,
        points: List<StrokePoint>,
        predictedPoints: List<StrokePoint>,
        baseWidth: Float,
        tool: SpenTool,
        applyEndTaper: Boolean
    ) {
        val total = points.size + predictedPoints.size
        if (total < 2) return

        ensureRibbonCapacity(total)

        var prevNx = 0f
        var prevNy = 1f
        var hasNormal = false

        for (i in 0 until total) {
            val curr = pointAt(points, predictedPoints, i)
            val prev = if (i > 0) pointAt(points, predictedPoints, i - 1) else curr
            val next = if (i < total - 1) pointAt(points, predictedPoints, i + 1) else curr

            val tx = next.x - prev.x
            val ty = next.y - prev.y
            val len = hypot(tx, ty)

            val nx: Float
            val ny: Float
            if (len > 0.001f) {
                val rawNx = -ty / len
                val rawNy = tx / len
                if (hasNormal) {
                    // Blend tangent normal gently to prevent ribbon twist on sharp turns
                    val bx = prevNx * 0.35f + rawNx * 0.65f
                    val by = prevNy * 0.35f + rawNy * 0.65f
                    val bLen = hypot(bx, by)
                    if (bLen > 0.001f) {
                        nx = bx / bLen
                        ny = by / bLen
                    } else {
                        nx = rawNx
                        ny = rawNy
                    }
                } else {
                    nx = rawNx
                    ny = rawNy
                    hasNormal = true
                }
                prevNx = nx
                prevNy = ny
            } else {
                nx = prevNx
                ny = prevNy
            }

            // Velocity in px/ms for subtle organic calligraphic thinning on fast flicks
            val dt = max(1L, curr.timestamp - prev.timestamp).toFloat()
            val segDist = hypot(curr.x - prev.x, curr.y - prev.y)
            val velocity = if (i == 0) 0f else segDist / dt

            var halfWidth = calculateStrokeWidth(baseWidth, curr.pressure, curr.tilt, velocity, tool) * 0.5f

            // Natural calligraphic taper on stroke tail
            if (applyEndTaper && total >= 6 && i >= total - 3) {
                val tailFactor = when (total - 1 - i) {
                    0 -> 0.48f
                    1 -> 0.70f
                    else -> 0.88f
                }
                halfWidth *= tailFactor
            }

            halfWidth = max(halfWidth, 0.5f)
            leftX[i] = curr.x + nx * halfWidth
            leftY[i] = curr.y + ny * halfWidth
            rightX[i] = curr.x - nx * halfWidth
            rightY[i] = curr.y - ny * halfWidth
        }

        // 1. Start at left[0] and trace smooth quadratic Bézier along the left boundary
        outPath.moveTo(leftX[0], leftY[0])
        for (i in 1 until total - 1) {
            val midX = (leftX[i] + leftX[i + 1]) * 0.5f
            val midY = (leftY[i] + leftY[i + 1]) * 0.5f
            outPath.quadTo(leftX[i], leftY[i], midX, midY)
        }
        outPath.lineTo(leftX[total - 1], leftY[total - 1])

        // 2. Smooth rounded end cap at the tip
        val lastPt = pointAt(points, predictedPoints, total - 1)
        val endDirX = (lastPt.x - pointAt(points, predictedPoints, total - 2).x)
        val endDirY = (lastPt.y - pointAt(points, predictedPoints, total - 2).y)
        val endLen = hypot(endDirX, endDirY)
        val endHalfW = hypot(leftX[total - 1] - lastPt.x, leftY[total - 1] - lastPt.y)
        if (endLen > 0.001f) {
            val tipCtrlX = lastPt.x + (endDirX / endLen) * endHalfW * 1.15f
            val tipCtrlY = lastPt.y + (endDirY / endLen) * endHalfW * 1.15f
            outPath.quadTo(tipCtrlX, tipCtrlY, rightX[total - 1], rightY[total - 1])
        } else {
            outPath.lineTo(rightX[total - 1], rightY[total - 1])
        }

        // 3. Trace smooth quadratic Bézier back along the right boundary
        for (i in total - 2 downTo 1) {
            val midX = (rightX[i] + rightX[i - 1]) * 0.5f
            val midY = (rightY[i] + rightY[i - 1]) * 0.5f
            outPath.quadTo(rightX[i], rightY[i], midX, midY)
        }
        outPath.lineTo(rightX[0], rightY[0])

        // 4. Smooth rounded start cap
        val firstPt = pointAt(points, predictedPoints, 0)
        val startDirX = firstPt.x - pointAt(points, predictedPoints, 1).x
        val startDirY = firstPt.y - pointAt(points, predictedPoints, 1).y
        val startLen = hypot(startDirX, startDirY)
        val startHalfW = hypot(leftX[0] - firstPt.x, leftY[0] - firstPt.y)
        if (startLen > 0.001f) {
            val capCtrlX = firstPt.x + (startDirX / startLen) * startHalfW * 1.15f
            val capCtrlY = firstPt.y + (startDirY / startLen) * startHalfW * 1.15f
            outPath.quadTo(capCtrlX, capCtrlY, leftX[0], leftY[0])
        }

        outPath.close()
    }

    private fun pointAt(
        points: List<StrokePoint>,
        predictedPoints: List<StrokePoint>,
        index: Int
    ): StrokePoint {
        return if (index < points.size) points[index] else predictedPoints[index - points.size]
    }

    private fun ensureRibbonCapacity(required: Int) {
        if (required <= leftX.size) return
        var newCap = leftX.size
        while (newCap < required) {
            newCap *= 2
        }
        leftX = FloatArray(newCap)
        leftY = FloatArray(newCap)
        rightX = FloatArray(newCap)
        rightY = FloatArray(newCap)
    }

    private fun calculateStrokeWidth(
        baseWidth: Float,
        pressure: Float,
        tilt: Float,
        velocityPxPerMs: Float,
        tool: SpenTool
    ): Float {
        val p = pressure.coerceIn(0.08f, 1.0f)
        val velocityFactor = 1f - min(velocityPxPerMs * 0.045f, 0.22f)
        return when (tool) {
            SpenTool.PEN -> {
                // Smooth Samsung Notes fountain/gel feel: 38%..155% pressure + subtle speed thinning
                baseWidth * (0.38f + 1.17f * p) * velocityFactor
            }
            SpenTool.PENCIL -> {
                // Graphite pencil: pressure + tilt shading widening (0..1.57 rad)
                val tiltWidening = 1f + (tilt.coerceIn(0f, 1.3f) * 0.55f)
                baseWidth * (0.55f + 0.80f * p) * tiltWidening
            }
            SpenTool.HIGHLIGHTER -> {
                baseWidth * 2.6f
            }
            SpenTool.ERASER -> {
                baseWidth * 3f
            }
        }
    }
}
