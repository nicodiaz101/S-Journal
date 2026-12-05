package com.example.s_journal.core.ink

import com.example.s_journal.core.ink.engine.CanvasViewportTransform
import com.example.s_journal.core.ink.model.SpenTool
import com.example.s_journal.core.ink.model.Stroke
import com.example.s_journal.core.ink.model.StrokePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasViewportTransformTest {

    private fun strokeAt(x: Float, y: Float): Stroke = Stroke(
        id = "s-$x-$y",
        points = listOf(
            StrokePoint(x = x, y = y, pressure = 0.7f, timestamp = 1L),
            StrokePoint(x = x + 10f, y = y + 10f, pressure = 0.7f, timestamp = 2L)
        ),
        color = 0xFF2A85FF.toInt(),
        baseWidth = 6f,
        tool = SpenTool.PEN
    )

    @Test
    fun landscapeToPortrait_scalesHorizontalStrokesToFitWithoutClipping() {
        val viewport = CanvasViewportTransform()
        val landscapeStrokes = listOf(strokeAt(1750f, 300f))

        // First measure in Landscape canvas (1750x1340)
        viewport.update(viewWidthPx = 1750, viewHeightPx = 1340, strokes = landscapeStrokes)
        val portraitScreenXBefore = viewport.pageToScreenX(1760f)
        assertTrue(portraitScreenXBefore <= 1750f)

        // Rotate to Portrait (1280x2200): pageX=1760 must map strictly inside [0..1280]
        viewport.update(viewWidthPx = 1280, viewHeightPx = 2200, strokes = landscapeStrokes)
        val screenXPortrait = viewport.pageToScreenX(1760f)
        assertTrue("Expected $screenXPortrait <= 1280", screenXPortrait in 0f..1280f)
    }

    @Test
    fun portraitTallContent_enablesVerticalScrollInLandscapeWithinBounds() {
        val viewport = CanvasViewportTransform()
        val tallStrokes = listOf(strokeAt(200f, 2600f))

        viewport.update(viewWidthPx = 1750, viewHeightPx = 1340, strokes = tallStrokes)
        assertTrue("Expected scrollable overflow, maxScroll=${viewport.maxScrollPageY}", viewport.maxScrollPageY > 0f)

        // Finger drags up -> dy negative -> scrolls down (scrollOffsetPageY increases)
        val changed = viewport.scrollByScreenDeltaY(-400f)
        assertTrue(changed)
        assertTrue(viewport.scrollOffsetPageY > 0f)
        assertTrue(viewport.scrollOffsetPageY <= viewport.maxScrollPageY)

        // Overscrolling past top clamps cleanly to 0
        viewport.scrollByScreenDeltaY(10_000f)
        assertEquals(0f, viewport.scrollOffsetPageY, 0.001f)
        assertFalse(viewport.scrollByScreenDeltaY(50f))
    }

    @Test
    fun legacyWideStrokes_expandEffectivePageWidthAutomatically() {
        val viewport = CanvasViewportTransform()
        val wideStroke = strokeAt(2240f, 200f) // maxX = 2250 > 1800

        viewport.update(viewWidthPx = 1280, viewHeightPx = 2200, strokes = listOf(wideStroke))
        assertTrue(viewport.effectivePageWidth >= 2250f + CanvasViewportTransform.CONTENT_MARGIN)
        val mappedRight = viewport.pageToScreenX(2250f)
        assertTrue("Legacy wide stroke $mappedRight must fit inside 1280px", mappedRight <= 1280f)
    }

    @Test
    fun coordinateRoundTrip_preservesPageAndScreenCoordinatesAfterScroll() {
        val viewport = CanvasViewportTransform()
        val strokes = listOf(strokeAt(500f, 2800f))

        viewport.update(viewWidthPx = 1750, viewHeightPx = 1340, strokes = strokes)
        viewport.scrollByScreenDeltaY(-300f)

        val pageX = 842.5f
        val pageY = 1910.25f
        val screenX = viewport.pageToScreenX(pageX)
        val screenY = viewport.pageToScreenY(pageY)

        assertEquals(pageX, viewport.screenToPageX(screenX), 0.05f)
        assertEquals(pageY, viewport.screenToPageY(screenY), 0.05f)
    }
}
