package de.drehtuer.dinfinity.feature.roll

import android.os.Looper
import android.view.Surface
import de.drehtuer.dinfinity.core.model.Rounding
import de.drehtuer.dinfinity.core.model.SavedRollSource
import de.drehtuer.dinfinity.core.model.TableLook
import de.drehtuer.dinfinity.core.model.TablePin
import de.drehtuer.dinfinity.core.notation.DiceCatalog
import de.drehtuer.dinfinity.dicesets.builtin.BuiltinDiceSet
import de.drehtuer.dinfinity.render.filament.Tray
import de.drehtuer.dinfinity.render.filament.TrayView
import de.drehtuer.dinfinity.render.headless.BodyTransform
import de.drehtuer.dinfinity.render.headless.HeadlessRenderer
import de.drehtuer.dinfinity.render.headless.RenderFrame
import de.drehtuer.dinfinity.render.headless.Renderer
import de.drehtuer.dinfinity.render.headless.Rolls
import de.drehtuer.dinfinity.render.headless.WatchedRoll
import de.drehtuer.dinfinity.simulation.api.Impact
import de.drehtuer.dinfinity.simulation.api.Quaternion
import de.drehtuer.dinfinity.simulation.api.RestingPlace
import de.drehtuer.dinfinity.simulation.api.SettleRule
import de.drehtuer.dinfinity.simulation.api.ShakeSample
import de.drehtuer.dinfinity.simulation.api.SimulationOutcome
import de.drehtuer.dinfinity.simulation.api.TableGeometry
import de.drehtuer.dinfinity.simulation.api.ThrowSpec
import de.drehtuer.dinfinity.simulation.api.Vector3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/**
 * The screen's state, and the one thing about it that is not obvious: a roll
 * happens on another thread and has to come back.
 *
 * Robolectric because a presenter reaches the main looper to bring a result
 * home. Everything else it does is [RollMachine], which is tested without one.
 */
@RunWith(RobolectricTestRunner::class)
class RollPresenterTest {
    private val geometry = TableGeometry.referenceDevice()
    private val table = TableLook(id = "plain", name = "Plain")
    private val oak = TableLook(id = "oak", name = "Oak")
    private val catalog = DiceCatalog.of(listOf(BuiltinDiceSet.set))

    @Test
    fun `a throw goes to the tray and the result comes back to the screen`() {
        val rolls = RecordingRolls(faces = mapOf(0 to 5, 1 to 5, 2 to 5))
        val presenter = presenter(rolls)

        presenter.type("3d6")
        presenter.roll()

        assertEquals("the throw never reached the tray", 1, rolls.started.size)
        assertEquals(
            3,
            rolls.started
                .single()
                .dice.size,
        )
        val settled = presenter.state as RollState.Settled
        assertEquals("three sixes", 18L, settled.result.total)
    }

    @Test
    fun `an exploding die is thrown into the tray the player is watching`() {
        // It used to be simulated into a tray nobody was looking at: a real throw,
        // in a world of its own, that the player never saw
        // (`openspec/specs/dice-notation/design.adoc`, "Evaluation", step 5).
        val rolls = RecordingRolls(faces = mapOf(0 to 5), then = listOf(mapOf(0 to 0)))
        val presenter = presenter(rolls)

        presenter.type("1d6!")
        presenter.roll()

        // The six earns a throw; it does not take one. Nothing more reaches the
        // tray until a hand asks for it.
        assertEquals("the app threw the earned die by itself", 1, rolls.started.size)
        assertTrue("the screen did not ask for a shake", presenter.state is RollState.ShakeAgain)

        presenter.roll()

        assertEquals("the die the six called for never reached the tray", 2, rolls.started.size)
        val added = rolls.started.last()
        assertEquals("an added throw is one die", 1, added.dice.size)
        assertEquals("it was thrown into an empty tray", 1, added.among.size)
        assertEquals("a six and then a one", 7L, (presenter.state as RollState.Settled).result.total)
    }

    @Test
    fun `a roll that is still adding dice has not landed yet`() {
        // The screen goes on saying "Rolling…" between the six and the die it
        // called for, because that is one roll and it is not over.
        val rolls = RecordingRolls(faces = mapOf(0 to 5), landImmediately = false)
        val presenter = presenter(rolls)

        presenter.type("1d6!")
        presenter.roll()

        assertTrue(presenter.state is RollState.Rolling)
    }

    @Test
    fun `a roll that adds dice is written down once, when the last of them lands`() {
        val written = mutableListOf<FinishedThrow>()
        val rolls = RecordingRolls(faces = mapOf(0 to 5), then = listOf(mapOf(0 to 5), mapOf(0 to 0)))
        val presenter = presenter(rolls, { written += it })

        presenter.type("1d6!")
        // One shake per throw the chain earns, which is what a player does: the
        // six earns a throw, that throw is another six and earns one more.
        presenter.roll()
        presenter.roll()
        presenter.roll()

        assertEquals("a roll was recorded once per throw it took", 1, written.size)
        assertEquals("a six, a six and a one", 13L, written.single().result.total)
        assertEquals("the record is the throw that started it", rolls.started.first(), written.single().thrown)
    }

    @Test
    fun `the same seed gives the same total whether anybody is watching or not`() {
        // Power-saving mode is not a second implementation. A renderer is a
        // passive observer with no method that returns anything, so it cannot
        // reach a die — and an exploding chain asks for its dice in the same order
        // and throws them with the same seeds either way
        // (`docs/architecture.adoc`, goal 1). The physics half of the claim is the
        // golden suite's, on a device; this is the half above it, which is where
        // an explosion is decided.
        val eyes = CountingRenderer()
        val watched = RecordingRolls(faces = mapOf(0 to 5, 1 to 0), then = listOf(mapOf(0 to 0)))
        val watching = presenter(watched, tray = DirectTray(watcher = eyes))
        watching.type("2d6!")
        watching.roll()
        watching.roll()

        val unwatched = RecordingRolls(faces = mapOf(0 to 5, 1 to 0), then = listOf(mapOf(0 to 0)))
        val alone = presenter(unwatched, tray = DirectTray())
        alone.type("2d6!")
        alone.roll()
        alone.roll()

        assertTrue("nobody drew the roll that was supposed to be watched", eyes.begun > 1)
        assertEquals("the two rolls did not even make the same throws", watched.started, unwatched.started)
        assertEquals(
            (watching.state as RollState.Settled).result.total,
            (alone.state as RollState.Settled).result.total,
        )
    }

    @Test
    fun `the screen says it is rolling while the dice are in the air`() {
        val rolls = RecordingRolls(faces = mapOf(0 to 0), landImmediately = false)
        val presenter = presenter(rolls)

        presenter.type("1d20")
        presenter.roll()

        assertTrue("the screen did not say the dice were in the air", presenter.state is RollState.Rolling)
    }

    @Test
    fun `a formula the table cannot hold never reaches the tray`() {
        val rolls = RecordingRolls(faces = emptyMap())
        val presenter = presenter(rolls)

        presenter.type("500d6")
        presenter.roll()

        assertTrue(presenter.state is RollState.TooMany)
        assertEquals("a refused roll opened a physics world", 0, rolls.started.size)
    }

    @Test
    fun `a shake with nothing typed throws nothing`() {
        val rolls = RecordingRolls(faces = emptyMap())
        val presenter = presenter(rolls)

        presenter.roll(shake = emptyList())

        assertEquals(RollState.Empty, presenter.state)
        assertEquals(0, rolls.started.size)
    }

    @Test
    fun `the field keeps what was typed`() {
        val presenter = presenter(RecordingRolls(faces = emptyMap()))

        presenter.type("2d20kh1")

        assertEquals("2d20kh1", presenter.text)
    }

    @Test
    fun `rolling again puts the total away and keeps the formula`() {
        val rolls = RecordingRolls(faces = mapOf(0 to 0))
        val presenter = presenter(rolls)
        presenter.type("1d20")
        presenter.roll()

        presenter.clear()

        assertTrue(presenter.state is RollState.Ready)
        assertEquals("1d20", presenter.text)
    }

    @Test
    fun `a shake throws again without the total having to be put away first`() {
        // A shake cannot press "Roll again" first. Before this, shaking after a
        // roll did nothing at all, which is what it looked like on the phone.
        val rolls = RecordingRolls(faces = mapOf(0 to 0))
        val presenter = presenter(rolls)
        presenter.type("1d20")
        presenter.roll()
        assertTrue(presenter.state is RollState.Settled)

        presenter.roll()

        assertEquals("a shake after a roll threw nothing", 2, rolls.started.size)
        assertTrue(presenter.state is RollState.Settled)
    }

    @Test
    fun `rounding again redraws the total without touching the dice`() {
        val rolls = RecordingRolls(faces = mapOf(0 to 6))
        val presenter = presenter(rolls)
        presenter.type("1d20 / 3")
        presenter.roll()

        presenter.round(Rounding.Up)

        val settled = presenter.state as RollState.Settled
        assertEquals("the dice were thrown again to change the rounding", 1, rolls.started.size)
        assertEquals(Rounding.Up, settled.rounding())
        assertEquals(3L, settled.result.total)
    }

    @Test
    fun `by default the result comes home on the thread the screen is read on`() {
        // The roll happens on the roll thread; Compose reads its state on the main
        // one. The default hand-off is a post to the main looper, and a result that
        // skipped it would be a race nobody sees until a phone is slow enough
        // (`docs/architecture.adoc`, "Threading").
        val rolls = RecordingRolls(faces = mapOf(0 to 0))
        val presenter =
            RollPresenter(
                machine = machine(),
                driver = DirectTray(),
                rolls = rolls,
            )

        presenter.type("1d20")
        presenter.roll()

        assertTrue("a result arrived before the main thread ran it", presenter.state is RollState.Rolling)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("the result never reached the screen", presenter.state is RollState.Settled)
    }

    @Test
    fun `the tray is told about the table before anything is thrown`() {
        // Otherwise the screen opens on a black rectangle and stays that way until
        // the first roll (`openspec/changes/`, Step 4.1).
        val tray = DirectTray()

        RollPresenter(
            machine = machine(),
            driver = tray,
            rolls = RecordingRolls(faces = emptyMap()),
            toTheScreen = { it() },
        )

        assertEquals(listOf(geometry to table), tray.tabled)
    }

    @Test
    fun `looking somewhere else is written down as well as told to the tray`() {
        // Both, in that order: the tray aims the camera, and what is written down
        // is where the next gesture carries on from ([DiceTray]).
        val tray = DirectTray()
        val presenter = presenterOn(tray)
        val closer = TrayView(zoom = 2.0, panAlongMm = 10.0)

        presenter.look(closer)

        assertEquals(closer, presenter.looking)
        assertEquals(listOf(closer), tray.looked)
    }

    @Test
    fun `a throw puts the camera back at the whole table`() {
        // The dice can land anywhere in it, so a throw is watched from all of it —
        // and a gesture that went on from the corner the last roll was read in is
        // the camera snapping the moment a finger lands ([DiceTray]).
        val tray = DirectTray()
        val presenter =
            RollPresenter(
                machine = machine(),
                driver = tray,
                rolls = RecordingRolls(faces = mapOf(0 to 5, 1 to 5)),
                toTheScreen = { it() },
            )
        presenter.look(TrayView(zoom = TrayView.CLOSEST, panAlongMm = 50.0))

        presenter.type("2d6")
        presenter.roll()

        assertEquals(TrayView.Whole, presenter.looking)
    }

    @Test
    fun `tapping a saved roll that pins a table puts that table under the dice`() {
        // The tray is built when the screen opens, so a pinned table has to reach
        // it afterwards or the dice land on one table and are drawn on another
        // (`openspec/specs/tables/design.adoc`, "Selecting a table").
        val tray = DirectTray()
        val presenter = presenterOn(tray)

        presenter.typeSaved("8d6", SavedRollSource("fireball", "thorin", TablePin("brass", "oak")))

        assertEquals(listOf(geometry to table, geometry to oak), tray.tabled)
    }

    @Test
    fun `the table chosen in the settings reaches a tray that opened before it was read`() {
        // A cold launch: the screen opens on the bundled table and the settings
        // arrive a moment later. Without being told, the tray stayed on the first
        // table until the first die was added.
        val tray = DirectTray()
        var chosen = table
        val presenter =
            RollPresenter(
                machine = RollMachine(catalog, geometry, look = {
                    chosen
                }, outside = Outside(seeds = { 1L }, clock = { 0L })),
                driver = tray,
                rolls = RecordingRolls(faces = emptyMap()),
                toTheScreen = { it() },
            )

        chosen = oak
        presenter.tableChosen()
        presenter.tableChosen()

        assertEquals(listOf(geometry to table, geometry to oak), tray.tabled)
    }

    @Test
    fun `sets read after the screen opened reach the chooser and the count`() {
        val presenter = presenterOn(DirectTray())
        assertEquals(1, presenter.choosableSets.size)

        presenter.catalogueChanged(
            DiceCatalog.of(listOf(BuiltinDiceSet.set, BuiltinDiceSet.set.copy(id = "brass", name = "Brass"))),
        )

        assertEquals(listOf(BuiltinDiceSet.set.id, "brass"), presenter.choosableSets.map { it.id })
        assertEquals(2, presenter.sets)
    }

    @Test
    fun `typing over it puts the app's table back`() {
        val tray = DirectTray()
        val presenter = presenterOn(tray)
        presenter.typeSaved("8d6", SavedRollSource("fireball", "thorin", TablePin("brass", "oak")))

        presenter.type("8d6 + 1")

        assertEquals(listOf(geometry to table, geometry to oak, geometry to table), tray.tabled)
    }

    @Test
    fun `a keystroke that changes nothing about the table does not rebuild the tray`() {
        // A scene is rebuilt when the tray is told about a table, so telling it on
        // every keystroke would rebuild one on every keystroke.
        val tray = DirectTray()
        val presenter = presenterOn(tray)

        presenter.type("1d20")
        presenter.type("1d20 + 1")
        presenter.type("2d20 + 1")

        assertEquals("the tray was rebuilt for a table that never changed", 1, tray.tabled.size)
    }

    @Test
    fun `the dice a roll gave up on wait for a shake, like the die an explosion earns`() {
        // The gap this closes: after `gaveUp` the machine has no prepared throw,
        // so `roll` used to answer "nothing to throw" and a shake at a stalled
        // tray did nothing at all. The dice waited for a button instead, which
        // made them the one re-throw in the app a hand could not make
        // (`openspec/specs/shake-input/design.adoc`, "Starting a roll").
        val rolls = RecordingRolls(faces = mapOf(0 to 5, 1 to 5, 2 to 5, 3 to 5))
        val presenter =
            presenter(
                rolls,
                tray = StallingTray(read = mapOf(0 to 5, 1 to 5), unsettled = listOf(2, 3)),
            )

        presenter.type("4d6")
        presenter.roll()

        assertTrue("the roll did not give up", presenter.state is RollState.Stalled)

        assertTrue("a shake at a stalled tray threw nothing", presenter.roll())

        assertEquals("the dice that never stopped were not thrown again", 2, rolls.started.size)
        assertEquals(
            "the dice that were read went back in the air too",
            2,
            rolls.started
                .last()
                .dice.size,
        )
    }

    @Test
    fun `and the dice that were read keep the faces they were read on`() {
        // The re-thrown dice are the plan's own, so their faces go back to the
        // indices they were thrown for. Filing them as dice an explosion added
        // left the plan's own dice with no face at all, and scoring threw
        // (`RollMachine.settled`).
        val rolls = RecordingRolls(faces = mapOf(0 to 5, 1 to 5, 2 to 5, 3 to 5), then = listOf(mapOf(0 to 0, 1 to 0)))
        val presenter =
            presenter(
                rolls,
                tray = StallingTray(read = mapOf(0 to 5, 1 to 5), unsettled = listOf(2, 3)),
            )

        presenter.type("4d6")
        presenter.roll()
        presenter.roll()

        val settled = presenter.state as RollState.Settled
        assertEquals("two sixes that were read and two ones that came back", 14L, settled.result.total)
    }

    @Test
    fun `a roll that gave up keeps the range it had, because it is waiting on a hand`() {
        // The second device session could not read the range: it went with the
        // counting plate the moment the dice stopped, and the plate that asks for
        // a shake said nothing about the numbers. A roll that gave up is a roll
        // waiting on a hand, so what it got as far as stays on the screen
        // (`TrayPlates`, `StalledPlate`).
        val rolls = RecordingRolls(faces = mapOf(0 to 5, 1 to 5, 2 to 5, 3 to 5))
        val presenter =
            presenter(rolls, tray = StallingTray(read = mapOf(0 to 5, 1 to 5), unsettled = listOf(2, 3)))

        presenter.type("4d6")
        presenter.roll()

        assertTrue("the roll did not give up", presenter.state is RollState.Stalled)
        assertNotNull("the range went away with the counting plate", presenter.progress)
    }

    @Test
    fun `a chain waiting on a hand keeps it too`() {
        val rolls = RecordingRolls(faces = mapOf(0 to 5), then = listOf(mapOf(0 to 0)))
        val presenter = presenter(rolls, tray = DirectTray(counted = mapOf(0 to 5)))

        presenter.type("1d6!")
        presenter.roll()

        assertTrue("the chain did not stop for a shake", presenter.state is RollState.ShakeAgain)
        assertNotNull("the range went away between the throws of one chain", presenter.progress)
    }

    @Test
    fun `a roll that finished has no range left to have`() {
        val rolls = RecordingRolls(faces = mapOf(0 to 5))
        val presenter = presenter(rolls, tray = DirectTray(counted = mapOf(0 to 5)))

        presenter.type("1d6")
        presenter.roll()

        assertTrue("the roll did not land", presenter.state is RollState.Settled)
        assertNull("a finished roll kept a range it no longer has", presenter.progress)
    }

    @Test
    fun `and a fresh throw does not start by showing the last one's`() {
        // A throw of its own rather than the next of a chain: what the roll
        // before it got as far as is not what this one has read.
        val presenter =
            presenter(
                RecordingRolls(faces = mapOf(0 to 5, 1 to 5), landImmediately = false),
                tray = StallingTray(read = mapOf(0 to 5), unsettled = listOf(1), landLater = false),
            )
        presenter.type("2d6")
        presenter.roll()
        assertNotNull("the stalled roll had no range", presenter.progress)

        presenter.clear()

        assertNull("putting the roll away left its range on the screen", presenter.progress)
    }

    @Test
    fun `a stalled roll says it is rolling again while its dice are in the air`() {
        // It said `Stalled` all the way through the re-throw, so the plate that
        // asks for a shake stayed up while the dice it asked for were already
        // tumbling.
        val rolls = RecordingRolls(faces = mapOf(0 to 5, 1 to 5), landImmediately = false)
        val presenter =
            presenter(rolls, tray = StallingTray(read = mapOf(0 to 5), unsettled = listOf(1), landLater = false))

        presenter.type("2d6")
        presenter.roll()
        presenter.roll()

        assertTrue("the stalled plate stayed up over a roll in the air", presenter.state is RollState.Rolling)
    }

    @Test
    fun `a shake with nothing stalled and nothing earned throws the formula`() {
        // The other side of the branch: `roll` asks the chain, then the stalled
        // dice, and only then starts a throw of its own.
        val rolls = RecordingRolls(faces = mapOf(0 to 5))
        val presenter = presenter(rolls)

        presenter.type("1d6")

        assertTrue(presenter.roll())
        assertEquals(1, rolls.started.size)
    }

    @Test
    fun `what the formula is expected to come to reaches the screen`() {
        // The Roll button's label used to be the only thing on the screen that
        // said what a shake was worth ([Expectation]).
        val presenter = presenter(RecordingRolls(faces = mapOf(0 to 5)))

        presenter.type("1d6")

        val expected = requireNotNull(presenter.expected)
        assertEquals(1L, expected.range.lowest)
        assertEquals(6L, expected.range.highest)
        assertEquals(3.5, requireNotNull(expected.mean), 1e-9)
    }

    @Test
    fun `and survives the throw, so the result sheet has something to read the total against`() {
        val presenter = presenter(RecordingRolls(faces = mapOf(0 to 5)))

        presenter.type("1d6")
        presenter.roll()

        assertTrue("the roll did not land", presenter.state is RollState.Settled)
        assertEquals(6L, requireNotNull(presenter.expected).range.highest)
    }

    @Test
    fun `a formula that does not read has nothing to expect`() {
        val presenter = presenter(RecordingRolls(faces = mapOf(0 to 5)))

        presenter.type("3d6 +")

        assertNull("a formula that does not read was given a range", presenter.expected)
    }

    private fun presenterOn(tray: DirectTray) = RollPresenter(
        machine = machine(),
        driver = tray,
        rolls = RecordingRolls(faces = emptyMap()),
        toTheScreen = { it() },
    )

    private fun RollState.Settled.rounding(): Rounding = result.rounding

    private fun machine() = RollMachine(
        catalog = catalog,
        geometry = geometry,
        look = { pin -> if (pin == TablePin("brass", "oak")) oak else table },
        outside = Outside(seeds = { 1L }, clock = { 0L }),
    )

    @Test
    fun `a throw that lands is handed over to be written down`() {
        // Nothing recorded a roll before this: the statistics tables existed and
        // were never written to (`openspec/specs/statistics/design.adoc`).
        val written = mutableListOf<FinishedThrow>()
        val presenter = presenter(RecordingRolls(faces = mapOf(0 to 5, 1 to 5)), { written += it })

        presenter.type("2d6")
        presenter.roll()

        assertEquals(1, written.size)
        assertEquals(12L, written.single().result.total)
        // The plan goes with it, because the result knows which face came up and
        // only the plan knows which die it was.
        assertEquals(
            2,
            written
                .single()
                .plan.dice.size,
        )
    }

    @Test
    fun `the seed goes with it, for a bug report that needs the throw back`() {
        val written = mutableListOf<FinishedThrow>()
        val rolls = RecordingRolls(faces = mapOf(0 to 5))
        val presenter = presenter(rolls, { written += it })

        presenter.type("1d6")
        presenter.roll()

        assertEquals(rolls.started.single().seed, written.single().seed)
    }

    @Test
    fun `re-rounding the same throw does not write it down again`() {
        // The dice do not move, so it is the same roll. A history with one row per
        // rounding somebody tried would be a history of the buttons pressed.
        val written = mutableListOf<FinishedThrow>()
        val presenter = presenter(RecordingRolls(faces = mapOf(0 to 5)), { written += it })
        presenter.type("1d6 / 2")
        presenter.roll()

        presenter.round(Rounding.Up)
        presenter.round(Rounding.Nearest)

        assertEquals(1, written.size)
    }

    @Test
    fun `throwing again writes a second roll down`() {
        val written = mutableListOf<FinishedThrow>()
        val presenter = presenter(RecordingRolls(faces = mapOf(0 to 5)), { written += it })
        presenter.type("1d6")

        presenter.roll()
        presenter.roll()

        assertEquals(2, written.size)
    }

    @Test
    fun `the shake that threw the dice goes with the throw, ready to replay it`() {
        // The throw went out with an empty shake — the dice are spawned when the
        // shake is confirmed — and the sensors reported into it while it ran. What
        // is handed over has to be the two joined back together, because only that
        // rolls these dice again (`openspec/specs/shake-input/design.adoc`, "Shake input").
        val written = mutableListOf<FinishedThrow>()
        val rolls = RecordingRolls(faces = mapOf(0 to 5))
        val hand = hand(3)
        lateinit var presenter: RollPresenter
        presenter = presenter(rolls, { written += it }, DirectTray { hand.forEach(presenter::shaking) })

        presenter.type("1d6")
        presenter.roll()

        assertTrue(
            "the throw went out already knowing its shake",
            rolls.started
                .single()
                .shake
                .isEmpty(),
        )
        assertEquals(hand, written.single().thrown.shake)
        assertEquals(rolls.started.single().copy(shake = hand), written.single().thrown)
    }

    @Test
    fun `a tapped throw is written down with no shake at all`() {
        val written = mutableListOf<FinishedThrow>()
        val presenter = presenter(RecordingRolls(faces = mapOf(0 to 5)), { written += it })

        presenter.type("1d6")
        presenter.roll()

        assertTrue(
            written
                .single()
                .thrown.shake
                .isEmpty(),
        )
    }

    @Test
    fun `a roll that never lands is never written down, and nor is its shake`() {
        // The player left the screen with the dice in the air. Nothing landed, so
        // there is nothing to score and nothing to record — and the samples that
        // reached the roll go with the roll.
        val written = mutableListOf<FinishedThrow>()
        val rolls = RecordingRolls(faces = mapOf(0 to 5), landImmediately = false)
        val hand = hand(3)
        lateinit var presenter: RollPresenter
        presenter = presenter(rolls, { written += it }, DirectTray { hand.forEach(presenter::shaking) })

        presenter.type("1d6")
        presenter.roll()

        assertTrue("a roll that never landed was written down", written.isEmpty())
    }

    /** A hand moving sideways for [moments] simulation steps. */
    private fun hand(moments: Int): List<ShakeSample> = List(moments) { step ->
        ShakeSample(
            stepIndex = step,
            accelerationMmPerSecond2 = Vector3(5_000.0, 0.0, 0.0),
            gravity = Vector3(0.0, 0.0, -1.0),
        )
    }

    private fun presenter(
        rolls: RecordingRolls,
        recorder: ThrowRecorder = ThrowRecorder.NONE,
        tray: Tray = DirectTray(),
    ) = RollPresenter(
        machine = machine(),
        driver = tray,
        rolls = rolls,
        recorder = recorder,
        // Straight through, so the test sees what the screen would see without
        // having to pump a looper for it.
        toTheScreen = { it() },
    )

    @Test
    fun `a table chosen while the dice are in the air waits for them to land`() {
        // The tray under a throw is the throw's: redrawn now, the table would
        // change under dice that are still moving.
        val tray = LateTray()
        var chosen = table
        val presenter =
            RollPresenter(
                machine = RollMachine(catalog, geometry, look = {
                    chosen
                }, outside = Outside(seeds = { 1L }, clock = { 0L })),
                driver = tray,
                rolls = RecordingRolls(faces = emptyMap()),
                toTheScreen = { it() },
            )
        presenter.type("1d6")
        presenter.roll()

        chosen = oak
        presenter.tableChosen()
        assertEquals(listOf(geometry to table), tray.tabled)

        tray.land(SimulationOutcome(faces = mapOf(0 to 0)))
        assertEquals(listOf(geometry to table, geometry to oak), tray.tabled)
    }

    @Test
    fun `a stall from a throw that was typed over leaves the new formula ready`() {
        val tray = LateTray()
        val presenter = presenter(RecordingRolls(faces = emptyMap()), tray = tray)
        presenter.type("3d6")
        presenter.roll()
        presenter.type("2d20")

        tray.stall(listOf(0))

        assertEquals(2, (presenter.state as RollState.Ready).diceCount)
    }

    @Test
    fun `dice that land after their formula was typed over are not written down`() {
        // A total for a formula nobody is asking about any more would go into the
        // statistics as a roll that was never finished.
        val written = mutableListOf<FinishedThrow>()
        val tray = LateTray()
        val presenter =
            presenter(RecordingRolls(faces = emptyMap()), recorder = ThrowRecorder { written += it }, tray = tray)
        presenter.type("3d6")
        presenter.roll()
        presenter.type("2d20")

        tray.land(SimulationOutcome(faces = mapOf(0 to 5, 1 to 5, 2 to 5)))

        assertEquals(2, (presenter.state as RollState.Ready).diceCount)
        assertTrue("a roll nobody was waiting for was written down", written.isEmpty())
    }

    /**
     * A tray that throws the dice where it stands.
     *
     * The real one hands the roll to its own thread and the result back from it.
     * What is under test here is *which* throw goes out and *what* comes back, so
     * the thread would only make the answer arrive later
     * (`docs/architecture.adoc`, decision 40).
     */
    private class DirectTray(
        /**
         * What watches the roll. The default watches nothing, which is
         * power-saving mode; a test that wants to know whether being watched
         * changes a roll hands in something that looks.
         */
        private val watcher: Renderer = HeadlessRenderer(),
        /**
         * Faces to report as read before the dice are stepped, or none.
         *
         * A real tray reads each die as it comes to rest and says so, which is
         * what fills `RollPresenter.progress` and so the range on the plates. A
         * fake that only ever landed could not be asked what the screen shows
         * *during* a roll, or after one that is not over.
         */
        private val counted: Map<Int, Int> = emptyMap(),
        /**
         * What the hand does while the dice are in the air.
         *
         * Called with the roll open and not yet stepped, which is where a shake
         * actually arrives: the dice are spawned when the shake is confirmed and
         * the sensors go on reporting into a throw that is already running
         * (`openspec/specs/shake-input/design.adoc`, "Shake input").
         */
        private val whileRolling: () -> Unit = {},
    ) : Tray {
        val shaken = mutableListOf<ShakeSample>()

        private var live: WatchedRoll? = null

        /** Every table this tray has been told about, in order. */
        val tabled = mutableListOf<Pair<TableGeometry, TableLook>>()

        /** Every view the player has asked for, in order. */
        val looked = mutableListOf<TrayView>()

        override fun surfaceAvailable(surface: Surface, width: Int, height: Int) = Unit

        override fun surfaceLost() = Unit

        override fun roll(
            start: (Renderer) -> WatchedRoll,
            onCounted: (Map<Int, Int>) -> Unit,
            onStalled: (List<Int>) -> Unit,
            onSettled: (SimulationOutcome, List<ShakeSample>) -> Unit,
        ) {
            val roll = start(watcher)
            live = roll
            if (counted.isNotEmpty()) onCounted(counted)
            whileRolling()
            // Capped, because a fake roll that never lands is a test case here and
            // an unbounded loop is not a useful way to fail it.
            var frames = 0
            while (roll.running && frames++ < MOST_FRAMES) roll.advance(SettleRule.TIMESTEP_SECONDS)
            roll.outcome?.let { onSettled(it, roll.drivenBy) }
            live = null
            roll.close()
        }

        override fun shake(sample: ShakeSample) {
            shaken += sample
            live?.shake(sample)
        }

        override fun table(geometry: TableGeometry, look: TableLook) {
            tabled += geometry to look
        }

        override fun look(view: TrayView) {
            looked += view
        }

        override fun clear() = Unit

        override fun close() = Unit

        private companion object {
            const val MOST_FRAMES = 64
        }
    }

    /**
     * A tray that takes a throw and answers only when the test says so, which is
     * however late the roll's own thread gets round to it.
     */
    private class LateTray(private val tray: PendingTray = PendingTray()) : Tray by tray {
        val tabled get() = tray.tabled

        var stall: (List<Int>) -> Unit = {}
            private set

        var land: (SimulationOutcome) -> Unit = {}
            private set

        override fun roll(
            start: (Renderer) -> WatchedRoll,
            onCounted: (Map<Int, Int>) -> Unit,
            onStalled: (List<Int>) -> Unit,
            onSettled: (SimulationOutcome, List<ShakeSample>) -> Unit,
        ) {
            start(HeadlessRenderer())
            stall = onStalled
            land = { onSettled(it, emptyList()) }
        }
    }

    /**
     * A tray whose dice never all stop.
     *
     * The first throw gives up on [unsettled]; every throw after it lands, so
     * the shake that follows is a throw that finishes.
     */
    private class StallingTray(
        private val read: Map<Int, Int>,
        private val unsettled: List<Int>,
        /** Whether the throw that follows the stall lands, or stays in the air. */
        private val landLater: Boolean = true,
    ) : Tray {
        private var thrown = 0

        override fun surfaceAvailable(surface: Surface, width: Int, height: Int) = Unit

        override fun surfaceLost() = Unit

        override fun roll(
            start: (Renderer) -> WatchedRoll,
            onCounted: (Map<Int, Int>) -> Unit,
            onStalled: (List<Int>) -> Unit,
            onSettled: (SimulationOutcome, List<ShakeSample>) -> Unit,
        ) {
            val roll = start(HeadlessRenderer())
            if (thrown++ == 0) {
                // What the roll did read before it gave up, which is the one thing a
                // stalled throw has to hand on: there is no outcome
                // (`TrayLoop`, `PowerSavingTray`).
                onCounted(read)
                onStalled(unsettled)
            } else if (landLater) {
                var frames = 0
                while (roll.running && frames++ < MOST_FRAMES) roll.advance(SettleRule.TIMESTEP_SECONDS)
                roll.outcome?.let { onSettled(it, roll.drivenBy) }
            }
            roll.close()
        }

        override fun shake(sample: ShakeSample) = Unit

        override fun table(geometry: TableGeometry, look: TableLook) = Unit

        override fun look(view: TrayView) = Unit

        override fun clear() = Unit

        override fun close() = Unit

        private companion object {
            const val MOST_FRAMES = 64
        }
    }

    /**
     * Records the throws it is asked to open, and lands them on cue.
     *
     * A roll is not always one throw: an explosion adds a die and the tray is
     * asked again, so [then] is what each throw after the first comes to.
     */
    private class RecordingRolls(
        private val faces: Map<Int, Int>,
        private val landImmediately: Boolean = true,
        private val then: List<Map<Int, Int>> = emptyList(),
    ) : Rolls {
        val started = mutableListOf<ThrowSpec>()

        private var throwsMade = 0

        override fun start(spec: ThrowSpec, watcher: Renderer): WatchedRoll {
            started += spec
            val showing = if (throwsMade == 0) faces else then.getOrElse(throwsMade - 1) { faces }
            throwsMade++
            watcher.begin(spec, spec.geometry, spec.table)
            return object : WatchedRoll {
                private var landed = false
                private val drove = mutableListOf<ShakeSample>()

                override val running: Boolean get() = !landed

                override val outcome: SimulationOutcome?
                    get() =
                        if (landed) {
                            SimulationOutcome(
                                faces = showing,
                                // Where they stopped, which the throw an explosion adds is
                                // aimed away from and drawn among. Counted on from the dice
                                // already in the tray, so no two land in the same place.
                                restingAt =
                                spec.dice.indices.associateWith { index ->
                                    RestingPlace(
                                        Vector3((spec.among.size + index) * APART_MM - APART_MM, 0.0, 8.0),
                                        Quaternion.Identity,
                                    )
                                },
                            )
                        } else {
                            null
                        }

                override val drivenBy: List<ShakeSample> get() = drove.toList()

                override val impacts: List<Impact> = emptyList()

                override fun advance(elapsedSeconds: Double): RenderFrame {
                    landed = landImmediately
                    val frame =
                        RenderFrame.still(
                            spec.dice.indices.map { BodyTransform(it, Vector3(0.0, 0.0, 8.0), Quaternion.Identity) },
                        )
                    if (landed) watcher.settled(frame) else watcher.show(frame)
                    return frame
                }

                override fun shake(sample: ShakeSample) {
                    drove += sample
                }

                override fun close() = Unit
            }
        }

        private companion object {
            /** Far enough apart that no test die is dropped on top of another. */
            const val APART_MM = 40.0
        }
    }

    /** A renderer that draws nothing and remembers being asked to. */
    private class CountingRenderer : Renderer {
        var begun = 0
            private set
        var frames = 0
            private set

        override fun begin(spec: ThrowSpec, geometry: TableGeometry, look: TableLook) {
            begun++
        }

        override fun show(frame: RenderFrame) {
            frames++
        }

        override fun settled(frame: RenderFrame) {
            frames++
        }

        override fun end() = Unit
    }
}
