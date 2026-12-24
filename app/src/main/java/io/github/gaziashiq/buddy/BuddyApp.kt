package io.github.gaziashiq.buddy

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import io.github.gaziashiq.buddy.data.DatasetStore
import io.github.gaziashiq.buddy.data.HeroRepository
import io.github.gaziashiq.buddy.data.OfficialApi
import io.github.gaziashiq.buddy.data.Preferences
import io.github.gaziashiq.buddy.data.Updates
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class BuddyApp : Application(), SingletonImageLoader.Factory {

    private val http by lazy {
        OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build()
    }

    val preferences by lazy { Preferences(this) }

    val updates by lazy {
        Updates(http, preferences, packageManager.getPackageInfo(packageName, 0).versionName.orEmpty())
    }

    val repository by lazy {
        HeroRepository(
            store = DatasetStore(filesDir.resolve("official")),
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
