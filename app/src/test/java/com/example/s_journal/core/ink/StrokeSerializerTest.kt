package com.example.s_journal.core.ink

import com.example.s_journal.core.ink.engine.StrokeSerializer
import com.example.s_journal.core.ink.model.SpenTool
import com.example.s_journal.core.ink.model.Stroke
import com.example.s_journal.core.ink.model.StrokePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.EOFException

class StrokeSerializerTest {

    @Test
    fun serializeAndDeserialize_emptyList_returnsEmptyList() {
        val bytes = StrokeSerializer.serialize(emptyList())
        val result = StrokeSerializer.deserialize(bytes)
        assertEquals(0, result.size)
    }

    @Test
    fun deserialize_emptyByteArray_returnsEmptyList() {
        val result = StrokeSerializer.deserialize(ByteArray(0))
        assertTrue(result.isEmpty())
    }

    @Test
    fun serializeAndDeserialize_allTools_restoresExactDataIncludingTilt() {
        val strokes = SpenTool.entries.mapIndexed { index, tool ->
            Stroke(
                id = "stroke-$index",
                points = listOf(
                    StrokePoint(
                        x = 10f * index,
                        y = 20f * index,
                        pressure = 0.5f,
                        timestamp = 1000L + index,
                        tilt = 0.25f * index
                    ),
                    StrokePoint(
                        x = 15f * index,
                        y = 25f * index,
                        pressure = 0.8f,
                        timestamp = 1010L + index,
                        tilt = 0.35f * index
                    )
                ),
                color = 0xFF0000FF.toInt() + index,
                baseWidth = 6.0f + index,
                tool = tool
            )
        }

        val bytes = StrokeSerializer.serialize(strokes)
        assertNotNull(bytes)

        val deserialized = StrokeSerializer.deserialize(bytes)
        assertEquals(strokes.size, deserialized.size)

        for (i in strokes.indices) {
            assertEquals(strokes[i].id, deserialized[i].id)
            assertEquals(strokes[i].tool, deserialized[i].tool)
            assertEquals(strokes[i].color, deserialized[i].color)
            assertEquals(strokes[i].baseWidth, deserialized[i].baseWidth, 0.001f)
            assertEquals(strokes[i].points.size, deserialized[i].points.size)
            assertEquals(strokes[i].points[0].tilt, deserialized[i].points[0].tilt, 0.0001f)
            assertEquals(strokes[i].points[1].tilt, deserialized[i].points[1].tilt, 0.0001f)
        }
    }

    @Test
    fun deserialize_legacyV1Payload_remainsBackwardCompatibleWithZeroTilt() {
        val out = ByteArrayOutputStream()
        DataOutputStream(out).apply {
            writeInt(0x534A494E) // "SJIN"
            writeInt(1)          // Legacy v1 format (no tilt field)
            writeInt(1)          // 1 stroke
            writeUTF("legacy-v1")
            writeByte(1)         // PENCIL
            writeInt(0xFF123456.toInt())
            writeFloat(7.5f)
            writeInt(1)          // 1 point
            writeFloat(42.5f)
            writeFloat(88.0f)
            writeFloat(0.7f)
            writeLong(123456789L)
            flush()
        }

        val deserialized = StrokeSerializer.deserialize(out.toByteArray())
        assertEquals(1, deserialized.size)
        val stroke = deserialized[0]
        assertEquals("legacy-v1", stroke.id)
        assertEquals(SpenTool.PENCIL, stroke.tool)
        assertEquals(42.5f, stroke.points[0].x, 0.001f)
        assertEquals(88.0f, stroke.points[0].y, 0.001f)
        assertEquals(0.7f, stroke.points[0].pressure, 0.001f)
        assertEquals(0f, stroke.points[0].tilt, 0.001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun deserialize_invalidMagicHeader_throwsIllegalArgumentException() {
        val out = ByteArrayOutputStream()
        DataOutputStream(out).apply {
            writeInt(0x12345678) // Wrong magic
            writeInt(1)
            writeInt(0)
            flush()
        }
        StrokeSerializer.deserialize(out.toByteArray())
    }

    @Test(expected = IllegalArgumentException::class)
    fun deserialize_unsupportedVersion_throwsIllegalArgumentException() {
        val out = ByteArrayOutputStream()
        DataOutputStream(out).apply {
            writeInt(0x534A494E) // "SJIN"
            writeInt(999)        // Unsupported version
            writeInt(0)
            flush()
        }
        StrokeSerializer.deserialize(out.toByteArray())
    }

    @Test(expected = IllegalArgumentException::class)
    fun deserialize_excessiveStrokeCount_throwsIllegalArgumentExceptionInsteadOfOOM() {
        val out = ByteArrayOutputStream()
        DataOutputStream(out).apply {
            writeInt(0x534A494E) // "SJIN"
            writeInt(1)
            writeInt(Int.MAX_VALUE) // Malicious/corrupted count
            flush()
        }
        StrokeSerializer.deserialize(out.toByteArray())
    }

    @Test(expected = EOFException::class)
    fun deserialize_truncatedPayload_throwsEOFException() {
        val validStroke = Stroke(
            id = "truncated",
            points = listOf(StrokePoint(1f, 2f, 0.5f, 100L, 0.2f)),
            color = 0,
            baseWidth = 4f,
            tool = SpenTool.PEN
        )
        val fullBytes = StrokeSerializer.serialize(listOf(validStroke))
        val truncatedBytes = fullBytes.copyOf(fullBytes.size - 6)
        StrokeSerializer.deserialize(truncatedBytes)
    }
}
