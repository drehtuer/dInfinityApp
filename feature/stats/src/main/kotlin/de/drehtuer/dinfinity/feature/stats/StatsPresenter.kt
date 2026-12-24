package de.drehtuer.dinfinity.feature.stats

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import de.drehtuer.dinfinity.core.model.Face
import de.drehtuer.dinfinity.core.notation.DiceCatalog
import de.drehtuer.dinfinity.core.stats.DieSummary
import de.drehtuer.dinfinity.core.stats.Extremes
import de.drehtuer.dinfinity.core.stats.FaceBar
import de.drehtuer.dinfinity.core.stats.FaceHistogram
import de.drehtuer.dinfinity.core.stats.FaceLabels
import de.drehtuer.dinfinity.core.stats.FaceTally
import de.drehtuer.dinfinity.core.stats.PooledDie
import de.drehtuer.dinfinity.data.DieStatisticsRepository
import de.drehtuer.dinfinity.data.Session
import de.drehtuer.dinfinity.data.SessionRepository
import de.drehtuer.dinfinity.data.StatisticsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * What every die has done (`design/dInfinity.dc.html`, option 1w;
 * `openspec/specs/statistics/design.adoc`).
 *
 * The list is every die ever thrown, most recently used first, and choosing
 * one opens its histogram. That order is deliberate: a player comes here about
 * a die they have just been rolling.
 *
 * A die's **values** come from the installed set, because a die labelled
 * `1,2,3,1,2,3` is a d3 and a histogram drawn against a sixth would show it as
 * twice as lucky as it is on every value. When the set has been uninstalled
 * since, the values are taken from what has actually come up and the screen
 * says the line is a guess — the alternative is either hiding the die's own
 * record or drawing it against a line that is wrong without saying so.
 *
 * @param catalog the installed sets, for the faces and the names.
 * @param sessions the sessions there are, for the chooser. Null draws no
 *   chooser and leaves every number as every roll — and it has no default,
 *   because a screen that quietly lost its sessions should be a compile error
 *   rather than a chooser that stopped appearing (`Presenters`).
 */
class StatsPresenter(
    private val statistics: DieStatisticsRepository,
    private val writer: StatisticsRepository,
    private val catalog: DiceCatalog,
    private val scope: CoroutineScope,
    private val sessions: SessionRepository?,
) {
    /** What the screen draws. */
    var state: StatsState by mutableStateOf(StatsState())
        private set

    private var watching: Job? = null
    private var cutToSession: Job? = null

    init {
        // The whole record, always, whatever the screen is showing. It is what the
        // export writes and what says whether a player has ever rolled anything —
        // neither of which a session filter should be able to answer for.
        scope.launch {
            statistics.dice.collect { summaries ->
                val rows = summaries.map { rowOf(it, catalog) }
                state = state.copy(allTime = rows, loaded = true, all = if (state.cutToSession) state.all else rows)
                // The open die's own numbers change when a roll lands too.
                state.selected?.let { open -> select(open.setId, open.dieId) }
            }
        }
        sessions?.let { repository ->
            scope.launch { repository.sessions.collect { all -> state = state.copy(sessionChoices = all) } }
        }
    }

    /**
     * Cut the statistics to one session, or to none (`openspec/specs/statistics/design.adoc`, per
     * session).
     *
     * A second subscription rather than a filter over the first, because the two
     * are different queries: all-time comes off `die_summary`, and a session is
     * added up from the face counts, which is the only place the session is
     * recorded.
     *
     * The open die closes, because the histogram on screen is the wrong die's
     * worth of throws the moment the filter moves — and a chart that changed
     * under the finger without being asked to is worse than one that went away.
     */
    fun inSession(sessionId: String?) {
        if (sessionId == state.sessionFilter) return
        watching?.cancel()
        watching = null
        cutToSession?.cancel()
        cutToSession = null
        state =
            state.copy(
                sessionFilter = sessionId,
                selected = null,
                all = if (sessionId == null) state.allTime else emptyList(),
            )
        sessionId?.let { id ->
            cutToSession =
                scope.launch {
                    statistics.diceIn(id).collect { summaries ->
                        state = state.copy(all = summaries.map { rowOf(it, catalog) })
                        state.selected?.let { open -> select(open.setId, open.dieId) }
                    }
                }
        }
    }

    /**
     * A die was chosen from the list.
     *
     * A rolled-up row has no set of its own, so what it watches is every die of
     * that many sides rather than one of them (design option `5c`).
     */
    fun select(setId: String, dieId: String) {
        val row = state.dice.firstOrNull { it.setId == setId && it.dieId == dieId } ?: return
        watching?.cancel()
        val tallies = tallies(row, setId, dieId)
        watching =
            scope.launch {
                tallies.collect { counted ->
                    state = state.copy(selected = detailOf(row, counted))
                }
            }
    }

    /**
     * Show one set's dice, or every set's (design option `5b`).
     *
     * Choosing a set leaves the roll-up, because the two answer different
     * questions and a screen showing both would be showing neither.
     */
    fun filterBy(setId: String?) {
        state = state.copy(setFilter = setId, acrossSets = false, selected = null)
    }

    /**
     * Put the list in a different order.
     *
     * The open die is left open: the order is about the list behind it, and
     * closing a histogram because somebody re-sorted the list they were not
     * looking at would be the screen deciding what they meant.
     */
    fun orderBy(order: DieOrder) {
        state = state.copy(order = order)
    }

    /** Roll every set's dice of each kind together, or stop (design option `5c`). */
    fun rollUp(across: Boolean) {
        state = state.copy(acrossSets = across, setFilter = null, selected = null)
    }

    /**
     * What every die has done, as a file (`openspec/specs/statistics/design.adoc`, "Export and
     * reset").
     *
     * The faces are read once, here, rather than watched: the screen only ever
     * loads the open die's histogram, and a file is about all of them.
     *
     * @param to what to do with the file. The screen hands it up to the
     *   application, which is where a share sheet lives.
     */
    fun export(format: ExportFormat, to: (ExportFile) -> Unit) {
        val dice = state.recorded
        scope.launch {
            to(
                DiceExport.of(
                    dice = dice.map(DieRow::summary),
                    faces = statistics.allFaces(),
                    format = format,
                    called = state.setFilter ?: "dice",
                ),
            )
        }
    }

    /** Back to the list. */
    fun close() {
        watching?.cancel()
        watching = null
        state = state.copy(selected = null, confirming = null)
    }

    /** A reset was asked for, and has not been confirmed yet. */
    fun confirm(reset: Reset?) {
        state = state.copy(confirming = reset)
    }

    /**
     * Does what was confirmed.
     *
     * Nothing is reset without passing through here, and nothing reaches here
     * without a confirmation: forgetting a campaign's worth of natural 20s by
     * mis-tapping is not a thing that should be possible
     * (`openspec/specs/statistics/design.adoc`, "Export and reset").
     */
    fun reset() {
        val what = state.confirming ?: return
        state = state.copy(confirming = null)
        scope.launch {
            when (what) {
                is Reset.OneDie -> writer.resetDie(what.setId, what.dieId)
                Reset.Everything -> writer.resetEverything()
            }
            close()
        }
    }

    /**
     * The counts the open die's histogram is drawn from.
     *
     * Four queries rather than two, because the roll-up and the session filter
     * are independent: "all my d20s, this campaign" is a real question and the
     * only one of the four that needs both.
     */
    private fun tallies(row: DieRow, setId: String, dieId: String): Flow<List<FaceTally>> {
        // Read into a local so the arms can smart-cast it. Asking `state` twice
        // would need a `requireNotNull` in each arm, and a null check that cannot
        // fail is a branch no test can ever take.
        val session = state.sessionFilter
        return when {
            row.acrossSets && session != null -> statistics.facesForSidesIn(row.summary.sides, session)
            row.acrossSets -> statistics.facesForSides(row.summary.sides)
            session != null -> statistics.facesIn(setId, dieId, session)
            else -> statistics.faces(setId, dieId)
        }
    }
}

/**
 * One die's record as a row of the list, named from the installed set.
 *
 * Out here rather than in the presenter because it is a mapping and not a
 * decision: nothing about it depends on what the screen is showing.
 */
private fun rowOf(summary: DieSummary, catalog: DiceCatalog): DieRow {
    val die = catalog.set(summary.setId)?.dice?.firstOrNull { it.id == summary.dieId }
    return DieRow(
        summary = summary,
        name = die?.id ?: summary.dieId,
        // A set that has been uninstalled since still has a record, and the
        // record is the player's.
        values = die?.faces?.map(Face::value).orEmpty(),
        // Read from the set as it is now, never stored with the counts: a set that
        // is gone reads as its values (decision 73).
        labels = die?.let { FaceLabels.of(it.faces) } ?: FaceLabels.None,
        installed = die != null,
    )
}

/** One die opened: its bars, and the fair line they are drawn against. */
private fun detailOf(row: DieRow, tallies: List<FaceTally>): DieDetail {
    // When nobody can say what the die's faces were, the values it has
    // actually shown are the best available guess — and the screen says so.
    if (row.acrossSets) {
        val bars = FaceHistogram.ofPool(row.pool, tallies)
        return DieDetail(row = row, bars = bars, extremes = FaceHistogram.extremes(bars.map(FaceBar::value), tallies))
    }
    val values = row.values.ifEmpty { tallies.map(FaceTally::faceValue) }
    return DieDetail(
        row = row,
        bars = FaceHistogram.of(values, tallies),
        extremes = FaceHistogram.extremes(values, tallies),
    )
}

/** One die in the list. */
data class DieRow(
    val summary: DieSummary,
    val name: String,
    val values: List<Int> = emptyList(),
    /**
     * How the die prints its values, for the bars and the natural highs and lows
     * (decision 73). [FaceLabels.None] when nobody can say any more, which
     * prints the values themselves.
     */
    val labels: FaceLabels = FaceLabels.None,
    /** False when the set it came from is not installed any more. */
    val installed: Boolean = true,
    /**
     * The dice this row stands for, when it is a roll-up across sets.
     *
     * Empty for an ordinary row, which stands for one die. Non-empty is what
     * makes a row a pool, and what the pooled fair line is weighted by
     * (design option `5c`).
     */
    val pool: List<PooledDie> = emptyList(),
) {
    val setId: String get() = summary.setId
    val dieId: String get() = summary.dieId

    /** True when this row is every die of its kind rather than one of them. */
    val acrossSets: Boolean get() = pool.isNotEmpty()
}

/** One die, opened. */
data class DieDetail(val row: DieRow, val bars: List<FaceBar> = emptyList(), val extremes: Extremes = Extremes()) {
    val setId: String get() = row.setId
    val dieId: String get() = row.dieId

    /** How [value] is printed on this die: its own label, or the number (decision 73). */
    fun labelOf(value: Int): String = row.labels.of(value)

    /**
     * True when the fair line is a guess rather than a fact.
     *
     * For one die: its set is gone, so the only thing that can be said about its
     * faces is what has come up. For a roll-up: at least one of the dice in it
     * is from a set that is gone, so its throws are counted in the bars while
     * its faces are missing from the line.
     *
     * Either way a player should be told before they read anything into the
     * shape.
     */
    val fairLineIsAGuess: Boolean get() = !row.installed
}

/**
 * The order the all-dice list is in (`openspec/specs/statistics/design.adoc`, "Screens").
 *
 * Recency is the default and stays it: a player comes to this screen about a
 * die they have just been rolling. The other two are the questions the screen
 * exists to answer and cannot be asked of a list in recency order — *which of
 * these records is worth trusting* is [Throws], because a die thrown eleven
 * times has a shape that means nothing, and *is this one lucky* is [Average].
 *
 * There is no ascending and descending. Each of these has an interesting end
 * and it is the top: the die you just rolled, the die you have thrown most,
 * the die running highest. A direction toggle would double the control for the
 * half nobody opens the screen to see — and the other end is the bottom of the
 * same list.
 */
enum class DieOrder {
    /** Most recently thrown first. The default, and what the screen opens in. */
    Recent,

    /** Most thrown first: the records with enough behind them to mean something. */
    Throws,

    /** Highest average first. */
    Average,
}

/** What a reset would forget. */
sealed interface Reset {
    data class OneDie(val setId: String, val dieId: String, val name: String) : Reset

    data object Everything : Reset
}

/**
 * What the statistics screen is showing.
 *
 * @param loaded false until the database has answered, so an empty list is not
 *   drawn as "you have never rolled anything".
 */
data class StatsState(
    val all: List<DieRow> = emptyList(),
    /**
     * Every die ever thrown, whatever the screen is cut to.
     *
     * The record the export writes and the one that says whether anything has
     * ever been rolled. A session with nothing in it is a filter that found
     * nothing, not an empty history — telling somebody who has rolled hundreds
     * of times that they never have, because they picked a quiet campaign, is
     * the mistake this exists to make impossible (`openspec/specs/statistics/design.adoc`).
     */
    val allTime: List<DieRow> = emptyList(),
    val selected: DieDetail? = null,
    val confirming: Reset? = null,
    val loaded: Boolean = false,
    val setFilter: String? = null,
    val acrossSets: Boolean = false,
    val order: DieOrder = DieOrder.Recent,
    /** The session everything on screen is cut to, or null for every roll ever. */
    val sessionFilter: String? = null,
    val sessionChoices: List<Session> = emptyList(),
) {
    /**
     * True when a session is worth choosing between.
     *
     * The chooser is not drawn until there is more than one thing to choose
     * between — the same rule the history follows, and for the same reason: a
     * control with one option is a control that does nothing.
     */
    val sessionsChoosable: Boolean get() = sessionChoices.size > 1

    /** Every set that has a record, in the order the list shows them (design `5b`). */
    val sets: List<String> get() = all.map(DieRow::setId).distinct().sorted()

    /**
     * The rows the list draws: filtered by set, and rolled up across sets when
     * that is what was asked for (design options `5b` and `5c`).
     *
     * Rolling up and filtering by set are deliberately exclusive. "All my d20s,
     * but only the brass ones" is a sentence, but it is the same thing as
     * looking at the brass d20 — and offering it would put two controls on
     * screen that cancel each other out.
     */
    val dice: List<DieRow>
        get() = inOrder(if (acrossSets) pooled() else all.filter { setFilter == null || it.setId == setFilter })

    /**
     * [rows] in the chosen order.
     *
     * [DieOrder.Recent] does nothing, because the query already answers in that
     * order and re-sorting it here would be a second opinion about the same
     * question. The other two sort a list that is already small — one row per
     * die ever thrown — so they are done in Kotlin rather than in SQL, where
     * they would need a second query per order and the roll-up has no table to
     * order at all.
     *
     * A die nobody has thrown has no average, and sorts last rather than as
     * zero: it has not come out low, it has not come out.
     */
    private fun inOrder(rows: List<DieRow>): List<DieRow> = when (order) {
        DieOrder.Recent -> rows
        DieOrder.Throws -> rows.sortedByDescending { it.summary.throws }
        // `nullsFirst` and not `nullsLast`: the comparator is reversed whole, so
        // the nulls land at the end only if they start at the front.
        DieOrder.Average -> rows.sortedWith(compareByDescending(nullsFirst()) { it.summary.mean })
    }

    /**
     * The dice a file would carry: the real ones, and never the roll-up.
     *
     * A pooled row stands for every d20 in every set at once and so belongs to
     * no set — which is right on a screen and wrong in a file, where the set is
     * what makes a record checkable. The per-die rows are also the ones a
     * roll-up can be recomputed from; the reverse is not true, so the file keeps
     * the half that can give back the other (`openspec/specs/statistics/design.adoc`).
     *
     * A set filter *is* honoured, because that one hides dice rather than
     * merging them.
     */
    val recorded: List<DieRow> get() = allTime.filter { setFilter == null || it.setId == setFilter }

    /** True when nothing has ever been rolled, rather than nothing has arrived. */
    val empty: Boolean get() = loaded && allTime.isEmpty()

    /** True when a filter is hiding everything there is, which is not the same as having nothing. */
    val filteredToNothing: Boolean get() = loaded && allTime.isNotEmpty() && dice.isEmpty()

    /** True while the screen is showing one session rather than every roll. */
    val cutToSession: Boolean get() = sessionFilter != null

    /**
     * One row per die *type*, summed across every set that has one.
     *
     * Throws, totals and squares add up, so the mean and the variance of the
     * pool are the mean and the variance of everything thrown. **Streaks do
     * not.** A streak is a run within one die's own sequence, and two dice's
     * runs do not join end to end, so a rolled-up row claims none.
     */
    private fun pooled(): List<DieRow> = all
        .groupBy { it.summary.sides }
        .map { (sides, rows) -> rolledUp(sides, rows) }
        .sortedBy { it.summary.sides }
}

/** One die type, summed across the sets that define it (design option `5c`). */
private fun rolledUp(sides: Int, rows: List<DieRow>): DieRow = DieRow(
    summary =
    DieSummary(
        setId = "",
        dieId = "d$sides",
        sides = sides,
        throws = rows.sumOf { it.summary.throws },
        sum = rows.sumOf { it.summary.sum },
        sumOfSquares = rows.sumOf { it.summary.sumOfSquares },
        lastRolledAtEpochMs = rows.maxOf { it.summary.lastRolledAtEpochMs },
    ),
    name = "d$sides",
    // The fair line for a pool is weighted by how often each die was thrown,
    // so the values cannot be flattened into one list here (`FaceHistogram`).
    values = emptyList(),
    // Every contributor, not any: a pool with one die whose set has gone is a
    // pool whose fair line is built from the rest while the bars count all of
    // them. That is exactly what `fairLineIsAGuess` exists to say.
    installed = rows.all(DieRow::installed),
    // A label the sets agree on survives the roll-up; one they print
    // differently reads as its number (decision 73).
    labels = rows.fold(FaceLabels.None) { pooled, row -> pooled + row.labels },
    pool = rows.map { PooledDie(values = it.values, throws = it.summary.throws) },
)
