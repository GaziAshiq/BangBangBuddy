package io.github.gaziashiq.buddy.ui.detail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gaziashiq.buddy.data.Armory
import io.github.gaziashiq.buddy.data.Ban
import io.github.gaziashiq.buddy.data.Build
import io.github.gaziashiq.buddy.data.Counters
import io.github.gaziashiq.buddy.data.HeroLearning
import io.github.gaziashiq.buddy.data.HeroRepository
import io.github.gaziashiq.buddy.data.HeroStanding
import io.github.gaziashiq.buddy.data.Lane
import io.github.gaziashiq.buddy.data.MyHero
import io.github.gaziashiq.buddy.data.MyHeroes
import io.github.gaziashiq.buddy.data.Preferences
import io.github.gaziashiq.buddy.data.Rank
import io.github.gaziashiq.buddy.data.RankMeta
import io.github.gaziashiq.buddy.ui.day
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    /** Null until the items are read. */
    val gear: Gear?,
    val failed: Failed,
)

/** What could not be downloaded and was never on this phone. */
data class Failed(val texts: Boolean = false, val builds: Boolean = false)

/** [builds] is null until they are downloaded. [lane] is the one the player last looked at. */
@Immutable
class Gear(val armory: Armory, val counters: Counters, val builds: Map<Lane, List<Build>>?, val lane: Lane?)

class DetailViewModel(
    private val repository: HeroRepository,
    private val preferences: Preferences,
    private val heroId: Int,
) : ViewModel() {

    private val rank: Rank = preferences.rank

    private val learning = MutableStateFlow<HeroLearning?>(null)
    private val gear = MutableStateFlow<Gear?>(null)
    private val failed = MutableStateFlow(Failed())

    val state: StateFlow<DetailState?> = combine(
        repository.meta.filterNotNull(), learning, preferences.starred, gear, failed,
    ) { meta, learning, starred, gear, failed ->
        meta[heroId]?.let { own ->
            DetailState(
                own, meta, day(meta.lastDay),
                bans = MyHeroes.bans(meta, listOf(own)), plan = MyHeroes.plan(meta, starred, own), learning, gear, failed,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        onRetryTexts()
    }

    fun onRetryTexts() {
        failed.update { it.copy(texts = false) }
        viewModelScope.launch {
            // Null after Android restores this screen in a new process.
            if (repository.meta.value == null) repository.load(rank)
            try {
                learning.value = repository.learning(heroId, rank)
                showGear()
            } catch (_: IOException) {
                failed.update { it.copy(texts = true) }
            }
        }
    }

    private suspend fun showGear() {
        gear.value = Gear(repository.armory(), repository.counters(), repository.builds(heroId, rank.buildRank), preferences.lane)
    }

    /** Builds are only downloaded for heroes whose builds someone looks at. */
    fun onBuildShown() {
        failed.update { it.copy(builds = false) }
        viewModelScope.launch {
            try {
                if (repository.refreshBuilds(heroId, rank.buildRank)) showGear()
            } catch (_: IOException) {
                // Saved builds stay on screen.
                failed.update { it.copy(builds = true) }
            }
        }
    }
}
