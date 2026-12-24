package com.drafteye.mlbb.ui.detail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drafteye.mlbb.data.Ban
import com.drafteye.mlbb.data.HeroLearning
import com.drafteye.mlbb.data.HeroRepository
import com.drafteye.mlbb.data.HeroStanding
import com.drafteye.mlbb.data.MyHero
import com.drafteye.mlbb.data.MyHeroes
import com.drafteye.mlbb.data.Preferences
import com.drafteye.mlbb.data.Rank
import com.drafteye.mlbb.data.RankMeta
import com.drafteye.mlbb.ui.day
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
class DetailState(
    val standing: HeroStanding,
    val meta: RankMeta,
    val dataDay: String,
    val bans: List<Ban>,
    /** Who to pick instead, from the starred heroes. */
    val plan: MyHero,
    /** Null for the moment it takes to read the guide. */
    val learning: HeroLearning?,
)

class DetailViewModel(repository: HeroRepository, preferences: Preferences, heroId: Int) : ViewModel() {

    private val rank: Rank = preferences.rank

    private val learning = MutableStateFlow<HeroLearning?>(null)

    val state: StateFlow<DetailState?> = combine(
        repository.meta.filterNotNull(), learning, preferences.starred,
    ) { meta, learning, starred ->
        meta[heroId]?.let { own ->
            DetailState(
                own, meta, day(meta.lastDay),
                bans = MyHeroes.bans(meta, listOf(own)), plan = MyHeroes.plan(meta, starred, own), learning,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            // Null after Android restores this screen in a new process.
            if (repository.meta.value == null) repository.load(rank)
            learning.value = repository.learning(heroId, rank)
        }
    }
}
