package de.drehtuer.dinfinity.feature.saved

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.dinfinity.core.model.SavedRoll
import de.drehtuer.dinfinity.core.model.SavedRollGroup
import de.drehtuer.dinfinity.core.notation.DiceCatalog
import de.drehtuer.dinfinity.data.SavedRollGroupRepository
import de.drehtuer.dinfinity.data.SavedRollLibrary
import de.drehtuer.dinfinity.data.SavedRollRepository
import de.drehtuer.dinfinity.data.db.DInfinityDatabase
import de.drehtuer.dinfinity.dicesets.builtin.BuiltinDiceSet
import de.drehtuer.dinfinity.ui.common.TOUCH_TARGET
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Named formulas, rolled with one tap
 * (`design/dInfinity.dc.html`, options 1o, 9b and 9d).
 *
 * Against a real database rather than a fake repository: the ordering — the
 * thing a player notices most about this screen — is SQL, and a fake would be
 * asserting that the test's own `sortedBy` works.
 */
@RunWith(RobolectricTestRunner::class)
class SavedScreenTest {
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
    fun `a group with nothing in it says so, and offers the way out of that`() {
        show()

        compose.onNodeWithTag(SavedTestTags.EMPTY).assertIsDisplayed()
        compose.onNodeWithTag(SavedTestTags.LIST).assertDoesNotExist()
    }

    @Test
    fun `every roll in the group is listed with its formula`() {
        given(roll("fireball", name = "Fireball", formula = "8d6 [Fire]"))

        show()

        compose.onNodeWithTag(SavedTestTags.rollOf("fireball")).assertTextContains("Fireball", substring = true)
        compose.onNodeWithTag(SavedTestTags.rollOf("fireball")).assertTextContains("8d6 [Fire]", substring = true)
    }

    @Test
    fun `no row wears a star, because there is no pinning left to show`() {
        // The design took the favourite flag out in the pass of 2026-09-17: a
        // favourite and a roll dragged to the top were solving the same problem
        // twice (`openspec/specs/saved-rolls/design.adoc`, "Saved rolls").
        given(roll("fireball", name = "Fireball"), roll("plain", name = "Magic missile"))

        show()

        compose.onNodeWithTag(SavedTestTags.rollOf("fireball")).assertTextContains("Fireball", substring = true)
        compose.onNodeWithTag(SavedTestTags.rollOf("fireball")).assert(hasText("★", substring = true).not())
    }

    @Test
    fun `every row carries a grip, and it is a target a thumb can hit`() {
        given(roll("fireball", name = "Fireball"))

        show()

        val grip = compose.onNodeWithTag(SavedTestTags.gripOf("fireball"), useUnmergedTree = true)
        grip.assertContentDescriptionEquals("Reorder Fireball")
        grip.assertWidthIsAtLeast(TOUCH_TARGET)
        grip.assertHeightIsAtLeast(TOUCH_TARGET)
    }

    @Test
    fun `the grip moves a row without a drag, for somebody who cannot drag one`() {
        // The same move by the route a screen reader has. A list that can only be
        // ordered by dragging is a list TalkBack cannot order at all
        // (`docs/architecture.adoc`, "Accessibility").
        given(roll("first"), roll("second"), roll("third"))
        show()

        compose
            .onNodeWithTag(SavedTestTags.gripOf("third"), useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsActions.CustomActions]
            .first { action -> action.label == "Move up" }
            .action()
        compose.waitForIdle()

        assertEquals(
            listOf("first", "third", "second"),
            runBlocking { repository.inGroup(SavedRollGroup.UNFILED_ID).first() }.map { it.id },
        )
    }

    @Test
    fun `the grip's other action moves a row down, and is written down too`() {
        // The half of the pair a screen reader reaches for at the top of a list.
        // Only "Move up" was ever pressed, so a "Move down" stepping the wrong way
        // would have gone unnoticed.
        given(roll("first"), roll("second"), roll("third"))
        show()

        compose
            .onNodeWithTag(SavedTestTags.gripOf("first"), useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsActions.CustomActions]
            .first { action -> action.label == "Move down" }
            .action()
        compose.waitForIdle()

        assertEquals(
            listOf("second", "first", "third"),
            runBlocking { repository.inGroup(SavedRollGroup.UNFILED_ID).first() }.map { it.id },
        )
    }

    @Test
    fun `a drag down the grip reorders the list and writes it down`() {
        given(roll("first"), roll("second"), roll("third"))
        show()
        val row =
            compose
                .onNodeWithTag(SavedTestTags.rollOf("first"))
                .fetchSemanticsNode()
                .size.height
                .toFloat()

        compose.onNodeWithTag(SavedTestTags.gripOf("first"), useUnmergedTree = true).performTouchInput {
            down(center)
            // Two rows down, in steps, the way a finger arrives rather than teleports.
            moveBy(Offset(0f, row))
            moveBy(Offset(0f, row))
            up()
        }

        assertEquals(
            listOf("second", "third", "first"),
            runBlocking { repository.inGroup(SavedRollGroup.UNFILED_ID).first() }.map { it.id },
        )
    }

    @Test
    fun `a row held at the bottom edge scrolls the list and goes further than it showed`() {
        // Thirty rows are more than a screen; the last one starts out of sight.
        val ids = (1..LONG_LIST).map { "roll$it" }
        given(*ids.map { roll(it) }.toTypedArray())
        show()
        compose.onNodeWithTag(SavedTestTags.rollOf(ids.last())).assertDoesNotExist()

        holdAt(ids.first(), edge = Edge.BOTTOM)

        compose.onNodeWithTag(SavedTestTags.rollOf(ids.last())).assertExists()
        val order = runBlocking { repository.inGroup(SavedRollGroup.UNFILED_ID).first() }.map { it.id }
        // The row went where only a scroll could have taken it: past every row the
        // list showed when the drag began.
        assertTrue(
            "first went to ${order.indexOf(ids.first())}",
            order.indexOf(ids.first()) > LONG_LIST / 2,
        )
        assertEquals(ids.drop(1) + ids.first(), order)
    }

    @Test
    fun `a row held at the top edge scrolls the list up and lands at the top`() {
        val ids = (1..LONG_LIST).map { "roll$it" }
        given(*ids.map { roll(it) }.toTypedArray())
        show()
        compose.onNodeWithTag(SavedTestTags.LIST).performScrollToIndex(LONG_LIST - 1)
        compose.waitForIdle()

        holdAt(ids.last(), edge = Edge.TOP)

        val order = runBlocking { repository.inGroup(SavedRollGroup.UNFILED_ID).first() }.map { it.id }
        assertEquals(listOf(ids.last()) + ids.dropLast(1), order)
    }

    @Test
    fun `a row picked up at the edge does not move the list by being picked up`() {
        // The last row shown sits in the bottom band; picking it up and putting it
        // down again, without moving towards the edge, leaves everything alone.
        val ids = (1..LONG_LIST).map { "roll$it" }
        given(*ids.map { roll(it) }.toTypedArray())
        show()
        val list = compose.onNodeWithTag(SavedTestTags.LIST).fetchSemanticsNode().boundsInRoot
        val band = with(compose.density) { SavedEdgeScroll.ZONE_DP.dp.toPx() }
        val lowest =
            ids.first { id ->
                compose
                    .onAllNodesWithTag(SavedTestTags.gripOf(id), useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .any { it.boundsInRoot.center.y in (list.bottom - band)..list.bottom }
            }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag(SavedTestTags.gripOf(lowest), useUnmergedTree = true).performTouchInput {
            down(center)
            // Past the touch slop, and away from the edge, so it is a drag.
            moveBy(Offset(0f, -viewConfiguration.touchSlop - 2f))
        }
        hold()
        compose.onNodeWithTag(SavedTestTags.gripOf(lowest), useUnmergedTree = true).performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()

        compose.onNodeWithTag(SavedTestTags.rollOf(ids.last())).assertDoesNotExist()
    }

    private enum class Edge { TOP, BOTTOM }

    /**
     * [HOLD_MILLIS] of frames with the finger still down, letting the main
     * thread catch up between them: a state written by the gesture reaches a
     * `snapshotFlow` through a message on it, which a clock advanced in one go
     * would never let run.
     */
    private fun hold() {
        repeat((HOLD_MILLIS / FRAME_MILLIS).toInt()) {
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(FRAME_MILLIS)
        }
    }

    /**
     * Picks up [id] by its grip, carries it to just inside [edge] of the list in
     * steps, holds it there for [HOLD_MILLIS] of frames and lets go.
     */
    private fun holdAt(id: String, edge: Edge) {
        val list = compose.onNodeWithTag(SavedTestTags.LIST).fetchSemanticsNode().boundsInRoot
        val grip = compose.onNodeWithTag(SavedTestTags.gripOf(id), useUnmergedTree = true)
        val from =
            grip
                .fetchSemanticsNode()
                .boundsInRoot.center.y
        val to = if (edge == Edge.BOTTOM) list.bottom - 1f else list.top + 1f
        // The frames are the test's to hand out: the list scrolls once a frame
        // for as long as the finger is held, which would never let an
        // automatically advancing clock call the screen idle.
        compose.mainClock.autoAdvance = false
        grip.performTouchInput {
            down(center)
            repeat(STEPS) { moveBy(Offset(0f, (to - from) / STEPS)) }
        }
        hold()
        // The row is the one under the finger now, wherever the list has got to.
        compose.onNodeWithTag(SavedTestTags.gripOf(id), useUnmergedTree = true).performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun `a tap rolls it`() {
        given(roll("fireball"))
        val rolled = mutableListOf<String>()
        show(onRoll = { rolled += it.roll.id })

        compose.onNodeWithTag(SavedTestTags.rollOf("fireball")).performClick()

        assertEquals(listOf("fireball"), rolled)
    }

    @Test
    fun `a long press edits it, and is not also a tap`() {
        // The two do different things, so a press that counted as both would edit
        // a roll and throw it at the same time.
        given(roll("fireball"))
        val rolled = mutableListOf<String>()
        val edited = mutableListOf<String>()
        show(onRoll = { rolled += it.roll.id }, onEdit = { edited += it.roll.id })

        compose.onNodeWithTag(SavedTestTags.rollOf("fireball")).performTouchInput { longClick() }

        assertEquals(emptyList<String>(), rolled)
        assertEquals(listOf("fireball"), edited)
    }

    @Test
    fun `a roll whose dice are gone says so rather than failing when thrown`() {
        // The set may be installed again tomorrow, so the roll is neither deleted
        // nor rewritten (`openspec/specs/dice-notation/design.adoc`).
        given(roll("brass", formula = "brass:1d20"))

        show()

        compose.onNodeWithTag(SavedTestTags.brokenOf("brass"), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `a roll that still resolves says nothing about its dice`() {
        given(roll("fireball", formula = "8d6"))

        show()

        compose.onNodeWithTag(SavedTestTags.brokenOf("fireball"), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `the switcher lists every group with how much is in it`() {
        runBlocking {
            groupRepository.save(SavedRollGroup(id = "dnd", name = "D&D"))
            groupRepository.save(SavedRollGroup(id = "thorin", name = "Thorin", parentId = "dnd"))
        }
        given(roll("axe", groupId = "thorin"))
        show()

        compose.onNodeWithTag(SavedTestTags.SWITCHER).performClick()

        compose.onNodeWithTag(SavedTestTags.groupOf("thorin")).assertTextContains("1 roll", substring = true)
        // A child is drawn under its parent's name rather than indented: an indent
        // is a tree control waiting to happen, and there is no tree.
        compose.onNodeWithTag(SavedTestTags.groupOf("thorin")).assertTextContains("D&D", substring = true)
    }

    /**
     * The export mark and the group's **…** are single glyphs: a picture to a
     * screen reader, and a target the size of one character to a thumb
     * (`docs/architecture.adoc`, "Accessibility").
     */
    @Test
    fun `the controls drawn as one character are labelled and big enough to press`() {
        runBlocking { groupRepository.save(SavedRollGroup(id = "thorin", name = "Thorin")) }
        given(roll("axe", groupId = "thorin"))
        show()

        compose.onNodeWithTag(ExportTestTags.OPEN).assertContentDescriptionEquals("Collections: export or import")
        compose.onNodeWithTag(ExportTestTags.OPEN).assertWidthIsAtLeast(TOUCH_TARGET)
        compose.onNodeWithTag(ExportTestTags.OPEN).assertHeightIsAtLeast(TOUCH_TARGET)

        compose.onNodeWithTag(SavedTestTags.SWITCHER).performClick()

        compose.onNodeWithTag(GroupTestTags.editOf("thorin")).assertContentDescriptionEquals("Edit the group Thorin")
        compose.onNodeWithTag(GroupTestTags.editOf("thorin")).assertWidthIsAtLeast(TOUCH_TARGET)
        compose.onNodeWithTag(GroupTestTags.editOf("thorin")).assertHeightIsAtLeast(TOUCH_TARGET)
    }

    @Test
    fun `choosing a group shows that group's rolls and nothing else`() {
        runBlocking { groupRepository.save(SavedRollGroup(id = "thorin", name = "Thorin")) }
        given(roll("axe", groupId = "thorin"), roll("loose"))
        val opened = mutableListOf<String>()
        show(onActiveGroup = opened::add)

        compose.onNodeWithTag(SavedTestTags.SWITCHER).performClick()
        compose.onNodeWithTag(SavedTestTags.groupOf("thorin")).performClick()

        compose.onNodeWithTag(SavedTestTags.rollOf("axe")).assertIsDisplayed()
        compose.onNodeWithTag(SavedTestTags.rollOf("loose")).assertDoesNotExist()
        assertEquals(listOf("thorin"), opened)
    }

    @Test
    fun `the group name opens the switcher and a second tap puts it away`() {
        // The arrow beside the name is the only thing that says which of the two
        // a tap will do.
        runBlocking { groupRepository.save(SavedRollGroup(id = "thorin", name = "Thorin")) }
        given(roll("loose"))
        show()

        compose.onNodeWithTag(SavedTestTags.SWITCHER).performClick()
        compose.onNodeWithTag(SavedTestTags.SWITCHER).assertTextContains("▴", substring = true)
        compose.onNodeWithTag(SavedTestTags.groupOf("thorin")).assertIsDisplayed()

        compose.onNodeWithTag(SavedTestTags.SWITCHER).performClick()

        compose.onNodeWithTag(SavedTestTags.SWITCHER).assertTextContains("▾", substring = true)
        compose.onNodeWithTag(SavedTestTags.groupOf("thorin")).assertDoesNotExist()
    }

    @Test
    fun `a long press on a group in the switcher opens it for editing rather than opening it`() {
        // The same gesture a roll's row has: a tap is the everyday thing, a long
        // press is the change.
        runBlocking { groupRepository.save(SavedRollGroup(id = "thorin", name = "Thorin")) }
        given(roll("axe", groupId = "thorin"), roll("loose"))
        val opened = mutableListOf<String>()
        show(onActiveGroup = opened::add)
        compose.onNodeWithTag(SavedTestTags.SWITCHER).performClick()

        compose.onNodeWithTag(SavedTestTags.groupOf("thorin")).performTouchInput { longClick() }

        compose.onNodeWithTag(GroupTestTags.SHEET).assertIsDisplayed()
        compose.onNodeWithTag(GroupTestTags.NAME).assertTextContains("Thorin", substring = true)
        assertEquals("a long press also opened the group", emptyList<String>(), opened)
    }

    @Test
    fun `a roll wears its own mark, and one with none wears the dot`() {
        given(roll("fireball").copy(icon = "🔥"), roll("plain"))

        show()

        compose.onNodeWithTag(SavedTestTags.rollOf("fireball")).assertTextContains("🔥", substring = true)
        compose.onNodeWithTag(SavedTestTags.rollOf("plain")).assertTextContains("●", substring = true)
    }

    @Test
    fun `a new roll is asked for from the bar and from an empty group alike`() {
        // The empty group's button is the one somebody meets first; the bar's is
        // the one they use ever after. Neither may be a button that does nothing.
        var asked = 0
        show(onNew = { asked++ })

        compose.onNodeWithTag(SavedTestTags.NEW).performClick()
        compose.onNodeWithText("New saved roll").performClick()

        assertEquals(2, asked)
    }

    @Test
    fun `rolling something does not move it, because the order is the player's`() {
        given(roll("first"), roll("second"), roll("third"))
        show()

        compose.onNodeWithTag(SavedTestTags.rollOf("third")).performClick()

        assertEquals(
            listOf("first", "second", "third"),
            runBlocking { repository.inGroup(SavedRollGroup.UNFILED_ID).first() }.map { it.id },
        )
    }

    private fun given(vararg rolls: SavedRoll) {
        runBlocking {
            groupRepository.ensureUnfiled("Unfiled")
            rolls.forEach { repository.save(it) }
        }
    }

    @Test
    fun `until the database has answered the bar names the screen, and nothing claims to be empty`() {
        // "Nothing saved yet" over a list that has not arrived is the app telling a
        // player their rolls are gone.
        val catalog = DiceCatalog.of(listOf(BuiltinDiceSet.set))
        val waiting = CoroutineScope(NeverRuns)
        val presenter = SavedPresenter(library, catalog, waiting, "Unfiled")
        val groups = GroupPresenter(library, catalog, waiting, "Unfiled")

        compose.setContent { SavedScreen(presenter = presenter, groups = groups) }

        compose.onNodeWithTag(SavedTestTags.SWITCHER).assertTextContains("Saved rolls", substring = true)
        compose.onNodeWithTag(SavedTestTags.EMPTY).assertDoesNotExist()
    }

    private fun show(
        onRoll: (SavedEntry) -> Unit = {},
        onEdit: (SavedEntry) -> Unit = {},
        onActiveGroup: (String) -> Unit = {},
        onNew: () -> Unit = {},
    ) {
        val presenter =
            SavedPresenter(
                library = library,
                catalog = DiceCatalog.of(listOf(BuiltinDiceSet.set)),
                scope = scope,
                unfiledName = "Unfiled",
                onActiveGroup = onActiveGroup,
            )
        val groups =
            GroupPresenter(
                library = library,
                catalog = DiceCatalog.of(listOf(BuiltinDiceSet.set)),
                scope = scope,
                unfiledName = "Unfiled",
            )
        compose.setContent {
            SavedScreen(presenter = presenter, groups = groups, onRoll = onRoll, onEdit = onEdit, onNew = onNew)
        }
    }

    private fun roll(
        id: String,
        groupId: String = SavedRollGroup.UNFILED_ID,
        name: String = id,
        formula: String = "1d20",
    ) = SavedRoll(id = id, groupId = groupId, name = name, formula = formula)

    private companion object {
        const val NOW = 1_000L
        const val LONG_LIST = 30
        const val STEPS = 10
        const val HOLD_MILLIS = 6_000L
        const val FRAME_MILLIS = 16L
    }
}
