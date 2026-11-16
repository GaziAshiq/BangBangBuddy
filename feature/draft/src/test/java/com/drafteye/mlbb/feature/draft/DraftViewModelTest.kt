package com.drafteye.mlbb.feature.draft

import com.drafteye.mlbb.core.data.prefs.AppPrefs
import com.drafteye.mlbb.core.data.repo.CounterRepository
import com.drafteye.mlbb.core.data.repo.MetaRepository
import com.drafteye.mlbb.core.model.RankLevel
import com.drafteye.mlbb.core.model.Result
import com.drafteye.mlbb.feature.draft.engine.DraftPhase
import com.drafteye.mlbb.feature.draft.engine.Lane
import com.drafteye.mlbb.feature.draft.engine.RankTier
import com.drafteye.mlbb.feature.draft.engine.Side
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
class DraftViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private fun buildVm(
        rank: RankLevel = RankLevel.MYTHIC,
        heroes: List<com.drafteye.mlbb.core.model.Hero> = listOf(
            sampleHero(1, "Franco", 55.0, roles = listOf("Tank")),
            sampleHero(2, "Estes", 52.0, roles = listOf("Support")),
            sampleHero(3, "Layla", 51.0, roles = listOf("Marksman")),
            sampleHero(4, "Lunox", 53.0, roles = listOf("Mage")),
            sampleHero(5, "Hayabusa", 54.0, roles = listOf("Assassin")),
        ),
    ): DraftViewModel {
        val heroesFlow = MutableStateFlow(heroes)
        val meta = mockk<MetaRepository>()
        every { meta.observeHeroes(any()) } returns heroesFlow
        every { meta.observeHeroesByRank(any(), any()) } returns heroesFlow
        coEvery { meta.syncHeroes(any()) } returns Result.Success(Unit)
        coEvery { meta.ensureSeeded() } returns Unit

        val counter = mockk<CounterRepository>()
        every { counter.observeAllCounterMaps() } returns flowOf(emptyMap())

        val prefs = mockk<AppPrefs>()
        every { prefs.rankLevel } returns flowOf(rank)

        val sessionManager = DraftSessionManager(meta, counter, prefs)
        return DraftViewModel(sessionManager)
    }

    @Test
    fun `setup state reflects rank from prefs`() = runTest(dispatcher) {
        val vm = buildVm(rank = RankLevel.LEGEND)
        val ready = vm.state.filterIsInstance<DraftUiState.Ready>().first { it.poolReady }
        assertEquals(RankTier.LEGEND, ready.state.rank)
        assertEquals(DraftPhase.SETUP, ready.state.phase)
    }

    @Test
    fun `startDraft transitions to BAN1 with rank frozen`() = runTest(dispatcher) {
        val vm = buildVm(rank = RankLevel.MYTHIC)
        vm.state.filterIsInstance<DraftUiState.Ready>().first { it.poolReady }
        vm.setLane(Lane.JUNGLE)
        vm.setSide(Side.BLUE)
        vm.startDraft()
        val active = vm.state.filterIsInstance<DraftUiState.Ready>().first { it.state.phase == DraftPhase.BAN1 }
        assertEquals(RankTier.MYTHIC, active.state.rank)
        assertEquals(Lane.JUNGLE, active.state.userLane)
        assertEquals(Side.BLUE, active.state.userSide)
    }

    @Test
    fun `pickHero applies and advances`() = runTest(dispatcher) {
        val vm = buildVm()
        vm.state.filterIsInstance<DraftUiState.Ready>().first { it.poolReady }
        vm.startDraft()
        vm.state.filterIsInstance<DraftUiState.Ready>().first { it.state.phase == DraftPhase.BAN1 }
        // Mythic ban1=3 each side. After 6 bans BAN1→BAN2.
        listOf("Franco", "Estes", "Layla", "Lunox", "Hayabusa").forEach { vm.pickHero(it) }
        // Need 6 bans total in BAN1; we have 5 unique heroes. Use cross-side dup for the 6th.
        vm.pickHero("Franco")  // red can ban Franco again (cross-side dup allowed)
        val s = vm.state.filterIsInstance<DraftUiState.Ready>().first { it.state.phase == DraftPhase.BAN2 }
        assertEquals(3, s.state.blueBans.size)
        assertEquals(3, s.state.redBans.size)
    }

    @Test
    fun `suggestions reflect phase - ban phase produces threat-only scoring`() = runTest(dispatcher) {
        val vm = buildVm()
        vm.state.filterIsInstance<DraftUiState.Ready>().first { it.poolReady }
        vm.setLane(Lane.JUNGLE)
        vm.startDraft()
        val s = vm.state.filterIsInstance<DraftUiState.Ready>().first { it.state.phase == DraftPhase.BAN1 }
        // In ban phase, all suggestions should have banThreatScore > 0 and counterScore = 0.
        assertTrue(s.suggestions.isNotEmpty())
        s.suggestions.forEach {
            assertTrue("expected counterScore=0 in ban phase", it.counterScore == 0.0)
        }
    }

    @Test
    fun `setSide and setLane are no-ops once draft started`() = runTest(dispatcher) {
        val vm = buildVm()
        vm.state.filterIsInstance<DraftUiState.Ready>().first { it.poolReady }
        vm.startDraft()
        vm.state.filterIsInstance<DraftUiState.Ready>().first { it.state.phase == DraftPhase.BAN1 }
        vm.setLane(Lane.GOLD)  // should be ignored
        // Lane should remain whatever was set during SETUP (default ANY).
        val active = vm.state.filterIsInstance<DraftUiState.Ready>().first()
        assertEquals(Lane.ANY, active.state.userLane)
    }

    @Test
    fun `resetDraft returns to SETUP and re-reads rank`() = runTest(dispatcher) {
        val rankFlow = MutableStateFlow(RankLevel.MYTHIC)
        val heroesFlow = MutableStateFlow(
            listOf(sampleHero(1, "F", 55.0), sampleHero(2, "E", 52.0)),
        )
        val meta = mockk<MetaRepository>()
        every { meta.observeHeroes(any()) } returns heroesFlow
        every { meta.observeHeroesByRank(any(), any()) } returns heroesFlow
        coEvery { meta.syncHeroes(any()) } returns Result.Success(Unit)
        coEvery { meta.ensureSeeded() } returns Unit
        val counter = mockk<CounterRepository>()
        every { counter.observeAllCounterMaps() } returns flowOf(emptyMap())
        val prefs = mockk<AppPrefs>()
        every { prefs.rankLevel } returns rankFlow

        val sessionManager = DraftSessionManager(meta, counter, prefs)
        val vm = DraftViewModel(sessionManager)
        vm.state.filterIsInstance<DraftUiState.Ready>().first { it.poolReady }
        vm.startDraft()
        vm.state.filterIsInstance<DraftUiState.Ready>().first { it.state.phase == DraftPhase.BAN1 }

        // Change rank in prefs while draft is active — should be ignored mid-draft.
        rankFlow.value = RankLevel.EPIC
        dispatcher.scheduler.advanceUntilIdle()
        val midDraft = vm.state.filterIsInstance<DraftUiState.Ready>().first()
        assertEquals(
            "rank must stay frozen mid-draft",
            RankTier.MYTHIC,
            midDraft.state.rank,
        )

        // Reset re-reads prefs.
        vm.resetDraft()
        val afterReset = vm.state.filterIsInstance<DraftUiState.Ready>()
            .first { it.state.phase == DraftPhase.SETUP && it.state.rank == RankTier.EPIC }
        assertEquals(DraftPhase.SETUP, afterReset.state.phase)
    }
}
