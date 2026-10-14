package com.drafteye.mlbb.core.network

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory enigma key holder. Never writes to disk — the key is short-lived
 * session state and rotating it is cheap. Thread-safe via [Mutex] so that
 * concurrent `getOrFetch()` callers share a single network request.
 *
 * The [fetcher] lambda is injected so production code can call the real
 * `/api/act/basev4` endpoint while tests pass a counter-backed fake.
 */
class EnigmaStore(
    private val fetcher: suspend () -> String,
) {
    private val mutex = Mutex()

    @Volatile private var cached: String? = null

    suspend fun getOrFetch(): String {
        cached?.let { return it }
        return mutex.withLock {
            cached ?: fetcher().also { cached = it }
        }
    }

    fun invalidate() {
        cached = null
    }

    // Visible for tests only.
    internal fun peek(): String? = cached
}
