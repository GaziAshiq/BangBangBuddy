package com.drafteye.mlbb.feature.meta

import androidx.lifecycle.SavedStateHandle
import com.drafteye.mlbb.core.data.guidelines.HeroGuidelineDirectory
import com.drafteye.mlbb.core.data.repo.CounterRepository
import com.drafteye.mlbb.core.data.repo.MetaRepository
import com.drafteye.mlbb.core.model.BattleSpellRecommendation
import com.drafteye.mlbb.core.model.CounterBundle
import com.drafteye.mlbb.core.model.CounterRelation
import com.drafteye.mlbb.core.model.EmblemRecommendation
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.HeroGuideline
import com.drafteye.mlbb.core.model.Result
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class HeroDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private fun mockGuidelineDirectory(): HeroGuidelineDirectory {
        val dir = mockk<HeroGuidelineDirectory>()
        coEvery { dir.getGuideline(any()) } answers {
            val h = firstArg<Hero>()
            HeroGuideline(
                heroId = h.heroId,
                name = h.name,
                specialty = "Reap",
                recommendedLane = "Gold Lane",
                battleSpell = BattleSpellRecommendation("Flicker", "Escape"),
                emblem = EmblemRecommendation("Custom Marksman", listOf("Swift")),
                equipmentBuild = emptyList(),
                skillPriority = "Max S1",
                skillCombo = "S1 -> S2",
                earlyGameTip = "Farm",
                midGameTip = "Push",
                lateGameTip = "Teamfight",
            )
        }
        return dir
    }

    @Test
    fun `empty counter cache triggers fetchCounters on init`() = runTest(dispatcher) {
        val heroesFlow = MutableStateFlow(listOf(sampleHero(42, "Franco", 55.0)))
        val countersFlow = MutableStateFlow(CounterBundle(emptyList(), emptyList()))

        val metaRepo = mockk<MetaRepository>()
        every { metaRepo.observeHeroes(any()) } returns heroesFlow

        val counterRepo = mockk<CounterRepository>()
        every { counterRepo.observeCounters(42) } returns countersFlow
        coEvery { counterRepo.fetchCounters(42) } returns Result.Success(
            CounterBundle(emptyList(), emptyList()),
        )

        val savedState = SavedStateHandle(
            mapOf("heroName" to "Franco"),
        )

        val vm = HeroDetailViewModel(savedState, metaRepo, counterRepo, mockGuidelineDirectory())
        dispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { counterRepo.fetchCounters(42) }
        val loaded = vm.state.filterIsInstance<HeroDetailUiState.Loaded>().first()
        assertEquals("Franco", loaded.hero.name)
    }

    @Test
    fun `all-zero score cache still triggers fetchCounters`() = runTest(dispatcher) {
        val heroesFlow = MutableStateFlow(listOf(sampleHero(42, "Franco", 55.0)))
        val zeros = CounterBundle(
            bestCounters = listOf(
                CounterRelation("Saber", 0.0),
                CounterRelation("Eudora", 0.0),
            ),
            strongAgainst = emptyList(),
        )
        val countersFlow = MutableStateFlow(zeros)

        val metaRepo = mockk<MetaRepository>()
        every { metaRepo.observeHeroes(any()) } returns heroesFlow
        val counterRepo = mockk<CounterRepository>()
        every { counterRepo.observeCounters(42) } returns countersFlow
        coEvery { counterRepo.fetchCounters(42) } returns Result.Success(zeros)

        HeroDetailViewModel(SavedStateHandle(mapOf("heroName" to "Franco")), metaRepo, counterRepo, mockGuidelineDirectory())
        dispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { counterRepo.fetchCounters(42) }
    }

    @Test
    fun `populated counter cache skips network fetch and emits Loaded`() = runTest(dispatcher) {
        val heroesFlow = MutableStateFlow(listOf(sampleHero(7, "Hayabusa", 56.0)))
        val cached = CounterBundle(
            bestCounters = listOf(CounterRelation("Saber", 58.0)),
            strongAgainst = listOf(CounterRelation("Layla", 60.0)),
        )
        val countersFlow = MutableStateFlow(cached)

        val metaRepo = mockk<MetaRepository>()
        every { metaRepo.observeHeroes(any()) } returns heroesFlow

        val counterRepo = mockk<CounterRepository>()
        every { counterRepo.observeCounters(7) } returns countersFlow
        coEvery { counterRepo.fetchCounters(any()) } returns Result.Success(cached)

        val vm = HeroDetailViewModel(
            SavedStateHandle(mapOf("heroName" to "Hayabusa")),
            metaRepo, counterRepo, mockGuidelineDirectory(),
        )
        dispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { counterRepo.fetchCounters(any()) }
        val loaded = vm.state.filterIsInstance<HeroDetailUiState.Loaded>().first()
        assertEquals(listOf("Saber"), loaded.bestCounters.map { it.heroName })
        assertEquals(listOf("Layla"), loaded.strongAgainst.map { it.heroName })
    }
}
