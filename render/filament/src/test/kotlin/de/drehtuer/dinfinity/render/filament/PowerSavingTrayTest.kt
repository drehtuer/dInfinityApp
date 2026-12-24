package de.drehtuer.dinfinity.render.filament

import de.drehtuer.dinfinity.core.model.TableLook
import de.drehtuer.dinfinity.core.model.TableSound
import de.drehtuer.dinfinity.render.headless.BodyTransform
import de.drehtuer.dinfinity.render.headless.HeadlessRenderer
import de.drehtuer.dinfinity.render.headless.RenderFrame
import de.drehtuer.dinfinity.render.headless.Renderer
import de.drehtuer.dinfinity.render.headless.WatchedRoll
import de.drehtuer.dinfinity.simulation.api.Impact
import de.drehtuer.dinfinity.simulation.api.Impacts
import de.drehtuer.dinfinity.simulation.api.Quaternion
import de.drehtuer.dinfinity.simulation.api.ShakeSample
import de.drehtuer.dinfinity.simulation.api.SimulationOutcome
import de.drehtuer.dinfinity.simulation.api.Struck
import de.drehtuer.dinfinity.simulation.api.TableGeometry
import de.drehtuer.dinfinity.simulation.api.Vector3
import java.util.concurrent.Executor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The tray for power-saving mode (`design/dInfinity.dc.html`, option 1z).
 *
 * The claim it has to keep is not "it is fast" but "**it is the same roll**".
 * The throw is opened the same way and stepped by the same loop in the same
 * order; the only difference is that nobody paces it. Nothing here creates a
 * graphics engine, and there is no second path to a number
 * (`openspec/specs/power-saving/design.adoc`, "Power-saving mode").
 */
class PowerSavingTrayTest {
    /** Runs the roll where the test stands, so a throw and its result are one act. */
    private val here = Executor(Runnable::run)

    /**
     * Whether [tray]'s own thread has been shut down.
     *
     * Asked by offering it work: an executor that has been shut down refuses,
     * and there is no other way in from out here — the thread is the tray's own
     * and is deliberately not exposed.
     */
    private fun stopped(tray: PowerSavingTray): Boolean =
        runCatching { tray.roll(start = FakeRoll(steps = 1).start(), onSettled = { _, _ -> }) }.isFailure

    @Test
    fun `it says it draws nothing, so the screen puts up no surface`() {
        assertFalse("a tray that draws nothing asked for somewhere to draw", PowerSavingTray(here).draws)
    }

    @Test
    fun `the dice are thrown and the result comes back`() {
        val roll = FakeRoll(steps = 12)
        val landed = mutableListOf<SimulationOutcome>()

        PowerSavingTray(here).roll(start = roll.start(), onSettled = { outcome, _ -> landed += outcome })

        assertEquals(1, landed.size)
        assertTrue("the roll was left open, and a world with it", roll.closed)
    }

    @Test
    fun `it steps the roll to the end rather than stopping part way`() {
        val roll = FakeRoll(steps = 30)

        PowerSavingTray(here).roll(start = roll.start(), onSettled = { _, _ -> })

        assertFalse("the roll was abandoned before the dice stopped", roll.running)
    }

    @Test
    fun `every ask is paid in full, so no step is dropped`() {
        // The clock refuses to take more than its catch-up limit in one go and
        // drops the time for the rest. Asking for exactly that much means nothing
        // is ever dropped — which is what makes this the same roll as a watched
        // one rather than one that gets there a different way.
        val roll = FakeRoll(steps = 8)

        PowerSavingTray(here).roll(start = roll.start(), onSettled = { _, _ -> })

        val asked = roll.advanced.distinct()
        assertEquals("the roll was paced, or asked for uneven helpings", 1, asked.size)
    }

    @Test
    fun `the renderer it watches with draws nothing`() {
        val roll = FakeRoll(steps = 4)

        PowerSavingTray(here).roll(start = roll.start(), onSettled = { _, _ -> })

        assertTrue("something other than the headless renderer watched the roll", roll.watcher is HeadlessRenderer)
    }

    @Test
    fun `a second throw replaces the first rather than landing on it`() {
        val first = FakeRoll(steps = 4)
        val second = FakeRoll(steps = 4)
        val tray = PowerSavingTray(here)

        tray.roll(start = first.start(), onSettled = { _, _ -> })
        tray.roll(start = second.start(), onSettled = { _, _ -> })

        assertTrue(first.closed)
        assertTrue(second.closed)
    }

    @Test
    fun `a shake reaches the roll it is throwing`() {
        // It usually arrives too late — the dice are down before the second sample
        // — but a shake that catches a roll still going drives it exactly as it
        // would on a tray being watched. Delivered from inside the first step, so
        // "while the roll is live" is a fact rather than a race.
        val tray = PowerSavingTray(here)
        lateinit var roll: FakeRoll
        roll = FakeRoll(steps = 4, onAdvance = { if (roll.advanced.size == 1) tray.shake(sample()) })

        tray.roll(start = roll.start(), onSettled = { _, _ -> })

        assertEquals(listOf(sample()), roll.shaken)
    }

    @Test
    fun `the shake that drove the roll comes back with what the dice came to`() {
        // Power-saving reports the same two things a watched tray does, because it
        // is the same roll. Read before the roll is closed, which is the only
        // moment it can be (`openspec/specs/shake-input/design.adoc`, "Shake input").
        val tray = PowerSavingTray(here)
        lateinit var roll: FakeRoll
        roll = FakeRoll(steps = 4, onAdvance = { if (roll.advanced.size == 1) tray.shake(sample()) })
        var drove: List<ShakeSample>? = null

        tray.roll(start = roll.start(), onSettled = { _, shake -> drove = shake })

        assertEquals(listOf(sample()), drove)
        assertTrue("the roll was read but never given up", roll.closed)
    }

    @Test
    fun `a shake with no roll to drive is dropped rather than kept`() {
        // A hand waved at a screen with nothing in the air is not a throw, and a
        // sample held for the next roll would arrive as a force nobody applied.
        PowerSavingTray(here).shake(sample())
    }

    @Test
    fun `leaving the screen gives the roll up, and nothing lands`() {
        val roll = FakeRoll(steps = 4)
        val tray = PowerSavingTray(here)
        tray.close()

        tray.roll(start = roll.start(), onSettled = { _, _ -> error("a roll nobody was waiting for was reported") })

        assertNull("a roll was opened after the screen was left", roll.watcher)
    }

    @Test
    fun `leaving the screen while the dice are going stops stepping them, and reports nothing`() {
        lateinit var tray: PowerSavingTray
        val roll = FakeRoll(steps = 30, onAdvance = { tray.close() })
        tray = PowerSavingTray(here)

        tray.roll(start = roll.start(), onSettled = { _, _ -> error("a roll nobody was waiting for was reported") })

        assertEquals("the roll went on after the screen had gone", 1, roll.advanced.size)
        assertTrue("the world was left open", roll.closed)
    }

    @Test
    fun `a tray that made its own thread gives it back`() {
        // One tray per visit to the roll screen, and its thread outlives the visit
        // unless somebody ends it. Nothing here is waiting on that thread, so the
        // leak is quiet: a phone that has been to the roll screen forty times is
        // carrying forty threads (`openspec/changes/`, Step 5.3).
        val tray = PowerSavingTray()

        tray.close()

        assertTrue("the thread a power-saving tray made for itself was left running", stopped(tray))
    }

    @Test
    fun `a tray given a thread does not shut it down`() {
        // The other half: a tray that ended an executor somebody else handed it
        // would take their next roll with it.
        var ran = false
        val shared = Executor { work -> work.run() }

        PowerSavingTray(shared).close()
        shared.execute { ran = true }

        assertTrue("a tray shut down a thread it was only lent", ran)
    }

    @Test
    fun `the things a tray is told about a picture are all no-ops`() {
        // Each of these is a screen telling a tray something about what is on
        // screen. There is nothing on screen, so there is nothing to say back —
        // but none of them may throw, because the screen says them regardless.
        val tray = PowerSavingTray(here)

        tray.table(TableGeometry.referenceDevice(), TableLook(id = "plain", name = "Plain"))
        tray.look(TrayView.Whole)
        tray.surfaceLost()
        tray.clear()
        tray.close()
    }

    @Test
    fun `a finished throw's impacts are played over about a second`() {
        val heard = FakeImpacts()
        val tray = PowerSavingTray(on = { it.run() }, impacts = heard)
        val roll = FakeRoll(steps = 3)
        roll.hits += impact(step = 4)
        roll.hits += impact(step = 200)

        tray.roll(start = roll.start(), onSettled = { _, _ -> })

        assertEquals(1, heard.played.size)
        assertEquals(
            2,
            heard.played
                .single()
                .first.size,
        )
        assertEquals(Impacts.REPLAY_SECONDS, heard.played.single().second, 0.0)
    }

    @Test
    fun `a throw the player walked away from plays nothing`() {
        val heard = FakeImpacts()
        val tray = PowerSavingTray(on = { it.run() }, impacts = heard)
        val roll = FakeRoll(steps = 3)
        roll.hits += impact(step = 4)
        tray.close()

        tray.roll(start = roll.start(), onSettled = { _, _ -> })

        assertTrue("a roll nobody waited for was still played", heard.played.isEmpty())
    }

    @Test
    fun `a throw that gives up offers back the dice that never stopped, and what it did read`() {
        // A power-saving roll has no frames, so the faces it read are reported
        // here or never: without them the throw that brings the rest back has
        // nothing to score them against (`RollMachine.gaveUp`).
        val heard = FakeImpacts()
        val roll =
            FakeRoll(steps = 3).apply {
                gaveUp = true
                stillMoving = listOf(1)
                read = mapOf(0 to 5)
                hits += impact(step = 2)
            }
        val counted = mutableListOf<Map<Int, Int>>()
        val offered = mutableListOf<List<Int>>()

        PowerSavingTray(on = { it.run() }, impacts = heard).roll(
            start = roll.start(),
            onCounted = { counted += it },
            onStalled = { offered += it },
            onSettled = { _, _ -> error("a roll that gave up was reported as an answer") },
        )

        assertEquals(listOf(mapOf(0 to 5)), counted)
        assertEquals(listOf(listOf(1)), offered)
        assertTrue("the roll that gave up was not closed", roll.closed)
        assertTrue("a throw with no answer was played as one", heard.played.isEmpty())
    }

    @Test
    fun `a throw that gives up having read nothing reports no count at all`() {
        // An empty count is not a count: the screen would show a total of nothing
        // for a throw that has no total yet.
        val roll =
            FakeRoll(steps = 1).apply {
                gaveUp = true
                stillMoving = listOf(0, 1)
            }
        val counted = mutableListOf<Map<Int, Int>>()
        val offered = mutableListOf<List<Int>>()

        PowerSavingTray(here).roll(
            start = roll.start(),
            onCounted = { counted += it },
            onStalled = { offered += it },
            onSettled = { _, _ -> error("a roll that gave up was reported as an answer") },
        )

        assertTrue("an empty count was reported", counted.isEmpty())
        assertEquals(listOf(listOf(0, 1)), offered)
    }

    @Test
    fun `the table still says what the dice sound like, with nothing drawn`() {
        val heard = FakeImpacts()

        PowerSavingTray(on = { it.run() }, impacts = heard)
            .table(TableGeometry.referenceDevice(), TableLook(id = "oak", name = "Oak", sound = TableSound.Wood))

        assertEquals(listOf(TableSound.Wood), heard.tables)
    }

    private fun impact(step: Int): Impact = Impact(
        stepIndex = step,
        dieIndex = 0,
        struck = Struck.Floor,
        speedChangeMmPerSecond = 600.0,
        dieSizeMm = 16.0,
    )

    /** Something that plays impacts and only remembers being asked to. */
    private class FakeImpacts : Impacts {
        val tables = mutableListOf<TableSound>()
        val played = mutableListOf<Pair<List<Impact>, Double>>()

        override fun on(sound: TableSound) {
            tables += sound
        }

        override fun play(impacts: List<Impact>, overSeconds: Double) {
            played += impacts to overSeconds
        }
    }

    private fun sample(): ShakeSample =
        ShakeSample(stepIndex = 0, accelerationMmPerSecond2 = Vector3.Zero, gravity = Vector3.Zero)

    /** A roll that finishes after a fixed number of asks. No physics. */
    private class FakeRoll(private val steps: Int, private val onAdvance: () -> Unit = {}) : WatchedRoll {
        val advanced = mutableListOf<Double>()
        val shaken = mutableListOf<ShakeSample>()
        var closed = false
            private set
        var watcher: Renderer? = null
            private set

        override val running: Boolean get() = advanced.size < steps

        override val outcome: SimulationOutcome?
            get() = if (running || gaveUp) null else SimulationOutcome(faces = mapOf(0 to 0))

        /** Whether a test says this roll ran out of time with dice still moving. */
        var gaveUp: Boolean = false

        /** The dice a test says never came to rest. */
        var stillMoving: List<Int> = emptyList()

        /** The faces a test says were read before the roll gave up. */
        var read: Map<Int, Int> = emptyMap()

        override val stalled: Boolean get() = gaveUp && !running

        override val unsettled: List<Int> get() = stillMoving

        override val countedSoFar: Map<Int, Int> get() = read

        override val drivenBy: List<ShakeSample> get() = shaken.toList()

        /** Impacts a test pushes in, as a real roll would accumulate them. */
        val hits = mutableListOf<Impact>()

        override val impacts: List<Impact> get() = hits

        override fun advance(elapsedSeconds: Double): RenderFrame {
            advanced += elapsedSeconds
            onAdvance()
            return frame()
        }

        override fun shake(sample: ShakeSample) {
            shaken += sample
        }

        override fun close() {
            closed = true
        }

        fun start(): (Renderer) -> WatchedRoll = { renderer ->
            watcher = renderer
            this
        }

        private fun frame(): RenderFrame = RenderFrame.still(
            listOf(BodyTransform(index = 0, position = Vector3.Zero, orientation = Quaternion.Identity)),
        )
    }
}
