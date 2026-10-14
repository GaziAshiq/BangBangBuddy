package com.drafteye.mlbb.feature.draft

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drafteye.mlbb.core.data.repo.CounterRepository
import com.drafteye.mlbb.core.data.repo.MetaRepository
import com.drafteye.mlbb.core.model.Hero
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class MatchupUiState(
    val allyHero: Hero? = null,
    val enemyHero: Hero? = null,
    val allHeroes: List<Hero> = emptyList(),
    val isCounter: Boolean = false,
    val matchupAdvantagePct: Double = 62.5,
    val allyAdvantageRatio: Float = 0.65f,
    val isLoading: Boolean = true,
)

@HiltViewModel
class MatchupViewModel @Inject constructor(
    private val metaRepository: MetaRepository,
    private val counterRepository: CounterRepository,
) : ViewModel() {

    private val allyNameFlow = MutableStateFlow("Dyrroth")
    private val enemyNameFlow = MutableStateFlow("Esmeralda")

    val state: StateFlow<MatchupUiState> = combine(
        metaRepository.observeHeroes(),
        counterRepository.observeAllCounterMaps(),
        allyNameFlow,
        enemyNameFlow,
    ) { heroes, counterMap, allyName, enemyName ->
        if (heroes.isEmpty()) {
            return@combine MatchupUiState(isLoading = true)
        }

        val ally = heroes.firstOrNull { it.name.equals(allyName, ignoreCase = true) }
            ?: heroes.firstOrNull { it.name == "Dyrroth" }
            ?: heroes.first()
        val enemy = heroes.firstOrNull { it.name.equals(enemyName, ignoreCase = true) }
            ?: heroes.firstOrNull { it.name == "Esmeralda" }
            ?: heroes.getOrNull(1)
            ?: heroes.first()

        val allyId = ally.heroId
        val enemyId = enemy.heroId

        // Check if ally counters enemy in Moonton empirical counter records
        val enemyCounters = counterMap[enemyId].orEmpty()
        val directCounter = enemyCounters.firstOrNull { it.heroName.equals(ally.name, ignoreCase = true) }

        val (isCounter, advantagePct) = if (directCounter != null) {
            true to directCounter.score
        } else {
            // Stat-based baseline advantage
            val baseWr = ally.winRate
            val enemyWr = enemy.winRate
            val delta = baseWr - enemyWr
            val estAdvantage = (50.0 + delta * 2.0).coerceIn(30.0, 75.0)
            (estAdvantage >= 52.0) to estAdvantage
        }

        val ratio = (advantagePct / 100.0).toFloat().coerceIn(0.25f, 0.85f)

        MatchupUiState(
            allyHero = ally,
            enemyHero = enemy,
            allHeroes = heroes,
            isCounter = isCounter,
            matchupAdvantagePct = advantagePct,
            allyAdvantageRatio = ratio,
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MatchupUiState())

    fun setMatchup(ally: String, enemy: String) {
        if (ally.isNotBlank()) allyNameFlow.value = ally
        if (enemy.isNotBlank()) enemyNameFlow.value = enemy
    }

    fun selectAlly(name: String) {
        allyNameFlow.value = name
    }

    fun selectEnemy(name: String) {
        enemyNameFlow.value = name
    }
}
