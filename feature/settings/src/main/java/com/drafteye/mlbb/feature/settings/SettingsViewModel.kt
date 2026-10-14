package com.drafteye.mlbb.feature.settings

import android.app.Application
import android.graphics.BitmapFactory
import android.provider.Settings
import android.util.Log
import coil3.SingletonImageLoader
import com.drafteye.mlbb.core.data.prefs.AppPrefs
import com.drafteye.mlbb.core.data.repo.MetaRepository
import com.drafteye.mlbb.core.hashing.HeroHashCodec
import com.drafteye.mlbb.core.hashing.HeroHashEntry
import com.drafteye.mlbb.core.hashing.HeroHashIndex
import com.drafteye.mlbb.core.hashing.PHash
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.RankLevel
import com.drafteye.mlbb.core.model.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appPrefs: AppPrefs,
    private val metaRepository: MetaRepository,
    private val heroHashIndex: HeroHashIndex,
    private val app: Application,
) : ViewModel() {

    private val _resyncState = MutableStateFlow<ResyncState>(ResyncState.Idle)
    private val _cacheState = MutableStateFlow<CacheState>(CacheState.Idle)
    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    private val _buildIndexState = MutableStateFlow<BuildIndexState>(BuildIndexState.Idle)
    private val _hashIndexSize = MutableStateFlow(0)
    private val _hashIndexBuiltAt = MutableStateFlow(0L)
    private val _overlayGranted = MutableStateFlow(false)

    private val appVersion: String = runCatching {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "unknown"
    }.getOrDefault("unknown")

    val state: StateFlow<SettingsUiState> = combine(
        appPrefs.dataPeriodDays,
        appPrefs.rankLevel,
        _resyncState,
        _cacheState,
        _exportState,
        _buildIndexState,
        _hashIndexSize,
        _hashIndexBuiltAt,
        _overlayGranted,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        SettingsUiState(
            dataPeriodDays = values[0] as Int,
            rankLevel = values[1] as RankLevel,
            resyncState = values[2] as ResyncState,
            cacheState = values[3] as CacheState,
            exportState = values[4] as ExportState,
            buildIndexState = values[5] as BuildIndexState,
            hashIndexSize = values[6] as Int,
            hashIndexBuiltAt = values[7] as Long,
            overlayPermissionGranted = values[8] as Boolean,
            appVersion = appVersion,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private val resyncMutex = Mutex()
    private val httpClient = OkHttpClient()

    init {
        _overlayGranted.value = Settings.canDrawOverlays(app)
        viewModelScope.launch {
            withContext(Dispatchers.IO) { heroHashIndex.reload() }
            _hashIndexSize.value = heroHashIndex.size()
            _hashIndexBuiltAt.value = appPrefs.getHashIndexBuiltAt()
        }
    }

    fun setDataPeriodDays(days: Int) {
        viewModelScope.launch {
            appPrefs.setDataPeriodDays(days)
            resync()
        }
    }

    fun setRankLevel(level: RankLevel) {
        viewModelScope.launch {
            appPrefs.setRankLevel(level)
            resync()
        }
    }

    private suspend fun resync() {
        resyncMutex.withLock {
            _resyncState.value = ResyncState.InProgress
            _resyncState.value = try {
                metaRepository.resyncOnSettingChange()
                ResyncState.Done
            } catch (e: Exception) {
                ResyncState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    fun clearCaches() {
        viewModelScope.launch {
            _cacheState.value = CacheState.Clearing
            _cacheState.value = try {
                metaRepository.resyncOnSettingChange()
                val imageLoader = SingletonImageLoader.get(app)
                imageLoader.memoryCache?.clear()
                imageLoader.diskCache?.clear()
                CacheState.Done
            } catch (e: Exception) {
                CacheState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    fun exportMissingRoles() {
        viewModelScope.launch {
            _exportState.value = ExportState.Running
            _exportState.value = try {
                val missing = metaRepository.heroesWithEmptyRoles()
                val json = buildJsonArray {
                    missing.forEach { hero ->
                        add(buildJsonObject {
                            put("heroId", hero.heroId)
                            put("name", hero.name)
                            put("roles", "")
                        })
                    }
                }
                val dir = app.getExternalFilesDir(null)
                    ?: throw IllegalStateException("External files dir unavailable")
                val file = File(dir, "missing_roles.json")
                withContext(Dispatchers.IO) {
                    file.writeText(Json.encodeToString(kotlinx.serialization.json.JsonArray.serializer(), json))
                }
                ExportState.Done(file.absolutePath)
            } catch (e: Exception) {
                ExportState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    fun rebuildHashIndex() {
        viewModelScope.launch {
            _buildIndexState.value = BuildIndexState.InProgress(0, 0)
            try {
                val startMs = System.currentTimeMillis()
                val heroes = metaRepository.observeHeroes().first()
                val total = heroes.size
                _buildIndexState.value = BuildIndexState.InProgress(0, total)

                val entries = mutableListOf<HeroHashEntry>()
                val semaphore = Semaphore(8)
                var completed = 0
                val lock = Mutex()

                withContext(Dispatchers.IO) {
                    heroes.map { hero ->
                        async {
                            semaphore.acquire()
                            try {
                                val entry = fetchAndHash(hero)
                                if (entry != null) {
                                    lock.withLock { entries.add(entry) }
                                }
                            } finally {
                                semaphore.release()
                                lock.withLock {
                                    completed++
                                    _buildIndexState.value = BuildIndexState.InProgress(completed, total)
                                }
                            }
                        }
                    }.awaitAll()

                    val outFile = File(app.filesDir, HeroHashIndex.FILE_NAME)
                    FileOutputStream(outFile).use { fos ->
                        HeroHashCodec.write(fos, entries.sortedBy { it.heroId })
                    }

                    heroHashIndex.reload()
                }

                val durationMs = System.currentTimeMillis() - startMs
                _hashIndexSize.value = heroHashIndex.size()
                appPrefs.setHashIndexBuiltAt(System.currentTimeMillis())
                _hashIndexBuiltAt.value = System.currentTimeMillis()
                _buildIndexState.value = BuildIndexState.Done(entries.size, durationMs)
            } catch (e: Exception) {
                _buildIndexState.value = BuildIndexState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    fun exportHashIndex() {
        viewModelScope.launch {
            _exportState.value = ExportState.Running
            _exportState.value = try {
                val src = File(app.filesDir, HeroHashIndex.FILE_NAME)
                if (!src.exists()) throw IllegalStateException("No hash index built yet")
                val dir = app.getExternalFilesDir(null)
                    ?: throw IllegalStateException("External files dir unavailable")
                val dst = File(dir, HeroHashIndex.FILE_NAME)
                withContext(Dispatchers.IO) { src.copyTo(dst, overwrite = true) }
                ExportState.Done(dst.absolutePath)
            } catch (e: Exception) {
                ExportState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    private fun fetchAndHash(hero: Hero): HeroHashEntry? {
        return try {
            val url = hero.imageUrl
            if (url.isBlank()) return null
            val request = Request.Builder().url(url).build()
            val response = httpClient.newCall(request).execute()
            val bytes = response.body?.bytes() ?: return null
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            bitmap.recycle()
            val hash = PHash.computeFromArgb(pixels, width, height)
            HeroHashEntry(hero.heroId, hero.name, hash)
        } catch (e: Exception) {
            Log.w("SettingsVM", "Failed to hash portrait for ${hero.name}", e)
            null
        }
    }

    fun checkOverlayPermission() {
        _overlayGranted.value = Settings.canDrawOverlays(app)
    }

    fun dismissResyncResult() {
        _resyncState.value = ResyncState.Idle
    }

    fun dismissCacheResult() {
        _cacheState.value = CacheState.Idle
    }

    fun dismissExportResult() {
        _exportState.value = ExportState.Idle
    }

    fun dismissBuildIndexResult() {
        _buildIndexState.value = BuildIndexState.Idle
    }
}
