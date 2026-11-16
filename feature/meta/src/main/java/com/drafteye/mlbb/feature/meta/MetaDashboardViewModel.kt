package com.drafteye.mlbb.feature.meta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drafteye.mlbb.core.data.prefs.AppPrefs
import com.drafteye.mlbb.core.data.repo.MetaRepository
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.RankLevel
import com.drafteye.mlbb.core.model.Result
import com.drafteye.mlbb.core.model.Tier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface MetaUiState {
    data object Loading : MetaUiState
    data class Loaded(
        val heroesByTier: Map<String, List<Hero>>,
        val roleFilter: String?,
        val rankLevel: RankLevel,
        val isRefreshing: Boolean,
    ) : MetaUiState
    data class Error(val message: String) : MetaUiState
}

@HiltViewModel
class MetaDashboardViewModel @Inject constructor(
    private val metaRepository: MetaRepository,
    private val appPrefs: AppPrefs,
) : ViewModel() {

    private val roleFilter = MutableStateFlow<String?>(null)
    private val isRefreshing = MutableStateFlow(false)
    private val lastError = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val heroes: StateFlow<List<Hero>?> = roleFilter
        .flatMapLatest { metaRepository.observeHeroes(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val state: StateFlow<MetaUiState> = combine(
        heroes,
        roleFilter,
        appPrefs.rankLevel,
        isRefreshing,
        lastError,
    ) { list, filter, rank, refreshing, err ->
        when {
            err != null && list.isNullOrEmpty() -> MetaUiState.Error(err)
            list.isNullOrEmpty() -> MetaUiState.Loading
            else -> MetaUiState.Loaded(
                heroesByTier = groupByTier(list),
                roleFilter = filter,
                rankLevel = rank,
                isRefreshing = refreshing,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MetaUiState.Loading)

    init {
        triggerSync(force = false)
    }

    fun onRoleFilterChange(role: String?) {
        roleFilter.value = role
    }

    fun onRankLevelChange(rank: RankLevel) {
        viewModelScope.launch {
            appPrefs.setRankLevel(rank)
            isRefreshing.value = true
            metaRepository.resyncOnSettingChange()
            isRefreshing.value = false
        }
    }

    fun onRefresh() = triggerSync(force = true)

    fun onRetry() = triggerSync(force = true)

    private fun triggerSync(force: Boolean) {
        viewModelScope.launch {
            isRefreshing.value = true
            when (val r = metaRepository.syncHeroes(force = force)) {
                is Result.Success -> lastError.value = null
                is Result.Failure -> lastError.value = r.throwable.message ?: r.throwable.javaClass.simpleName
            }
            isRefreshing.value = false
        }
    }

    /** S/A/B/C/D order; empty tiers elided. */
    private fun groupByTier(heroes: List<Hero>): Map<String, List<Hero>> =
        Tier.entries
            .mapNotNull { tier ->
                val group = heroes.filter { it.tier == tier }
                if (group.isEmpty()) null else tier.name to group.sortedByDescending { it.winRate }
            }
            .toMap()
}
