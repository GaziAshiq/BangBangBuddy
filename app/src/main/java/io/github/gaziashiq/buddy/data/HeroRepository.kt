package io.github.gaziashiq.buddy.data

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.time.LocalDate

/** One hero's standing at a rank. */
@Immutable
data class HeroStanding(
    val hero: Hero,
    val rates: Rates,
    val pairs: HeroPairs,
    /** Longest first. New heroes have no long ones. */
    val history: List<WindowWin>,
    val score: Double,
    val tier: Tier,
) {
    /** Win rate over the last 7 days minus the last 30 days, in percentage points. */
    val momentum: Double? = history.firstOrNull { it.days == 30 }?.let { month -> rates.win - month.win }
}

/** Everything the app knows about one rank, strongest hero first. */
@Immutable
class RankMeta(val rank: Rank, val lastDay: LocalDate, val standings: List<HeroStanding>) {
    private val byId = standings.associateBy { it.hero.id }
    operator fun get(heroId: Int): HeroStanding? = byId[heroId]
}

@Immutable
data class HeroLearning(
    val guide: Guide,
    val combos: List<Combo>,
    /** Heroes on the same team. */
    val together: HeroPairs,
    val winByRank: List<Pair<Rank, Double>>,
    /** Every hero's text. */
    private val bangla: BanglaText,
) {
    /** Line by line, so a patch that changes one line leaves only that one in English. */
    fun say(official: String, language: Language): String =
        if (language == Language.ENGLISH) official
        else official.lines().joinToString("\n") { bangla[it.trim()] ?: it }
}

class HeroRepository(
    private val store: DatasetStore,
    private val source: StatsSource,
    /** Opens a file of this app's own text. */
    private val openText: (String) -> InputStream,
    private val clock: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val _meta = MutableStateFlow<RankMeta?>(null)
    val meta: StateFlow<RankMeta?> = _meta.asStateFlow()

    private val _patches = MutableStateFlow<List<Patch>>(emptyList())
    /** What the recent game patches changed, newest first. Empty until [readText]. */
    val patches: StateFlow<List<Patch>> = _patches.asStateFlow()

    private val refreshLock = Mutex()

    @Volatile private var guides: Map<Int, Guide>? = null
    @Volatile private var combos: Map<Int, List<Combo>>? = null
    @Volatile private var armory: Armory? = null
    @Volatile private var counters: Counters? = null
    @Volatile private var heroText: BanglaText? = null

    /** Shows what is already on the phone: nothing until this rank has been downloaded once. */
    suspend fun load(rank: Rank) {
        _meta.value = try {
            withContext(io) {
                coroutineScope {
                    val catalog = async { store.read(Dataset.catalog, OfficialParser::catalog) }
                    val stats = async { store.read(Dataset.stats(rank), OfficialParser::stats) }
                    val windows = async { store.read(Dataset.windows(rank), OfficialParser::winHistory) }
                    combine(rank, catalog.await(), stats.await(), windows.await())
                }
            }
        } catch (_: IOException) {
            null
        }
    }

    /**
     * Downloads anything older than [REFRESH_AFTER_MS], or [FORCE_AFTER_MS] when [force]d.
     * Each reply is checked before it replaces the saved copy, so a failure loses nothing.
     */
    @Throws(IOException::class)
    suspend fun refresh(rank: Rank, force: Boolean) = refreshLock.withLock {
        val forRank = listOf(Dataset.catalog, Dataset.stats(rank), Dataset.windows(rank), Dataset.synergy(rank))
        val age = if (force) FORCE_AFTER_MS else REFRESH_AFTER_MS
        if (download(forRank.filter { isOlderThan(it, age) })) load(rank)
    }

    /** Refreshes what only the hero page shows. Call after [refresh]; failures can be ignored. */
    @Throws(IOException::class)
    suspend fun refreshLearning() {
        // Skills change with patches, not daily, and these are the largest replies.
        // The lock is freed between the steps, so an open screen gets what it waits for sooner.
        refreshLock.withLock {
            if (download(texts.filter { isOlderThan(it, GUIDES_AFTER_MS) })) {
                guides = null
                combos = null
            }
        }
        refreshLock.withLock {
            if (download(Dataset.gear.filter { isOlderThan(it, GUIDES_AFTER_MS) })) armory = null
        }
        refreshLock.withLock {
            download(Rank.entries.map(Dataset::stats).filter { isOlderThan(it, OTHER_RANKS_AFTER_MS) })
        }
    }

    /** Downloads the ones that have never been saved, or waits while they are being downloaded. */
    @Throws(IOException::class)
    private suspend fun ensure(datasets: List<Dataset>) {
        fun missing() = datasets.filter { store.savedAt(it) == 0L }
        if (missing().isNotEmpty()) refreshLock.withLock { download(missing()) }
    }

    /** Null when the official guide does not have this hero yet. */
    @Throws(IOException::class)
    suspend fun learning(heroId: Int, rank: Rank): HeroLearning? = withContext(io) {
        ensure(texts)
        coroutineScope {
            val guide = async {
                (guides ?: store.read(Dataset.guides, OfficialParser::guides).also { guides = it })[heroId]
            }
            val combo = async {
                (combos ?: store.read(Dataset.combos, OfficialParser::combos).also { combos = it })[heroId]
            }
            val bangla = async { heroText ?: BanglaText.parse(text("bangla-heroes")).also { heroText = it } }
            val together = async { savedStats(Dataset.synergy(rank))?.get(heroId) }
            val byRank = Rank.entries.filter { it != Rank.ALL }.map { r ->
                async { savedStats(Dataset.stats(r))?.get(heroId)?.let { r to it.rates.win } }
            }
            HeroLearning(
                guide = guide.await() ?: return@coroutineScope null,
                combos = combo.await().orEmpty(),
                together = together.await()?.pairs ?: HeroPairs(emptyList(), emptyList()),
                winByRank = byRank.awaitAll().filterNotNull(),
                bangla = bangla.await(),
            )
        }
    }

    /** Null when it has not been downloaded yet. */
    private fun savedStats(dataset: Dataset): Map<Int, HeroStats>? = try {
        store.read(dataset, OfficialParser::stats)
    } catch (_: IOException) {
        null
    }

    /** Reads the patches, and forgets the other text so that a newer edition is used from now on. */
    suspend fun readText() {
        heroText = null
        armory = null
        counters = null
        _patches.value = withContext(io) { Patch.parse(text("patches")) }
    }

    suspend fun lessons(): List<Lesson> = withContext(io) { Lesson.parse(text("lessons")) }

    suspend fun stories(): Stories = withContext(io) { Stories.parse(text("stories")) }

    suspend fun counters(): Counters = counters ?: withContext(io) { Counters.parse(text("counters")).also { counters = it } }

    @Throws(IOException::class)
    suspend fun armory(): Armory = armory ?: withContext(io) {
        ensure(Dataset.gear)
        coroutineScope {
            val items = async { store.read(Dataset.items, GearParser::items) }
            val names = async { store.read(Dataset.itemNames, GearParser::itemNames) }
            val spells = async { store.read(Dataset.spells, GearParser::spells) }
            val talents = async { store.read(Dataset.talents, GearParser::talents) }
            val described = items.await()
            val ids = described.map { it.id }.toSet()
            Armory(
                described + names.await().filter { it.id !in ids }, spells.await(), talents.await(),
                GearParser.wordbook(text("bangla-items"), text("item-advice")),
            ).also { armory = it }
        }
    }

    /** Null when they have not been downloaded yet. */
    suspend fun builds(heroId: Int, rank: Rank): Map<Lane, List<Build>>? = withContext(io) {
        try {
            store.read(Dataset.builds(rank, heroId), GearParser::builds)[heroId].orEmpty()
        } catch (_: IOException) {
            null
        }
    }

    /** True when there is something new to read with [builds]. */
    @Throws(IOException::class)
    suspend fun refreshBuilds(heroId: Int, rank: Rank): Boolean = refreshLock.withLock {
        download(listOf(Dataset.builds(rank, heroId)).filter { isOlderThan(it, REFRESH_AFTER_MS) })
    }

    private fun text(name: String) = openText(name).use { it.readBytes().decodeToString() }

    fun isFresh(rank: Rank): Boolean = !isOlderThan(Dataset.stats(rank), REFRESH_AFTER_MS)

    /** One request at a time, stopping at the first failure: the service blocks busy clients. */
    private suspend fun download(datasets: List<Dataset>): Boolean {
        if (datasets.isEmpty()) return false
        withContext(io) {
            datasets.map { dataset -> dataset to source.fetch(dataset).also { check(dataset, it) } }
                .forEach { (dataset, text) -> store.write(dataset, text) }
        }
        return true
    }

    private fun isOlderThan(dataset: Dataset, age: Long) = clock() - store.savedAt(dataset) > age

    companion object {
        /** The official numbers change once a day. */
        const val REFRESH_AFTER_MS = 12 * 60 * 60 * 1000L
        const val OTHER_RANKS_AFTER_MS = 24 * 60 * 60 * 1000L
        const val FORCE_AFTER_MS = 10 * 60 * 1000L
        const val GUIDES_AFTER_MS = 3 * 24 * 60 * 60 * 1000L

        private val texts = listOf(Dataset.guides, Dataset.combos)

        /** Throws [BadDataException] when [text] is not a usable reply for [dataset]. */
        fun check(dataset: Dataset, text: String) {
            when (dataset.key.substringBefore('-')) {
                "catalog" -> OfficialParser.catalog(text)
                "guides" -> OfficialParser.guides(text)
                "combos" -> OfficialParser.combos(text)
                "windows" -> OfficialParser.winHistory(text)
                "items" -> GearParser.items(text)
                "itemnames" -> GearParser.itemNames(text)
                "spells" -> GearParser.spells(text)
                "talents" -> GearParser.talents(text)
                "builds" -> GearParser.builds(text)
                else -> OfficialParser.stats(text)
            }
        }

        fun combine(rank: Rank, catalog: List<Hero>, stats: Map<Int, HeroStats>, history: WinHistory): RankMeta {
            val standings = catalog.mapNotNull { hero ->
                val own = stats[hero.id] ?: return@mapNotNull null
                val score = MetaScore.score(own.rates, stats.size)
                HeroStanding(hero, own.rates, own.pairs, history.byHero[hero.id].orEmpty(), score, MetaScore.tier(score))
            }
            return RankMeta(rank, history.lastDay, standings.sortedByDescending { it.score })
        }
    }
}
