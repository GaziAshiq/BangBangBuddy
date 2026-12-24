package io.github.gaziashiq.buddy.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

fun interface StatsSource {
    @Throws(IOException::class)
    suspend fun fetch(dataset: Dataset): String
}

/** The service behind mobilelegends.com/rank and the official Academy. It is undocumented, so any reply may be unusable. */
class OfficialApi(private val client: OkHttpClient) : StatsSource {
    override suspend fun fetch(dataset: Dataset): String = runInterruptible(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://api.gms.moontontech.com/api/gms/source/${dataset.app.id}/${dataset.sourceId}")
            .header("X-Lang", "en")
            .header("X-AppId", dataset.app.id)
            .header("X-ActId", dataset.app.activity)
            .post(dataset.body.toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Service returned HTTP ${response.code}")
            response.body.string()
        }
    }
}
