package com.example.s_journal.core.ink.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.MotionPredictor
import android.view.PointerIcon
import android.view.View
import androidx.core.graphics.createBitmap
import com.example.s_journal.core.ink.engine.StrokeBuffer
import com.example.s_journal.core.ink.engine.StrokeProcessor
import com.example.s_journal.core.ink.engine.StrokeRenderer
import com.example.s_journal.core.ink.model.PageTemplate
import com.example.s_journal.core.ink.model.SpenTool
import com.example.s_journal.core.ink.model.Stroke
import com.example.s_journal.core.ink.model.StrokePoint
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

class SpenCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    val strokeBuffer = StrokeBuffer()
    private val strokeProcessor = StrokeProcessor()
    private val strokeRenderer = StrokeRenderer()
    private val motionPredictor = MotionPredictor(context)

    var currentTool: SpenTool = SpenTool.PEN
    var currentColor: Int = StrokeRenderer.ADAPTIVE_INK_DARK_ARGB
    var currentStrokeWidth: Float = 6f

    var isDarkCanvas: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                updateCursorColors()
                rebuildBackingBitmap()
                invalidate()
            }
        }

    var adaptDarkInk: Boolean = true
        set(value) {
            if (field != value) {
                field = value
                rebuildBackingBitmap()
                invalidate()
            }
        }

    var pageTemplate: PageTemplate = PageTemplate.RULED
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var isReadOnly: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                if (value) {
                    isHovering = false
                    isHoveringEraser = false
                }
                invalidate()
            }
        }

    var onStrokesChangedListener: (() -> Unit)? = null
    var onActiveDrawingStateChanged: ((Boolean) -> Unit)? = null

    // S Pen Exclusive Mode: ONLY accepts S Pen stylus events, completely rejects finger and palm touches
    var strictPalmRejection: Boolean = true

    private val activeStrokePoints = ArrayList<StrokePoint>(256)
    private val predictedStrokePoints = ArrayList<StrokePoint>(8)

    private var isErasing = false
    private var isActivelyDrawing = false
    private var lastEraseX = 0f
    private var lastEraseY = 0f
    private var hasLastErasePoint = false

    // S Pen Hover & Live Eraser Ring State
    private var isHovering = false
    private var hoverX = 0f
    private var hoverY = 0f
    private var isHoveringEraser = false

    // Pre-allocated Paints & Rects — strictly zero allocations inside onDraw()
    private val hoverDotPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }
    private val hoverHaloPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val eraserRingPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    private val eraserFillPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }
    private val templatePaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
    }
    private val dirtyRect = Rect()
    private val prevDynamicRect = Rect()
    private var hasPrevDynamicRect = false

    // Hardware backing bitmap: committed strokes are rendered once and drawn in O(1) time
    private var backingBitmap: Bitmap? = null
    private var backingCanvas: Canvas? = null

    init {
        updateCursorColors()
    }

    private fun updateCursorColors() {
        hoverHaloPaint.color = if (isDarkCanvas) 0xCCFFFFFF.toInt() else 0xCC18181B.toInt()
        eraserRingPaint.color = if (isDarkCanvas) 0xDDE5E5EA.toInt() else 0xCC3A3A44.toInt()
        eraserFillPaint.color = if (isDarkCanvas) 0x22FFFFFF else 0x18000000
        templatePaint.color = if (isDarkCanvas) 0xFF19191D.toInt() else 0xFFE4E6ED.toInt()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            val oldBitmap = backingBitmap
            val newBitmap = createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val newCanvas = Canvas(newBitmap)
            backingBitmap = newBitmap
            backingCanvas = newCanvas
            oldBitmap?.recycle()
            rebuildBackingBitmap()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        backingBitmap?.recycle()
        backingBitmap = null
        backingCanvas = null
        strokeRenderer.clearCache()
    }

    private fun rebuildBackingBitmap() {
        val bitmap = backingBitmap ?: return
        val canvas = backingCanvas ?: return
        bitmap.eraseColor(Color.TRANSPARENT)
        strokeRenderer.renderStrokes(canvas, strokeBuffer.strokesView, isDarkCanvas, adaptDarkInk)
    }

    fun setStrokes(strokes: List<Stroke>) {
        strokeBuffer.setStrokes(strokes)
        strokeRenderer.clearCache()
        activeStrokePoints.clear()
        predictedStrokePoints.clear()
        rebuildBackingBitmap()
        invalidate()
    }

    fun undo() {
        if (strokeBuffer.undo()) {
            rebuildBackingBitmap()
            invalidate()
            onStrokesChangedListener?.invoke()
        }
    }

    fun redo() {
        if (strokeBuffer.redo()) {
            rebuildBackingBitmap()
            invalidate()
            onStrokesChangedListener?.invoke()
        }
    }

    fun clear() {
        strokeBuffer.clear()
        strokeRenderer.clearCache()
        activeStrokePoints.clear()
        predictedStrokePoints.clear()
        backingBitmap?.eraseColor(Color.TRANSPARENT)
        invalidate()
        onStrokesChangedListener?.invoke()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 0. Draw subtle One UI 9 paper template directly without View overlay overhead
        drawPageTemplate(canvas)

        // 1. Draw all committed strokes from backing bitmap in O(1)
        val bitmap = backingBitmap
        if (bitmap != null) {
            canvas.drawBitmap(bitmap, 0f, 0f, null)
        } else {
            strokeRenderer.renderStrokes(canvas, strokeBuffer.strokesView, isDarkCanvas, adaptDarkInk)
        }

        // 2. Draw currently active stroke + MotionPredictor wet-ink tip with zero allocations
        if (activeStrokePoints.isNotEmpty() && !isErasing) {
            strokeRenderer.renderPoints(
                canvas = canvas,
                points = activeStrokePoints,
                color = currentColor,
                baseWidth = currentStrokeWidth,
                tool = currentTool,
                isDarkCanvas = isDarkCanvas,
                adaptDarkInk = adaptDarkInk,
                predictedPoints = predictedStrokePoints
            )
        }

        // 3. Draw S Pen Hover Reticle or Live Eraser Boundary Ring
        if (isErasing && hasLastErasePoint) {
            val eraserRadius = currentStrokeWidth * 3f
            canvas.drawCircle(lastEraseX, lastEraseY, eraserRadius, eraserFillPaint)
            canvas.drawCircle(lastEraseX, lastEraseY, eraserRadius, eraserRingPaint)
        } else if (isHovering && !isReadOnly) {
            if (isHoveringEraser) {
                val eraserRadius = currentStrokeWidth * 3f
                canvas.drawCircle(hoverX, hoverY, eraserRadius, eraserFillPaint)
                canvas.drawCircle(hoverX, hoverY, eraserRadius, eraserRingPaint)
            } else {
                val previewRadius = max(currentStrokeWidth * 0.55f, 3.5f)
                val displayInk = StrokeRenderer.resolveDisplayColor(currentColor, isDarkCanvas, adaptDarkInk)
                hoverDotPaint.color = displayInk
                hoverDotPaint.alpha = if (currentTool == SpenTool.HIGHLIGHTER) 115 else 210
                canvas.drawCircle(hoverX, hoverY, previewRadius, hoverDotPaint)
                canvas.drawCircle(hoverX, hoverY, previewRadius + 2f, hoverHaloPaint)
            }
        }
    }

    private fun drawPageTemplate(canvas: Canvas) {
        if (pageTemplate == PageTemplate.BLANK || width <= 0 || height <= 0) return
        val density = resources.displayMetrics.density
        val stepPx = 36f * density
        val topOffsetPx = 76f * density
        val lineThickness = 1f * density

        when (pageTemplate) {
            PageTemplate.RULED -> {
                templatePaint.style = Paint.Style.STROKE
                templatePaint.strokeWidth = lineThickness
                var y = topOffsetPx
                val wF = width.toFloat()
                while (y < height) {
                    canvas.drawLine(0f, y, wF, y, templatePaint)
                    y += stepPx
                }
            }
            PageTemplate.GRID -> {
                templatePaint.style = Paint.Style.STROKE
                templatePaint.strokeWidth = lineThickness
                val gridStep = 28f * density
                val wF = width.toFloat()
                val hF = height.toFloat()
                var y = gridStep
                while (y < hF) {
                    canvas.drawLine(0f, y, wF, y, templatePaint)
                    y += gridStep
                }
                var x = gridStep
                while (x < wF) {
                    canvas.drawLine(x, 0f, x, hF, templatePaint)
                    x += gridStep
                }
            }
            PageTemplate.DOTTED -> {
                templatePaint.style = Paint.Style.FILL
                val dotStep = 24f * density
                val dotRadius = 1.35f * density
                var y = dotStep
                while (y < height) {
                    var x = dotStep
                    while (x < width) {
                        canvas.drawCircle(x, y, dotRadius, templatePaint)
                        x += dotStep
                    }
                    y += dotStep
                }
            }
            PageTemplate.BLANK -> Unit
        }
    }

    private fun setActiveDrawing(active: Boolean) {
        if (isActivelyDrawing != active) {
            isActivelyDrawing = active
            onActiveDrawingStateChanged?.invoke(active)
        }
    }

    private fun commitActiveStroke() {
        predictedStrokePoints.clear()
        if (activeStrokePoints.isNotEmpty()) {
            val newStroke = Stroke(
                id = UUID.randomUUID().toString(),
                points = activeStrokePoints.toList(),
                color = currentColor,
                baseWidth = currentStrokeWidth,
                tool = currentTool
            )
            strokeBuffer.addStroke(newStroke)
            backingCanvas?.let { strokeRenderer.renderStroke(it, newStroke, isDarkCanvas, adaptDarkInk) }
            activeStrokePoints.clear()
            hasPrevDynamicRect = false
            invalidate()
            onStrokesChangedListener?.invoke()
        }
    }

    override fun onResolvePointerIcon(event: MotionEvent, pointerIndex: Int): PointerIcon {
        if (!isReadOnly) {
            val toolType = event.getToolType(pointerIndex)
            if (toolType == MotionEvent.TOOL_TYPE_STYLUS || toolType == MotionEvent.TOOL_TYPE_ERASER) {
                return PointerIcon.getSystemIcon(context, PointerIcon.TYPE_NULL)
            }
        }
        return super.onResolvePointerIcon(event, pointerIndex)
    }

    override fun onHoverEvent(event: MotionEvent): Boolean {
        if (isReadOnly) return super.onHoverEvent(event)
        val toolType = event.getToolType(0)
        if (toolType != MotionEvent.TOOL_TYPE_STYLUS && toolType != MotionEvent.TOOL_TYPE_ERASER) {
            return super.onHoverEvent(event)
        }

        val isSpenButtonPressed = (event.buttonState and MotionEvent.BUTTON_STYLUS_PRIMARY) != 0
        val nextHoverEraser = isSpenButtonPressed ||
            toolType == MotionEvent.TOOL_TYPE_ERASER ||
            currentTool == SpenTool.ERASER

        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE -> {
                hoverX = event.x
                hoverY = event.y
                isHovering = true
                isHoveringEraser = nextHoverEraser
                val radius = if (nextHoverEraser) currentStrokeWidth * 3f + 6f else max(currentStrokeWidth, 8f) + 6f
                invalidateDynamicRegion(hoverX - radius, hoverY - radius, hoverX + radius, hoverY + radius)
                return true
            }
            MotionEvent.ACTION_HOVER_EXIT -> {
                isHovering = false
                isHoveringEraser = false
                if (hasPrevDynamicRect) {
                    @Suppress("DEPRECATION")
                    invalidate(prevDynamicRect)
                    hasPrevDynamicRect = false
                } else {
                    invalidate()
                }
                return true
            }
        }
        return super.onHoverEvent(event)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isReadOnly) return false
        // Track active stylus pointer by ID to avoid premature stroke termination if finger/palm touches
        var activeStylusIndex = -1
        for (i in 0 until event.pointerCount) {
            val toolType = event.getToolType(i)
            if (toolType == MotionEvent.TOOL_TYPE_STYLUS || toolType == MotionEvent.TOOL_TYPE_ERASER) {
                activeStylusIndex = i
                break
            }
        }

        // Strict Palm Rejection: If no S Pen stylus is present anywhere in this event, ignore
        if (strictPalmRejection && activeStylusIndex == -1) {
            return false
        }

        val actionIndex = event.actionIndex
        val actionMasked = event.actionMasked

        val pointerIndex = if (activeStylusIndex != -1) activeStylusIndex else 0
        val toolType = event.getToolType(pointerIndex)

        // S Pen primary side button held down switches to Eraser mode dynamically
        val isSpenButtonPressed = (event.buttonState and MotionEvent.BUTTON_STYLUS_PRIMARY) != 0
        val effectiveTool = if (isSpenButtonPressed || toolType == MotionEvent.TOOL_TYPE_ERASER) {
            SpenTool.ERASER
        } else {
            currentTool
        }

        val x = event.getX(pointerIndex)
        val y = event.getY(pointerIndex)
        val eraserRadius = currentStrokeWidth * 3f

        when (actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                // Low latency: Request unbuffered dispatch to eliminate vsync batching delays
                requestUnbufferedDispatch(event)
                parent?.requestDisallowInterceptTouchEvent(true)
                isHovering = false
                setActiveDrawing(true)

                if (effectiveTool == SpenTool.ERASER) {
                    isErasing = true
                    predictedStrokePoints.clear()
                    strokeBuffer.beginEraseGesture()
                    lastEraseX = x
                    lastEraseY = y
                    hasLastErasePoint = true
                    val erased = strokeBuffer.eraseStrokesIntersecting(x, y, eraserRadius)
                    if (erased) {
                        rebuildBackingBitmap()
                        invalidate()
                        onStrokesChangedListener?.invoke()
                    } else {
                        val pad = eraserRadius + 6f
                        invalidateDynamicRegion(x - pad, y - pad, x + pad, y + pad)
                    }
                } else {
                    isErasing = false
                    hasLastErasePoint = false
                    activeStrokePoints.clear()
                    predictedStrokePoints.clear()
                    hasPrevDynamicRect = false
                    motionPredictor.record(event)
                    strokeProcessor.appendPointsFromEvent(
                        event = event,
                        pointerIndex = pointerIndex,
                        outPoints = activeStrokePoints,
                        forceIncludeCurrent = true
                    )
                    invalidateActiveTail(0)
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isErasing || effectiveTool == SpenTool.ERASER) {
                    if (!isErasing) {
                        isErasing = true
                        predictedStrokePoints.clear()
                        strokeBuffer.beginEraseGesture()
                    }
                    var erasedAny = false
                    var prevX = if (hasLastErasePoint) lastEraseX else x
                    var prevY = if (hasLastErasePoint) lastEraseY else y

                    for (i in 0 until event.historySize) {
                        val hx = event.getHistoricalX(pointerIndex, i)
                        val hy = event.getHistoricalY(pointerIndex, i)
                        if (strokeBuffer.eraseStrokesAlongSegment(prevX, prevY, hx, hy, eraserRadius)) {
                            erasedAny = true
                        }
                        prevX = hx
                        prevY = hy
                    }
                    if (strokeBuffer.eraseStrokesAlongSegment(prevX, prevY, x, y, eraserRadius)) {
                        erasedAny = true
                    }

                    lastEraseX = x
                    lastEraseY = y
                    hasLastErasePoint = true

                    if (erasedAny) {
                        rebuildBackingBitmap()
                        invalidate()
                        onStrokesChangedListener?.invoke()
                    } else {
                        val pad = eraserRadius + 6f
                        invalidateDynamicRegion(x - pad, y - pad, x + pad, y + pad)
                    }
                } else {
                    motionPredictor.record(event)
                    val previousSize = activeStrokePoints.size
                    strokeProcessor.appendPointsFromEvent(
                        event = event,
                        pointerIndex = pointerIndex,
                        outPoints = activeStrokePoints
                    )
                    updatePredictedPoints(event, pointerIndex)
                    invalidateActiveTail(max(0, previousSize - 2))
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                setActiveDrawing(false)
                if (isErasing) {
                    strokeBuffer.endEraseGesture()
                    isErasing = false
                    hasLastErasePoint = false
                    invalidate()
                    onStrokesChangedListener?.invoke()
                } else if (effectiveTool != SpenTool.ERASER) {
                    strokeProcessor.appendPointsFromEvent(
                        event = event,
                        pointerIndex = pointerIndex,
                        outPoints = activeStrokePoints,
                        forceIncludeCurrent = true
                    )
                    commitActiveStroke()
                } else {
                    activeStrokePoints.clear()
                    predictedStrokePoints.clear()
                }
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                // Only commit stroke if the pointer that lifted was the stylus
                if (actionIndex == activeStylusIndex) {
                    setActiveDrawing(false)
                    if (isErasing) {
                        strokeBuffer.endEraseGesture()
                        isErasing = false
                        hasLastErasePoint = false
                        invalidate()
                        onStrokesChangedListener?.invoke()
                    } else if (effectiveTool != SpenTool.ERASER) {
                        commitActiveStroke()
                    } else {
                        activeStrokePoints.clear()
                        predictedStrokePoints.clear()
                    }
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                setActiveDrawing(false)
                if (isErasing) {
                    strokeBuffer.cancelEraseGesture()
                    isErasing = false
                    hasLastErasePoint = false
                    rebuildBackingBitmap()
                }
                activeStrokePoints.clear()
                predictedStrokePoints.clear()
                hasPrevDynamicRect = false
                invalidate()
                return true
            }
        }

        return super.onTouchEvent(event)
    }

    private fun updatePredictedPoints(event: MotionEvent, pointerIndex: Int) {
        predictedStrokePoints.clear()
        if (!motionPredictor.isPredictionAvailable(event.deviceId, event.source)) return

        val refreshRate = display?.refreshRate?.coerceAtLeast(60f) ?: 60f
        val framePeriodNanos = (1_000_000_000f / refreshRate).toLong()
        val predicted = motionPredictor.predict(SystemClock.uptimeMillis() * 1_000_000L + framePeriodNanos) ?: return
        try {
            val predPointerIndex = if (pointerIndex < predicted.pointerCount) pointerIndex else 0
            val lastReal = activeStrokePoints.lastOrNull()
            for (i in 0 until predicted.historySize) {
                val pt = strokeProcessor.filterAndSmoothPoint(
                    lastPoint = predictedStrokePoints.lastOrNull() ?: lastReal,
                    rawX = predicted.getHistoricalX(predPointerIndex, i),
                    rawY = predicted.getHistoricalY(predPointerIndex, i),
                    rawPressure = predicted.getHistoricalPressure(predPointerIndex, i),
                    rawTilt = predicted.getHistoricalAxisValue(MotionEvent.AXIS_TILT, predPointerIndex, i),
                    timestamp = predicted.getHistoricalEventTime(i)
                )
                if (pt != null) predictedStrokePoints.add(pt)
            }
            val currentPred = strokeProcessor.filterAndSmoothPoint(
                lastPoint = predictedStrokePoints.lastOrNull() ?: lastReal,
                rawX = predicted.getX(predPointerIndex),
                rawY = predicted.getY(predPointerIndex),
                rawPressure = predicted.getPressure(predPointerIndex),
                rawTilt = predicted.getAxisValue(MotionEvent.AXIS_TILT, predPointerIndex),
                timestamp = predicted.eventTime
            )
            if (currentPred != null) predictedStrokePoints.add(currentPred)
        } finally {
            predicted.recycle()
        }
    }

    private fun invalidateActiveTail(startIndex: Int) {
        if (activeStrokePoints.isEmpty()) {
            invalidate()
            return
        }
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE

        for (i in startIndex until activeStrokePoints.size) {
            val pt = activeStrokePoints[i]
            if (pt.x < minX) minX = pt.x
            if (pt.x > maxX) maxX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.y > maxY) maxY = pt.y
        }
        for (i in predictedStrokePoints.indices) {
            val pt = predictedStrokePoints[i]
            if (pt.x < minX) minX = pt.x
            if (pt.x > maxX) maxX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.y > maxY) maxY = pt.y
        }

        val pad = currentStrokeWidth * 3f + 12f
        invalidateDynamicRegion(minX - pad, minY - pad, maxX + pad, maxY + pad)
    }

    private fun invalidateDynamicRegion(left: Float, top: Float, right: Float, bottom: Float) {
        val l = max(0, floor(left.toDouble()).toInt())
        val t = max(0, floor(top.toDouble()).toInt())
        val r = min(width, ceil(right.toDouble()).toInt())
        val b = min(height, ceil(bottom.toDouble()).toInt())

        dirtyRect.set(l, t, r, b)
        if (hasPrevDynamicRect) {
            dirtyRect.union(prevDynamicRect)
        }
        prevDynamicRect.set(l, t, r, b)
        hasPrevDynamicRect = true

        @Suppress("DEPRECATION")
        invalidate(dirtyRect)
    }
}
