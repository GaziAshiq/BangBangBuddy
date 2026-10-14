package com.drafteye.mlbb.core.hashing

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class HeroHashCodecTest {

    @Test
    fun `round trip with entries`() {
        val entries = listOf(
            HeroHashEntry(1, "Miya", 0x123456789ABCDEF0L),
            HeroHashEntry(2, "Layla", -1L),
            HeroHashEntry(100, "Gusion", 0L),
        )
        val baos = ByteArrayOutputStream()
        HeroHashCodec.write(baos, entries)
        val result = HeroHashCodec.read(ByteArrayInputStream(baos.toByteArray()))
        assertEquals(entries, result)
    }

    @Test
    fun `round trip empty list`() {
        val baos = ByteArrayOutputStream()
        HeroHashCodec.write(baos, emptyList())
        val result = HeroHashCodec.read(ByteArrayInputStream(baos.toByteArray()))
        assertEquals(emptyList<HeroHashEntry>(), result)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `bad magic throws`() {
        val bytes = byteArrayOf('B'.code.toByte(), 'A'.code.toByte(), 'D'.code.toByte(), '!'.code.toByte(), 1, 0, 0)
        HeroHashCodec.read(ByteArrayInputStream(bytes))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `wrong version throws`() {
        val bytes = byteArrayOf('D'.code.toByte(), 'E'.code.toByte(), 'Y'.code.toByte(), 'E'.code.toByte(), 99, 0, 0)
        HeroHashCodec.read(ByteArrayInputStream(bytes))
    }

    @Test
    fun `unicode hero names round trip`() {
        val entries = listOf(HeroHashEntry(42, "Кагура", 0xFFFL))
        val baos = ByteArrayOutputStream()
        HeroHashCodec.write(baos, entries)
        val result = HeroHashCodec.read(ByteArrayInputStream(baos.toByteArray()))
        assertEquals(entries, result)
    }
}
