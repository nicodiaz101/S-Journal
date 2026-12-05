package com.example.s_journal.core.ink.engine

import com.example.s_journal.core.ink.model.Stroke
import kotlin.math.abs
import kotlin.math.max

/**
 * Orientation-independent virtual page viewport for handwriting strokes.
 * Maps between screen pixels and logical page coordinates using a fixed virtual page width
 * (expanding dynamically if existing strokes exceed [PAGE_LOGICAL_WIDTH]), preventing
 * horizontal clipping on rotation and enabling vertical panning when content exceeds height.
 */
class CanvasViewportTransform {

    companion object {
        const val PAGE_LOGICAL_WIDTH = 1800f
        const val CONTENT_MARGIN = 48f
    }

    var viewWidthPx: Int = 0
        private set
    var viewHeightPx: Int = 0
        private set
    var effectivePageWidth: Float = PAGE_LOGICAL_WIDTH
        private set
    var visiblePageHeight: Float = PAGE_LOGICAL_WIDTH
        private set
    var contentBottomPageY: Float = PAGE_LOGICAL_WIDTH
        private set
    var scale: Float = 1f
        private set
    var scrollOffsetPageY: Float = 0f
        private set

    val maxScrollPageY: Float
        get() = max(0f, contentBottomPageY - visiblePageHeight)

    fun update(viewWidthPx: Int, viewHeightPx: Int, strokes: List<Stroke>) {
        this.viewWidthPx = viewWidthPx
        this.viewHeightPx = viewHeightPx

        var maxStrokeX = 0f
        var maxStrokeY = 0f
        for (i in strokes.indices) {
            val s = strokes[i]
            if (s.points.isEmpty()) continue
            if (s.maxX > maxStrokeX) maxStrokeX = s.maxX
            if (s.maxY > maxStrokeY) maxStrokeY = s.maxY
        }

        effectivePageWidth = max(PAGE_LOGICAL_WIDTH, maxStrokeX + CONTENT_MARGIN)
        scale = if (viewWidthPx > 0) viewWidthPx / effectivePageWidth else 1f
        visiblePageHeight = if (viewHeightPx > 0 && scale > 0f) {
            viewHeightPx / scale
        } else {
            viewHeightPx.toFloat().coerceAtLeast(1f)
        }
        contentBottomPageY = max(visiblePageHeight, maxStrokeY + CONTENT_MARGIN * 2f)
        scrollOffsetPageY = scrollOffsetPageY.coerceIn(0f, maxScrollPageY)
    }

    fun resetScroll() {
        scrollOffsetPageY = 0f
    }

    fun screenToPageX(sx: Float): Float = if (scale > 0f) sx / scale else sx

    fun screenToPageY(sy: Float): Float = if (scale > 0f) sy / scale + scrollOffsetPageY else sy

    fun pageToScreenX(px: Float): Float = px * scale

    fun pageToScreenY(py: Float): Float = (py - scrollOffsetPageY) * scale

    fun scrollByScreenDeltaY(dyScreen: Float): Boolean {
        val maxScroll = maxScrollPageY
        if (maxScroll <= 0f || scale <= 0f) return false
        val next = (scrollOffsetPageY - dyScreen / scale).coerceIn(0f, maxScroll)
        val changed = abs(next - scrollOffsetPageY) > 0.05f
        scrollOffsetPageY = next
        return changed
    }
}
