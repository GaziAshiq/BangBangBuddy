package com.drafteye.mlbb.core.hashing

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HeroHashIndex @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val entries = AtomicReference<List<HeroHashEntry>>(emptyList())

    init {
        reload()
    }

    fun reload() {
        val internalFile = File(context.filesDir, FILE_NAME)
        val loaded = when {
            internalFile.exists() -> runCatching {
                FileInputStream(internalFile).use { HeroHashCodec.read(it) }
            }.getOrElse { emptyList() }
            else -> runCatching {
                context.assets.open(FILE_NAME).use { HeroHashCodec.read(it) }
            }.getOrElse { emptyList() }
        }
        entries.set(loaded)
    }

    fun size(): Int = entries.get().size

    fun nearest(queryHash: Long, maxDistance: Int = 12): HeroHashEntry? {
        val list = entries.get()
        var best: HeroHashEntry? = null
        var bestDist = Int.MAX_VALUE
        for (e in list) {
            val d = PHash.hamming(queryHash, e.hash)
            if (d < bestDist) { bestDist = d; best = e }
        }
        return if (bestDist <= maxDistance) best else null
    }

    companion object {
        const val FILE_NAME = "heroes.hashes"
    }
}
