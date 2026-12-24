package de.drehtuer.dinfinity.feature.roll

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import de.drehtuer.dinfinity.core.model.DiceSet
import de.drehtuer.dinfinity.core.model.DieInstance
import de.drehtuer.dinfinity.core.model.Rounding
import de.drehtuer.dinfinity.core.model.SavedRollSource
import de.drehtuer.dinfinity.core.model.TableLook
import de.drehtuer.dinfinity.core.notation.DiceCatalog
import de.drehtuer.dinfinity.core.notation.PickableDie
import de.drehtuer.dinfinity.render.filament.PickMark
import de.drehtuer.dinfinity.render.filament.Tray
import de.drehtuer.dinfinity.render.filament.TrayCamera
import de.drehtuer.dinfinity.render.filament.TrayPick
import de.drehtuer.dinfinity.render.filament.TrayView
import de.drehtuer.dinfinity.render.headless.Rolls
import de.drehtuer.dinfinity.simulation.api.DeveloperLog
import de.drehtuer.dinfinity.simulation.api.DieAtRest
import de.drehtuer.dinfinity.simulation.api.FrameRate
import de.drehtuer.dinfinity.simulation.api.RollDiagnostics
import de.drehtuer.dinfinity.simulation.api.ShakeSample
import de.drehtuer.dinfinity.simulation.api.TableGeometry
import de.drehtuer.dinfinity.simulation.api.ThrowSpec

/**
 * The roll screen's state, as Compose reads it.
 *
 * Three things meet here and nothing else does: [RollMachine], which decides
 * what a formula means and what faces come to; [Tray], which owns the
 * thread the dice are thrown and drawn on; and [Rolls], which is the one line
 * between this screen and a physics engine.
 *
 * The thread rule is the only subtle thing in the file. The machine belongs to
 * the main thread, the roll belongs to the roll thread, and a result crossing
 * between them goes through [toTheScreen] — so nothing here is ever touched
 * from two threads at once (`docs/architecture.adoc`, "Threading").
 *
 * @param recorder what writes a finished throw down. An interface rather than
 *   a repository, so this module cannot reach a database
 *   (`docs/architecture.adoc`, "Modules").
 * @param toTheScreen how work gets back to the thread Compose reads on.
 *
 * The class carries a function-count suppression for the same reason
 * [RollMachine] does: eleven of its methods are one thing a screen can do
 * each, and the twelfth is the loop that hands the tray a throw and then the throw
 * after it, which a roll that adds dice to itself needs and which nothing else
 * can be folded into.
 */
@Suppress("TooManyFunctions", "LongParameterList")
class RollPresenter(
    private val machine: RollMachine,
    private val driver: Tray,
    private val rolls: Rolls,
    private val recorder: ThrowRecorder = ThrowRecorder.NONE,
    private val toTheScreen: (() -> Unit) -> Unit = { MAIN.post(it) },
    /**
     * What the debug overlay is reading, or null when the developer toggle is
     * off — which is every install until somebody turns it on
     * (`openspec/specs/debug-tooling/design.adoc`, "Debug tooling").
     *
     * The same object the tray was built with. It is given to both because the
     * tray is what the roll thread reaches and this is what Compose reads, and
     * the relay is the one thing that crosses between them.
     */
    private val debug: DebugRelay? = null,
    /**
     * What the developer toggle remembers, or [DeveloperLog.NONE].
     *
     * Held above the visit rather than by this presenter, because it outlives
     * the screen: an anomaly is a bug report and the last throw is what replays
     * it, and both are wanted after the player has walked away from the tray.
     * Every throw is offered; which part of it is worth keeping is the log's to
     * decide.
     */
    private val developer: DeveloperLog = DeveloperLog.NONE,
    /**
     * How far the camera leans over the table, in degrees — the same lean the
     * tray's renderer was made with (`TrayCamera.tiltDegreesOf`).
     *
     * A finger is read against the frustum the picture was drawn in, and a pick
     * worked out against a shot the screen is not taking is a finger on the die
     * next to the one it is on (`TrayPick`).
     */
    private val tiltDegrees: Double = TrayCamera.TILT_DEGREES,
) {
    /** What the screen draws. */
    var state: RollState by mutableStateOf(machine.state)
        private set

    /**
     * How far the roll has got, or null when there is no roll under way.
     *
     * What the screen follows while a roll is going, because the dice do not
     * stay to be followed: each one is read and taken off the table as soon as
     * it can be.
     *
     * **It outlives the dice stopping when the roll is not over.** A chain that
     * earned a throw and a throw that gave up are both waiting on a hand, and
     * the range this carries is what a player standing over them is deciding
     * with. It is cleared by a roll that *finished*, by `clear`, and by a fresh
     * throw — never by dice merely coming to rest (`TrayPlates`).
     */
    var progress: RollProgress? by mutableStateOf(null)
        private set

    /** The formula as typed, valid or not. */
    var text: String by mutableStateOf(machine.text)
        private set

    /**
     * The dice lying under a total, where they stopped — empty whenever there
     * is no total (`openspec/specs/die-rethrow/design.adoc`, "Picking a die up and
     * throwing it again").
     */
    var onTheTable: List<DieAtRest> by mutableStateOf(machine.onTheTable)
        private set

    /** Which of [onTheTable] a finger has picked up, by position, for the next shake. */
    var picked: Set<Int> by mutableStateOf(machine.picked)
        private set

    /**
     * What the formula in the field is expected to come to, or null when it does
     * not read.
     *
     * On the screen before the throw and again on the result sheet, because
     * there is no Roll button any more to say what a shake would do
     * (`Expectation`; `openspec/specs/shake-input/design.adoc`, "Starting a roll").
     */
    var expected: Expectation? by mutableStateOf(machine.expected)
        private set

    /** How many of each of [pickable] the formula is asking for. */
    var counts: Map<PickableDie, Int> by mutableStateOf(machine.counts)
        private set

    /** The dice the picker row offers (`design/dInfinity.dc.html`, option 1h). */
    var pickable: List<PickableDie> by mutableStateOf(machine.pickable)
        private set

    /** Which set those dice come from (`design/dInfinity.dc.html`, option 4a). */
    var pickingFrom: String by mutableStateOf(machine.pickingFrom)
        private set

    /**
     * Every set that has dice to offer, for the chooser. State rather than a
     * getter: the installed sets can change while the screen is open
     * ([catalogueChanged]).
     */
    var choosableSets: List<DiceSet> by mutableStateOf(machine.choosableSets)
        private set

    /** The tray to hand a surface to. */
    val tray: Tray get() = driver

    /**
     * Where the player has moved the camera to.
     *
     * Held here rather than inside the gesture because the gesture is not what
     * decides it: a new throw is watched from the whole table, and a view
     * remembered under the fingers would still be the one the player left when
     * the next touch arrived — the camera snapping back to a corner nobody is
     * looking at any more, which is what the phone showed.
     *
     * It is the near side of one decision, not a second one. The tray's renderer
     * frames the whole table on a new throw as well, so [throwIt] and it say the
     * same thing about the same event and cannot drift apart.
     */
    var looking: TrayView by mutableStateOf(TrayView.Whole)
        private set

    /**
     * Whether this visit draws the debug overlay at all
     * (`openspec/specs/debug-tooling/design.adoc`, "Debug tooling").
     *
     * Read when the screen opens and not watched, exactly like power saving, the
     * shake, the haptics and the sound: an overlay appearing over a roll in
     * progress is not a setting taking effect (`docs/architecture.adoc`,
     * decision 16).
     */
    val showsDebug: Boolean get() = debug != null

    /**
     * What the overlay draws: the roll as it is this frame, or
     * [RollDiagnostics.NONE] when nothing is being watched.
     *
     * A Compose read through the relay rather than a copy kept here, so a
     * snapshot arriving on the screen's thread recomposes the overlay and
     * nothing else.
     */
    val diagnostics: RollDiagnostics get() = debug?.latest ?: RollDiagnostics.NONE

    /**
     * Every step this visit's rolls have dropped, for the overlay's
     * dropped-steps line — nought with the toggle off.
     */
    val droppedThisVisit: Long get() = debug?.droppedThisVisit ?: 0L

    /**
     * How fast the tray is being drawn, for the overlay's frame-rate line, or
     * null with the toggle off or before any frames (decision 72).
     */
    val frameRate: FrameRate? get() = debug?.frameRate

    /**
     * Whether this screen puts a tray on the screen at all.
     *
     * False in power-saving mode, where the dice are thrown and never drawn, so
     * there is nothing for a surface to be for
     * (`design/dInfinity.dc.html`, option 1z).
     */
    val draws: Boolean get() = driver.draws

    /** The table's shape, which the tray's gestures are measured against. */
    val geometry: TableGeometry get() = machine.geometry

    /** How many dice sets are installed, which first launch counts. */
    var sets: Int by mutableStateOf(machine.sets)
        private set

    /**
     * The look the tray was last told about.
     *
     * Kept so the tray is told again only when the table actually changes.
     * Tapping a saved roll that pins black felt changes it; typing over that
     * formula changes it back; every other keystroke does not, and rebuilding a
     * scene on every keystroke is not a thing to do by accident
     * (`openspec/specs/tables/design.adoc`, "Selecting a table").
     */
    private var showing: TableLook? = null

    init {
        // Before anything is thrown there is still a table, and it is what the
        // screen opens on. Said here rather than at the first roll because a
        // player arriving at the screen has not rolled yet, and a black rectangle
        // is not what a dice tray looks like (`openspec/changes/`, Step 4.1).
        driver.table(machine.geometry, machine.table)
        showing = machine.table
    }

    /**
     * The player is looking somewhere else, or closer.
     *
     * Written down here *and* told to the tray, in that order, so that the next
     * touch starts from the view the last one produced rather than from
     * whatever the gesture happened to be holding.
     */
    fun look(view: TrayView) {
        looking = view
        driver.look(view)
    }

    /**
     * The installed sets are now [catalogue]'s: the start-up read of the folder
     * finished after the screen opened, or a set was installed, switched or
     * removed elsewhere. The machine takes it up now, or when the throw in the
     * air ends ([RollMachine.use]), and the screen follows.
     */
    fun catalogueChanged(catalogue: DiceCatalog) {
        machine.use(catalogue)
        publish()
    }

    /**
     * The table chosen in the settings may have changed. On a cold launch it
     * always does a moment after the screen opens, because the settings are
     * read after the tray is first drawn. Redrawn on it unless dice are in the
     * air, whose tray is the throw's; [publish] draws it when they land.
     */
    fun tableChosen() {
        if (!machine.throwing) publish()
    }

    /** The formula field changed. Re-validated on every keystroke. */
    fun type(typed: String) {
        machine.type(typed)
        publish()
    }

    /**
     * A saved roll was tapped on the strip: its formula, and which roll it was.
     *
     * Which roll it was is carried so the throw can be recorded as that roll's.
     * A throw that belongs to nothing is a throw the saved-roll statistics can
     * never count (`openspec/specs/statistics/design.adoc`, per saved roll and per group).
     */
    fun typeSaved(formula: String, from: SavedRollSource) {
        machine.type(formula, from)
        publish()
    }

    /**
     * Throws the dice, if there are any to throw.
     *
     * Everything after this happens on the roll thread: the world is opened
     * there, stepped there and drawn there. What comes back is one call with
     * what the dice came to, and that is posted to the screen's own thread
     * before the machine is touched.
     *
     * @param shake what the phone did before the throw, if anything. A shake
     *   calls this the moment it is confirmed, with nothing yet, and hands the
     *   rest of itself to [shaking] as it happens; a shake is the only thing
     *   that calls this at all (`docs/architecture.adoc`, decision 66).
     * @return whether dice were actually thrown. False when there is nothing to
     *   throw — a formula that does not read, a throw the table cannot hold, or
     *   **a roll already in the air**, which is what a second shake at tumbling
     *   dice meets. The shake source needs the answer: a shake that threw
     *   nothing goes on numbering its moments on the running roll's clock rather
     *   than starting a new one (`openspec/specs/shake-input/design.adoc`, "Shake input").
     */
    fun roll(shake: List<ShakeSample> = emptyList()): Boolean {
        // A roll that is waiting on a hand is continued rather than restarted.
        val more = waiting(shake)
        if (more != null) {
            publish()
            throwIt(more)
            return true
        }

        // A roll that has landed is a roll that is over. Throwing again is one act
        // — one shake — not "put the total away" followed by "now throw", which is
        // what a shake could never have expressed anyway.
        if (state is RollState.Settled) machine.clear()

        val spec = machine.throwDice(shake) ?: return false
        // A throw of its own rather than the next of a chain, so whatever the last
        // roll got as far as is not what this one starts by showing.
        progress = null
        publish()
        throwIt(spec)
        return true
    }

    /**
     * The throw this roll is part-way through, or null when there is none.
     *
     * Four ways a roll can be waiting on a hand, and a shake answers all of
     * them:
     *
     * - **a chain earned a throw.** The shake is for the die the explosion
     *   earned, and throwing a fresh formula instead would drop the dice
     *   already down.
     * - **a throw left dice it could not read** — cocked, or standing on
     *   another die. The roll used to throw those again by itself; the shake
     *   does now, and only those (decision 70).
     * - **a throw gave up on some of its dice.** These used to wait for a
     *   button of their own, which made them the one re-throw in the app a
     *   shake could not reach — so a player who had been told to shake stood
     *   over a tray that ignored them
     *   (`openspec/specs/shake-input/design.adoc`, "Starting a roll").
     * - **a finger picked dice of a landed roll up.** The shake throws those
     *   and only those, and the roll is rescored (decisions 68 and 76). Only a
     *   roll with a total can have a pick, so this is last: a roll still owed
     *   one of the three above has nothing picked.
     *
     * No two can be true at once. A chain earns its next die only when a throw
     * is scored, and a throw is scored only once every die of it has been read
     * — so the dice that need throwing again always come first, and the chain
     * waits for the shake after.
     */
    private fun waiting(shake: List<ShakeSample>): ThrowSpec? =
        machine.throwEarned(shake) ?: machine.throwAgain(shake) ?: machine.throwPicked(shake)

    /**
     * One finger touched the tray at ([acrossFraction], [downFraction]) of a
     * picture [aspectRatio] wide for its height, and lifted again without
     * moving: picks up the die under it, or puts it back
     * (`docs/architecture.adoc`, decisions 68 and 76).
     *
     * Which die the finger is on is `TrayPick`'s — the same camera, the same
     * view and the same lean the picture was drawn with — and whether it may be
     * picked is the machine's. Nothing is thrown and nothing moves: the next
     * shake throws what is picked.
     *
     * @return whether a pick changed. A touch on the bare floor, on a die no
     *   hand may go near, or with no total on the screen changes nothing.
     */
    fun touch(acrossFraction: Double, downFraction: Double, aspectRatio: Double): Boolean {
        if (aspectRatio <= 0.0) return false
        val position =
            TrayPick
                .through(geometry, aspectRatio, looking, tiltDegrees)
                .dieUnder(acrossFraction, downFraction, machine.onTheTable, machine.dieScale) ?: return false
        return pick(position)
    }

    /** The die at [position] on the table is picked up, or put back ([RollMachine.pick]). */
    fun pick(position: Int): Boolean {
        val changed = machine.pick(position)
        if (changed) publish()
        return changed
    }

    /**
     * Where on a picture [aspectRatio] wide for its height each picked die is
     * drawn, for the ring round it — from the same frustum a finger is read
     * against, so what is ringed is what a second touch puts back.
     */
    fun marks(aspectRatio: Double): List<PickMark> {
        if (aspectRatio <= 0.0 || picked.isEmpty()) return emptyList()
        val pick = TrayPick.through(geometry, aspectRatio, looking, tiltDegrees)
        return picked.sorted().mapNotNull { at -> onTheTable.getOrNull(at)?.let { pick.markOf(it, machine.dieScale) } }
    }

    /**
     * Hands one throw to the tray, and hands the tray the one after it.
     *
     * A roll is not always over when its dice stop: an explosion and a reroll
     * each add a die, into the same tray, among the dice that set it off. How
     * many they add is not knowable until the first ones land, so it is a loop
     * rather than a list — the machine says what the throw came to or what has to
     * be thrown next, and this throws it (`openspec/specs/dice-notation/design.adoc`, "Evaluation",
     * step 5).
     *
     * It is the same call for the first throw and for every die after it. There
     * is one way to throw dice in this app and one path to a number, and an added
     * die that took a different one would be an added die that could come out
     * differently (`docs/architecture.adoc`, goal 1).
     */
    private fun throwIt(spec: ThrowSpec) {
        // A throw is watched from the whole table — the dice can land anywhere in
        // it — which is what the renderer does to its own copy of the view when a
        // throw begins. This is the same rule on the screen's side of the thread,
        // so the next gesture starts from where the camera actually is.
        looking = TrayView.Whole

        // The faces this throw has reported so far.
        //
        // Kept here because a throw that gives up reports **no outcome at all** —
        // `onStalled` carries which dice never stopped and nothing about the ones
        // that did. Without this the dice that were read would be forgotten, and
        // the throw that brings the rest of them back would have nothing to score
        // them against (`RollMachine.gaveUp`).
        var read: Map<Int, Int> = emptyMap()
        driver.roll(
            start = { watcher -> rolls.start(spec, watcher) },
            onCounted = { counted ->
                // On the screen's thread: this arrives from wherever the roll is
                // stepped, once per die read, and the state it sets is Compose's.
                toTheScreen {
                    read = counted
                    progress = machine.progress(counted)
                }
            },
            onStalled = { unsettled ->
                toTheScreen {
                    // [progress] is deliberately **not** cleared. A roll that gave up is
                    // a roll waiting on a hand, and what the player is deciding is
                    // whether to shake — for which the range the roll can still come out
                    // in is the whole of the answer. Cleared here, it flashed past with
                    // the counting plate and the refusal said nothing about the numbers
                    // (`TrayPlates`, `StalledPlate`).
                    if (machine.gaveUp(unsettled, read)) publish()
                }
            },
            onSettled = { outcome, drivenBy ->
                toTheScreen {
                    // Written down on the screen's thread, where the result exists, and
                    // handed to something that takes it away — a roll is finished when
                    // the dice stop, not when a database says so.
                    //
                    // The shake comes back with the outcome because the roll is the only
                    // thing that knows it: a shake-driven throw goes into the world with
                    // an empty spec and is filled in as the hand moves. Here is where it
                    // is joined back onto the spec that started it, and here is where it
                    // stops — the recorder is given a `FinishedThrow` and takes the
                    // result, the plan and the seed off it, and nothing downstream has
                    // anywhere to put a shake (`docs/architecture.adoc`, decision 13).
                    val landed = machine.settled(outcome, drivenBy)
                    // A finished roll has a total and no range left to have; a chain that
                    // earned a throw has both a range and a hand to wait for, so its
                    // progress stays on the screen ([EarnedPlate]).
                    if (landed is Landed.Complete) progress = null
                    publish()
                    when (landed) {
                        is Landed.Complete -> {
                            recorder.record(landed.thrown)
                            // And offered to the developer's log, which keeps the throw for
                            // a replay and the anomaly if there was one. It is the one place
                            // a seed reaches anywhere a person can read it, and it is behind
                            // the toggle for exactly that reason (`openspec/specs/statistics/design.adoc`).
                            developer.landed(landed.thrown.thrown, outcome, landed.thrown.result.rolledAtEpochMs)
                        }
                        // And there it stops until somebody shakes again. An exploding
                        // six earns another throw; it does not take one. The die that was
                        // earned sits ready and the dice that are down stay down
                        // (`openspec/specs/dice-notation/design.adoc`, "Evaluation").
                        is Landed.OneMore -> Unit
                        // So does a throw with dice nobody could read in it. They lie
                        // where they landed, the plate says how many, and the next shake
                        // throws them (decision 70). Its progress stays, for the same
                        // reason a chain's does.
                        is Landed.Unread -> Unit
                        // Nobody is waiting for this throw any more — the formula was typed
                        // over while it was in the air. Nothing landed as far as the screen
                        // is concerned, and nothing follows it.
                        null -> Unit
                    }
                }
            },
        )
    }

    /**
     * One more moment of the shake that is throwing the dice now.
     *
     * The dice were spawned when the shake began, so the rest of it reaches them
     * while they are already in the air — which is what makes a shake look like
     * a hand rather than like a button pressed afterwards
     * (`openspec/specs/shake-input/design.adoc`, "Shake input").
     */
    fun shaking(sample: ShakeSample) {
        driver.shake(sample)
    }

    /** A tap on the picker row: one more of that die in the formula. */
    fun add(die: PickableDie) {
        machine.add(die)
        publish()
    }

    /** A long press on the picker row: one fewer, or the group gone. */
    fun remove(die: PickableDie) {
        machine.remove(die)
        publish()
    }

    /** Offer the picker row a different set's dice. The formula is left alone. */
    fun pickFrom(setId: String) {
        machine.pickFrom(setId)
        publish()
    }

    /** The same throw under a different rounding. The dice do not move. */
    fun round(rounding: Rounding) {
        machine.round(rounding)
        publish()
    }

    /** Puts the result away, ready to throw the same formula again. */
    fun clear() {
        machine.clear()
        progress = null
        publish()
    }

    private fun publish() {
        // The table comes first: a throw that is about to be made lands on it, and
        // a tray told afterwards would draw one table and simulate another.
        if (machine.table != showing) {
            showing = machine.table
            driver.table(machine.geometry, machine.table)
        }
        // And the dice that are waiting, so the board is what is about to be
        // thrown rather than an empty table with a formula under it. Only when it
        // changes: this runs on every keystroke, and rebuilding the bodies for
        // each one would be a tray that flickers while somebody types.
        val board = machine.waiting
        if (board?.dice != onTheBoard) {
            onTheBoard = board?.dice
            driver.waiting(board ?: machine.clearedBoard())
        }
        state = machine.state
        onTheTable = machine.onTheTable
        picked = machine.picked
        text = machine.text
        expected = machine.expected
        counts = machine.counts
        pickable = machine.pickable
        pickingFrom = machine.pickingFrom
        choosableSets = machine.choosableSets
        sets = machine.sets
    }

    /** The dice the board is showing, so it is only redrawn when they change. */
    private var onTheBoard: List<DieInstance>? = null

    private companion object {
        val MAIN = Handler(Looper.getMainLooper())
    }
}
