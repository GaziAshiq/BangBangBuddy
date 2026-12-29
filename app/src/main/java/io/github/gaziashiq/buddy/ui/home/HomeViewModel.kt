package io.github.gaziashiq.buddy.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gaziashiq.buddy.data.Ban
import io.github.gaziashiq.buddy.data.HeroRepository
import io.github.gaziashiq.buddy.data.HeroStanding
import io.github.gaziashiq.buddy.data.Lane
import io.github.gaziashiq.buddy.data.LanePool
import io.github.gaziashiq.buddy.data.LaneStrength
import io.github.gaziashiq.buddy.data.Lanes
import io.github.gaziashiq.buddy.data.MyHeroes
import io.github.gaziashiq.buddy.data.Preferences
import io.github.gaziashiq.buddy.data.Rank
import io.github.gaziashiq.buddy.data.RankMeta
import io.github.gaziashiq.buddy.data.Tier
import io.github.gaziashiq.buddy.ui.day
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException

enum class Sort(val label: String) {
    TIER("Strongest"),
    WIN("Win rate"),
    PICK("Pick rate"),
    BAN("Ban rate"),
    RISING("Rising"),
}

/** [mine] shows the starred heroes instead of a lane; [lane] is null for all lanes. */
data class HomeFilter(
    val rank: Rank,
    val lane: Lane?,
    val mine: Boolean = false,
    val sort: Sort = Sort.TIER,
    val query: String = "",
)

@Immutable
sealed interface HomeContent {
    data object Loading : HomeContent
    /** The best hero for the chosen lane, then everyone else grouped by strength. [lanes] is empty once a lane is chosen. */
    data class Tiers(
        val top: HeroStanding,
        val groups: List<Pair<Tier, List<HeroStanding>>>,
        val lanes: List<LaneStrength>,
    ) : HomeContent
    data class Ranked(val heroes: List<HeroStanding>) : HomeContent
    /** [bans] are for [banLane], which is null when nothing is starred. [lanes] compares the starred heroes' lanes. */
    data class Mine(
        val pools: List<LanePool>,
        val banLane: Lane?,
        val bans: List<Ban>,
        val lanes: List<LaneStrength>,
        val meta: RankMeta,
    ) : HomeContent
}

@Immutable
data class HomeState(
    val filter: HomeFilter,
    val content: HomeContent = HomeContent.Loading,
    val dataDay: String = "",
)

class HomeViewModel(private val repository: HeroRepository, private val preferences: Preferences) : ViewModel() {

    private val filter = MutableStateFlow(HomeFilter(preferences.rank, preferences.lane, preferences.showMine))
    private val _refreshing = MutableStateFlow(false)
    private val _updateFailed = MutableStateFlow(false)
    private var job: Job? = null

    val refreshing: StateFlow<Boolean> = _refreshing
    val updateFailed: StateFlow<Boolean> = _updateFailed

    val state: StateFlow<HomeState> = combine(
        repository.meta, filter, preferences.starred, preferences.laneOrder, preferences.banLane,
    ) { meta, filter, starred, order, banLane ->
        if (meta == null) HomeState(filter)
        else HomeState(filter, content(meta, filter, starred, order, banLane), day(meta.lastDay))
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState(filter.value))

    init {
        // The hero page may have been restored first; do not reload what is there.
        job = viewModelScope.launch {
            if (repository.meta.value?.rank != filter.value.rank) repository.load(filter.value.rank)
            update(force = false)
        }
    }

    /** Called whenever the screen comes to the front; does nothing while the data is fresh. */
    fun onShown() = refresh(force = false)

    fun onPullToRefresh() = refresh(force = true)

    fun onRank(rank: Rank) {
        if (rank == filter.value.rank) return
        preferences.rank = rank
        filter.update { it.copy(rank = rank) }
        job?.cancel()
        _updateFailed.value = false
        job = viewModelScope.launch {
            repository.load(rank)
            update(force = false)
        }
    }

    fun onLane(lane: Lane?) {
        preferences.lane = lane
        preferences.showMine = false
        filter.update { it.copy(lane = lane, mine = false) }
    }

    fun onMine() {
        preferences.showMine = true
        filter.update { it.copy(mine = true) }
    }

    fun onMoveLane(lane: Lane, before: Lane) = preferences.moveLane(lane, before)

    fun onBanLane(lane: Lane) = preferences.setBanLane(lane)

    fun onStar(heroId: Int) = preferences.toggleStar(heroId)

    fun onSort(sort: Sort) = filter.update { it.copy(sort = sort) }

    fun onQuery(query: String) = filter.update { it.copy(query = query) }

    private fun refresh(force: Boolean) {
        if (job?.isActive == true && !force) return
        job?.cancel()
        job = viewModelScope.launch { update(force) }
    }

    private suspend fun update(force: Boolean) {
        _refreshing.value = force
        try {
            repository.refresh(filter.value.rank, force)
            _updateFailed.value = false
            _refreshing.value = false
            repository.refreshLearning()
        } catch (_: IOException) {
            // Cancelling a download also ends in an IOException, and a newer job owns the state by then.
            currentCoroutineContext().ensureActive()
            // The saved data stays on screen; say so only if the main numbers are the old ones.
            _updateFailed.value = repository.meta.value == null || !repository.isFresh(filter.value.rank)
        } finally {
            if (currentCoroutineContext().isActive) _refreshing.value = false
        }
    }

    private fun content(
        meta: RankMeta,
        filter: HomeFilter,
        starred: Set<Int>,
        order: List<Lane>,
        chosenBanLane: Lane?,
    ): HomeContent {
        val query = filter.query.trim()
        if (query.isNotEmpty()) {
            return HomeContent.Ranked(meta.standings.filter { it.hero.name.contains(query, ignoreCase = true) })
        }
        if (filter.mine) {
            val pools = MyHeroes.pools(meta, starred, order)
            val played = pools.filter { it.heroes.isNotEmpty() }.map { it.lane }
            val banLane = chosenBanLane?.takeIf { it in played } ?: played.firstOrNull()
            return HomeContent.Mine(
                pools, banLane, banLane?.let { MyHeroes.bans(meta, starred, it) }.orEmpty(), Lanes.mine(meta, starred), meta,
            )
        }
        val inLane = meta.standings.filter { filter.lane == null || filter.lane in it.hero.lanes }
        return when (filter.sort) {
            Sort.TIER -> HomeContent.Tiers(
                top = inLane.first(),
                groups = inLane.drop(1).groupBy { it.tier }.toList().sortedBy { it.first },
                lanes = if (filter.lane == null) Lanes.strongest(meta) else emptyList(),
            )
            Sort.WIN -> HomeContent.Ranked(inLane.sortedByDescending { it.rates.win })
            Sort.PICK -> HomeContent.Ranked(inLane.sortedByDescending { it.rates.pick })
            Sort.BAN -> HomeContent.Ranked(inLane.sortedByDescending { it.rates.ban })
            Sort.RISING -> HomeContent.Ranked(inLane.sortedByDescending { it.momentum ?: Double.NEGATIVE_INFINITY })
        }
    }
}
