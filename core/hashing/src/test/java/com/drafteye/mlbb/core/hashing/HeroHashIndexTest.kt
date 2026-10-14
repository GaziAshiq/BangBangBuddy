package com.drafteye.mlbb.core.hashing

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class HeroHashIndexTest {

    private lateinit var context: Context
    private lateinit var index: HeroHashIndex

    private val entries = listOf(
        HeroHashEntry(1, "Miya", 0x0000_0000_0000_0000L),
        HeroHashEntry(2, "Layla", 0x00FF_00FF_00FF_00FFL),
        HeroHashEntry(3, "Gusion", -1L),
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        index = HeroHashIndex(context)
    }

    private fun writeToInternal(entries: List<HeroHashEntry>) {
        val file = File(context.filesDir, HeroHashIndex.FILE_NAME)
        FileOutputStream(file).use { HeroHashCodec.write(it, entries) }
    }

    @Test
    fun `nearest returns exact match with distance 0`() {
        writeToInternal(entries)
        index.reload()
        val result = index.nearest(0x00FF_00FF_00FF_00FFL)
        assertNotNull(result)
        assertEquals("Layla", result!!.name)
        assertEquals(0, PHash.hamming(result.hash, 0x00FF_00FF_00FF_00FFL))
    }

    @Test
    fun `nearest returns null for unrelated hash with small maxDistance`() {
        writeToInternal(entries)
        index.reload()
        val result = index.nearest(0x5555_5555_5555_5555L, maxDistance = 5)
        assertNull(result)
    }

    @Test
    fun `size reports correct count`() {
        writeToInternal(entries)
        index.reload()
        assertEquals(3, index.size())
    }

    @Test
    fun `internal file overrides asset file`() {
        writeToInternal(entries)
        index.reload()
        assertEquals(3, index.size())
    }

    @Test
    fun `empty index returns null from nearest`() {
        index.reload()
        assertNull(index.nearest(0L))
    }
}
