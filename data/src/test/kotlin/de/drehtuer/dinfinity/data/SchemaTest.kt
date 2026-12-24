package de.drehtuer.dinfinity.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.dinfinity.data.db.DInfinityDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * That the database's schema is written down, and that every version can be
 * reached from the one before it.
 *
 * "Migrations from day one" (`openspec/changes/`) only means anything if something
 * fails when they are missing. This is that something: at version 1 it asserts
 * the schema is checked in and the migration list is complete, and the day
 * somebody bumps the version without writing a migration it is what stops
 * them — rather than a player's phone, six weeks later, with their
 * natural-20 count in it.
 */
@RunWith(RobolectricTestRunner::class)
class SchemaTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `the current version's schema is checked in`() {
        assertNotNull("no schema exported for version ${DInfinityDatabase.VERSION}", schema(DInfinityDatabase.VERSION))
    }

    @Test
    fun `every version from the first has a schema`() {
        (1..DInfinityDatabase.VERSION).forEach { version ->
            assertNotNull("no schema exported for version $version", schema(version))
        }
    }

    @Test
    fun `the exported schema says the version it is`() {
        val exported = schema(DInfinityDatabase.VERSION)!!
        assertTrue(
            "the schema does not declare version ${DInfinityDatabase.VERSION}",
            exported.contains("\"version\": ${DInfinityDatabase.VERSION}"),
        )
    }

    @Test
    fun `the exported schema has every table the docs name`() {
        val exported = schema(DInfinityDatabase.VERSION)!!
        listOf(
            // openspec/specs/statistics/design.adoc, "Storage"
            "roll_history",
            "die_stats",
            "die_summary",
            // openspec/specs/saved-rolls/design.adoc, "Saved rolls"
            "saved_roll_group",
            "saved_roll",
        ).forEach { table ->
            assertTrue("the schema has no $table", exported.contains("\"tableName\": \"$table\""))
        }
    }

    @Test
    fun `there is a migration for every step between versions`() {
        val steps = DInfinityDatabase.MIGRATIONS.map { it.startVersion to it.endVersion }.toSet()
        (1 until DInfinityDatabase.VERSION).forEach { from ->
            assertTrue("nothing migrates $from to ${from + 1}", (from to from + 1) in steps)
        }
    }

    @Test
    fun `no migration claims to go backwards or nowhere`() {
        DInfinityDatabase.MIGRATIONS.forEach { migration ->
            assertTrue("$migration goes nowhere", migration.endVersion > migration.startVersion)
        }
    }

    @Test
    fun `the database opens and closes`() {
        val database =
            Room
                .inMemoryDatabaseBuilder(context, DInfinityDatabase::class.java)
                .allowMainThreadQueries()
                // Queries and invalidation on the calling thread, so a `Flow` from a
                // `@Query` emits when the write happens rather than when a pool thread
                // gets to it. Without it the first wait in a class races Room's own
                // executors, which surfaces as an unrelated test failing now and then.
                .setQueryExecutor(Runnable::run)
                .setTransactionExecutor(Runnable::run)
                .build()
        assertNotNull(database.rollHistory())
        assertNotNull(database.dieStats())
        assertNotNull(database.dieSummary())
        assertNotNull(database.savedRollGroups())
        assertNotNull(database.savedRolls())
        database.close()
    }

    @Test
    fun `the app opens one file, named where the architecture says`() {
        assertEquals("dinfinity.db", DInfinityDatabase.NAME)
    }

    /** The schema file as it is checked in, or `null` when there is none. */
    private fun schema(version: Int): String? {
        val root =
            requireNotNull(System.getProperty("dinfinity.schemas")) { "the build did not say where the schemas are" }
        val file = java.io.File(root, "${DInfinityDatabase::class.java.name}/$version.json")
        return if (file.isFile) file.readText() else null
    }
}
