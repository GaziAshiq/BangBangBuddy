package io.github.gaziashiq.buddy.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/** Lists the text files of one edition, with the SHA-256 of each. A higher [version] is newer. */
@Serializable
class TextIndex(
    /** Changes when an older app could no longer read the files. */
    val format: Int,
    val version: Long,
    val files: Map<String, String>,
) {
    companion object {
        const val FORMAT = 1
        fun parse(text: String): TextIndex = Json.decodeFromString(text)
        fun sha(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }
}

/**
 * This app's own text: lessons, Bangla, tips and patch summaries. It comes with the app, and a newer edition
 * can be downloaded, so that a game patch does not need a new APK.
 */
class OwnText(
    /** Holds one folder for each downloaded edition, named after its version. */
    private val dir: File,
    /** Opens a file that came with the app. */
    private val bundled: (String) -> InputStream,
    /** Downloads a file of the newest edition. */
    private val fetch: suspend (String) -> ByteArray,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private class Edition(val index: TextIndex, val open: (String) -> InputStream)

    @Volatile private var chosen: Edition? = null

    /** Opens the newest copy on the phone. Blocking. */
    fun open(name: String): InputStream = current().open(name)

    @Synchronized
    private fun current(): Edition = chosen ?: run {
        val own = Edition(TextIndex.parse(bundled(INDEX).use { it.readBytes().decodeToString() }), bundled)
        val saved = dir.listFiles().orEmpty().mapNotNull(::saved)
            .filter { it.index.format == TextIndex.FORMAT && it.index.version > own.index.version }
            .maxByOrNull { it.index.version }
        // Nothing reads the older editions yet, so this is the moment to remove them.
        dir.listFiles().orEmpty().filter { it.name != saved?.index?.version?.toString() }.forEach { it.deleteRecursively() }
        (saved ?: own).also { chosen = it }
    }

    private fun saved(folder: File): Edition? = try {
        val index = TextIndex.parse(File(folder, "$INDEX.json").readText())
        if (FILES.keys.all { File(folder, "$it.json").isFile }) Edition(index) { File(folder, "$it.json").inputStream() } else null
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    /**
     * Gets the newest edition; true when there was one. Only changed files are downloaded, and every
     * file is checked first, so a failure leaves the text as it was.
     */
    @Throws(IOException::class)
    suspend fun update(): Boolean = withContext(io) {
        val old = current()
        try {
            val reply = fetch(INDEX)
            val index = TextIndex.parse(reply.decodeToString())
            if (index.format != TextIndex.FORMAT || index.version <= old.index.version) return@withContext false
            val files = FILES.map { (name, check) ->
                val sha = index.files[name] ?: throw IOException("$name is not in the index")
                val mine = old.open(name).use { it.readBytes() }
                val bytes = if (TextIndex.sha(mine) == sha) mine else fetch(name)
                if (TextIndex.sha(bytes) != sha) throw IOException("$name does not match the index")
                check(bytes.decodeToString())
                name to bytes
            }
            save(index, files + (INDEX to reply))
            true
        } catch (e: IllegalArgumentException) {
            // Unreadable JSON is one of these too.
            throw IOException("Unusable text", e)
        }
    }

    @Synchronized
    private fun save(index: TextIndex, files: List<Pair<String, ByteArray>>) {
        val unfinished = File(dir, "unfinished")
        unfinished.deleteRecursively()
        unfinished.mkdirs()
        files.forEach { (name, bytes) -> File(unfinished, "$name.json").writeBytes(bytes) }
        val folder = File(dir, index.version.toString())
        folder.deleteRecursively()
        if (!unfinished.renameTo(folder)) throw IOException("Could not save the text")
        chosen = saved(folder) ?: throw IOException("Could not read the saved text")
    }

    companion object {
        const val INDEX = "index"
        private const val SOURCE =
            "https://raw.githubusercontent.com/GaziAshiq/BangBangBuddy/main/app/src/main/assets/text"

        /** Every file but the index, with the check that the app can read it. */
        val FILES: Map<String, (String) -> Unit> = mapOf(
            "patches" to { text -> Patch.parse(text).forEach { it.date } },
            "lessons" to { Lesson.parse(it) },
            "counters" to { Counters.parse(it) },
            "bangla-heroes" to { BanglaText.parse(it) },
            "bangla-items" to { BanglaText.parse(it) },
            "stories" to { Stories.parse(it) },
            "item-advice" to { GearParser.wordbook("{}", it) },
        )

        /** Reads the files from this project's main branch on GitHub. */
        fun fromGitHub(client: OkHttpClient): suspend (String) -> ByteArray = { name ->
            runInterruptible(Dispatchers.IO) {
                client.newCall(Request.Builder().url("$SOURCE/$name.json").build()).execute().use {
                    if (!it.isSuccessful) throw IOException("GitHub returned HTTP ${it.code}")
                    it.body.bytes()
                }
            }
        }
    }
}
