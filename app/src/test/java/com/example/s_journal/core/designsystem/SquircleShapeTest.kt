package com.example.s_journal.core.designsystem

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.s_journal.core.designsystem.theme.SquircleShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SquircleShapeTest {

    private val density = Density(density = 2f)

    @Test
    fun createOutline_withZeroSize_returnsOutlineSafely() {
        val shape = SquircleShape(radius = 26.dp)
        val outline = shape.createOutline(
            size = Size.Zero,
            layoutDirection = LayoutDirection.Ltr,
            density = density
        )
        assertTrue(outline is Outline.Generic)
    }

    @Test
    fun squircleShape_asymmetricCorners_createsDistinctOutline() {
        val asymmetric = SquircleShape(topEnd = 26.dp, bottomEnd = 26.dp)
        val symmetric = SquircleShape(radius = 26.dp)
        assertNotEquals(asymmetric, symmetric)
        assertEquals(0f, asymmetric.topStart.toPx(Size(200f, 200f), density), 0.001f)
        assertEquals(52f, asymmetric.topEnd.toPx(Size(200f, 200f), density), 0.001f)
    }

    @Test
    fun squircleShape_copy_preservesSmoothing() {
        val shape = SquircleShape(radius = 26.dp, smoothing = 0.85f)
        val copy = shape.copy(topStart = CornerSize(12.dp))
        assertTrue(copy is SquircleShape)
        assertEquals(0.85f, (copy as SquircleShape).smoothing, 0.0001f)
    }
}
