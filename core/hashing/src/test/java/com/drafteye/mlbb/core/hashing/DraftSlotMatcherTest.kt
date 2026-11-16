package com.drafteye.mlbb.core.hashing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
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
class DraftSlotMatcherTest {

    private lateinit var context: Context
    private lateinit var heroHashIndex: HeroHashIndex
    private lateinit var matcher: DraftSlotMatcher

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        heroHashIndex = HeroHashIndex(context)

        // Write a test hash entry
        val testEntries = listOf(
            HeroHashEntry(1, "Miya", 0x1234_5678_9ABC_DEF0L),
            HeroHashEntry(2, "Balmond", 0x0F0F_0F0F_0F0F_0F0FL),
        )
        val file = File(context.filesDir, HeroHashIndex.FILE_NAME)
        FileOutputStream(file).use { HeroHashCodec.write(it, testEntries) }
        heroHashIndex.reload()

        matcher = DraftSlotMatcher(heroHashIndex)
    }

    @Test
    fun `standardSlots produces 20 total slots for draft`() {
        val slots = DraftSlot.standardSlots()
        assertEquals(20, slots.size)
        assertEquals(5, slots.count { it.type == DraftSlot.SlotType.BLUE_PICK })
        assertEquals(5, slots.count { it.type == DraftSlot.SlotType.RED_PICK })
        assertEquals(5, slots.count { it.type == DraftSlot.SlotType.BLUE_BAN })
        assertEquals(5, slots.count { it.type == DraftSlot.SlotType.RED_BAN })
    }

    @Test
    fun `blank bitmap returns null for slot`() {
        val bitmap = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.BLACK)

        val slot = DraftSlot.standardSlots().first()
        val result = matcher.matchSlot(bitmap, slot)
        assertNull(result)
    }
}
