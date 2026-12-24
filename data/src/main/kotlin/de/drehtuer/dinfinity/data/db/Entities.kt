package de.drehtuer.dinfinity.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One completed roll (`openspec/specs/statistics/design.adoc`, "Storage").
 *
 * A roll that was cancelled — the app closed mid-tumble — never gets a row:
 * these are throws that finished and were read.
 *
 * @param seed and [inputBlob] are kept so a roll can be reproduced exactly
 *   when a bug report needs it, and are **internal**. No screen shows them and
 *   the export leaves them out. Reproducing a stored roll is a developer
 *   action, not a feature: a past roll is a record, not something to re-run
 *   (`docs/architecture.adoc`, decision 13).
 * @param breakdownJson the per-die breakdown, stored as written rather than
 *   normalised into rows. It is only ever read back whole, to draw one line of
 *   history, and a roll's breakdown means what it meant *then* — normalising
 *   it would make a set uninstalled last week quietly rewrite last week's
 *   rolls.
 */
@Entity(
    tableName = "roll_history",
    indices = [
        Index("timestamp"),
        Index("session_id"),
        Index("saved_roll_id"),
    ],
)
data class RollHistoryRow(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "timestamp")
    val timestamp: Long,
    @ColumnInfo(name = "session_id")
    val sessionId: String,
    @ColumnInfo(name = "saved_roll_id")
    val savedRollId: String? = null,
    @ColumnInfo(name = "group_id")
    val groupId: String? = null,
    val formula: String,
    val total: Long,
    val seed: Long,
    @ColumnInfo(name = "input_blob", typeAffinity = ColumnInfo.BLOB)
    val inputBlob: ByteArray? = null,
    @ColumnInfo(name = "breakdown_json")
    val breakdownJson: String,
    /** Corrections, re-throws and forced settles, behind the developer toggle. */
    val anomalies: Int = 0,
) {
    // A data class with a ByteArray gets equals and hashCode that compare the
    // array by identity, which is never what anyone means. Room reads rows back
    // as new objects, so identity equality would make every row unequal to
    // itself the moment it made a round trip.
    override fun equals(other: Any?): Boolean = this === other ||
        (other is RollHistoryRow && id == other.id && sameContent(other))

    override fun hashCode(): Int = id.hashCode() * HASH_FACTOR + (inputBlob?.contentHashCode() ?: 0)

    private fun sameContent(other: RollHistoryRow): Boolean = timestamp == other.timestamp &&
        sessionId == other.sessionId &&
        savedRollId == other.savedRollId &&
        groupId == other.groupId &&
        formula == other.formula &&
        total == other.total &&
        seed == other.seed &&
        breakdownJson == other.breakdownJson &&
        anomalies == other.anomalies &&
        inputBlob.contentEquals(other.inputBlob)

    private companion object {
        const val HASH_FACTOR = 31
    }
}

/**
 * How often one face *value* of one die has come up, in one session
 * (`openspec/specs/statistics/design.adoc`, per die).
 *
 * Keyed by value rather than by face index, so a d6 labelled `1,2,3,1,2,3` has
 * three rows and its histogram is the d3 it really is.
 *
 * **The session is part of the key**, which is what lets the statistics be cut
 * to one campaign (`openspec/specs/statistics/`). It costs a row per face per die
 * per session somebody rolled it in, and it buys a lookup where the other
 * answer — recomputing a session's counts from `roll_history.breakdown_json`
 * — was a scan of up to fifty thousand rows every time the screen drew.
 *
 * Counts **add**, which is the whole reason this table can be cut this way and
 * [DieSummaryRow] cannot: every all-time number this table carries is the sum
 * of its sessions, so nothing is lost by splitting it and nothing has to be
 * kept twice.
 */
@Entity(
    tableName = "die_stats",
    primaryKeys = ["set_id", "die_id", "session_id", "face_value"],
    indices = [Index("sides"), Index("session_id")],
)
data class DieStatsRow(
    @ColumnInfo(name = "set_id")
    val setId: String,
    @ColumnInfo(name = "die_id")
    val dieId: String,
    @ColumnInfo(name = "session_id")
    val sessionId: String,
    val sides: Int,
    @ColumnInfo(name = "face_value")
    val faceValue: Int,
    val count: Long = 0,
    @ColumnInfo(name = "dropped_count")
    val droppedCount: Long = 0,
)

/**
 * The running totals and streaks for one die, over all of its throws
 * (`openspec/specs/statistics/design.adoc`, per die).
 *
 * Sums rather than a stored mean, because sums add: a roll updates this by
 * addition, in the same transaction as the history row, with no read of the
 * old average to get wrong.
 *
 * **No session here**, unlike [DieStatsRow], and the difference is the streaks.
 * A streak is a property of the *sequence* of a die's throws: five twenties in
 * a row are five twenties in a row whether or not somebody started a new
 * campaign in the middle of them. Keyed by session, the all-time longest run
 * would be the longest run *within* a session and would quietly come out short
 * — a headline number reading lower than what actually happened. So this table
 * stays what it has always been, and a session's throws, sum and mean are read
 * off [DieStatsRow] instead, where they are exact.
 */
@Entity(
    tableName = "die_summary",
    primaryKeys = ["set_id", "die_id"],
    indices = [Index("sides"), Index("last_rolled_at")],
)
data class DieSummaryRow(
    @ColumnInfo(name = "set_id")
    val setId: String,
    @ColumnInfo(name = "die_id")
    val dieId: String,
    val sides: Int,
    val throws: Long = 0,
    val sum: Long = 0,
    @ColumnInfo(name = "sum_sq")
    val sumOfSquares: Long = 0,
    @ColumnInfo(name = "hi_streak")
    val highestStreak: Int = 0,
    @ColumnInfo(name = "hi_streak_max")
    val highestStreakMax: Int = 0,
    @ColumnInfo(name = "lo_streak")
    val lowestStreak: Int = 0,
    @ColumnInfo(name = "lo_streak_max")
    val lowestStreakMax: Int = 0,
    @ColumnInfo(name = "last_rolled_at")
    val lastRolledAtEpochMs: Long = 0,
)

/**
 * A group of saved rolls: a game, a character, a stat block
 * (`openspec/specs/saved-rolls/design.adoc`, "Saved rolls").
 *
 * Groups nest **exactly one level** — `D&D / Thorin` — and that is a rule
 * about the UI as much as about the data: a deeper tree needs a tree control,
 * and one level is what a campaign actually looks like. The depth is enforced
 * where groups are written rather than by the schema, because SQLite cannot
 * say "a parent may not have a parent" and a foreign key that could would
 * still let an import build a cycle.
 *
 * @param id a slug the collection format uses, stable across export and
 *   import, so a re-import can recognise what it already has.
 */
@Entity(
    tableName = "saved_roll_group",
    indices = [Index("parent_id"), Index("sort_order")],
)
data class SavedRollGroupRow(
    @PrimaryKey
    val id: String,
    val name: String,
    val icon: String = "",
    @ColumnInfo(name = "parent_id")
    val parentId: String? = null,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "table_set_id")
    val tableSetId: String? = null,
    @ColumnInfo(name = "table_id")
    val tableId: String? = null,
)

/**
 * A named formula, rolled with one tap
 * (`openspec/specs/saved-rolls/design.adoc`, "Saved rolls").
 *
 * The formula is **text**, not a parse tree, and is re-validated every time it
 * is shown. The dice set it names may have been uninstalled since, and a saved
 * roll that no longer resolves is neither deleted nor rewritten: it shows a
 * warning, and putting it in the field shows the error under it like any other
 * formula. It does **not** fall back to the built-in set — a `setref:` gets no
 * fallback, so the roll waits, exactly as written, for the set to come back.
 * Storing anything
 * more resolved than the text would make an uninstall quietly rewrite what
 * somebody wrote.
 *
 * `sort_order` is the order the player dragged the list into, and the only
 * thing that orders it: there is no favourite flag and no recency, because the
 * two were solving the same problem twice and only one of them can say which
 * favourite comes first (`openspec/specs/saved-rolls/design.adoc`, "Saved rolls").
 *
 * Deleting a group takes its rolls with it in SQL, which is what the foreign
 * key is for — but the screens move them to Unfiled instead, and only ever
 * delete a group that is already empty. The cascade is the floor, not the
 * behaviour.
 */
@Entity(
    tableName = "saved_roll",
    foreignKeys = [
        ForeignKey(
            entity = SavedRollGroupRow::class,
            parentColumns = ["id"],
            childColumns = ["group_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("group_id"), Index("sort_order"), Index("last_used_at")],
)
data class SavedRollRow(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "group_id")
    val groupId: String,
    val name: String,
    val formula: String,
    val icon: String = "",
    @ColumnInfo(name = "colour_argb")
    val colourArgb: Int? = null,
    /** Where the player dragged it, low first. The whole of the list's order. */
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "table_set_id")
    val tableSetId: String? = null,
    @ColumnInfo(name = "table_id")
    val tableId: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAtEpochMs: Long = 0,
    @ColumnInfo(name = "last_used_at")
    val lastUsedAtEpochMs: Long? = null,
    @ColumnInfo(name = "use_count")
    val useCount: Int = 0,
)

/**
 * A bucket for statistics: "Tuesday campaign", "the one-shot"
 * (`openspec/specs/statistics/design.adoc`, per session).
 *
 * A session is not a thing that happens; it is a label somebody puts on a
 * stretch of rolls. Every history row carries one, so every statistic can be
 * asked for a session — and so a roll made before anybody thought about
 * sessions still belongs to one.
 *
 * @param id what history rows carry. A slug, so a session named by hand and a
 *   session named by the app look the same in the column.
 * @param startedAt when it was made, which is the order the list shows and the
 *   only ordering that means anything: a session is not renamed to the top.
 */
@Entity(
    tableName = "session",
    indices = [Index("started_at")],
)
data class SessionRow(
    @PrimaryKey
    val id: String,
    val name: String,
    @ColumnInfo(name = "started_at")
    val startedAtEpochMs: Long = 0,
)

/**
 * What the app thinks about one installed dice set
 * (`docs/architecture.adoc`, "Storage layout").
 *
 * **The disk is the list; this table is the opinion.** What is *installed* is
 * the set of folders in `dicesets/`, read and revalidated by `InstalledSets`,
 * and nothing here can add to it or take from it. What lives here is everything
 * the player has decided about a package that the package itself cannot know —
 * which today is whether it is switched on.
 *
 * A package with no row is enabled, because that is what a set does the moment
 * it installs and writing a row to say so would be a row that means nothing. A
 * row therefore appears when somebody first has an opinion, and uninstalling
 * takes both the folder and the row.
 *
 * A row whose folder has gone is stale rather than wrong: a folder can vanish
 * without the app being asked — a restore, a file manager — so the rows are
 * pruned against what is actually there rather than trusted to match it.
 *
 * @param id the folder's name, which is how everything else addresses a set.
 * @param enabled false when the player has switched it off. A disabled set
 *   keeps its folder and its statistics; it is simply not offered
 *   (`openspec/specs/dice-set-format/design.adoc`, design `5a`).
 */
@Entity(tableName = "installed_set")
data class InstalledSetRow(
    @PrimaryKey
    val id: String,
    val enabled: Boolean = true,
)
