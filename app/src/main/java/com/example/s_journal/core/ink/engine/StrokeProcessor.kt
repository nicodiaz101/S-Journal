package com.example.s_journal.core.ink.engine

import android.view.MotionEvent
import com.example.s_journal.core.ink.model.StrokePoint
import kotlin.math.hypot

class StrokeProcessor {

    companion object {
        const val DEFAULT_MIN_DISTANCE_PX = 0.4f
        private const val MIN_PRESSURE = 0.05f
        private const val MAX_PRESSURE = 1.0f
        private const val PRESSURE_EMA_PREV_WEIGHT = 0.6f
        private const val PRESSURE_EMA_RAW_WEIGHT = 0.4f
    }

    /**
     * Pure Kotlin jitter-filter and exponential pressure smoother for a single incoming stylus sample.
     * Returns null if the point is within [minDistancePx] of [lastPoint] (sub-pixel digitizer noise),
     * unless [forceInclude] is true (e.g., stroke start or stroke end).
     */
    fun filterAndSmoothPoint(
        lastPoint: StrokePoint?,
        rawX: Float,
        rawY: Float,
        rawPressure: Float,
        rawTilt: Float,
        timestamp: Long,
        minDistancePx: Float = DEFAULT_MIN_DISTANCE_PX,
        forceInclude: Boolean = false
    ): StrokePoint? {
        val clampedPressure = rawPressure.coerceIn(MIN_PRESSURE, MAX_PRESSURE)
        val clampedTilt = rawTilt.coerceIn(0f, 1.5708f) // 0..PI/2 rad

        if (lastPoint != null && !forceInclude) {
            val dist = hypot(rawX - lastPoint.x, rawY - lastPoint.y)
            if (dist < minDistancePx) {
                return null
            }
        }

        val smoothedPressure = if (lastPoint != null) {
            (lastPoint.pressure * PRESSURE_EMA_PREV_WEIGHT + clampedPressure * PRESSURE_EMA_RAW_WEIGHT)
                .coerceIn(MIN_PRESSURE, MAX_PRESSURE)
        } else {
            clampedPressure
        }

        return StrokePoint(
            x = rawX,
            y = rawY,
            pressure = smoothedPressure,
            timestamp = timestamp,
            tilt = clampedTilt
        )
    }

    /**
     * Appends all historical and current points from a stylus MotionEvent directly into [outPoints]
     * without allocating intermediate lists, filtering sub-pixel jitter and smoothing pressure.
     * Returns the number of points appended.
     */
    fun appendPointsFromEvent(
        event: MotionEvent,
        pointerIndex: Int = 0,
        outPoints: MutableList<StrokePoint>,
        minDistancePx: Float = DEFAULT_MIN_DISTANCE_PX,
        forceIncludeCurrent: Boolean = false,
        transformX: (Float) -> Float = { it },
        transformY: (Float) -> Float = { it }
    ): Int {
        var added = 0
        val historySize = event.historySize

        for (i in 0 until historySize) {
            val last = outPoints.lastOrNull()
            val point = filterAndSmoothPoint(
                lastPoint = last,
                rawX = transformX(event.getHistoricalX(pointerIndex, i)),
                rawY = transformY(event.getHistoricalY(pointerIndex, i)),
                rawPressure = event.getHistoricalPressure(pointerIndex, i),
                rawTilt = event.getHistoricalAxisValue(MotionEvent.AXIS_TILT, pointerIndex, i),
                timestamp = event.getHistoricalEventTime(i),
                minDistancePx = minDistancePx,
                forceInclude = last == null
            )
            if (point != null) {
                outPoints.add(point)
                added++
            }
        }

        val last = outPoints.lastOrNull()
        val currentPoint = filterAndSmoothPoint(
            lastPoint = last,
            rawX = transformX(event.getX(pointerIndex)),
            rawY = transformY(event.getY(pointerIndex)),
            rawPressure = event.getPressure(pointerIndex),
            rawTilt = event.getAxisValue(MotionEvent.AXIS_TILT, pointerIndex),
            timestamp = event.eventTime,
            minDistancePx = minDistancePx,
            forceInclude = last == null || forceIncludeCurrent
        )
        if (currentPoint != null) {
            outPoints.add(currentPoint)
            added++
        }

        return added
    }

    /**
     * Extracts all historical and current points from a stylus MotionEvent into a new list.
     */
    fun processHistoricalAndCurrentPoints(
        event: MotionEvent,
        pointerIndex: Int = 0
    ): List<StrokePoint> {
        val points = ArrayList<StrokePoint>(event.historySize + 1)
        appendPointsFromEvent(event, pointerIndex, points)
        return points
    }
}
