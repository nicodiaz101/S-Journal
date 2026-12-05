package com.example.s_journal.core.ink

import com.example.s_journal.core.ink.engine.StrokeProcessor
import com.example.s_journal.core.ink.engine.StrokeRenderer
import com.example.s_journal.core.ink.model.StrokePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StrokeProcessorTest {

    private val processor = StrokeProcessor()

    @Test
    fun filterAndSmoothPoint_rejectsSubPixelDigitizerJitter() {
        val first = StrokePoint(x = 100f, y = 100f, pressure = 0.5f, timestamp = 10L)

        val jitter = processor.filterAndSmoothPoint(
            lastPoint = first,
            rawX = 100.1f,
            rawY = 100.15f,
            rawPressure = 0.6f,
            rawTilt = 0.2f,
            timestamp = 14L
        )
        assertNull("Sub-pixel jitter should be filtered out", jitter)

        val forced = processor.filterAndSmoothPoint(
            lastPoint = first,
            rawX = 100.1f,
            rawY = 100.15f,
            rawPressure = 0.6f,
            rawTilt = 0.2f,
            timestamp = 18L,
            forceInclude = true
        )
        assertNotNull("Stroke endpoints with forceInclude=true must never be dropped", forced)
    }

    @Test
    fun filterAndSmoothPoint_appliesExponentialPressureSmoothingAndClampsTilt() {
        val prev = StrokePoint(x = 10f, y = 10f, pressure = 0.2f, timestamp = 10L)

        val next = processor.filterAndSmoothPoint(
            lastPoint = prev,
            rawX = 20f,
            rawY = 10f,
            rawPressure = 1.0f,
            rawTilt = 5.0f, // Out of range rad, should clamp
            timestamp = 20L
        )

        assertNotNull(next)
        // EMA: 0.6 * 0.2 + 0.4 * 1.0 = 0.52
        assertEquals(0.52f, next!!.pressure, 0.001f)
        assertEquals(1.5708f, next.tilt, 0.001f)
    }

    @Test
    fun strokeRenderer_resolveDisplayColor_adaptsNeutralInkAndPreservesChromaticColors() {
        val pureBlack = 0xFF000000.toInt()
        val pureWhite = 0xFFFFFFFF.toInt()
        val samsungBlue = 0xFF2A85FF.toInt()

        assertEquals(
            StrokeRenderer.ADAPTIVE_INK_LIGHT_ARGB,
            StrokeRenderer.resolveDisplayColor(pureBlack, isDarkCanvas = true)
        )
        assertEquals(
            StrokeRenderer.ADAPTIVE_INK_DARK_ARGB,
            StrokeRenderer.resolveDisplayColor(pureWhite, isDarkCanvas = false)
        )
        assertEquals(
            samsungBlue,
            StrokeRenderer.resolveDisplayColor(samsungBlue, isDarkCanvas = true)
        )
        assertEquals(
            samsungBlue,
            StrokeRenderer.resolveDisplayColor(samsungBlue, isDarkCanvas = false)
        )
    }
}
