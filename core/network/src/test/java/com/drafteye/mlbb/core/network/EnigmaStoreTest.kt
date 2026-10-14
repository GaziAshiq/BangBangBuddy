package com.drafteye.mlbb.core.network

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class EnigmaStoreTest {

    @Test
    fun `concurrent getOrFetch calls share a single fetch`() = runTest {
        val fetches = AtomicInteger(0)
        val store = EnigmaStore {
            fetches.incrementAndGet()
            delay(50) // simulate network
            "enigma-1"
        }

        val results = (1..25)
            .map { async { store.getOrFetch() } }
            .awaitAll()

        assertEquals(List(25) { "enigma-1" }, results)
        assertEquals(1, fetches.get())
    }

    @Test
    fun `invalidate forces the next call to re-fetch`() = runTest {
        var counter = 0
        val store = EnigmaStore {
            counter++
            "enigma-$counter"
        }

        assertEquals("enigma-1", store.getOrFetch())
        assertEquals("enigma-1", store.getOrFetch())
        store.invalidate()
        assertEquals("enigma-2", store.getOrFetch())
        assertEquals(2, counter)
    }
}
