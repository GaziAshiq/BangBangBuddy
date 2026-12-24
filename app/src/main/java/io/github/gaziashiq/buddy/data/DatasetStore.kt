package io.github.gaziashiq.buddy.data

import java.io.File
import java.io.IOException

/** Raw replies on disk. Blocking. */
class DatasetStore(private val dir: File) {

    /** Fails when nothing usable is saved. A broken file is deleted, so that it is downloaded again. */
    @Throws(IOException::class)
    fun <T> read(dataset: Dataset, parse: (String) -> T): T {
        val file = file(dataset)
        val text = file.readText()
        try {
            return parse(text)
        } catch (e: IOException) {
            file.delete()
            throw e
        }
    }

    fun write(dataset: Dataset, text: String) {
        dir.mkdirs()
        val temp = File(dir, "${dataset.key}.tmp")
        temp.writeText(text)
        if (!temp.renameTo(file(dataset))) throw IOException("Could not save ${dataset.key}")
    }

    /** Zero when it has never been downloaded. */
    fun savedAt(dataset: Dataset): Long = file(dataset).lastModified()

    private fun file(dataset: Dataset) = File(dir, "${dataset.key}.json")
}
