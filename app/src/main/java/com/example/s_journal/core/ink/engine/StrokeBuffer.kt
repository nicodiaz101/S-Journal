package com.example.s_journal.core.ink.engine

import com.example.s_journal.core.ink.model.Stroke
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class StrokeBuffer {

    companion object {
        internal const val MAX_UNDO_STACK_SIZE = 50
    }

    private val _strokes = mutableListOf<Stroke>()

    /**
     * Snapshot copy of committed strokes. Prefer [strokeCount] or [strokesView] for read-only queries.
     */
    val strokes: List<Stroke> get() = _strokes.toList()

    /**
     * Zero-allocation read-only view over internal strokes for rendering loops.
     */
    val strokesView: List<Stroke> get() = _strokes

    val strokeCount: Int get() = _strokes.size

    private val undoStack = mutableListOf<List<Stroke>>()
    private val redoStack = mutableListOf<List<Stroke>>()

    // Eraser gesture grouping
    private var erasingInitialState: List<Stroke>? = null
    private var hasErasedInCurrentGesture: Boolean = false

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun setStrokes(newStrokes: List<Stroke>) {
        _strokes.clear()
        _strokes.addAll(newStrokes)
        undoStack.clear()
        redoStack.clear()
        erasingInitialState = null
        hasErasedInCurrentGesture = false
    }

    fun addStroke(stroke: Stroke) {
        pushUndoSnapshot(_strokes.toList())
        redoStack.clear()
        _strokes.add(stroke)
    }

    fun undo(): Boolean {
        if (undoStack.isEmpty()) return false

        pushRedoSnapshot(_strokes.toList())
        val previousState = undoStack.removeAt(undoStack.lastIndex)
        _strokes.clear()
        _strokes.addAll(previousState)
        return true
    }

    fun redo(): Boolean {
        if (redoStack.isEmpty()) return false

        pushUndoSnapshot(_strokes.toList())
        val nextState = redoStack.removeAt(redoStack.lastIndex)
        _strokes.clear()
        _strokes.addAll(nextState)
        return true
    }

    fun clear() {
        if (_strokes.isNotEmpty()) {
            pushUndoSnapshot(_strokes.toList())
            redoStack.clear()
            _strokes.clear()
        }
    }

    fun beginEraseGesture() {
        if (erasingInitialState == null) {
            erasingInitialState = _strokes.toList()
            hasErasedInCurrentGesture = false
        }
    }

    fun endEraseGesture() {
        val initialState = erasingInitialState
        if (initialState != null) {
            if (hasErasedInCurrentGesture) {
                pushUndoSnapshot(initialState)
                redoStack.clear()
            }
            erasingInitialState = null
            hasErasedInCurrentGesture = false
        }
    }

    fun cancelEraseGesture() {
        val initialState = erasingInitialState
        if (initialState != null) {
            if (hasErasedInCurrentGesture) {
                _strokes.clear()
                _strokes.addAll(initialState)
            }
            erasingInitialState = null
            hasErasedInCurrentGesture = false
        }
    }

    /**
     * Erases any stroke intersecting a circle centered at (x, y) with [radius].
     */
    fun eraseStrokesIntersecting(x: Float, y: Float, radius: Float): Boolean {
        return eraseStrokesAlongSegment(x, y, x, y, radius)
    }

    /**
     * Swept-capsule eraser: erases any stroke intersecting the continuous eraser path from
     * (x0, y0) to (x1, y1) with [radius]. Prevents fast S Pen eraser swipes from tunneling
     * over thin strokes between discrete MotionEvent samples.
     */
    fun eraseStrokesAlongSegment(
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        radius: Float
    ): Boolean {
        if (_strokes.isEmpty()) return false

        val segMinX = min(x0, x1)
        val segMaxX = max(x0, x1)
        val segMinY = min(y0, y1)
        val segMaxY = max(y0, y1)

        val sweepDist = hypot(x1 - x0, y1 - y0)
        val stepSize = max(radius * 0.5f, 2f)
        val steps = max(1, ceil((sweepDist / stepSize).toDouble()).toInt())

        val strokesToRemove = mutableListOf<Stroke>()

        for (stroke in _strokes) {
            val effectiveRadius = radius + stroke.baseWidth / 2f

            // 1. Fast swept bounding-box rejection
            if (segMaxX < stroke.minX - effectiveRadius || segMinX > stroke.maxX + effectiveRadius ||
                segMaxY < stroke.minY - effectiveRadius || segMinY > stroke.maxY + effectiveRadius
            ) {
                continue
            }

            // 2. Exact swept-circle vs stroke-segment check
            val r2 = effectiveRadius * effectiveRadius
            var intersects = false
            val points = stroke.points

            if (points.size <= 1) {
                if (points.isNotEmpty()) {
                    val pt = points[0]
                    if (distanceSquaredToSegment(pt.x, pt.y, x0, y0, x1, y1) <= r2) {
                        intersects = true
                    }
                }
            } else {
                outer@ for (s in 0..steps) {
                    val t = if (steps == 0) 0f else s.toFloat() / steps.toFloat()
                    val cx = x0 + (x1 - x0) * t
                    val cy = y0 + (y1 - y0) * t

                    if (cx < stroke.minX - effectiveRadius || cx > stroke.maxX + effectiveRadius ||
                        cy < stroke.minY - effectiveRadius || cy > stroke.maxY + effectiveRadius
                    ) {
                        continue
                    }

                    for (i in 0 until points.size - 1) {
                        val p1 = points[i]
                        val p2 = points[i + 1]
                        if (distanceSquaredToSegment(cx, cy, p1.x, p1.y, p2.x, p2.y) <= r2) {
                            intersects = true
                            break@outer
                        }
                    }
                }
            }

            if (intersects) {
                strokesToRemove.add(stroke)
            }
        }

        if (strokesToRemove.isNotEmpty()) {
            if (erasingInitialState != null) {
                hasErasedInCurrentGesture = true
            } else {
                pushUndoSnapshot(_strokes.toList())
                redoStack.clear()
            }
            _strokes.removeAll(strokesToRemove)
            return true
        }

        return false
    }

    private fun pushUndoSnapshot(snapshot: List<Stroke>) {
        undoStack.add(snapshot)
        if (undoStack.size > MAX_UNDO_STACK_SIZE) {
            undoStack.removeAt(0)
        }
    }

    private fun pushRedoSnapshot(snapshot: List<Stroke>) {
        redoStack.add(snapshot)
        if (redoStack.size > MAX_UNDO_STACK_SIZE) {
            redoStack.removeAt(0)
        }
    }

    private fun distanceSquaredToSegment(
        px: Float, py: Float,
        ax: Float, ay: Float,
        bx: Float, by: Float
    ): Float {
        val dx = bx - ax
        val dy = by - ay
        val lengthSquared = dx * dx + dy * dy
        if (lengthSquared == 0f) {
            val dpx = px - ax
            val dpy = py - ay
            return dpx * dpx + dpy * dpy
        }
        val t = ((px - ax) * dx + (py - ay) * dy) / lengthSquared
        val clampedT = t.coerceIn(0f, 1f)
        val projX = ax + clampedT * dx
        val projY = ay + clampedT * dy
        val diffX = px - projX
        val diffY = py - projY
        return diffX * diffX + diffY * diffY
    }
}
