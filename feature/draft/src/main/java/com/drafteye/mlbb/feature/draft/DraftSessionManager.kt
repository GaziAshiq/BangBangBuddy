package com.drafteye.mlbb.feature.draft

import com.drafteye.mlbb.core.data.prefs.AppPrefs
import com.drafteye.mlbb.core.data.repo.CounterRepository
import com.drafteye.mlbb.core.data.repo.MetaRepository
import com.drafteye.mlbb.core.model.CounterRelation
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.feature.draft.engine.DraftEngine
import com.drafteye.mlbb.feature.draft.engine.DraftPhase
import com.drafteye.mlbb.feature.draft.engine.DraftState
import com.drafteye.mlbb.feature.draft.engine.Lane
import com.drafteye.mlbb.feature.draft.engine.RankTier
import com.drafteye.mlbb.feature.draft.engine.Side
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DraftSessionManager @Inject constructor(
    private val metaRepository: MetaRepository,
    counterRepository: CounterRepository,
    private val appPrefs: AppPrefs,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val engine = DraftEngine()

    private val _draftState = MutableStateFlow(
        DraftState.initial(rank = RankTier.MYTHIC, side = Side.BLUE, lane = Lane.ANY),
    )
    val draftState: StateFlow<DraftState> = _draftState

    init {
        scope.launch {
            metaRepository.ensureSeeded()
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val pool: StateFlow<List<Hero>?> = appPrefs.rankLevel
        .flatMapLatest { rank ->
            metaRepository.observeHeroesByRank(rank.name).flatMapLatest { list ->
                if (list.isNotEmpty()) flowOf(list)
                else metaRepository.observeHeroes()
            }
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private val counterMap: StateFlow<Map<Int, List<CounterRelation>>> = counterRepository
        .observeAllCounterMaps()
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    private val _isPerceptionScanning = MutableStateFlow(false)
    val isPerceptionScanning: StateFlow<Boolean> = _isPerceptionScanning

    fun setPerceptionScanning(active: Boolean) {
        _isPerceptionScanning.value = active
    }

    val uiState: StateFlow<DraftUiState> = combine(
        _draftState,
        pool,
        counterMap,
        _isPerceptionScanning,
    ) { ds, heroes, counters, scanning ->
        if (heroes == null) {
            DraftUiState.Ready(
                state = ds,
                suggestions = emptyList(),
                poolReady = false,
                heroByName = emptyMap(),
                isScanning = scanning,
            )
        } else {
            val available = heroes.filter { it.name !in ds.unavailable }
            val suggestions = when {
                ds.phase.isBan -> engine.suggestBans(ds, available, counters)
                ds.phase.isPick -> engine.suggestPicks(ds, available, counters)
                else -> emptyList()
            }
            DraftUiState.Ready(
                state = ds,
                suggestions = suggestions,
                poolReady = true,
                heroByName = heroes.associateBy { it.name },
                isScanning = scanning,
            )
        }
    }.stateIn(scope, SharingStarted.Eagerly, DraftUiState.Loading)

    init {
        scope.launch {
            val rank = RankTier.fromRankLevel(appPrefs.rankLevel.first())
            val current = _draftState.value
            if (current.phase == DraftPhase.SETUP) {
                _draftState.value = current.copy(rank = rank)
            }
        }
        scope.launch {
            metaRepository.syncHeroes(force = false)
        }
    }

    fun setSide(side: Side) {
        val cur = _draftState.value
        if (cur.phase != DraftPhase.SETUP) return
        _draftState.value = cur.copy(userSide = side)
    }

    fun setRank(rank: RankTier) {
        val cur = _draftState.value
        if (cur.phase != DraftPhase.SETUP) return
        _draftState.value = cur.copy(rank = rank)
        scope.launch {
            val level = when (rank) {
                RankTier.EPIC -> com.drafteye.mlbb.core.model.RankLevel.EPIC
                RankTier.LEGEND -> com.drafteye.mlbb.core.model.RankLevel.LEGEND
                RankTier.MYTHIC -> com.drafteye.mlbb.core.model.RankLevel.MYTHIC
                RankTier.MYTHICAL_HONOR -> com.drafteye.mlbb.core.model.RankLevel.MYTHICAL_HONOR
                RankTier.ALL -> com.drafteye.mlbb.core.model.RankLevel.ALL
            }
            appPrefs.setRankLevel(level)
        }
    }

    fun setLane(lane: Lane) {
        val cur = _draftState.value
        if (cur.phase != DraftPhase.SETUP) return
        _draftState.value = cur.copy(userLane = lane)
    }

    fun startDraft() {
        val cur = _draftState.value
        if (cur.phase != DraftPhase.SETUP) return
        _draftState.value = cur.copy(phase = DraftPhase.BAN1)
    }

    fun pickHero(heroName: String) {
        val cur = _draftState.value
        if (cur.phase == DraftPhase.SETUP || cur.phase == DraftPhase.COMPLETED) return
        val applied = runCatching { cur.applyChoice(heroName) }.getOrNull() ?: return
        _draftState.value = applied.advance()
    }

    fun clearLastSlot() {
        val cur = _draftState.value
        _draftState.value = cur.clearLastChoice()
    }

    fun resetDraft() {
        val cur = _draftState.value
        _draftState.value = DraftState.initial(
            rank = cur.rank,
            side = cur.userSide,
            lane = cur.userLane,
        )
        scope.launch {
            val rank = RankTier.fromRankLevel(appPrefs.rankLevel.first())
            val current = _draftState.value
            if (current.phase == DraftPhase.SETUP) {
                _draftState.value = current.copy(rank = rank)
            }
        }
    }
}
