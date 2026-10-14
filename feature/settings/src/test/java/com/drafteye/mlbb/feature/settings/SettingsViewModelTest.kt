package com.drafteye.mlbb.feature.settings

import android.app.Application
import com.drafteye.mlbb.core.data.prefs.AppPrefs
import com.drafteye.mlbb.core.data.repo.MetaRepository
import com.drafteye.mlbb.core.hashing.HeroHashIndex
import com.drafteye.mlbb.core.model.RankLevel
import com.drafteye.mlbb.core.model.Result
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var prefs: AppPrefs
    private lateinit var metaRepository: MetaRepository
    private lateinit var heroHashIndex: HeroHashIndex
    private lateinit var app: Application

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)

        prefs = mockk(relaxed = true) {
            every { dataPeriodDays } returns flowOf(7)
            every { rankLevel } returns flowOf(RankLevel.ALL)
            every { hashIndexBuiltAt } returns flowOf(0L)
            coEvery { getHashIndexBuiltAt() } returns 0L
        }
        metaRepository = mockk(relaxed = true)
        heroHashIndex = mockk(relaxed = true) {
            every { size() } returns 0
        }
        app = mockk(relaxed = true) {
            every { packageManager.getPackageInfo(any<String>(), any<Int>()) } returns
                android.content.pm.PackageInfo().apply { versionName = "0.1.0" }
            every { packageName } returns "com.drafteye.mlbb"
        }
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun createViewModel() = SettingsViewModel(prefs, metaRepository, heroHashIndex, app)

    @Test
    fun `setDataPeriodDays saves pref and triggers resync`() = runTest {
        coEvery { metaRepository.resyncOnSettingChange() } returns Unit
        val vm = createViewModel()
        vm.setDataPeriodDays(3)
        coVerify { prefs.setDataPeriodDays(3) }
        coVerify { metaRepository.resyncOnSettingChange() }
    }

    @Test
    fun `setRankLevel saves pref and triggers resync`() = runTest {
        coEvery { metaRepository.resyncOnSettingChange() } returns Unit
        val vm = createViewModel()
        vm.setRankLevel(RankLevel.MYTHIC)
        coVerify { prefs.setRankLevel(RankLevel.MYTHIC) }
        coVerify { metaRepository.resyncOnSettingChange() }
    }

    @Test
    fun `resync failure produces Failed state`() = runTest {
        coEvery { metaRepository.resyncOnSettingChange() } throws RuntimeException("Network error")
        val vm = createViewModel()

        val states = mutableListOf<SettingsUiState>()
        val collectJob = launch(UnconfinedTestDispatcher()) { vm.state.collect { states.add(it) } }

        vm.setRankLevel(RankLevel.MYTHIC)

        val lastState = states.last()
        assertTrue("Expected ResyncState.Failed but was ${lastState.resyncState}", lastState.resyncState is ResyncState.Failed)
        assertEquals("Network error", (lastState.resyncState as ResyncState.Failed).message)
        collectJob.cancel()
    }

    @Test
    fun `clearCaches calls resyncOnSettingChange`() = runTest {
        coEvery { metaRepository.resyncOnSettingChange() } returns Unit
        val vm = createViewModel()
        vm.clearCaches()
        coVerify { metaRepository.resyncOnSettingChange() }
    }

    @Test
    fun `dismissResyncResult resets to Idle`() = runTest {
        coEvery { metaRepository.resyncOnSettingChange() } returns Unit
        val vm = createViewModel()

        val states = mutableListOf<SettingsUiState>()
        val collectJob = launch(UnconfinedTestDispatcher()) { vm.state.collect { states.add(it) } }

        vm.setDataPeriodDays(1)
        vm.dismissResyncResult()

        assertEquals(ResyncState.Idle, states.last().resyncState)
        collectJob.cancel()
    }
}
