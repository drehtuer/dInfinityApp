package de.drehtuer.dinfinity.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The app's database (`openspec/specs/statistics/design.adoc`, "Storage").
 *
 * Version 1 is the three statistics tables. Version 2 adds saved rolls and
 * their groups. Version 3 adds sessions. Version 4 adds the installed-set
 * registry, which arrived with the screen that needed it (`openspec/changes/`,
 * Step 4.4) — which is the point of writing migrations from day one rather
 * than from the first release. A database that has only ever been created,
 * never migrated, is a database whose first migration is written under
 * pressure. Version 5 puts a session on every face count, and is the first
 * one to reshape a table somebody already has rows in. Version 6 takes the
 * favourite flag off a saved roll and gives it the order the player dragged
 * it into.
 *
 * Every version's schema is exported to `data/schemas/` and checked in.
 * `SchemaTest` walks them, so a version bump without a migration fails the
 * build rather than the phone.
 *
 * Nothing here is uploaded anywhere. The statistics in this document are the
 * player's, on the player's phone (`openspec/specs/statistics/design.adoc`).
 */
@Database(
    entities = [
        RollHistoryRow::class,
        DieStatsRow::class,
        DieSummaryRow::class,
        SavedRollGroupRow::class,
        SavedRollRow::class,
        SessionRow::class,
        InstalledSetRow::class,
    ],
    version = DInfinityDatabase.VERSION,
    exportSchema = true,
)
abstract class DInfinityDatabase : RoomDatabase() {
    abstract fun rollHistory(): RollHistoryDao

    abstract fun rollHistoryWriting(): RollHistoryWritingDao

    abstract fun dieStats(): DieStatsDao

    abstract fun dieSummary(): DieSummaryDao

    abstract fun savedRollGroups(): SavedRollGroupDao

    abstract fun savedRolls(): SavedRollDao

    abstract fun sessions(): SessionDao

    abstract fun installedSets(): InstalledSetDao

    companion object {
        /** Bumping this needs a migration and a checked-in schema. Both are enforced. */
        const val VERSION: Int = 6

        /** The file the app opens (`docs/architecture.adoc`, "Storage layout"). */
        const val NAME: String = "dinfinity.db"

        /**
         * Every migration there is, in order.
         *
         * The list was wired up while it was empty, which is why adding the first
         * entry was one line rather than a change to how the database opens.
         */
        val MIGRATIONS: List<Migration> =
            listOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)

        /** Opens the database, migrating it if it is older. */
        fun open(context: Context, name: String = NAME): DInfinityDatabase = Room
            .databaseBuilder(context.applicationContext, DInfinityDatabase::class.java, name)
            .also { builder -> MIGRATIONS.forEach(builder::addMigrations) }
            // No fallbackToDestructiveMigration, ever. A player's natural-20 count
            // is not something to throw away because a schema moved.
            .build()
    }
}

/**
 * Version 1 → 2: saved rolls and the groups they live in
 * (`openspec/specs/saved-rolls/design.adoc`, "Saved rolls").
 *
 * Two new tables and nothing touched. Statistics, history and their aggregates
 * are exactly as they were, which is the whole point of arriving as a
 * migration rather than as a bigger version 1: a player who has been rolling
 * dice since the first release keeps every number they have collected.
 *
 * Written by hand rather than generated, and checked against a database
 * actually migrated from version 1 — a migration that agrees with the entities
 * is the only kind worth having, and the only way to know is to run it.
 */
internal val MIGRATION_1_2: Migration =
    object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
        CREATE TABLE IF NOT EXISTS `saved_roll_group` (
          `id` TEXT NOT NULL,
          `name` TEXT NOT NULL,
          `icon` TEXT NOT NULL,
          `parent_id` TEXT,
          `sort_order` INTEGER NOT NULL,
          `table_set_id` TEXT,
          `table_id` TEXT,
          PRIMARY KEY(`id`)
        )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_saved_roll_group_parent_id` ON `saved_roll_group` (`parent_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_saved_roll_group_sort_order` ON `saved_roll_group` (`sort_order`)",
            )

            db.execSQL(
                """
        CREATE TABLE IF NOT EXISTS `saved_roll` (
          `id` TEXT NOT NULL,
          `group_id` TEXT NOT NULL,
          `name` TEXT NOT NULL,
          `formula` TEXT NOT NULL,
          `icon` TEXT NOT NULL,
          `colour_argb` INTEGER,
          `favourite` INTEGER NOT NULL,
          `table_set_id` TEXT,
          `table_id` TEXT,
          `created_at` INTEGER NOT NULL,
          `last_used_at` INTEGER,
          `use_count` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`group_id`) REFERENCES `saved_roll_group`(`id`)
            ON UPDATE NO ACTION ON DELETE CASCADE
        )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_roll_group_id` ON `saved_roll` (`group_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_roll_favourite` ON `saved_roll` (`favourite`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_roll_last_used_at` ON `saved_roll` (`last_used_at`)")
        }
    }

/**
 * Version 2 → 3: sessions (`openspec/specs/statistics/design.adoc`, per session).
 *
 * One new table and nothing touched. `roll_history.session_id` has been there
 * since version 1 and every row already carries a value, so the rolls somebody
 * made before sessions existed do not become orphans the moment sessions do —
 * they belong to a session that can now be named, which is why that column was
 * never left empty (`RollRecording.NO_SESSION`).
 *
 * The default session is inserted here rather than by the first screen to want
 * one: a history full of rows pointing at a session that does not exist is a
 * join that quietly drops them.
 */
internal val MIGRATION_2_3: Migration =
    object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
        CREATE TABLE IF NOT EXISTS `session` (
          `id` TEXT NOT NULL,
          `name` TEXT NOT NULL,
          `started_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`)
        )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_session_started_at` ON `session` (`started_at`)")
            // The one every roll made before this migration already belongs to.
            db.execSQL(
                "INSERT OR IGNORE INTO `session` (`id`, `name`, `started_at`) VALUES " +
                    "('default', 'First rolls', 0)",
            )
        }
    }

/**
 * Version 3 → 4: the installed-set registry (`openspec/specs/dice-set-format/design.adoc`, design `5a`).
 *
 * One new table and nothing touched. **Nothing is inserted into it**, which is
 * the difference between this migration and the one before it: a session had
 * to exist because every history row already pointed at one, whereas a set with
 * no row is simply enabled. Writing a row per installed folder here would mean
 * reading the disk from inside a migration, and would say nothing that the
 * absence of a row does not already say.
 */
internal val MIGRATION_3_4: Migration =
    object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
        CREATE TABLE IF NOT EXISTS `installed_set` (
          `id` TEXT NOT NULL,
          `enabled` INTEGER NOT NULL,
          PRIMARY KEY(`id`)
        )
                """.trimIndent(),
            )
        }
    }

/**
 * Version 4 → 5: face counts grow a session (`openspec/specs/statistics/design.adoc`, per
 * session).
 *
 * The first migration that changes a table rather than adding one, so it is
 * the twelve-step dance SQLite requires for a new primary key: build the table
 * beside the old one, copy the rows in, drop the old one, rename.
 *
 * **Every existing row becomes a row of the first session.** That is not a
 * default standing in for an unknown — the rolls those counts came from are
 * already filed under `SessionRepository.DEFAULT_ID` in `roll_history`
 * (`MIGRATION_2_3` put them there), so this is the same answer written in a
 * second place rather than a guess. Filing them under anything else, or under
 * nothing, would make the sum of the sessions stop matching the all-time
 * totals the moment a player opened the screen.
 *
 * `die_summary` is deliberately untouched — see [DieSummaryRow] for why a
 * streak cannot be cut into sessions.
 */
internal val MIGRATION_4_5: Migration =
    object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
        CREATE TABLE IF NOT EXISTS `die_stats_new` (
          `set_id` TEXT NOT NULL,
          `die_id` TEXT NOT NULL,
          `session_id` TEXT NOT NULL,
          `sides` INTEGER NOT NULL,
          `face_value` INTEGER NOT NULL,
          `count` INTEGER NOT NULL,
          `dropped_count` INTEGER NOT NULL,
          PRIMARY KEY(`set_id`, `die_id`, `session_id`, `face_value`)
        )
                """.trimIndent(),
            )
            // 'default' is written out rather than taken from
            // `SessionRepository.DEFAULT_ID`, for the same reason `MIGRATION_2_3`
            // writes it out: a migration is a record of what was done to a database
            // that has already been migrated, and it must not change its mind
            // because a constant somewhere else was renamed.
            db.execSQL(
                "INSERT INTO `die_stats_new` " +
                    "(`set_id`, `die_id`, `session_id`, `sides`, `face_value`, `count`, `dropped_count`) " +
                    "SELECT `set_id`, `die_id`, 'default', `sides`, `face_value`, " +
                    "`count`, `dropped_count` FROM `die_stats`",
            )
            db.execSQL("DROP TABLE `die_stats`")
            db.execSQL("ALTER TABLE `die_stats_new` RENAME TO `die_stats`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_die_stats_sides` ON `die_stats` (`sides`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_die_stats_session_id` ON `die_stats` (`session_id`)")
        }
    }

/**
 * Version 5 → 6: pinning goes, and the order becomes the player's
 * (`openspec/specs/saved-rolls/design.adoc`, "Saved rolls").
 *
 * The favourite flag is dropped and `sort_order` takes its place, so the same
 * twelve-step dance as version 5: a new table beside the old one, the rows
 * copied in, the old one dropped, the new one renamed.
 *
 * **The interesting part is the one-off translation.** A phone that already
 * has saved rolls must come back with them in an order somebody recognises,
 * and the order they were in was favourites first and then by recent use. That
 * is exactly what is written down here, once: the favourites take the low
 * numbers in their old order and the rest follow in theirs. After this nothing
 * computes an order ever again — it is a column, and only a drag changes it.
 *
 * Numbered per group rather than across the table, because the list is per
 * group and two rolls in different groups sharing a number means nothing.
 * `ROW_NUMBER()` does the counting; it has been in SQLite since 3.25 (2018),
 * which is below every API level this app runs on.
 */
internal val MIGRATION_5_6: Migration =
    object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
        CREATE TABLE IF NOT EXISTS `saved_roll_new` (
          `id` TEXT NOT NULL,
          `group_id` TEXT NOT NULL,
          `name` TEXT NOT NULL,
          `formula` TEXT NOT NULL,
          `icon` TEXT NOT NULL,
          `colour_argb` INTEGER,
          `sort_order` INTEGER NOT NULL,
          `table_set_id` TEXT,
          `table_id` TEXT,
          `created_at` INTEGER NOT NULL,
          `last_used_at` INTEGER,
          `use_count` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`group_id`) REFERENCES `saved_roll_group`(`id`)
            ON UPDATE NO ACTION ON DELETE CASCADE
        )
                """.trimIndent(),
            )
            db.execSQL(
                """
        INSERT INTO `saved_roll_new`
          (`id`, `group_id`, `name`, `formula`, `icon`, `colour_argb`, `sort_order`,
           `table_set_id`, `table_id`, `created_at`, `last_used_at`, `use_count`)
        SELECT `id`, `group_id`, `name`, `formula`, `icon`, `colour_argb`,
          ROW_NUMBER() OVER (
            PARTITION BY `group_id`
            ORDER BY `favourite` DESC, `last_used_at` IS NULL, `last_used_at` DESC, `name`
          ) - 1,
          `table_set_id`, `table_id`, `created_at`, `last_used_at`, `use_count`
        FROM `saved_roll`
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE `saved_roll`")
            db.execSQL("ALTER TABLE `saved_roll_new` RENAME TO `saved_roll`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_roll_group_id` ON `saved_roll` (`group_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_roll_sort_order` ON `saved_roll` (`sort_order`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_roll_last_used_at` ON `saved_roll` (`last_used_at`)")
        }
    }
