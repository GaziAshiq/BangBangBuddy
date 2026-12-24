package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Dataset
import io.github.gaziashiq.buddy.data.DatasetStore
import io.github.gaziashiq.buddy.data.HeroRepository
import io.github.gaziashiq.buddy.data.OfficialApi
import io.github.gaziashiq.buddy.data.OfficialParser
import io.github.gaziashiq.buddy.data.Rank
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.OkHttpClient
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Downloads the official data the tests read, using the app's own requests and checks:
 * `UPDATE_SEED=all ./gradlew :app:testDebugUnitTest --tests '*SeedUpdate*' --rerun`
 * Use names such as `UPDATE_SEED=items,builds` to download only those files.
 */
class SeedUpdate {
    @Test
    fun downloadSeed() {
        val chosen = System.getenv("UPDATE_SEED")
        assumeTrue(chosen != null)
        val names = chosen!!.split(',')
        val api = OfficialApi(OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build())
        // One at a time: the service blocks busy clients.
        runBlocking {
            suspend fun fetch(dataset: Dataset): String {
                // The service sometimes fails under load, so give it time.
                repeat(3) {
                    try {
                        return api.fetch(dataset).also { HeroRepository.check(dataset, it) }
                    } catch (_: IOException) {
                        delay(4_000)
                    }
                }
                return api.fetch(dataset).also { HeroRepository.check(dataset, it) }
            }
            fun wanted(file: String) = chosen == "all" || names.any(file::startsWith)
            for (dataset in Dataset.all.filter { wanted(it.key) }) save(dataset.key, fetch(dataset))
            val heroIds = OfficialParser.catalog(official(Dataset.catalog)).map { it.id }
            for (rank in Rank.entries.filter { it.buildRank == it && wanted(Dataset.buildsFile(it)) }) {
                val replies = heroIds.chunked(20).map { fetch(Dataset.builds(rank, it, "builds-seed")) }
                save(Dataset.buildsFile(rank), merge(replies))
            }
        }
    }

    private fun save(name: String, text: String) = File(SEED_DIR).run { mkdirs(); resolve("$name.json").writeText(text) }

    private fun merge(replies: List<String>): String {
        val records = replies.flatMap {
            Json.parseToJsonElement(it).jsonObject.getValue("data").jsonObject.getValue("records").jsonArray
        }
        return buildJsonObject {
            put("code", 0)
            putJsonObject("data") { put("records", JsonArray(records)) }
        }.toString()
    }
}

/** Moonton's data, which is not part of this project. Tests that need it are skipped until it is downloaded. */
private const val SEED_DIR = "../official-data"

private fun officialFile(name: String) = File(SEED_DIR, "$name.json")
    .also { assumeTrue("Run SeedUpdate to download the official data", it.exists()) }

fun official(name: String): String = officialFile(name).readText()

fun official(dataset: Dataset): String = official(dataset.key)

/** Saves [datasets] in [dir] as if they had been downloaded long ago. */
fun savedLongAgo(dir: File, datasets: List<Dataset> = Dataset.all): DatasetStore {
    datasets.forEach { officialFile(it.key).copyTo(File(dir, "${it.key}.json")).setLastModified(1_000_000_000_000) }
    return DatasetStore(dir)
}
