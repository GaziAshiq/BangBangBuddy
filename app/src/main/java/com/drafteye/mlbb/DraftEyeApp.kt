package com.drafteye.mlbb

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.drafteye.mlbb.data.DatasetStore
import com.drafteye.mlbb.data.HeroRepository
import com.drafteye.mlbb.data.OfficialApi
import com.drafteye.mlbb.data.Preferences
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class DraftEyeApp : Application(), SingletonImageLoader.Factory {

    private val http by lazy {
        OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build()
    }

    val preferences by lazy { Preferences(this) }

    val repository by lazy {
        HeroRepository(
            store = DatasetStore(filesDir.resolve("official")) { assets.open("seed/$it.json") },
            source = OfficialApi(http),
            openText = { assets.open("text/$it.json") },
        )
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { http })) }
            // Large enough for every hero's art, portrait and skill icons.
            .diskCache {
                DiskCache.Builder().directory(cacheDir.resolve("images")).maxSizeBytes(96L * 1024 * 1024).build()
            }
            .crossfade(150)
            .build()
}
