package com.drafteye.mlbb.feature.meta

import com.drafteye.mlbb.core.data.prefs.AppPrefs
import com.drafteye.mlbb.core.data.repo.MetaRepository
import com.drafteye.mlbb.core.model.RankLevel
import com.drafteye.mlbb.core.model.Result
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MetaDashboardViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `loading transitions to Loaded with tier grouping when heroes arrive`() = runTest(dispatcher) {
        val heroesFlow = MutableStateFlow<List<com.drafteye.mlbb.core.model.Hero>>(emptyList())
        val repo = mockk<MetaRepository>()
        every { repo.observeHeroes(any()) } returns heroesFlow
        every { repo.observeHeroesByRank(any(), any()) } returns heroesFlow
        coEvery { repo.syncHeroes(any()) } returns Result.Success(Unit)

        val prefs = mockk<AppPrefs>()
        every { prefs.rankLevel } returns flowOf(RankLevel.MYTHIC)

        val vm = MetaDashboardViewModel(repo, prefs)

        // Initial state: Loading (no heroes yet).
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue("Expected Loading before data arrives", vm.state.value is MetaUiState.Loading)

        // Emit two heroes — one S tier (55%), one C tier (49%).
        heroesFlow.value = listOf(
            sampleHero(1, "Franco", 55.0),
            sampleHero(2, "Tigreal", 49.0),
        )
        val loaded = vm.state.filterIsInstance<MetaUiState.Loaded>().first()
        assertEquals(setOf("S", "C"), loaded.heroesByTier.keys)
        assertEquals("Franco", loaded.heroesByTier["S"]!!.single().name)
        assertEquals("Tigreal", loaded.heroesByTier["C"]!!.single().name)
        assertEquals(RankLevel.MYTHIC, loaded.rankLevel)
    }

    @Test
    fun `sync failure with empty DB surfaces Error`() = runTest(dispatcher) {
        val heroesFlow = MutableStateFlow<List<com.drafteye.mlbb.core.model.Hero>>(emptyList())
        val repo = mockk<MetaRepository>()
        every { repo.observeHeroes(any()) } returns heroesFlow
        every { repo.observeHeroesByRank(any(), any()) } returns heroesFlow
        coEvery { repo.syncHeroes(any()) } returns Result.Failure(IllegalStateException("network down"))

        val prefs = mockk<AppPrefs>()
        every { prefs.rankLevel } returns flowOf(RankLevel.ALL)

        val vm = MetaDashboardViewModel(repo, prefs)
        val err = vm.state.filterIsInstance<MetaUiState.Error>().first()
        assertEquals("network down", err.message)
    }

    @Test
    fun `role filter change drives in-memory role filtering instantly`() = runTest(dispatcher) {
        val heroes = listOf(
            sampleHero(1, "Franco", 55.0, roles = listOf("Tank")),
            sampleHero(2, "Layla", 51.0, roles = listOf("Marksman")),
        )
        val allFlow = MutableStateFlow(heroes)
        val repo = mockk<MetaRepository>()
        every { repo.observeHeroes(any()) } returns allFlow
        every { repo.observeHeroesByRank(any(), any()) } returns allFlow
        coEvery { repo.syncHeroes(any()) } returns Result.Success(Unit)

        val prefs = mockk<AppPrefs>()
        every { prefs.rankLevel } returns flowOf(RankLevel.ALL)

        val vm = MetaDashboardViewModel(repo, prefs)
        dispatcher.scheduler.advanceUntilIdle()

        vm.onRoleFilterChange("Tank")
        val loaded = vm.state.filterIsInstance<MetaUiState.Loaded>().first { it.roleFilter == "Tank" }
        assertEquals("Tank", loaded.roleFilter)
        val allVisible = loaded.heroesByTier.values.flatten()
        assertEquals(1, allVisible.size)
        assertEquals("Franco", allVisible.single().name)
    }
}
