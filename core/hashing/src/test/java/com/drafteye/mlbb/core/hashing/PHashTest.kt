package com.drafteye.mlbb.core.hashing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PHashTest {

    private fun solidGray(value: Double, size: Int = 64): Array<DoubleArray> =
        Array(size) { DoubleArray(size) { value } }

    private fun horizontalGradient(size: Int = 64): Array<DoubleArray> =
        Array(size) { DoubleArray(size) { x -> x * 255.0 / (size - 1) } }

    private fun verticalGradient(size: Int = 64): Array<DoubleArray> =
        Array(size) { y -> DoubleArray(size) { y * 255.0 / (size - 1) } }

    private fun diagonalGradient(size: Int = 64): Array<DoubleArray> =
        Array(size) { y -> DoubleArray(size) { x -> (x + y) * 255.0 / (2 * (size - 1)) } }

    @Test
    fun `same input produces identical hash`() {
        val img = horizontalGradient()
        val h1 = PHash.compute(img)
        val h2 = PHash.compute(img)
        assertEquals(h1, h2)
    }

    @Test
    fun `brightness shift produces low hamming distance`() {
        val base = horizontalGradient()
        val brighter = Array(base.size) { y ->
            DoubleArray(base[0].size) { x -> (base[y][x] + 5.0).coerceIn(0.0, 255.0) }
        }
        val darker = Array(base.size) { y ->
            DoubleArray(base[0].size) { x -> (base[y][x] - 5.0).coerceIn(0.0, 255.0) }
        }
        val hashBase = PHash.compute(base)
        val hashBright = PHash.compute(brighter)
        val hashDark = PHash.compute(darker)
        assertTrue("Bright shift distance too high: ${PHash.hamming(hashBase, hashBright)}",
            PHash.hamming(hashBase, hashBright) <= 4)
        assertTrue("Dark shift distance too high: ${PHash.hamming(hashBase, hashDark)}",
            PHash.hamming(hashBase, hashDark) <= 4)
    }

    @Test
    fun `noise increases distance monotonically`() {
        val base = horizontalGradient()
        val hashBase = PHash.compute(base)

        var prevDist = 0
        for (noiseLevel in listOf(10, 30, 80)) {
            val noisy = Array(base.size) { y ->
                DoubleArray(base[0].size) { x ->
                    val noise = ((y * 7 + x * 13 + noiseLevel * 3) % (2 * noiseLevel + 1)) - noiseLevel
                    (base[y][x] + noise).coerceIn(0.0, 255.0)
                }
            }
            val dist = PHash.hamming(hashBase, PHash.compute(noisy))
            assertTrue("Distance $dist should be >= $prevDist for noise=$noiseLevel", dist >= prevDist)
            prevDist = dist
        }
    }

    private fun checkerboard(size: Int = 64, blockSize: Int = 8): Array<DoubleArray> =
        Array(size) { y -> DoubleArray(size) { x -> if (((x / blockSize) + (y / blockSize)) % 2 == 0) 255.0 else 0.0 } }

    @Test
    fun `unrelated images have high distance`() {
        val hGrad = horizontalGradient()
        val checker = checkerboard()
        val dist = PHash.hamming(PHash.compute(hGrad), PHash.compute(checker))
        assertTrue("Expected distance >= 20 but was $dist", dist >= 20)
    }

    @Test
    fun `all gray produces hash 0`() {
        val gray = solidGray(128.0)
        val hash = PHash.compute(gray)
        assertEquals("All-gray hash should be 0 (all coeffs equal mean)", 0L, hash)
    }

    @Test
    fun `computeFromArgb matches compute`() {
        val size = 64
        val luminance = diagonalGradient(size)
        val pixels = IntArray(size * size)
        for (y in 0 until size) for (x in 0 until size) {
            val v = luminance[y][x].toInt().coerceIn(0, 255)
            pixels[y * size + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val h1 = PHash.compute(luminance)
        val h2 = PHash.computeFromArgb(pixels, size, size)
        assertEquals(h1, h2)
    }

    @Test
    fun `hamming basic cases`() {
        assertEquals(0, PHash.hamming(0L, 0L))
        assertEquals(1, PHash.hamming(1L, 0L))
        assertEquals(64, PHash.hamming(0L, -1L))
    }
}
