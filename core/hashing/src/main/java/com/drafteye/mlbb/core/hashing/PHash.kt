package com.drafteye.mlbb.core.hashing

import kotlin.math.cos
import kotlin.math.sqrt

object PHash {

    fun compute(luminance: Array<DoubleArray>): Long {
        val resized = bilinearResize(luminance, 32, 32)
        val dctFull = dct2d(resized)
        val block = Array(8) { r -> DoubleArray(8) { c -> dctFull[r][c] } }

        val acValues = DoubleArray(63)
        var sum = 0.0
        var minVal = Double.MAX_VALUE
        var maxVal = -Double.MAX_VALUE
        for (r in 0 until 8) {
            for (c in 0 until 8) {
                if (r == 0 && c == 0) continue
                val v = block[r][c]
                sum += v
                if (v < minVal) minVal = v
                if (v > maxVal) maxVal = v
            }
        }

        if (maxVal - minVal < 1e-6) {
            return 0L
        }

        val mean = sum / 63.0

        var hash = 0L
        for (r in 0 until 8) {
            for (c in 0 until 8) {
                val bit = if (block[r][c] > mean) 1L else 0L
                hash = hash or (bit shl (63 - (r * 8 + c)))
            }
        }
        return hash
    }

    fun computeFromArgb(pixels: IntArray, width: Int, height: Int): Long {
        val luminance = Array(height) { y ->
            DoubleArray(width) { x ->
                val px = pixels[y * width + x]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                0.2126 * r + 0.7152 * g + 0.0722 * b
            }
        }
        return compute(luminance)
    }

    fun hamming(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)

    private fun bilinearResize(
        src: Array<DoubleArray>,
        dstW: Int,
        dstH: Int,
    ): Array<DoubleArray> {
        val srcH = src.size
        val srcW = src[0].size
        return Array(dstH) { dy ->
            DoubleArray(dstW) { dx ->
                val srcY = (dy + 0.5) * srcH / dstH - 0.5
                val srcX = (dx + 0.5) * srcW / dstW - 0.5

                val y0 = srcY.toInt().coerceIn(0, srcH - 1)
                val y1 = (y0 + 1).coerceIn(0, srcH - 1)
                val x0 = srcX.toInt().coerceIn(0, srcW - 1)
                val x1 = (x0 + 1).coerceIn(0, srcW - 1)

                val fy = srcY - y0
                val fx = srcX - x0

                val top = src[y0][x0] * (1 - fx) + src[y0][x1] * fx
                val bot = src[y1][x0] * (1 - fx) + src[y1][x1] * fx
                top * (1 - fy) + bot * fy
            }
        }
    }

    private fun dct1d(input: DoubleArray): DoubleArray {
        val n = input.size
        val out = DoubleArray(n)
        val c0 = 1.0 / sqrt(n.toDouble())
        val c1 = sqrt(2.0 / n)
        for (k in 0 until n) {
            var sum = 0.0
            for (m in 0 until n) {
                sum += input[m] * cos(Math.PI / n * (m + 0.5) * k)
            }
            out[k] = (if (k == 0) c0 else c1) * sum
        }
        return out
    }

    private fun dct2d(matrix: Array<DoubleArray>): Array<DoubleArray> {
        val rows = matrix.size
        val cols = matrix[0].size
        val rowTransformed = Array(rows) { r -> dct1d(matrix[r]) }
        return Array(rows) { r ->
            DoubleArray(cols) { c ->
                val column = DoubleArray(rows) { rowTransformed[it][c] }
                dct1d(column)[r]
            }
        }
    }
}
