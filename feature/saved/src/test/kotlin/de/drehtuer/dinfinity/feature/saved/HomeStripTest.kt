package de.drehtuer.dinfinity.feature.saved

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.dinfinity.core.model.SavedRoll
import de.drehtuer.dinfinity.core.model.SavedRollGroup
import de.drehtuer.dinfinity.core.model.SavedRollSource
import de.drehtuer.dinfinity.core.model.TablePin
import de.drehtuer.dinfinity.core.notation.DiceCatalog
import de.drehtuer.dinfinity.data.SavedRollGroupRepository
import de.drehtuer.dinfinity.data.SavedRollLibrary
import de.drehtuer.dinfinity.data.SavedRollRepository
import de.drehtuer.dinfinity.data.db.DInfinityDatabase
import de.drehtuer.dinfinity.dicesets.builtin.BuiltinDiceSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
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
 * The active group's saved rolls, on the tray
 * (`design/dInfinity.dc.html`, option 9a).
 *
 * The strip is handed to the roll screen as a slot, so these are tests of the
 * strip on its own — which is also the only way to test it without a GPU and a
 * physics engine in the room.
 */
@RunWith(RobolectricTestRunner::class)
class HomeStripTest {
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
        repository = SavedRollRepository(database)
        groupRepository = SavedRollGroupRepository(database)
        library = SavedRollLibrary(repository, groupRepository)
    }

    @After
    fun close() {
        scope.cancel()
        database.close()
    }

    @Test
    fun `the rolls of the active group are on the tray`() {
        given(roll("fireball", name = "Fireball", formula = "8d6 [Fire]"))
        show()

        compose.onNodeWithTag(HomeStripTestTags.tileOf("fireball")).assertTextContains("Fireball", substring = true)
        compose.onNodeWithTag(HomeStripTestTags.tileOf("fireball")).assertTextContains("8d6 [Fire]", substring = true)
    }

    @Test
    fun `a tap fills the field, exactly as the saved-rolls list does`() {
        // It used to throw as well, which made the strip the one control in the
        // app that rolled without a hand. The throw is the shake that follows
        // (`openspec/specs/shake-input/design.adoc`, "Starting a roll").
        given(roll("fireball", formula = "8d6"))
        val picked = mutableListOf<Pair<String, SavedRollSource>>()
        show(onPick = { formula, source -> picked += formula to source })

        compose.onNodeWithTag(HomeStripTestTags.tileOf("fireball")).performClick()

        // The source carries no pin: a roll pinned to nothing anywhere lands on
        // the app's own table, and `null` rather than a table nobody chose is how
        // that is said — which table the app is set to is the roll screen's to
        // know (`RollWiring`).
        assertEquals(listOf("8d6" to SavedRollSource("fireball", SavedRollGroup.UNFILED_ID, tablePin = null)), picked)
    }

    @Test
    fun `a tile wears the roll's own mark, and a tile without one wears the dot`() {
        given(roll("fireball").copy(icon = "🔥"), roll("plain"))

        show()

        compose.onNodeWithTag(HomeStripTestTags.tileOf("fireball")).assertTextContains("🔥", substring = true)
        compose.onNodeWithTag(HomeStripTestTags.tileOf("plain")).assertTextContains("●", substring = true)
    }

    @Test
    fun `and says so, rather than telling a screen reader it rolls`() {
        // The label was "Roll Fireball" while the tap threw. A label that
        // promises a throw and fills a field is worse than no label at all
        // (`docs/architecture.adoc`, "Accessibility").
        given(roll("fireball", name = "Fireball"))
        show()

        compose
            .onNodeWithTag(HomeStripTestTags.tileOf("fireball"))
            .assert(hasClickLabel("Put Fireball in the formula"))
    }

    @Test
    fun `a tap says which roll it was, not only what to throw`() {
        // Without it every throw is recorded as belonging to nothing, and the
        // saved-roll statistics screen can never have anything on it
        // (`openspec/specs/statistics/design.adoc`, per saved roll and per group).
        runBlocking { groupRepository.save(SavedRollGroup(id = "thorin", name = "Thorin")) }
        given(roll("fireball", groupId = "thorin", formula = "8d6"))
        val thrown = mutableListOf<Pair<String, SavedRollSource>>()
        show(
            onPick = { formula, source -> thrown += formula to source },
            activeGroupId = "thorin",
        )

        compose.onNodeWithTag(HomeStripTestTags.tileOf("fireball")).performClick()

        assertEquals(listOf("8d6" to SavedRollSource("fireball", "thorin")), thrown)
    }

    @Test
    fun `a tap carries the table the roll is pinned to`() {
        // The tray does not know what a saved roll is, so the pin that wins is
        // decided here — where the roll and its group are both in hand — and the
        // throw carries the answer (`openspec/specs/tables/design.adoc`, "Selecting a table").
        given(roll("fireball", formula = "8d6").copy(tablePin = TablePin("builtin", "felt-black")))
        val thrown = mutableListOf<Pair<String, SavedRollSource>>()
        show(onPick = { formula, source -> thrown += formula to source })

        compose.onNodeWithTag(HomeStripTestTags.tileOf("fireball")).performClick()

        assertEquals(TablePin("builtin", "felt-black"), thrown.single().second.tablePin)
    }

    @Test
    fun `a roll with no pin of its own takes its group's`() {
        runBlocking {
            groupRepository.save(
                SavedRollGroup(id = "strahd", name = "Curse of Strahd", tablePin = TablePin("brass", "oak")),
            )
        }
        given(roll("fireball", groupId = "strahd", formula = "8d6"))
        val thrown = mutableListOf<Pair<String, SavedRollSource>>()
        show(onPick = { formula, source -> thrown += formula to source }, activeGroupId = "strahd")

        compose.onNodeWithTag(HomeStripTestTags.tileOf("fireball")).performClick()

        assertEquals(TablePin("brass", "oak"), thrown.single().second.tablePin)
    }

    @Test
    fun `a tap counts as a use, so the strip reorders itself over time`() {
        given(roll("fireball"))
        show()

        compose.onNodeWithTag(HomeStripTestTags.tileOf("fireball")).performClick()

        compose.waitUntil(PATIENCE) { (runBlocking { repository.byId("fireball") }?.useCount ?: 0) == 1 }
    }

    @Test
    fun `a long press edits it, and does not also fill the field`() {
        given(roll("fireball"))
        val thrown = mutableListOf<String>()
        val edited = mutableListOf<String>()
        show(onPick = { formula, _ -> thrown += formula }, onEdit = edited::add)

        compose.onNodeWithTag(HomeStripTestTags.tileOf("fireball")).performTouchInput { longClick() }

        assertEquals(emptyList<String>(), thrown)
        assertEquals(listOf("fireball"), edited)
    }

    @Test
    fun `an empty group still invites the first save`() {
        // A strip that vanished when there was nothing in it would never tell
        // anybody saved rolls exist.
        show()

        compose.onNodeWithTag(HomeStripTestTags.NEW).assertIsDisplayed()
        compose.onNodeWithTag(HomeStripTestTags.NEW).assertTextContains("Save a roll", substring = true)
    }

    @Test
    fun `once there are rolls the invitation is just another way to add one`() {
        given(roll("fireball"))
        show()

        compose.onNodeWithTag(HomeStripTestTags.NEW).performScrollTo().assertTextContains("New", substring = true)
    }

    @Test
    fun `the invitation asks for a new roll`() {
        var asked = false
        show(onNew = { asked = true })

        compose.onNodeWithTag(HomeStripTestTags.NEW).performClick()

        assertTrue(asked)
    }

    @Test
    fun `only the active group is on the strip`() {
        runBlocking { groupRepository.save(SavedRollGroup(id = "thorin", name = "Thorin")) }
        given(roll("axe", groupId = "thorin"), roll("loose"))
        show()

        // The screen opens on Unfiled, which is the active group until one is
        // chosen on the saved-rolls screen.
        compose.onNodeWithTag(HomeStripTestTags.tileOf("loose")).assertIsDisplayed()
        compose.onNodeWithTag(HomeStripTestTags.tileOf("axe")).assertDoesNotExist()
    }

    @Test
    fun `a roll whose dice are gone is marked rather than hidden`() {
        // Marked, not removed and not disabled: the set may be re-installed
        // tomorrow, and a tile that vanished would take the roll with it. Tapping
        // it puts the formula in the field, where the error is. It does not fall
        // back — a set reference gets no substitute (`SavedFormulaTest`).
        given(roll("brass", formula = "brass:1d20"))
        show()

        compose
            .onNodeWithTag(HomeStripTestTags.noteOf("brass"), useUnmergedTree = true)
            .assertTextContains("dice missing", substring = true)
    }

    @Test
    fun `a tile is the size the prototype draws it`() {
        // `width:128px;height:96px`, the same for every tile whatever its name is
        // as long as (`design/dInfinityPhone.dc.html`, the tray's saved-roll
        // strip). A row of cards of different heights is not a row of cards.
        given(
            roll("short", name = "Ax"),
            roll("long", name = "Thorin's inherited ancestral longsword"),
        )

        show()

        listOf("short", "long").forEach { id ->
            compose
                .onNodeWithTag(HomeStripTestTags.tileOf(id))
                .assertWidthIsEqualTo(128.dp)
                .assertHeightIsEqualTo(96.dp)
        }
    }

    @Test
    fun `nothing is drawn at all until the database has answered`() {
        // An empty strip that fills in a frame later is the tray jumping as it
        // opens, on the one screen where that is most visible.
        val presenter =
            SavedPresenter(
                library = library,
                catalog = DiceCatalog.of(listOf(BuiltinDiceSet.set)),
                scope = CoroutineScope(Dispatchers.Unconfined),
                unfiledName = "Unfiled",
            )
        compose.setContent { if (!presenter.state.loaded) HomeStrip(presenter = presenter) }

        // Before the flow has answered there is no strip; the assertion is about
        // the guard, and the presenter is left un-awaited on purpose.
        compose.onNodeWithTag(HomeStripTestTags.STRIP).assertDoesNotExist()
    }

    @Test
    fun `the strip itself draws nothing while the database has not answered`() {
        // The presenter's scope never runs, so the answer cannot have arrived — and
        // the guard being asserted is the strip's own.
        val presenter =
            SavedPresenter(
                library = library,
                catalog = DiceCatalog.of(listOf(BuiltinDiceSet.set)),
                scope = CoroutineScope(NeverRuns),
                unfiledName = "Unfiled",
            )

        compose.setContent { HomeStrip(presenter = presenter) }

        compose.onNodeWithTag(HomeStripTestTags.STRIP).assertDoesNotExist()
        compose.onNodeWithTag(HomeStripTestTags.NEW).assertDoesNotExist()
    }

    private fun given(vararg rolls: SavedRoll) {
        runBlocking {
            groupRepository.ensureUnfiled("Unfiled")
            rolls.forEach { repository.save(it) }
        }
    }

    private fun show(
        onPick: (String, SavedRollSource) -> Unit = { _, _ -> },
        onEdit: (String) -> Unit = {},
        onNew: () -> Unit = {},
        activeGroupId: String = SavedRollGroup.UNFILED_ID,
    ) {
        val presenter =
            SavedPresenter(
                library = library,
                catalog = DiceCatalog.of(listOf(BuiltinDiceSet.set)),
                scope = scope,
                unfiledName = "Unfiled",
                activeGroupId = activeGroupId,
            )
        compose.setContent {
            HomeStrip(presenter = presenter, onPick = onPick, onEdit = onEdit, onNew = onNew)
        }
        compose.waitUntil(PATIENCE) { presenter.state.loaded }
    }

    private fun roll(
        id: String,
        groupId: String = SavedRollGroup.UNFILED_ID,
        name: String = id,
        formula: String = "1d20",
    ) = SavedRoll(id = id, groupId = groupId, name = name, formula = formula)

    private companion object {
        const val PATIENCE = 2_000L
    }
}

/**
 * What the label on a tap says, which is the only thing a screen reader has
 * to go on before it commits to one.
 */
private fun hasClickLabel(label: String): SemanticsMatcher = SemanticsMatcher("click label is \"$label\"") { node ->
    node.config.getOrNull(SemanticsActions.OnClick)?.label == label
}
