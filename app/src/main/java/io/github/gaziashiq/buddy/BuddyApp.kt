package io.github.gaziashiq.buddy

import android.app.Application
import android.os.Build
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
import io.github.gaziashiq.buddy.data.OwnText
import io.github.gaziashiq.buddy.data.Preferences
import io.github.gaziashiq.buddy.data.Updates
import io.github.gaziashiq.buddy.data.Usage
import io.github.gaziashiq.buddy.data.UsageFacts
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.days

class BuddyApp : Application(), SingletonImageLoader.Factory {

    private val http by lazy {
        OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build()
    }

    val preferences by lazy { Preferences(this) }

    val updates by lazy {
        Updates(http, preferences, packageManager.getPackageInfo(packageName, 0).versionName.orEmpty())
    }

    val usage by lazy {
        Usage(http, preferences, UsageFacts(updates.installed, Build.VERSION.RELEASE.orEmpty(), BuildConfig.DEBUG), BuildConfig.APTABASE_KEY)
    }

    private val text by lazy {
        OwnText(filesDir.resolve("text"), bundled = { assets.open("text/$it.json") }, fetch = OwnText.fromGitHub(http))
    }

    /** Asks GitHub for newer lessons, Bangla and patch summaries at most once a day. A failure is silent and is tried again at the next start. */
    suspend fun updateText(now: Long = System.currentTimeMillis()) {
        if (now - preferences.textCheckedAt in 0 until 1.days.inWholeMilliseconds) return
        try {
            if (text.update()) repository.readText()
            preferences.textCheckedAt = now
        } catch (_: IOException) {
        }
    }

    val repository by lazy {
        HeroRepository(
            store = DatasetStore(filesDir.resolve("official")),
            source = OfficialApi(http),
            openText = text::open,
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
