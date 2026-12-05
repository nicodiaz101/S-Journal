package com.example.s_journal.data.local.inkstorage

import com.example.s_journal.core.ink.model.SpenTool
import com.example.s_journal.core.ink.model.Stroke
import com.example.s_journal.core.ink.model.StrokePoint
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StrokeFileRepositoryImplTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var storage: StrokeFileRepositoryImpl

    @Before
    fun setUp() {
        storage = StrokeFileRepositoryImpl(tempFolder.root)
    }

    private fun sampleStroke(id: String) = Stroke(
        id = id,
        points = listOf(StrokePoint(12f, 24f, 0.7f, 100L, 0.2f)),
        color = 0xFF377AFF.toInt(),
        baseWidth = 6f,
        tool = SpenTool.PEN
    )

    @Test
    fun saveAndLoad_storesUnderJournalAndEntryHierarchy() = runTest {
        val relativePath = storage.saveStrokes("job", "entry-42", listOf(sampleStroke("s1")))
        assertEquals("strokes/job/entry-42.sjink", relativePath)

        val expectedFile = File(tempFolder.root, relativePath)
        assertTrue(expectedFile.exists())

        val loaded = storage.loadStrokes(relativePath)
        assertEquals(1, loaded.size)
        assertEquals("s1", loaded[0].id)
    }

    @Test
    fun saveEmptyList_deletesExistingFileAndReturnsBlankPath() = runTest {
        val path = storage.saveStrokes("default", "entry-1", listOf(sampleStroke("s1")))
        assertTrue(File(tempFolder.root, path).exists())

        val afterEmpty = storage.saveStrokes("default", "entry-1", emptyList())
        assertEquals("", afterEmpty)
        assertFalse(File(tempFolder.root, path).exists())
    }

    @Test
    fun loadCorruptFile_renamesAsideAndReturnsEmpty() = runTest {
        val dir = File(tempFolder.root, "strokes/default").apply { mkdirs() }
        val badFile = File(dir, "bad.sjink").apply { writeBytes(byteArrayOf(0x01, 0x02, 0x03)) }

        val loaded = storage.loadStrokes("strokes/default/bad.sjink")
        assertTrue(loaded.isEmpty())
        assertFalse(badFile.exists())
        assertTrue(File(dir, "bad.sjink.corrupt").exists())
    }

    @Test
    fun pathTraversalAttempt_isSafelyRejected() = runTest {
        val loaded = storage.loadStrokes("../../etc/passwd")
        assertTrue(loaded.isEmpty())
    }
}
