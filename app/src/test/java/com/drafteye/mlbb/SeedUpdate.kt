package com.drafteye.mlbb

import com.drafteye.mlbb.data.Dataset
import com.drafteye.mlbb.data.HeroRepository
import com.drafteye.mlbb.data.OfficialApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Downloads the snapshot shipped with the app, using the app's own requests and checks:
 * `UPDATE_SEED=1 ./gradlew :app:testDebugUnitTest --tests '*SeedUpdate*' --rerun`
 */
class SeedUpdate {
    @Test
    fun downloadSeed() {
        assumeTrue(System.getenv("UPDATE_SEED") == "1")
        val api = OfficialApi(OkHttpClient())
        runBlocking(Dispatchers.IO) {
            Dataset.all.map { dataset ->
                async { dataset to api.fetch(dataset).also { HeroRepository.check(dataset, it) } }
            }.awaitAll()
        }.forEach { (dataset, text) -> File(SEED_DIR, "${dataset.key}.json").writeText(text) }
    }
}

const val SEED_DIR = "src/main/assets/seed"
