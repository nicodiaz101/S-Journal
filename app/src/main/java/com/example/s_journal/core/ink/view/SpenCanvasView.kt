package com.example.s_journal.core.ink.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.MotionPredictor
import android.view.PointerIcon
import android.view.View
import androidx.core.graphics.createBitmap
import com.example.s_journal.core.ink.engine.CanvasViewportTransform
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

    companion object {
        private const val RULED_STEP_PAGE = 64f
        private const val RULED_TOP_OFFSET_PAGE = 136f
        private const val GRID_STEP_PAGE = 50f
        private const val DOTTED_STEP_PAGE = 42f
    }

    val strokeBuffer = StrokeBuffer()
    private val strokeProcessor = StrokeProcessor()
    private val strokeRenderer = StrokeRenderer()
    private val motionPredictor = MotionPredictor(context)
    private val viewport = CanvasViewportTransform()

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

    // Finger vertical scroll tracking when content extends beyond viewport
    private var isFingerScrolling = false
    private var fingerScrollPointerId = MotionEvent.INVALID_POINTER_ID
    private var lastFingerScrollY = 0f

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
    private val scrollbarPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }
    private val scrollbarRect = RectF()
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
        scrollbarPaint.color = if (isDarkCanvas) 0x55FFFFFF else 0x44000000
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            viewport.update(w, h, strokeBuffer.strokesView)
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

    private fun refreshViewportAndRebuild() {
        viewport.update(width, height, strokeBuffer.strokesView)
        rebuildBackingBitmap()
    }

    private fun rebuildBackingBitmap() {
        val bitmap = backingBitmap ?: return
        val canvas = backingCanvas ?: return
        bitmap.eraseColor(Color.TRANSPARENT)
        val saveCount = canvas.save()
        canvas.scale(viewport.scale, viewport.scale)
        canvas.translate(0f, -viewport.scrollOffsetPageY)
        strokeRenderer.renderStrokes(canvas, strokeBuffer.strokesView, isDarkCanvas, adaptDarkInk)
        canvas.restoreToCount(saveCount)
    }

    fun setStrokes(strokes: List<Stroke>) {
        strokeBuffer.setStrokes(strokes)
        strokeRenderer.clearCache()
        activeStrokePoints.clear()
        predictedStrokePoints.clear()
        viewport.resetScroll()
        refreshViewportAndRebuild()
        invalidate()
    }

    fun undo() {
        if (strokeBuffer.undo()) {
            refreshViewportAndRebuild()
            invalidate()
            onStrokesChangedListener?.invoke()
        }
    }

    fun redo() {
        if (strokeBuffer.redo()) {
            refreshViewportAndRebuild()
            invalidate()
            onStrokesChangedListener?.invoke()
        }
    }

    fun clear() {
        strokeBuffer.clear()
        strokeRenderer.clearCache()
        activeStrokePoints.clear()
        predictedStrokePoints.clear()
        viewport.resetScroll()
        viewport.update(width, height, strokeBuffer.strokesView)
        backingBitmap?.eraseColor(Color.TRANSPARENT)
        invalidate()
        onStrokesChangedListener?.invoke()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 0. Draw subtle One UI 9 paper template locked to virtual page space
        val saveTemplate = canvas.save()
        canvas.scale(viewport.scale, viewport.scale)
        canvas.translate(0f, -viewport.scrollOffsetPageY)
        drawPageTemplateInPageSpace(canvas)
        canvas.restoreToCount(saveTemplate)

        // 1. Draw all committed strokes from backing bitmap in O(1)
        val bitmap = backingBitmap
        if (bitmap != null) {
            canvas.drawBitmap(bitmap, 0f, 0f, null)
        } else {
            val saveFallback = canvas.save()
            canvas.scale(viewport.scale, viewport.scale)
            canvas.translate(0f, -viewport.scrollOffsetPageY)
            strokeRenderer.renderStrokes(canvas, strokeBuffer.strokesView, isDarkCanvas, adaptDarkInk)
            canvas.restoreToCount(saveFallback)
        }

        // 2. Draw currently active stroke + MotionPredictor wet-ink tip in virtual page space
        if (activeStrokePoints.isNotEmpty() && !isErasing) {
            val saveActive = canvas.save()
            canvas.scale(viewport.scale, viewport.scale)
            canvas.translate(0f, -viewport.scrollOffsetPageY)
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
            canvas.restoreToCount(saveActive)
        }

        // 3. Draw S Pen Hover Reticle or Live Eraser Boundary Ring in screen pixels
        if (isErasing && hasLastErasePoint) {
            val eraserRadiusScreen = currentStrokeWidth * 3f * viewport.scale
            canvas.drawCircle(lastEraseX, lastEraseY, eraserRadiusScreen, eraserFillPaint)
            canvas.drawCircle(lastEraseX, lastEraseY, eraserRadiusScreen, eraserRingPaint)
        } else if (isHovering && !isReadOnly) {
            if (isHoveringEraser) {
                val eraserRadiusScreen = currentStrokeWidth * 3f * viewport.scale
                canvas.drawCircle(hoverX, hoverY, eraserRadiusScreen, eraserFillPaint)
                canvas.drawCircle(hoverX, hoverY, eraserRadiusScreen, eraserRingPaint)
            } else {
                val previewRadius = max(currentStrokeWidth * 0.55f * viewport.scale, 3.5f)
                val displayInk = StrokeRenderer.resolveDisplayColor(currentColor, isDarkCanvas, adaptDarkInk)
                hoverDotPaint.color = displayInk
                hoverDotPaint.alpha = if (currentTool == SpenTool.HIGHLIGHTER) 115 else 210
                canvas.drawCircle(hoverX, hoverY, previewRadius, hoverDotPaint)
                canvas.drawCircle(hoverX, hoverY, previewRadius + 2f, hoverHaloPaint)
            }
        }

        // 4. Subtle One UI vertical scrollbar thumb when rotated/panned content exceeds height
        drawScrollbar(canvas)
    }

    private fun drawScrollbar(canvas: Canvas) {
        val maxScroll = viewport.maxScrollPageY
        if (maxScroll <= 0f || width <= 0 || height <= 0) return
        val totalPageHeight = viewport.contentBottomPageY.coerceAtLeast(1f)
        val density = resources.displayMetrics.density
        val barWidthPx = 4f * density
        val marginPx = 6f * density
        val minThumbHeight = 36f * density
        val trackHeight = (height - marginPx * 2f).coerceAtLeast(minThumbHeight)
        val thumbHeight = max(minThumbHeight, trackHeight * (viewport.visiblePageHeight / totalPageHeight))
        val scrollFraction = (viewport.scrollOffsetPageY / maxScroll).coerceIn(0f, 1f)
        val thumbTop = marginPx + (trackHeight - thumbHeight) * scrollFraction
        val right = width - marginPx
        scrollbarRect.set(right - barWidthPx, thumbTop, right, thumbTop + thumbHeight)
        val corner = barWidthPx * 0.5f
        canvas.drawRoundRect(scrollbarRect, corner, corner, scrollbarPaint)
    }

    private fun drawPageTemplateInPageSpace(canvas: Canvas) {
        if (pageTemplate == PageTemplate.BLANK || width <= 0 || height <= 0 || viewport.scale <= 0f) return
        val density = resources.displayMetrics.density
        val safeScale = viewport.scale.coerceAtLeast(0.25f)
        val lineThicknessPage = (1f * density) / safeScale
        val topPage = viewport.scrollOffsetPageY
        val bottomPage = topPage + viewport.visiblePageHeight
        val pageWidth = viewport.effectivePageWidth

        when (pageTemplate) {
            PageTemplate.RULED -> {
                templatePaint.style = Paint.Style.STROKE
                templatePaint.strokeWidth = lineThicknessPage
                var y = if (topPage > RULED_TOP_OFFSET_PAGE) {
                    val stepsPast = ceil(((topPage - RULED_TOP_OFFSET_PAGE) / RULED_STEP_PAGE).toDouble()).toFloat()
                    RULED_TOP_OFFSET_PAGE + stepsPast * RULED_STEP_PAGE
                } else {
                    RULED_TOP_OFFSET_PAGE
                }
                while (y < bottomPage) {
                    canvas.drawLine(0f, y, pageWidth, y, templatePaint)
                    y += RULED_STEP_PAGE
                }
            }
            PageTemplate.GRID -> {
                templatePaint.style = Paint.Style.STROKE
                templatePaint.strokeWidth = lineThicknessPage
                var y = if (topPage > GRID_STEP_PAGE) {
                    ceil((topPage / GRID_STEP_PAGE).toDouble()).toFloat() * GRID_STEP_PAGE
                } else {
                    GRID_STEP_PAGE
                }
                while (y < bottomPage) {
                    canvas.drawLine(0f, y, pageWidth, y, templatePaint)
                    y += GRID_STEP_PAGE
                }
                var x = GRID_STEP_PAGE
                while (x < pageWidth) {
                    canvas.drawLine(x, topPage, x, bottomPage, templatePaint)
                    x += GRID_STEP_PAGE
                }
            }
            PageTemplate.DOTTED -> {
                templatePaint.style = Paint.Style.FILL
                val dotRadiusPage = (1.35f * density) / safeScale
                var y = if (topPage > DOTTED_STEP_PAGE) {
                    ceil((topPage / DOTTED_STEP_PAGE).toDouble()).toFloat() * DOTTED_STEP_PAGE
                } else {
                    DOTTED_STEP_PAGE
                }
                while (y < bottomPage) {
                    var x = DOTTED_STEP_PAGE
                    while (x < pageWidth) {
                        canvas.drawCircle(x, y, dotRadiusPage, templatePaint)
                        x += DOTTED_STEP_PAGE
                    }
                    y += DOTTED_STEP_PAGE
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
            val prevEffectiveWidth = viewport.effectivePageWidth
            val newStroke = Stroke(
                id = UUID.randomUUID().toString(),
                points = activeStrokePoints.toList(),
                color = currentColor,
                baseWidth = currentStrokeWidth,
                tool = currentTool
            )
            strokeBuffer.addStroke(newStroke)
            viewport.update(width, height, strokeBuffer.strokesView)
            if (viewport.effectivePageWidth != prevEffectiveWidth) {
                rebuildBackingBitmap()
            } else {
                backingCanvas?.let { canvas ->
                    val saveCount = canvas.save()
                    canvas.scale(viewport.scale, viewport.scale)
                    canvas.translate(0f, -viewport.scrollOffsetPageY)
                    strokeRenderer.renderStroke(canvas, newStroke, isDarkCanvas, adaptDarkInk)
                    canvas.restoreToCount(saveCount)
                }
            }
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
                val radius = if (nextHoverEraser) {
                    currentStrokeWidth * 3f * viewport.scale + 6f
                } else {
                    max(currentStrokeWidth * viewport.scale, 8f) + 6f
                }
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
        // Track active stylus pointer by ID to avoid premature stroke termination if finger/palm touches
        var activeStylusIndex = -1
        for (i in 0 until event.pointerCount) {
            val toolType = event.getToolType(i)
            if (toolType == MotionEvent.TOOL_TYPE_STYLUS || toolType == MotionEvent.TOOL_TYPE_ERASER) {
                activeStylusIndex = i
                break
            }
        }

        // Single-finger vertical pan when rotated/tall page content extends beyond viewport
        if (activeStylusIndex == -1 && (isReadOnly || strictPalmRejection) && viewport.maxScrollPageY > 0f) {
            return handleFingerVerticalScroll(event)
        }

        if (isReadOnly) return false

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
        val pageX = viewport.screenToPageX(x)
        val pageY = viewport.screenToPageY(y)
        val eraserRadiusPage = currentStrokeWidth * 3f
        val eraserRadiusScreen = eraserRadiusPage * viewport.scale
        val minDistPage = StrokeProcessor.DEFAULT_MIN_DISTANCE_PX / viewport.scale.coerceAtLeast(0.25f)

        when (actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                // Low latency: Request unbuffered dispatch to eliminate vsync batching delays
                requestUnbufferedDispatch(event)
                parent?.requestDisallowInterceptTouchEvent(true)
                isHovering = false
                isFingerScrolling = false
                setActiveDrawing(true)

                if (effectiveTool == SpenTool.ERASER) {
                    isErasing = true
                    predictedStrokePoints.clear()
                    strokeBuffer.beginEraseGesture()
                    lastEraseX = x
                    lastEraseY = y
                    hasLastErasePoint = true
                    val erased = strokeBuffer.eraseStrokesIntersecting(pageX, pageY, eraserRadiusPage)
                    if (erased) {
                        refreshViewportAndRebuild()
                        invalidate()
                        onStrokesChangedListener?.invoke()
                    } else {
                        val pad = eraserRadiusScreen + 6f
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
                        minDistancePx = minDistPage,
                        forceIncludeCurrent = true,
                        transformX = viewport::screenToPageX,
                        transformY = viewport::screenToPageY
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
                    var prevPageX = viewport.screenToPageX(if (hasLastErasePoint) lastEraseX else x)
                    var prevPageY = viewport.screenToPageY(if (hasLastErasePoint) lastEraseY else y)

                    for (i in 0 until event.historySize) {
                        val hxPage = viewport.screenToPageX(event.getHistoricalX(pointerIndex, i))
                        val hyPage = viewport.screenToPageY(event.getHistoricalY(pointerIndex, i))
                        if (strokeBuffer.eraseStrokesAlongSegment(prevPageX, prevPageY, hxPage, hyPage, eraserRadiusPage)) {
                            erasedAny = true
                        }
                        prevPageX = hxPage
                        prevPageY = hyPage
                    }
                    if (strokeBuffer.eraseStrokesAlongSegment(prevPageX, prevPageY, pageX, pageY, eraserRadiusPage)) {
                        erasedAny = true
                    }

                    lastEraseX = x
                    lastEraseY = y
                    hasLastErasePoint = true

                    if (erasedAny) {
                        refreshViewportAndRebuild()
                        invalidate()
                        onStrokesChangedListener?.invoke()
                    } else {
                        val pad = eraserRadiusScreen + 6f
                        invalidateDynamicRegion(x - pad, y - pad, x + pad, y + pad)
                    }
                } else {
                    motionPredictor.record(event)
                    val previousSize = activeStrokePoints.size
                    strokeProcessor.appendPointsFromEvent(
                        event = event,
                        pointerIndex = pointerIndex,
                        outPoints = activeStrokePoints,
                        minDistancePx = minDistPage,
                        transformX = viewport::screenToPageX,
                        transformY = viewport::screenToPageY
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
                        minDistancePx = minDistPage,
                        forceIncludeCurrent = true,
                        transformX = viewport::screenToPageX,
                        transformY = viewport::screenToPageY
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
                    refreshViewportAndRebuild()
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

    private fun handleFingerVerticalScroll(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isFingerScrolling = true
                fingerScrollPointerId = event.getPointerId(0)
                lastFingerScrollY = event.getY(0)
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isFingerScrolling) return false
                val idx = event.findPointerIndex(fingerScrollPointerId)
                if (idx == -1) return false
                val y = event.getY(idx)
                val dy = y - lastFingerScrollY
                lastFingerScrollY = y
                if (viewport.scrollByScreenDeltaY(dy)) {
                    rebuildBackingBitmap()
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val idx = event.actionIndex
                if (event.getPointerId(idx) == fingerScrollPointerId && event.pointerCount > 1) {
                    val newIdx = if (idx == 0) 1 else 0
                    fingerScrollPointerId = event.getPointerId(newIdx)
                    lastFingerScrollY = event.getY(newIdx)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isFingerScrolling = false
                fingerScrollPointerId = MotionEvent.INVALID_POINTER_ID
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return false
    }

    private fun updatePredictedPoints(event: MotionEvent, pointerIndex: Int) {
        predictedStrokePoints.clear()
        if (!motionPredictor.isPredictionAvailable(event.deviceId, event.source)) return

        val refreshRate = display?.refreshRate?.coerceAtLeast(60f) ?: 60f
        val framePeriodNanos = (1_000_000_000f / refreshRate).toLong()
        val predicted = motionPredictor.predict(SystemClock.uptimeMillis() * 1_000_000L + framePeriodNanos) ?: return
        val minDistPage = StrokeProcessor.DEFAULT_MIN_DISTANCE_PX / viewport.scale.coerceAtLeast(0.25f)
        try {
            val predPointerIndex = if (pointerIndex < predicted.pointerCount) pointerIndex else 0
            val lastReal = activeStrokePoints.lastOrNull()
            for (i in 0 until predicted.historySize) {
                val pt = strokeProcessor.filterAndSmoothPoint(
                    lastPoint = predictedStrokePoints.lastOrNull() ?: lastReal,
                    rawX = viewport.screenToPageX(predicted.getHistoricalX(predPointerIndex, i)),
                    rawY = viewport.screenToPageY(predicted.getHistoricalY(predPointerIndex, i)),
                    rawPressure = predicted.getHistoricalPressure(predPointerIndex, i),
                    rawTilt = predicted.getHistoricalAxisValue(MotionEvent.AXIS_TILT, predPointerIndex, i),
                    timestamp = predicted.getHistoricalEventTime(i),
                    minDistancePx = minDistPage
                )
                if (pt != null) predictedStrokePoints.add(pt)
            }
            val currentPred = strokeProcessor.filterAndSmoothPoint(
                lastPoint = predictedStrokePoints.lastOrNull() ?: lastReal,
                rawX = viewport.screenToPageX(predicted.getX(predPointerIndex)),
                rawY = viewport.screenToPageY(predicted.getY(predPointerIndex)),
                rawPressure = predicted.getPressure(predPointerIndex),
                rawTilt = predicted.getAxisValue(MotionEvent.AXIS_TILT, predPointerIndex),
                timestamp = predicted.eventTime,
                minDistancePx = minDistPage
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
        var minPageX = Float.MAX_VALUE
        var maxPageX = -Float.MAX_VALUE
        var minPageY = Float.MAX_VALUE
        var maxPageY = -Float.MAX_VALUE

        for (i in startIndex until activeStrokePoints.size) {
            val pt = activeStrokePoints[i]
            if (pt.x < minPageX) minPageX = pt.x
            if (pt.x > maxPageX) maxPageX = pt.x
            if (pt.y < minPageY) minPageY = pt.y
            if (pt.y > maxPageY) maxPageY = pt.y
        }
        for (i in predictedStrokePoints.indices) {
            val pt = predictedStrokePoints[i]
            if (pt.x < minPageX) minPageX = pt.x
            if (pt.x > maxPageX) maxPageX = pt.x
            if (pt.y < minPageY) minPageY = pt.y
            if (pt.y > maxPageY) maxPageY = pt.y
        }

        val padScreen = (currentStrokeWidth * 3f + 12f) * viewport.scale
        invalidateDynamicRegion(
            viewport.pageToScreenX(minPageX) - padScreen,
            viewport.pageToScreenY(minPageY) - padScreen,
            viewport.pageToScreenX(maxPageX) + padScreen,
            viewport.pageToScreenY(maxPageY) + padScreen
        )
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
