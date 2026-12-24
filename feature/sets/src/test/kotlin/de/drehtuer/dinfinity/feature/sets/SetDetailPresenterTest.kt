package de.drehtuer.dinfinity.feature.sets

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.dinfinity.core.model.DiceSet
import de.drehtuer.dinfinity.core.model.Die
import de.drehtuer.dinfinity.core.model.DieShape
import de.drehtuer.dinfinity.core.model.Face
import de.drehtuer.dinfinity.data.InstalledSetRepository
import de.drehtuer.dinfinity.data.db.DInfinityDatabase
import de.drehtuer.dinfinity.dicesets.format.DiceSetValidator
import de.drehtuer.dinfinity.dicesets.install.InstalledSets
import de.drehtuer.dinfinity.dicesets.install.PackageInstaller
import de.drehtuer.dinfinity.dicesets.install.PackageMeta
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * One set, in detail (`design/dInfinity.dc.html`, options `6a` and `6b`).
 *
 * The screen is opened with an id rather than a row, so the first thing worth
 * testing is that it finds the set again — and the second is what it does when
 * it cannot, which is a real state: a set removed from the list screen leaves
 * a details screen behind it on the back stack.
 */
@RunWith(RobolectricTestRunner::class)
class SetDetailPresenterTest {
    private val temporary: File = Files.createTempDirectory("dinfinity-detail").toFile()
    private val root = File(temporary, "dicesets")
    private lateinit var database: DInfinityDatabase
    private lateinit var registry: InstalledSetRepository
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    @Before
    fun open() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext<Context>(),
                    DInfinityDatabase::class.java,
                ).allowMainThreadQueries()
                // Queries and invalidation on the calling thread, so a `Flow` from a
                // `@Query` emits when the write happens rather than when a pool thread
                // gets to it. Without it the first wait in a class races Room's own
                // executors, which surfaces as an unrelated test failing now and then.
                .setQueryExecutor(Runnable::run)
                .setTransactionExecutor(Runnable::run)
                .build()
        registry = InstalledSetRepository(database)
    }

    @After
    fun close() {
        scope.cancel()
        database.close()
        temporary.deleteRecursively()
    }

    @Test
    fun `a set is found again by the id the route carried`() {
        write("brass", toml("brass", "Brass and Bone"))

        val presenter = loaded("brass")

        assertEquals("Brass and Bone", presenter.state.row?.name)
        assertEquals("1.0.0", presenter.state.row?.version)
        assertFalse(presenter.state.missing)
    }

    @Test
    fun `an id nothing is installed under is missing, not blank`() {
        // A details screen left on the back stack after the set was removed. The
        // screen has to tell this from "still reading", and only one of them is
        // worth a message.
        val presenter = loaded("gone")

        assertNull(presenter.state.row)
        assertTrue(presenter.state.missing)
    }

    @Test
    fun `nothing is called missing before the folder has been read`() {
        val fresh = SetDetailState()

        assertFalse("missing was claimed before anything was read", fresh.missing)
    }

    @Test
    fun `the author, the licence and the description come through`() {
        write("brass", toml("brass", "Brass", extra = ABOUT))

        val set = loaded("brass").state.row?.set

        assertEquals("A. Smith", set?.author)
        assertEquals("CC-BY-4.0", set?.license)
        assertEquals("Turned brass and bone.", set?.description)
    }

    @Test
    fun `the dice the set defines come through, with their shapes`() {
        // What the grid draws. The *shape* is what a die looks like, so a d6 of
        // skulls is still a cube.
        write("brass", toml("brass", "Brass"))

        val dice =
            loaded("brass")
                .state.row
                ?.set
                ?.dice
                .orEmpty()

        assertEquals(listOf("d6"), dice.map { it.id })
        assertEquals(DieShape.Cube, dice.single().shape)
        assertEquals(6, dice.single().shape.faceCount)
    }

    @Test
    fun `a package that will not load carries its report instead of its dice`() {
        // The whole of design 6b: the report stands where the dice would.
        write("runes", "format = 1\n\n[set]\nid = \"runes\"\n")

        val row = loaded("runes").state.row

        assertTrue("a broken package was not marked broken", row?.broken == true)
        assertTrue("the report was empty", row?.report?.isNotEmpty() == true)
        assertEquals("a broken package handed out dice", 0, row?.dice)
    }

    @Test
    fun `where it came from is carried, so the source can be a link`() {
        write("brass", toml("brass", "Brass"))
        File(root, "brass/${PackageMeta.FILE_NAME}").writeText(
            PackageMeta(source = "https://example.invalid/brass.zip", commit = "deadbeef").asJson(),
        )

        val meta = loaded("brass").state.row?.meta

        assertEquals("https://example.invalid/brass.zip", meta?.source)
        assertEquals("deadbeef", meta?.commit)
    }

    @Test
    fun `the bundled set is found without a folder to read`() {
        val row = loaded(DiceSet.BUILTIN_ID).state.row

        assertTrue("the bundled set was not marked bundled", row?.bundled == true)
        assertNull("the bundled set was given a folder", row?.folder)
        assertFalse(row?.broken == true)
    }

    @Test
    fun `switching off from here is remembered`() {
        write("brass", toml("brass", "Brass"))
        val presenter = loaded("brass")

        presenter.setEnabled(false)
        await("the set was never switched off") { presenter.state.row?.enabled == false }

        assertTrue("the folder was deleted by a disable", File(root, "brass").isDirectory)
        assertFalse(runBlocking { registry.isEnabled("brass") })
    }

    @Test
    fun `removing from here takes both halves and leaves the screen`() {
        write("brass", toml("brass", "Brass"))
        var left = 0
        val presenter = loaded("brass", onGone = { left++ })

        presenter.remove()
        await("the screen was never left") { left > 0 }

        assertTrue(presenter.state.gone)
        assertFalse("the folder outlived the removal", File(root, "brass").exists())
        assertTrue("a set installed again would come back off", runBlocking { registry.isEnabled("brass") })
    }

    @Test
    fun `the bundled set cannot be removed from here either`() {
        var left = 0
        val presenter = loaded(DiceSet.BUILTIN_ID, onGone = { left++ })

        presenter.remove()

        assertEquals("the bundled set was removed", 0, left)
        assertFalse(presenter.state.gone)
        assertTrue(presenter.state.row?.bundled == true)
    }

    @Test
    fun `the physical block says what the set file declares, in the units a shop quotes`() {
        // 20 mm dice of something twice as dense as acrylic, a fifth see-through
        // (`openspec/specs/dice-set-format/design.adoc`, "Weight, translucency and size, as a person sets
        // them").
        write("brass", toml("brass", "Brass", extra = "\n[defaults]\nsize_mm = 20\ndensity = 2.4\ntranslucency = 20"))

        val physical = loaded("brass").state.physical ?: error("a set with a die has a weight")

        assertEquals(125.0, physical.sizePercent.low, 1e-9)
        assertEquals(20.0, physical.translucencyPercent.low, 1e-9)
        // A 20 mm cube across the corners is 1.54 cm³, and at 2.4 g/cm³ that is
        // 3.7 g — density times the volume of the solid, which is the mass the
        // solver gives the body.
        assertEquals(3.696, physical.weightG.low, 0.001)
    }

    @Test
    fun `a set whose dice differ is quoted as a range rather than as one of them`() {
        write("mixed", toml("mixed", "Mixed", extra = D20))

        val physical = loaded("mixed").state.physical ?: error("a set with dice has a weight")

        assertTrue("a d4 and a d20 do not weigh the same", physical.weightG.low < physical.weightG.high)
        // They agree about the other two, because nothing in the file moved them.
        assertTrue(physical.sizePercent.isOne(1.0))
    }

    @Test
    fun `somebody else's set is read-only, and a tap on it changes nothing`() {
        write("brass", toml("brass", "Brass"))
        val presenter = loaded("brass")
        val before = presenter.state.physical

        presenter.weigh(1)
        presenter.seeThrough(1)
        presenter.resize(-1)

        assertFalse("an imported set offered its numbers for editing", presenter.state.editable)
        assertNull("an imported set was given a material to edit", presenter.state.declared)
        assertEquals(before, presenter.state.physical)
    }

    @Test
    fun `a package that will not load has nothing to weigh`() {
        write("runes", "format = 1\n\n[set]\nid = \"runes\"\n")

        assertNull(loaded("runes").state.physical)
    }

    @Test
    fun `a set can be made the default only while its dice are on offer`() {
        // Making a switched-off or broken package the default would name a set
        // that every formula then falls straight past (`openspec/specs/dice-notation/design.adoc`).
        write("brass", toml("brass", "Brass"))
        write("runes", "format = 1\n\n[set]\nid = \"runes\"\n")
        val brass = loaded("brass")

        assertTrue("an ordinary set could not be made the default", brass.state.canBeDefault)
        assertFalse("a broken set was offered as the default", loaded("runes").state.canBeDefault)
        assertFalse("the default was offered as the default", loaded(DiceSet.BUILTIN_ID).state.canBeDefault)
        assertFalse("a set that is not there was offered as the default", loaded("gone").state.canBeDefault)

        brass.setEnabled(false)
        await("the set was never switched off") { brass.state.row?.enabled == false }

        assertFalse("a switched-off set was offered as the default", brass.state.canBeDefault)
    }

    @Test
    fun `making a set the default tells the settings and says so at once`() {
        write("brass", toml("brass", "Brass"))
        val told = mutableListOf<String>()
        val presenter = loaded("brass", onDefault = told::add)

        presenter.makeDefault()

        assertEquals(listOf("brass"), told)
        assertTrue(presenter.state.isDefault)
        assertFalse("the button still offers what has just been done", presenter.state.canBeDefault)
    }

    @Test
    fun `a set whose dice are not on offer never reaches the settings as the default`() {
        // The button is not drawn in these states. This is the rule behind it.
        write("brass", toml("brass", "Brass"))
        write("runes", "format = 1\n\n[set]\nid = \"runes\"\n")
        val told = mutableListOf<String>()
        val off = loaded("brass", onDefault = told::add)
        off.setEnabled(false)
        await("the set was never switched off") { off.state.row?.enabled == false }

        off.makeDefault()
        loaded("runes", onDefault = told::add).makeDefault()
        loaded("gone", onDefault = told::add).makeDefault()

        assertTrue("the settings were told $told", told.isEmpty())
        assertFalse(off.state.isDefault)
    }

    @Test
    fun `a set that is not there cannot be switched off`() {
        // A row for a folder that has gone would come back to haunt the next set
        // installed under that name.
        val presenter = loaded("gone")

        presenter.setEnabled(false)

        assertTrue("an opinion was recorded about nothing", runBlocking { registry.disabled() }.isEmpty())
        assertTrue(presenter.state.missing)
    }

    private fun loaded(id: String, onDefault: (String) -> Unit = {}, onGone: () -> Unit = {}): SetDetailPresenter =
        SetDetailPresenter(
            id = id,
            library =
            SetLibrary(
                bundled = bundledSet(),
                installed = InstalledSets(root),
                registry = registry,
                io = Dispatchers.Unconfined,
                installer = PackageInstaller(root),
                defaultSetId = { DiceSet.BUILTIN_ID },
            ),
            scope = scope,
            onGone = onGone,
            defaultSetId = { DiceSet.BUILTIN_ID },
            onDefault = onDefault,
        ).also { presenter -> await("the folder was never read") { presenter.state.loaded } }

    private fun await(why: String, until: () -> Boolean) {
        val deadline = System.currentTimeMillis() + PATIENCE_MS
        while (!until()) {
            if (System.currentTimeMillis() > deadline) fail(why)
            Thread.sleep(POLL_MS)
        }
    }

    private fun write(id: String, toml: String) {
        val folder = File(root, id).apply { mkdirs() }
        File(folder, DiceSetValidator.DICE_SET_FILE).writeText(toml)
    }

    private fun toml(id: String, name: String, extra: String = "") = """
    format = 1

    [set]
    id = "$id"
    name = "$name"
    version = "1.0.0"
    $extra

    [[die]]
    id = "d6"
    shape = "cube"
    faces = [1, 2, 3, 4, 5, 6]
    """.trimIndent()

    private fun bundledSet() = DiceSet(
        id = DiceSet.BUILTIN_ID,
        name = "Standard",
        version = "1.0.0",
        dice = listOf(Die(id = "d6", shape = DieShape.Cube, faces = (1..6).map { Face(it - 1, it, it.toString()) })),
    )

    private companion object {
        /** The three `[set]` keys the details screen prints (`openspec/specs/dice-set-format/design.adoc`). */
        val ABOUT =
            """
      author = "A. Smith"
      license = "CC-BY-4.0"
      description = "Turned brass and bone."
            """.trimIndent()

        /** A second die, of another solid, so the set's dice do not weigh the same. */
        val D20 =
            """

      [[die]]
      id = "d20"
      shape = "icosahedron"
      faces = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20]
            """.trimIndent()

        const val PATIENCE_MS = 5_000L
        const val POLL_MS = 5L
    }
}
