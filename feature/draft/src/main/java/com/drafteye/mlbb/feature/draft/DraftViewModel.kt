package com.drafteye.mlbb.feature.draft

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.drafteye.mlbb.feature.draft.engine.Suggestion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DraftUiState {
    data object Loading : DraftUiState
    data class Ready(
        val state: DraftState,
        val suggestions: List<Suggestion>,
        val poolReady: Boolean,
        val heroByName: Map<String, Hero>,
    ) : DraftUiState
}

@HiltViewModel
class DraftViewModel @Inject constructor(
    private val metaRepository: MetaRepository,
    counterRepository: CounterRepository,
    private val appPrefs: AppPrefs,
) : ViewModel() {

    private val engine = DraftEngine()

    /**
     * Tracks the live rank from prefs while in SETUP. Once the user starts a
     * draft, the rank is frozen on [DraftState.rank] and prefs changes are
     * ignored — only [resetDraft] re-reads prefs.
     */
    private val draftState = MutableStateFlow<DraftState>(
        DraftState.initial(rank = RankTier.MYTHIC, side = Side.BLUE, lane = Lane.ANY),
    )

    private val pool: StateFlow<List<Hero>?> = metaRepository
        .observeHeroes(roleFilter = null)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val counterMap: StateFlow<Map<Int, List<CounterRelation>>> = counterRepository
        .observeAllCounterMaps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val state: StateFlow<DraftUiState> = combine(
        draftState,
        pool,
        counterMap,
        appPrefs.rankLevel,
    ) { ds, heroes, counters, prefRank ->
        val live = if (ds.phase == DraftPhase.SETUP) {
            ds.copy(rank = RankTier.fromRankLevel(prefRank))
        } else ds
        if (heroes == null) {
            DraftUiState.Ready(
                state = live,
                suggestions = emptyList(),
                poolReady = false,
                heroByName = emptyMap(),
            )
        } else {
            val available = heroes.filter { it.name !in live.unavailable }
            val suggestions = when {
                live.phase.isBan -> engine.suggestBans(live, available, counters)
                live.phase.isPick -> engine.suggestPicks(live, available, counters)
                else -> emptyList()
            }
            DraftUiState.Ready(
                state = live,
                suggestions = suggestions,
                poolReady = true,
                heroByName = heroes.associateBy { it.name },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DraftUiState.Loading)

    init {
        // Best-effort sync — failures fall back to whatever's cached.
        viewModelScope.launch { metaRepository.syncHeroes(force = false) }
    }

    fun setSide(side: Side) {
        val cur = draftState.value
        if (cur.phase != DraftPhase.SETUP) return
        draftState.value = cur.copy(userSide = side)
    }

    fun setLane(lane: Lane) {
        val cur = draftState.value
        if (cur.phase != DraftPhase.SETUP) return
        draftState.value = cur.copy(userLane = lane)
    }

    /** Snapshot the current pref rank and enter BAN1. */
    fun startDraft() {
        viewModelScope.launch {
            val rank = RankTier.fromRankLevel(appPrefs.rankLevel.first())
            val cur = draftState.value
            draftState.value = cur.copy(rank = rank, phase = DraftPhase.BAN1)
        }
    }

    fun pickHero(heroName: String) {
        val cur = draftState.value
        if (cur.phase == DraftPhase.SETUP || cur.phase == DraftPhase.COMPLETED) return
        val applied = runCatching { cur.applyChoice(heroName) }.getOrNull() ?: return
        draftState.value = applied.advance()
    }

    fun clearLastSlot() {
        val cur = draftState.value
        draftState.value = cur.clearLastChoice()
    }

    fun resetDraft() {
        viewModelScope.launch {
            val rank = RankTier.fromRankLevel(appPrefs.rankLevel.first())
            draftState.value = DraftState.initial(
                rank = rank,
                side = draftState.value.userSide,
                lane = draftState.value.userLane,
            )
        }
    }
}
