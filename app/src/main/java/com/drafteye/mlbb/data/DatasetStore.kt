package com.drafteye.mlbb.data

import java.io.File
import java.io.IOException
import java.io.InputStream

/** Raw replies on disk, falling back to the copy shipped with the app. Blocking. */
class DatasetStore(private val dir: File, private val openSeed: (String) -> InputStream) {

    fun <T> read(dataset: Dataset, parse: (String) -> T): T {
        val file = file(dataset)
        if (file.exists()) {
            try {
                return parse(file.readText())
            } catch (_: IOException) {
                file.delete()
            }
        }
        return parse(openSeed(dataset.shippedAs).use { it.readBytes().decodeToString() })
    }

    fun write(dataset: Dataset, text: String) {
        dir.mkdirs()
        val temp = File(dir, "${dataset.key}.tmp")
        temp.writeText(text)
        if (!temp.renameTo(file(dataset))) throw IOException("Could not save ${dataset.key}")
    }

    /** Zero when only the shipped copy exists. */
    fun savedAt(dataset: Dataset): Long = file(dataset).lastModified()

    private fun file(dataset: Dataset) = File(dir, "${dataset.key}.json")
}
