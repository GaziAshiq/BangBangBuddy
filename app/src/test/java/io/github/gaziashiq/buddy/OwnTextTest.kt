package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Dataset
import io.github.gaziashiq.buddy.data.Lesson
import io.github.gaziashiq.buddy.data.OfficialParser
import io.github.gaziashiq.buddy.data.OwnText
import io.github.gaziashiq.buddy.data.Patch
import io.github.gaziashiq.buddy.data.Shift
import io.github.gaziashiq.buddy.data.TextIndex
import io.github.gaziashiq.buddy.data.byHero
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class OwnTextTest {
    @get:Rule val folder = TemporaryFolder()

    private val patches = Patch.parse(ownText("patches").reader().readText())
    private fun bytes(name: String) = ownText(name).use { it.readBytes() }
    private val bundledIndex get() = TextIndex.parse(bytes(OwnText.INDEX).decodeToString())

    /** What GitHub would serve, and what was asked for. */
    private inner class Server(version: Long = bundledIndex.version + 1, format: Int = TextIndex.FORMAT, changed: Map<String, String> = emptyMap()) {
        val asked = mutableListOf<String>()
        val files = OwnText.FILES.keys.associateWith { changed[it]?.toByteArray() ?: bytes(it) }.toMutableMap()
        private val index = Json.encodeToString(TextIndex(format, version, files.mapValues { TextIndex.sha(it.value) })).toByteArray()
        val fetch: suspend (String) -> ByteArray = { asked += it; if (it == OwnText.INDEX) index else files.getValue(it) }
    }

    private fun text(server: Server) = OwnText(folder.root, ::ownText, server.fetch)
    private fun OwnText.read(name: String) = open(name).use { it.readBytes().decodeToString() }
    private val newLessons = bytes("lessons").decodeToString().replace("Gold and minions", "Gold first")

    @Test fun downloadsOnlyWhatChangedAndKeepsIt() = runBlocking {
        val server = Server(changed = mapOf("lessons" to newLessons))
        val text = text(server)
        assertTrue("Gold and minions" in text.read("lessons"))
        assertTrue(text.update())
        assertEquals(listOf("index", "lessons"), server.asked)
        assertEquals("Gold first", Lesson.parse(text.read("lessons")).first().title.english)
        assertFalse("nothing newer", text.update())
        val restarted = text(server)
        assertEquals(newLessons, restarted.read("lessons"))
        assertEquals(bytes("counters").decodeToString(), restarted.read("counters"))
    }

    @Test fun keepsTheOldTextWhenTheNewOneIsUnusable() = runBlocking {
        val broken = Server(changed = mapOf("lessons" to "[{}]"))
        val mixed = Server(changed = mapOf("lessons" to newLessons)).apply { files["lessons"] = "other".toByteArray() }
        for (server in listOf(broken, mixed)) {
            val text = text(server)
            assertThrows(IOException::class.java) { runBlocking { text.update() } }
            assertTrue("Gold and minions" in text.read("lessons"))
            assertTrue("Gold and minions" in text(server).read("lessons"))
        }
        assertFalse(text(Server(format = TextIndex.FORMAT + 1)).update())
        assertFalse(text(Server(version = bundledIndex.version)).update())
    }

    @Test fun aNewerAppReplacesOlderDownloads() = runBlocking {
        assertTrue(text(Server(changed = mapOf("lessons" to newLessons))).update())
        val newer = Json.encodeToString(TextIndex(TextIndex.FORMAT, bundledIndex.version + 2, bundledIndex.files))
        val updated = OwnText(folder.root, { if (it == OwnText.INDEX) newer.byteInputStream() else ownText(it) }, { throw IOException() })
        assertTrue("Gold and minions" in updated.read("lessons"))
        assertEquals(emptyList<String>(), folder.root.list().orEmpty().toList())
    }

    /** Phones only take a file that matches the index. */
    @Test fun indexMatchesTheFiles() = assertEquals(
        "Run TextIndexUpdate after changing a text file",
        OwnText.FILES.keys.associateWith { TextIndex.sha(bytes(it)) }, bundledIndex.files,
    )

    @Test fun patchesNameRealHeroesOnce() {
        val names = OfficialParser.catalog(official(Dataset.catalog)).map { it.name }.toSet()
        assertEquals(emptySet<String>(), patches.byHero().keys - names)
        for (patch in patches) assertEquals(patch.heroes.size, patch.heroes.map { it.hero }.toSet().size)
        assertEquals(patches.sortedByDescending { it.date }.map { it.version }, patches.map { it.version })
        assertEquals(listOf(Shift.ADJUST, Shift.ADJUST), patches.byHero().getValue("Freya").map { it.shift })
    }

    @Test fun patchLanguagesAgree() {
        val number = Regex("""\d+(?:[.:]\d+)?%?""")
        for (line in patches.flatMap { patch -> patch.heroes.map { it.text } + patch.game }) {
            fun numbers(text: String) = number.findAll(text).map { it.value }.sorted().toList()
            assertEquals(line.english, numbers(line.english), numbers(line.bangla))
            assertEquals(line.english, line.english.split("**").size, line.bangla.split("**").size)
            assertTrue(line.bangla, line.bangla.any { it in '\u0980'..'\u09FF' })
        }
    }
}

/**
 * Run after changing any text file, so that phones download it:
 * `UPDATE_INDEX=1 ./gradlew :app:testDebugUnitTest --tests '*TextIndexUpdate*' --rerun`
 */
class TextIndexUpdate {
    @Test fun writeIndex() {
        assumeTrue(System.getenv("UPDATE_INDEX") != null)
        val file = File("src/main/assets/text/index.json")
        val old = if (file.exists()) TextIndex.parse(file.readText()).version else 0
        val today = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE).toLong() * 100
        val files = OwnText.FILES.mapValues { (name, check) ->
            ownText(name).use { it.readBytes() }.also { check(it.decodeToString()) }.let(TextIndex::sha)
        }
        file.writeText(Json { prettyPrint = true }.encodeToString(TextIndex(TextIndex.FORMAT, maxOf(today, old + 1), files)) + "\n")
    }
}
