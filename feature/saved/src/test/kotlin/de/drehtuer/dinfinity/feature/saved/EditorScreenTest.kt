package de.drehtuer.dinfinity.feature.saved

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.dinfinity.core.model.Hsv
import de.drehtuer.dinfinity.core.model.SavedRoll
import de.drehtuer.dinfinity.core.model.SavedRollGroup
import de.drehtuer.dinfinity.core.model.TablePin
import de.drehtuer.dinfinity.core.notation.DiceCatalog
import de.drehtuer.dinfinity.data.SavedRollGroupRepository
import de.drehtuer.dinfinity.data.SavedRollLibrary
import de.drehtuer.dinfinity.data.SavedRollRepository
import de.drehtuer.dinfinity.data.db.DInfinityDatabase
import de.drehtuer.dinfinity.dicesets.builtin.BuiltinDiceSet
import de.drehtuer.dinfinity.ui.common.FormulaTestTags
import de.drehtuer.dinfinity.ui.common.TOUCH_TARGET
import de.drehtuer.dinfinity.ui.common.UpTestTags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Writing down a saved roll (`design/dInfinity.dc.html`, options 1r and 7b).
 *
 * The claim worth testing: **nothing gets saved that cannot be thrown.** A
 * saved roll is a button somebody presses in the middle of a game, and one
 * that fails then is worse than one that was never made.
 */
@RunWith(RobolectricTestRunner::class)
class EditorScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var database: DInfinityDatabase
    private lateinit var repository: SavedRollRepository
    private lateinit var groupRepository: SavedRollGroupRepository
    private lateinit var library: SavedRollLibrary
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
        repository = SavedRollRepository(database) { NOW }
        groupRepository = SavedRollGroupRepository(database)
        library = SavedRollLibrary(repository, groupRepository)
        runBlocking { groupRepository.ensureUnfiled("Unfiled") }
    }

    @After
    fun close() {
        // The presenter watches the database for as long as its scope lives, so
        // the scope has to go first: a collector left running against a closed
        // connection fails the *next* test, which is a long way from here.
        scope.cancel()
        database.close()
    }

    @Test
    fun `a new roll cannot be saved until it has a formula`() {
        show()

        compose.onNodeWithTag(EditorTestTags.SAVE).assertIsNotEnabled()
    }

    @Test
    fun `a formula that does not read cannot be saved either`() {
        // A saved roll that cannot be thrown is a button that fails when it is
        // pressed, weeks later, in the middle of somebody's game.
        show()

        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("3d6 +")

        compose.onNodeWithTag(FormulaTestTags.ERROR).assertIsDisplayed()
        compose.onNodeWithTag(EditorTestTags.SAVE).assertIsNotEnabled()
    }

    @Test
    fun `a formula that reads says what it is worth`() {
        // Nothing has to be thrown to know it (`openspec/specs/outcome-graph/design.adoc`).
        show()

        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("2d6")

        compose.onNodeWithTag(EditorTestTags.ODDS).assertTextContains("7.0", substring = true)
        compose.onNodeWithTag(EditorTestTags.ODDS).assertTextContains("2", substring = true)
        compose.onNodeWithTag(EditorTestTags.SAVE).assertIsEnabled()
    }

    @Test
    fun `saving writes it down, whole`() {
        val presenter = show()
        compose.onNodeWithTag(EditorTestTags.NAME).performTextInput("Fireball")
        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("8d6 [Fire]")
        compose.onNodeWithTag(EditorTestTags.iconOf("🔥")).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.colourOf(RollColour.Cobalt.argb)).performScrollTo().performClick()

        compose.onNodeWithTag(EditorTestTags.SAVE).performScrollTo().performClick()
        presenter.written()

        val saved = runBlocking { repository.all.first().single() }
        assertEquals("Fireball", saved.name)
        assertEquals("8d6 [Fire]", saved.formula)
        assertEquals("🔥", saved.icon)
        assertEquals(RollColour.Cobalt.argb, saved.colorArgb)
    }

    @Test
    fun `all twelve colour tags are on offer, and none at all`() {
        // Twelve spanning the hue circle is what makes a character sheet tellable
        // apart at a glance (`openspec/specs/saved-rolls/design.adoc`, "Saved rolls").
        show()

        compose.onNodeWithTag(EditorTestTags.colourOf(null)).performScrollTo().assertExists()
        RollColour.entries.forEach { tag ->
            compose.onNodeWithTag(EditorTestTags.colourOf(tag.argb)).performScrollTo().assertExists()
        }
    }

    @Test
    fun `a colour of somebody's own is picked, and it is the colour the sliders made`() {
        // The device feedback on v0.1.1: a picker rather than a hex field. What
        // it must still do is what the field did — put a colour nobody offered on
        // the roll, stored exactly the way one of the twelve is.
        val presenter = show()
        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("1d20")

        compose.onNodeWithTag(EditorTestTags.COLOUR_OWN).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.COLOUR_PICKER.sheet).assertExists()
        slide(EditorTestTags.COLOUR_PICKER.hue, 150f)
        slide(EditorTestTags.COLOUR_PICKER.depth, 0.6f)
        slide(EditorTestTags.COLOUR_PICKER.brightness, 0.8f)
        compose.onNodeWithTag(EditorTestTags.COLOUR_PICKER.use).performClick()
        compose.onNodeWithTag(EditorTestTags.SAVE).performScrollTo().performClick()
        presenter.written()

        assertEquals(Hsv(150f, 0.6f, 0.8f).argb, runBlocking { repository.all.first().single() }.colorArgb)
        compose.onNodeWithTag(EditorTestTags.COLOUR_PICKER.sheet).assertDoesNotExist()
    }

    @Test
    fun `a picker that is cancelled chooses nothing rather than something wrong`() {
        // What the half-typed hex code used to prove: leaving the colour alone is
        // a thing somebody can do, and the way out that changes nothing exists.
        val presenter = show()
        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("1d20")

        compose.onNodeWithTag(EditorTestTags.COLOUR_OWN).performScrollTo().performClick()
        slide(EditorTestTags.COLOUR_PICKER.hue, 300f)
        compose.onNodeWithTag(EditorTestTags.COLOUR_PICKER.cancel).performClick()
        compose.onNodeWithTag(EditorTestTags.SAVE).performScrollTo().performClick()
        presenter.written()

        assertNull(runBlocking { repository.all.first().single() }.colorArgb)
        compose.onNodeWithTag(EditorTestTags.COLOUR_PICKER.sheet).assertDoesNotExist()
    }

    @Test
    fun `the twelve are still the fast path, and do not open anything`() {
        // Twelve colours a finger can hit is a choice somebody makes in a second.
        // A preset that went through a sheet would be the picker charging the
        // twelve for its own convenience.
        val presenter = show()

        compose.onNodeWithTag(EditorTestTags.colourOf(RollColour.Teal.argb)).performScrollTo().performClick()

        assertEquals(RollColour.Teal.argb, presenter.state.colourArgb)
        compose.onNodeWithTag(EditorTestTags.COLOUR_PICKER.sheet).assertDoesNotExist()
    }

    @Test
    fun `the chosen colour is written out, so it can be copied onto a character sheet`() {
        // What the hex field left behind: a swatch is a picture, and two of the
        // twelve are a shade apart. The readout is the colour as chosen, not as
        // the clamp will paint it.
        show()

        compose.onNodeWithTag(EditorTestTags.colourOf(RollColour.Cobalt.argb)).performScrollTo().performClick()

        compose.onNodeWithTag(EditorTestTags.COLOUR_HEX).assertTextContains("#1D5FD4")
    }

    @Test
    fun `the picker opens on the colour the roll already wears`() {
        // Opening on a colour nobody chose would make every visit start by
        // undoing one, so the patch shows the tag that is already on the roll.
        given(
            SavedRoll(
                id = "fireball",
                groupId = UNFILED,
                name = "Fireball",
                formula = "8d6",
                colorArgb = 0xFF2B5AA8.toInt(),
            ),
        )
        val presenter = show(editing = "fireball")
        compose.waitUntil(PATIENCE) { presenter.state.loaded }

        compose.onNodeWithTag(EditorTestTags.COLOUR_OWN).performScrollTo().performClick()

        compose.onNodeWithTag(EditorTestTags.COLOUR_PICKER.patch).assertContentDescriptionEquals("#2B5AA8")
    }

    @Test
    fun `every colour on the form is big enough to hit`() {
        // A 34 px swatch in Android's 48 dp floor — the thirteenth included,
        // because the way past the twelve may not be the hardest one to press.
        show()

        compose
            .onNodeWithTag(EditorTestTags.colourOf(null))
            .performScrollTo()
            .assertWidthIsAtLeast(TOUCH_TARGET)
            .assertHeightIsAtLeast(TOUCH_TARGET)
        compose
            .onNodeWithTag(EditorTestTags.COLOUR_OWN)
            .performScrollTo()
            .assertWidthIsAtLeast(TOUCH_TARGET)
            .assertHeightIsAtLeast(TOUCH_TARGET)
    }

    @Test
    fun `editing a roll leaves it where it was dragged to`() {
        // The editor is not where the order is decided, so a roll saved from it
        // has to come back exactly where it was (`openspec/specs/dice-notation/design.adoc`).
        runBlocking {
            repository.save(
                SavedRoll(id = "first", groupId = SavedRollGroup.UNFILED_ID, name = "First", formula = "1d4"),
            )
            repository.save(
                SavedRoll(id = "second", groupId = SavedRollGroup.UNFILED_ID, name = "Second", formula = "1d6"),
            )
        }
        val presenter = show(editing = "second")

        compose.onNodeWithTag(EditorTestTags.NAME).performTextInput("!")
        compose.onNodeWithTag(EditorTestTags.SAVE).performScrollTo().performClick()
        presenter.written()

        assertEquals(
            listOf("first", "second"),
            runBlocking { repository.inGroup(SavedRollGroup.UNFILED_ID).first() }.map { it.id },
        )
    }

    @Test
    fun `a roll with no name of its own is called by its formula`() {
        // Better than "Untitled": the formula is the one thing it definitely has.
        val presenter = show()
        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("1d20")

        compose.onNodeWithTag(EditorTestTags.SAVE).performScrollTo().performClick()
        presenter.written()

        assertEquals(
            "1d20",
            runBlocking {
                repository.all
                    .first()
                    .single()
                    .name
            },
        )
    }

    @Test
    fun `editing an existing roll opens on what it says and saves over it`() {
        given(SavedRoll(id = "fireball", groupId = UNFILED, name = "Fireball", formula = "8d6"))

        val presenter = show(editing = "fireball")
        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextReplacement("10d6")
        compose.onNodeWithTag(EditorTestTags.SAVE).performScrollTo().performClick()
        presenter.written()

        val rolls = runBlocking { repository.all.first() }
        assertEquals("one edit made two rolls", 1, rolls.size)
        assertEquals("10d6", rolls.single().formula)
    }

    @Test
    fun `the chevron is the way out, and it is the only one that does not decide anything`() {
        // This is the one screen with no menu button — it is about a roll rather
        // than a subject — so without the chevron the only ways out are saving,
        // deleting and the system's own back. Where it goes is the graph's
        // (`docs/architecture.adoc`, "Navigation"); that it is here, and that
        // pressing it neither writes nor deletes, is this screen's.
        var climbed = 0
        show(onUp = { climbed++ })

        compose.onNodeWithTag(UpTestTags.UP).performClick()

        assertEquals(1, climbed)
        assertEquals("nothing should have been written", 0, runBlocking { repository.all.first() }.size)
    }

    @Test
    fun `a new roll offers no delete`() {
        show()

        compose.onNodeWithTag(EditorTestTags.DELETE).assertDoesNotExist()
    }

    @Test
    fun `a save or a delete pressed when there is nothing to do does nothing`() {
        // The buttons are disabled or absent then, but a press can still arrive —
        // through a stale frame or an accessibility service — and the presenter is
        // the last thing between it and the database.
        val presenter = show()
        compose.waitUntil(PATIENCE) { presenter.state.loaded }

        presenter.save()
        presenter.delete()

        assertTrue("an empty roll was written down", runBlocking { repository.all.first() }.isEmpty())
        assertFalse(presenter.state.saved)
        assertFalse(presenter.state.gone)
    }

    @Test
    fun `a roll that exists offers to delete it, and deleting takes it away`() {
        given(SavedRoll(id = "fireball", groupId = UNFILED, name = "Fireball", formula = "8d6"))
        val presenter = show(editing = "fireball")

        compose.onNodeWithTag(EditorTestTags.DELETE).performScrollTo().performClick()
        presenter.written()

        assertTrue(runBlocking { repository.all.first() }.isEmpty())
    }

    @Test
    fun `a table can be pinned to this roll, and unpinned again`() {
        // A pin here wins over the group's and the app's while this roll is the
        // one being thrown (`openspec/specs/tables/design.adoc`).
        val felt = BuiltinDiceSet.set.tables.first()
        val presenter = show()
        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("1d20")

        compose.onNodeWithTag(EditorTestTags.tableOf(TablePin("builtin", felt.id))).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.SAVE).performScrollTo().performClick()
        presenter.written()

        assertEquals(
            TablePin("builtin", felt.id),
            runBlocking {
                repository.all
                    .first()
                    .single()
                    .tablePin
            },
        )
    }

    @Test
    fun `default means follow whatever is pinned above`() {
        val presenter = show()
        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("1d20")

        compose.onNodeWithTag(EditorTestTags.tableOf(null)).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.SAVE).performScrollTo().performClick()
        presenter.written()

        assertNull(
            runBlocking {
                repository.all
                    .first()
                    .single()
                    .tablePin
            },
        )
    }

    @Test
    fun `saving leaves the editor`() {
        val left = mutableListOf<Unit>()
        val presenter = show(onDone = { left += Unit })
        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("1d20")

        compose.onNodeWithTag(EditorTestTags.SAVE).performScrollTo().performClick()
        presenter.written()
        compose.waitUntil(PATIENCE) { left.isNotEmpty() }

        assertTrue("the editor stayed open over a roll it had already written down", left.isNotEmpty())
    }

    @Test
    fun `deleting leaves the editor as well`() {
        // The other half of what the test above used to promise in its name and
        // never pressed: an editor left open over a roll that is gone would save
        // it straight back.
        given(SavedRoll(id = "fireball", groupId = UNFILED, name = "Fireball", formula = "8d6"))
        val left = mutableListOf<Unit>()
        val presenter = show(editing = "fireball", onDone = { left += Unit })
        compose.waitUntil(PATIENCE) { presenter.state.loaded }

        compose.onNodeWithTag(EditorTestTags.DELETE).performScrollTo().performClick()
        presenter.written()

        compose.waitUntil(PATIENCE) { left.isNotEmpty() }
    }

    @Test
    fun `choosing a group files the roll in it`() {
        runBlocking { groupRepository.save(SavedRollGroup(id = "thorin", name = "Thorin")) }
        val presenter = show()
        compose.waitUntil(PATIENCE) { presenter.state.groups.any { it.id == "thorin" } }
        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("1d12")

        compose.onNodeWithTag(EditorTestTags.groupOf("thorin")).performScrollTo().performClick()
        compose.onNodeWithTag(EditorTestTags.SAVE).performScrollTo().performClick()
        presenter.written()

        assertEquals("thorin", runBlocking { repository.all.first().single() }.groupId)
    }

    @Test
    fun `tapping the chosen mark again takes it off`() {
        // The marks are checkboxes, not a radio group: a roll can end up wearing
        // none, and this is the only way back to that.
        val presenter = show()

        compose.onNodeWithTag(EditorTestTags.iconOf("🔥")).performScrollTo().performClick()
        assertEquals("🔥", presenter.state.icon)
        compose.onNodeWithTag(EditorTestTags.iconOf("🔥")).performScrollTo().performClick()

        assertEquals("", presenter.state.icon)
    }

    @Test
    fun `the swatch for no colour takes a chosen colour off again`() {
        // No colour is not the absence of a choice but a choice of its own — the
        // mark then follows the accent — so it has to be reachable after a tag.
        val presenter = show()
        compose.onNodeWithTag(EditorTestTags.colourOf(RollColour.Teal.argb)).performScrollTo().performClick()

        compose.onNodeWithTag(EditorTestTags.colourOf(null)).performScrollTo().performClick()

        assertNull(presenter.state.colourArgb)
        compose.onNodeWithTag(EditorTestTags.COLOUR_HEX).assertTextContains("No colour", substring = true)
    }

    @Test
    fun `a formula naming a set that is not installed reads, but cannot be saved`() {
        // It parses, so the error is the planner's rather than the parser's: the
        // dice it names are nowhere to be thrown. Saving it would make exactly the
        // button this screen exists to prevent.
        val presenter = show()

        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("brass:1d20")

        compose.waitUntil(PATIENCE) { presenter.state.error != null }
        assertNull("a formula with nowhere to be thrown was given odds", presenter.state.odds)
        compose.onNodeWithTag(EditorTestTags.SAVE).assertIsNotEnabled()
        compose.onNodeWithTag(EditorTestTags.ROLL_NOW).assertIsNotEnabled()
    }

    @Test
    fun `roll now hands the formula on without writing anything down`() {
        val thrown = mutableListOf<String>()
        show(onRollNow = thrown::add)
        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("2d6 + 3")

        compose.onNodeWithTag(EditorTestTags.ROLL_NOW).performScrollTo().performClick()

        assertEquals(listOf("2d6 + 3"), thrown)
        assertTrue("rolling it saved it", runBlocking { repository.all.first() }.isEmpty())
    }

    @Test
    fun `a new roll with nothing to start from opens on the last formula thrown`() {
        // "Add a roll" is pressed straight after throwing the thing worth keeping,
        // and an empty field there asks for what the app just watched somebody
        // type.
        val presenter = show(lastRolled = "4d6dl1")

        compose.waitUntil(PATIENCE) { presenter.state.loaded }

        assertEquals("4d6dl1", presenter.state.formula)
        compose.onNodeWithTag(FormulaTestTags.FIELD).assertTextContains("4d6dl1", substring = true)
    }

    @Test
    fun `the last formula thrown is checked like any other, so its odds are there`() {
        // It is a starting point, not a decision: the same validation runs, so the
        // editor can be saved straight away rather than after a keystroke.
        val presenter = show(lastRolled = "2d6 + 3")

        compose.waitUntil(PATIENCE) { presenter.state.odds != null }

        assertNull("a formula the app itself threw was called bad", presenter.state.error)
    }

    @Test
    fun `a formula the roll was opened with beats the last one thrown`() {
        // The graph's "Save as roll" carries a formula somebody chose on purpose.
        // Replacing it with whatever was thrown last would throw that choice away.
        val presenter = show(startingFormula = "1d4", lastRolled = "4d6dl1")

        compose.waitUntil(PATIENCE) { presenter.state.loaded }

        assertEquals("1d4", presenter.state.formula)
    }

    @Test
    fun `an existing roll keeps its own formula, whatever was thrown last`() {
        // Editing a saved roll is not a place to be handed somebody else's
        // formula: it would rewrite the roll by being opened.
        given(SavedRoll(id = "fireball", groupId = UNFILED, name = "Fireball", formula = "8d6"))
        val presenter = show(editing = "fireball", lastRolled = "4d6dl1")

        compose.waitUntil(PATIENCE) { presenter.state.loaded }

        assertEquals("8d6", presenter.state.formula)
    }

    @Test
    fun `nothing thrown yet is a blank field, not a guess`() {
        // A fresh install, and anybody who has cleared their history.
        val presenter = show(lastRolled = "")

        compose.waitUntil(PATIENCE) { presenter.state.loaded }

        assertEquals("", presenter.state.formula)
    }

    @Test
    fun `a formula too big to work out exactly can still be saved, with no numbers beside it`() {
        // Worth saving all the same: refusing it would be the graph's limit
        // deciding what somebody may write down (`openspec/specs/outcome-graph/design.adoc`).
        val presenter = show()

        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("300d20 * 300d20")

        compose.waitUntil(PATIENCE) { presenter.state.formula.isNotBlank() }
        assertNull(presenter.state.odds)
        compose.onNodeWithTag(EditorTestTags.ODDS).assertDoesNotExist()
        compose.onNodeWithTag(FormulaTestTags.ERROR).assertDoesNotExist()
        compose.onNodeWithTag(EditorTestTags.SAVE).assertIsEnabled()
    }

    private fun given(vararg rolls: SavedRoll) {
        runBlocking { rolls.forEach { repository.save(it) } }
    }

    /** One of the picker's three sliders, dragged to a value. */
    private fun slide(tag: String, to: Float) =
        compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.SetProgress) { it(to) }

    @Test
    fun `two new rolls made without being told an id do not collide`() {
        // Every other test here hands in an id so it can assert on one. That left
        // the generator the app actually ships with — the only one a player ever
        // meets — never once run.
        val first = presenterWithRealIds().apply { formula("2d6") }.asRoll()
        val second = presenterWithRealIds().apply { formula("2d6") }.asRoll()

        assertNotEquals("two new rolls were given the same id", first.id, second.id)
        assertTrue("an id that is not there is not an id", first.id.isNotBlank())
    }

    @Test
    fun `a new roll can arrive with its formula already typed`() {
        // What the outcome graph's "Save as roll" carries: somebody who has been
        // reading a formula's odds should not have to type it again.
        val presenter = show(startingFormula = "2d6 + 3")

        compose.waitUntil(PATIENCE) { presenter.state.loaded }

        assertEquals("2d6 + 3", presenter.state.formula)
        compose.onNodeWithTag(FormulaTestTags.FIELD).assertTextContains("2d6 + 3", substring = true)
    }

    @Test
    fun `an existing roll opens on its own formula, and there is no other it could open on`() {
        // A link that carried a formula into an existing roll would edit somebody's
        // saved roll by being followed. `Editing` makes that unsayable rather than
        // forbidden: `Existing` has no formula to carry. This asserts the
        // behaviour that falls out of it — the helper below is handed both and the
        // type takes only one.
        given(SavedRoll(id = "fireball", groupId = SavedRollGroup.UNFILED_ID, name = "Fireball", formula = "8d6"))
        val presenter = show(editing = "fireball", startingFormula = "1d4")

        compose.waitUntil(PATIENCE) { presenter.state.loaded }

        assertEquals("8d6", presenter.state.formula)
    }

    @Test
    fun `a formula arriving with a new roll is checked like any other`() {
        // It goes through the same live validation the field does, so the odds
        // appear and a bad one says so rather than waiting for a keystroke.
        val presenter = show(startingFormula = "this is not a formula")

        compose.waitUntil(PATIENCE) { presenter.state.loaded }
        compose.waitUntil(PATIENCE) { presenter.state.error != null }

        compose.onNodeWithTag(FormulaTestTags.ERROR).assertIsDisplayed()
    }

    /** An editor with the id generator the app ships with, rather than a fixed one. */
    private fun presenterWithRealIds() = EditorPresenter(
        library = library,
        catalog = DiceCatalog.of(listOf(BuiltinDiceSet.set)),
        scope = scope,
    )

    @Suppress("LongParameterList")
    private fun show(
        editing: String? = null,
        startingFormula: String = "",
        lastRolled: String = "",
        onDone: () -> Unit = {},
        onRollNow: (String) -> Unit = {},
        onUp: () -> Unit = {},
    ): EditorPresenter {
        val presenter =
            EditorPresenter(
                library = library,
                catalog = DiceCatalog.of(listOf(BuiltinDiceSet.set)),
                scope = scope,
                ids = { "made-up" },
                opening = editing?.let(Editing::Existing) ?: Editing.New(startingFormula),
                lastRolled = { lastRolled },
            )
        val groups =
            GroupPresenter(
                library = library,
                catalog =
                DiceCatalog.of(
                    listOf(BuiltinDiceSet.set),
                ),
                scope = scope,
                unfiledName = "Unfiled",
                ids = {
                    "new-group"
                },
            )
        compose.setContent {
            EditorScreen(
                presenter = presenter,
                groups = groups,
                onDone = onDone,
                onRollNow = onRollNow,
                onUp = onUp,
            )
        }
        return presenter
    }

    /**
     * Waits for the write to land.
     *
     * The editor writes on its own scope and the database answers on its own
     * executor, so "saved" arrives a moment after the press — on a phone that is
     * imperceptible, and in a test it is this.
     */
    private fun EditorPresenter.written() {
        compose.waitUntil(PATIENCE) { state.saved || state.gone }
    }

    private companion object {
        const val NOW = 1_000L
        const val PATIENCE = 2_000L
        const val UNFILED = SavedRollGroup.UNFILED_ID
    }
}
