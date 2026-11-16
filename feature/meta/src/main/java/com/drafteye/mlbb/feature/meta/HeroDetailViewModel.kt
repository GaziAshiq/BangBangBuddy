package com.drafteye.mlbb.feature.meta

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.drafteye.mlbb.core.data.guidelines.HeroGuidelineDirectory
import com.drafteye.mlbb.core.data.repo.CounterRepository
import com.drafteye.mlbb.core.data.repo.MetaRepository
import com.drafteye.mlbb.core.model.CounterBundle
import com.drafteye.mlbb.core.model.CounterRelation
import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.core.model.HeroGuideline
import com.drafteye.mlbb.core.model.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface HeroDetailUiState {
    data object Loading : HeroDetailUiState
    data class Loaded(
        val hero: Hero,
        val guideline: HeroGuideline,
        val bestCounters: List<CounterRelation>,
        val strongAgainst: List<CounterRelation>,
        val heroByName: Map<String, Hero> = emptyMap(),
    ) : HeroDetailUiState
    data class Error(val message: String) : HeroDetailUiState
}

@HiltViewModel
class HeroDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val metaRepository: MetaRepository,
    private val counterRepository: CounterRepository,
    private val guidelineDirectory: HeroGuidelineDirectory,
) : ViewModel() {

    val heroName: String = savedStateHandle.toRoute<MetaRoutes.Detail>().heroName

    private val error = MutableStateFlow<String?>(null)

    private val allHeroesFlow = metaRepository.observeHeroes(roleFilter = null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val heroFlow = allHeroesFlow
        .map { list -> list.firstOrNull { it.name == heroName } }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val guidelineFlow = heroFlow
        .map { hero -> hero?.let { guidelineDirectory.getGuideline(it) } }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val counters: kotlinx.coroutines.flow.Flow<CounterBundle> = heroFlow
        .flatMapLatest { hero ->
            if (hero == null) flowOf(CounterBundle(emptyList(), emptyList()))
            else counterRepository.observeCounters(hero.heroId)
        }

    val state: StateFlow<HeroDetailUiState> = combine(
        heroFlow,
        guidelineFlow,
        counters,
        allHeroesFlow,
        error,
    ) { hero, guideline, bundle, allHeroes, err ->
        when {
            err != null && hero == null -> HeroDetailUiState.Error(err)
            hero == null || guideline == null -> HeroDetailUiState.Loading
            else -> HeroDetailUiState.Loaded(
                hero = hero,
                guideline = guideline,
                bestCounters = bundle.bestCounters,
                strongAgainst = bundle.strongAgainst,
                heroByName = allHeroes.associateBy { it.name },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HeroDetailUiState.Loading)

    init {
        viewModelScope.launch {
            var hero = heroFlow.first()

            if (hero == null) {
                when (val r = metaRepository.fetchHeroByNameIfMissing(heroName)) {
                    is Result.Success -> {}
                    is Result.Failure -> {
                        error.value = r.throwable.message ?: r.throwable.javaClass.simpleName
                        return@launch
                    }
                }
                hero = heroFlow.first { it != null }
            }

            val bundle = counterRepository.observeCounters(hero!!.heroId).first()
            val hasRealScores = bundle.bestCounters.any { it.score > 0.0 }
            if (!hasRealScores) {
                when (val r = counterRepository.fetchCounters(hero.heroId)) {
                    is Result.Success -> error.value = null
                    is Result.Failure -> error.value = r.throwable.message ?: r.throwable.javaClass.simpleName
                }
            }
        }
    }
}
