package com.drafteye.mlbb.core.hashing

import android.graphics.Bitmap
import javax.inject.Inject
import javax.inject.Singleton

data class SlotMatchResult(
    val slot: DraftSlot,
    val heroName: String,
    val heroId: Int,
    val distance: Int,
    val hash: Long,
)

@Singleton
class DraftSlotMatcher @Inject constructor(
    private val heroHashIndex: HeroHashIndex,
) {
    fun matchSlot(
        bitmap: Bitmap,
        slot: DraftSlot,
        maxDistance: Int = 12,
    ): SlotMatchResult? {
        val bWidth = bitmap.width
        val bHeight = bitmap.height

        val x = (slot.left * bWidth).toInt().coerceIn(0, bWidth - 1)
        val y = (slot.top * bHeight).toInt().coerceIn(0, bHeight - 1)
        val w = (slot.width * bWidth).toInt().coerceIn(1, bWidth - x)
        val h = (slot.height * bHeight).toInt().coerceIn(1, bHeight - y)

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, x, y, w, h)

        val hash = PHash.computeFromArgb(pixels, w, h)
        if (hash == 0L) return null

        val match = heroHashIndex.nearest(hash, maxDistance) ?: return null
        val dist = PHash.hamming(hash, match.hash)

        return SlotMatchResult(
            slot = slot,
            heroName = match.name,
            heroId = match.heroId,
            distance = dist,
            hash = hash,
        )
    }

    fun matchAll(
        bitmap: Bitmap,
        slots: List<DraftSlot> = DraftSlot.standardSlots(),
        maxDistance: Int = 12,
    ): List<SlotMatchResult> {
        return slots.mapNotNull { slot ->
            matchSlot(bitmap, slot, maxDistance)
        }
    }
}
