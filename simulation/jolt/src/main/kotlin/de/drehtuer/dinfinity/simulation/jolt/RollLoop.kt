package de.drehtuer.dinfinity.simulation.jolt

import de.drehtuer.dinfinity.core.model.Die
import de.drehtuer.dinfinity.simulation.api.ContactPoint
import de.drehtuer.dinfinity.simulation.api.CorrectionLadder
import de.drehtuer.dinfinity.simulation.api.DieDiagnostic
import de.drehtuer.dinfinity.simulation.api.FaceReader
import de.drehtuer.dinfinity.simulation.api.Impact
import de.drehtuer.dinfinity.simulation.api.Reading
import de.drehtuer.dinfinity.simulation.api.Release
import de.drehtuer.dinfinity.simulation.api.RestTracker
import de.drehtuer.dinfinity.simulation.api.RestingPlace
import de.drehtuer.dinfinity.simulation.api.RollDiagnostics
import de.drehtuer.dinfinity.simulation.api.SettleRule
import de.drehtuer.dinfinity.simulation.api.ShakeSample
import de.drehtuer.dinfinity.simulation.api.SimulationOutcome
import de.drehtuer.dinfinity.simulation.api.ThrowSpec
import de.drehtuer.dinfinity.simulation.api.Tumble
import de.drehtuer.dinfinity.simulation.api.UnreadReason
import de.drehtuer.dinfinity.simulation.api.Vector3
import kotlin.math.roundToInt

/**
 * One throw, from the first step to the reading
 * (`openspec/specs/roll-physics/design.adoc`, "Avoiding stacked and cocked dice").
 *
 * **One pass, and never more.** When the dice have stopped, every die that can
 * be read is read and the throw is over. A die that came to rest cocked or
 * standing on another is reported [SimulationOutcome.unread] and left exactly
 * where it lies: the loop does not throw it again, because a throw is
 * something the player's hand does. The next shake throws those dice in a
 * world of their own ([de.drehtuer.dinfinity.simulation.api.Passes]).
 *
 * It is a loop over a [PhysicsWorld] and nothing more, so the engine
 * underneath can be Jolt on a phone or a fake on the JVM, and the rules below
 * are the same rules either way. That is the whole reason this is not written
 * in C++.
 *
 * The rule it exists to keep is the one that matters most in the app:
 * **nothing touches a die that has come to rest.** Every correction is gated
 * on [CorrectionLadder.mayTouch], which is false the moment a die is at rest,
 * and a correction that slipped through anyway would be counted in
 * [SimulationOutcome.postRestCorrections] — a number the device harness
 * asserts is zero (`openspec/changes/`, Step 5.5).
 */
class RollLoop(
    private val spec: ThrowSpec,
    private val world: PhysicsWorld,
    private val shake: ShakeDriver,
    /**
     * What writes down where the dice hit something.
     *
     * A reading of the roll and never an input to it: it is handed the states
     * this loop has already read and is asked for nothing back, so the same seed
     * comes to the same faces with it listening and with it [ImpactRecorder.deaf]
     * (`openspec/specs/impact-feedback/design.adoc`, "Impacts").
     */
    private val recorder: ImpactRecorder =
        ImpactRecorder(spec.dice.map { it.die.material.sizeMm * spec.dieScale }),
    /** Where this roll says how its hand let go, or null for nowhere ([TossLog]). */
    private val tossLog: ((String) -> Unit)? = TossLog.current(),
) {
    private val diceCount = spec.dice.size
    private val tracker = RestTracker(diceCount)
    private val forced = BooleanArray(diceCount)

    /** Which dice have been read. */
    private val counted = BooleanArray(diceCount)

    /** The face each counted die came to rest on, kept as it is counted. */
    private val countedFace = IntArray(diceCount) { NOT_YET }

    /** And where it was standing when it was, which the next throw is aimed around. */
    private val countedAt = arrayOfNulls<RestingPlace>(diceCount)

    /**
     * How far each die turns once it is on the table.
     *
     * A reading, like [RollDiagnostics]: nothing here reaches the solver, and
     * the roll comes to the same faces whether or not it is counted
     * ([Tumble]).
     */
    private val tumble = Tumble(diceCount)

    /**
     * How wide each die is at the scale the capacity rule threw it
     * (`openspec/specs/tables/design.adoc`).
     *
     * The footprint the debug overlay draws, and the same number the impact
     * recorder is built with — computed once here rather than per snapshot,
     * because it cannot change during a roll.
     */
    private val dieWidthsMm = spec.dice.map { it.die.material.sizeMm * spec.dieScale }

    private var states: List<DieState> = if (diceCount == 0) emptyList() else world.readStates()
    private var result: SimulationOutcome? = null

    /**
     * The dice as of the last step taken, in throw order.
     *
     * Read-only, and the only thing the loop lets out while a roll is in
     * progress. A renderer is shown these and can do nothing with them but draw
     * them (`openspec/specs/roll-physics/design.adoc`).
     */
    val dice: List<DieState> get() = states

    /** How many fixed steps the roll has taken so far. */
    val stepsTaken: Int get() = tracker.stepsTaken

    /**
     * The shake that threw these dice, as the loop actually received it.
     *
     * Accumulated rather than taken from [spec] because for a shake-driven throw
     * the spec has nothing in it: the dice are spawned the moment the shake is
     * confirmed and every moment of it arrives afterwards, through [shake]. The
     * driver is where those moments land, so the driver is where the record of
     * the throw is ([ShakeDriver.recorded]).
     */
    val drivenBy: List<ShakeSample> get() = shake.recorded()

    /**
     * Everywhere the dice have hit something so far, in step order.
     *
     * The counterpart of [drivenBy]: that is what the hand did to the roll, this
     * is what the roll did back. Like the dice themselves it is read-only, and
     * whoever reads it can play it and nothing else.
     */
    val impacts: List<Impact> get() = recorder.recorded()

    /**
     * Takes one more moment of the shake that is throwing these dice.
     *
     * The only thing that reaches a roll in progress from outside, and it is the
     * player's hand rather than anything the app decided. It cannot touch a die:
     * a shake changes which way down is, for one step, and the solver does the
     * rest ([ShakeDriver]).
     */
    fun shake(sample: ShakeSample) {
        shake.add(sample, atStep = tracker.stepsTaken)
    }

    /**
     * True while a hand is throwing these dice, rather than a player watching
     * them (`openspec/specs/roll-physics/design.adoc`, "The simulation clock").
     *
     * The same question [nothingLeftToStep] asks before the roll is allowed to
     * end, and deliberately the same one: the part of a roll that may not be
     * declared over because the hand is still on it is exactly the part that may
     * not be slowed down for somebody to look at
     * ([de.drehtuer.dinfinity.simulation.api.RollPace]).
     *
     * False for a tap-to-roll throw from its first step, because nobody is
     * driving one at all — and false again a tenth of a second after the last
     * sample of a shake, which is where watching begins.
     */
    val driven: Boolean get() = shake.stillShaking(tracker.stepsTaken)

    /** True once the roll has taken longer than a roll should ([SettleRule.HARD_CAP_SECONDS]). */
    val outOfTime: Boolean get() = tracker.outOfTime()

    /**
     * True when the roll gave up: it ran too long and the dice never stopped.
     *
     * **There is no outcome, and that is the point.** The dice are not read off
     * whatever face they were nearest and handed back as a result — that is
     * making a number up, and it is what the twelve-second cap used to do. The
     * roll says it could not finish and the player is offered the throw again
     * (`openspec/specs/roll-physics/design.adoc`).
     */
    var stalled: Boolean = false
        private set

    /** The dice that never came to rest and were never read. */
    val unsettled: List<Int> get() = counted.indices.filterNot { counted[it] }

    /**
     * Which dice have been read, by index.
     *
     * Read, not taken away: every die stays on the table and in the picture
     * until the throw is over, and after it. The dice of a throw that left some
     * unread come off only when the player's shake throws the rest, and that is
     * a new throw's picture rather than anything this loop does to its world
     * (`openspec/specs/roll-physics/design.adoc`, "Avoiding stacked and cocked dice").
     */
    val countedOut: List<Boolean> get() = counted.toList()

    /**
     * The faces read so far, by die index.
     *
     * What the screen follows while a roll is going: dice leave the table as
     * they are counted, so the running total is the only thing left to watch
     * (`openspec/changes/`, Step 5.5). A die that has not been counted is not in it.
     */
    val countedSoFar: Map<Int, Int>
        get() = counted.indices.filter { counted[it] }.associateWith { countedFace[it] }

    /** What the throw came to, once [advance] has said there is nothing left. */
    fun outcome(): SimulationOutcome = requireNotNull(result) { "the roll has not finished yet" }

    /**
     * The roll as a developer sees it, right now
     * (`openspec/specs/debug-tooling/design.adoc`, "Debug tooling").
     *
     * Built when somebody asks rather than kept up to date, so a roll nobody is
     * watching does none of this work — which is what lets the overlay be a
     * setting that is off on every install and costs nothing there.
     *
     * Every field is read off state the loop already keeps. Nothing is recorded
     * *for* this, nothing branches on whether it has been called, and it returns
     * a snapshot rather than a view onto the arrays — so the same seed comes to
     * the same faces with an overlay on it and with none
     * ([RollDiagnostics], and `RollDiagnosticsTest` beside this file).
     */
    fun diagnostics(): RollDiagnostics = RollDiagnostics(
        steps = tracker.stepsTaken,
        dice =
        states.mapIndexed { index, state ->
            DieDiagnostic(
                index = index,
                position = state.position,
                acrossMm = dieWidthsMm[index],
                stillForSteps = tracker.stillSteps(index),
                atRest = tracker.isAtRest(index),
                touchingFloor = state.touchingFloor,
                touchingWall = state.touchingWall,
                supportedByDie = state.supportedByDie,
                countedOut = counted[index],
            )
        },
        corrections = 0,
        // The dice the throw will hand back if they stay as they are: at rest,
        // not read, and with no face to read. A loop throws once, so this is
        // what the overlay can say about the next shake — never how many dice
        // the roll threw again, which is nought by construction.
        waiting =
        states.indices.count {
            !counted[it] && tracker.isAtRest(it) && readableFace(spec.dice[it].die, states[it]) == null
        },
        forcedSettles = forced.count { it },
        postRestCorrections = 0,
        contacts = recentContacts,
    )

    /**
     * The most recent contacts, marked at the die that made them.
     *
     * The solver's contact manifold never crosses the bridge — a point and a
     * normal per contact per step is a wire format nobody needs for a roll
     * (decision 52) — so what is drawn is the die's own position at the step it
     * hit something, which is the mark a person hunting for stacking is looking
     * for anyway. A die that has moved since is marked where it is now, and that
     * is honest for the frame it is drawn on.
     */
    private val recentContacts: List<ContactPoint>
        get() =
            recorder
                .recorded()
                .takeLast(RollDiagnostics.MAX_CONTACTS)
                .mapNotNull { impact ->
                    states.getOrNull(impact.dieIndex)?.let { state ->
                        ContactPoint(
                            stepIndex = impact.stepIndex,
                            dieIndex = impact.dieIndex,
                            position = state.position,
                            struck = impact.struck,
                            strength = impact.strength,
                        )
                    }
                }

    /**
     * Runs the throw to its end and reports what the dice did.
     *
     * **This is the backstop for the runs nobody is watching**, and the only one
     * left. A roll on screen is stepped a frame at a time and runs until its
     * dice have stopped, however long that takes — a player tired of waiting
     * leaves the screen, and that gives it up. Nothing here has a screen to
     * leave: the harness throws thousands of these and a roll that never settled
     * would hang the run rather than fail it.
     *
     * It **fails** rather than answering. A roll whose dice never stopped has no
     * faces to report, and reading them off whatever they were nearest is making
     * a number up — which used to be exactly what the twelve-second cap did
     * (`.claude/CLAUDE.md`, and [SettleRule.HARD_CAP_SECONDS]).
     */
    fun run(): SimulationOutcome = runOrGiveUp() ?: error(
        "the dice had not settled after ${SettleRule.HARD_CAP_SECONDS} s, so there is no roll to report",
    )

    /**
     * The same, for a caller that would rather be told than thrown at.
     *
     * Null when the roll gave up, with [unsettled] saying which dice never
     * stopped. What the screen uses, and what a measurement uses: "this throw
     * did not settle" is a result worth counting, and a test that crashed on it
     * could not count it.
     */
    fun runOrGiveUp(): SimulationOutcome? {
        @Suppress("ControlFlowWithEmptyBody")
        while (advance()) {
            // Every step is the same step; there is nothing to do between them.
        }
        return if (stalled) null else outcome()
    }

    /**
     * Moves the roll on by the smallest amount it moves by, and says whether
     * there is anything left to do.
     *
     * That is one fixed step, or — once every die is at rest — the reading of
     * the dice, which ends the throw whatever it found. A die that finished
     * cocked or stacked ends it as well: it is reported unread and waits for a
     * hand ([closeOut]).
     *
     * Splitting the roll this way is what lets it be stepped from a frame clock
     * ([de.drehtuer.dinfinity.simulation.api.FrameClock]) without changing it:
     * the steps, their order and everything decided between them are the same
     * whether a caller asks for them one at a time or all at once, which is the
     * whole of why power-saving mode is the same roll (`docs/architecture.adoc`,
     * goal 1).
     *
     * Four ways out, and each is a different thing that can be true of a roll:
     * it is over, it is finishing now, it has run too long, or it took a step.
     * Folding any two together would hide which one happened.
     */
    @Suppress("ReturnCount")
    fun advance(): Boolean {
        if (result != null || stalled) return false
        // The close-out is asked first, so a roll that would have finished on this
        // very step is allowed to — and the backstop second, because a hand holds a
        // roll open for as long as it shakes, which is what a shake is for, but not
        // for ever and not past what `SimulationOutcome` will describe.
        if (diceCount == 0 || nothingLeftToStep()) return closeOut()
        if (outOfTime) return giveUp()

        val step = tracker.stepsTaken
        shake.advance(step)
        // The hand lets go: every die is tossed from where the shake left it, one
        // after another over a tenth of a second ([Toss]). Every die, because
        // every die is still in the hand — none is read before the table has
        // settled and the hand is off it ([count]).
        if (shake.lettingGo(step)) {
            val release = Release.of(shake.recordedUpTo(step))
            handful.letGo(release, step)
            tossed++
            tossLog?.invoke(
                "let go at step $step: ${shake.describe(step)}; toss ${release.speedMmPerSecond.roundToInt()} mm/s, " +
                    "dice moving at ${TossLog.medianOf(moving.map(Vector3::length)).roundToInt()} mm/s",
            )
        }
        handful.step(step, states, moving, handOn = shake.stillShaking(step))
        world.setGravity(shake.gravity)
        world.step(SettleRule.TIMESTEP_SECONDS)

        val before = states
        states = world.readStates()
        // How each die is moving, from where it was a step ago: what a toss
        // carries it on along ([Toss]), and nothing else reads it.
        moving =
            states.mapIndexed { index, state ->
                before.getOrNull(index)?.let { (state.position - it.position) * (1.0 / SettleRule.TIMESTEP_SECONDS) }
                    ?: Vector3.Zero
            }
        // Listened to before anything is decided, and from the states that were
        // already read: an impact is a reading of the step just taken, not a thing
        // the step waits for.
        recorder.step(step, states, shake.gravity.length)
        tracker.step(states.map(DieState::motion))
        states.forEachIndexed { index, state ->
            tumble.step(
                index = index,
                orientation = state.orientation,
                touching = state.touchingFloor || state.touchingWall || state.supportedByDie,
            )
        }
        return true
    }

    /** How each die moved over the last step, in mm/s. */
    private var moving: List<Vector3> = emptyList()

    /** The dice leaving the hand, one after another ([Toss.Handful]). */
    private val handful = Toss.Handful(world, diceCount, spec.seed, spec.geometry)

    /** How many times the hand has let go of these dice: a reading, for tests and the harness. */
    var tossed: Int = 0
        private set

    /**
     * Gives the roll up, and says there is nothing more to step.
     *
     * What could be read is read first: a die at rest showing a face is an
     * answer the roll has, and giving up on it would throw away a die that did
     * settle along with the ones that did not. What is left is offered back to
     * whoever is watching (`openspec/specs/roll-physics/design.adoc`).
     */
    private fun giveUp(): Boolean {
        count(states)
        stalled = true
        return false
    }

    /**
     * True when there is no step left to take.
     *
     * Two things have to agree and there is a third that overrules both. Dice
     * that look still while the phone is still being shaken are not a roll that
     * is over — they are a roll caught at the top of a swing — so the settle rule
     * is the dice's answer and [ShakeDriver.stillShaking] is the hand's
     * (`openspec/specs/shake-input/design.adoc`, "Shake input").
     *
     * There is no third thing any more. A roll used to end when it ran out of
     * time as well, and every die still moving was then read off whatever face
     * it was nearest — a made-up answer to a throw that had not finished. A roll
     * runs until its dice have stopped now, and one that cannot be finished is
     * given up rather than answered ([SettleRule.HARD_CAP_SECONDS]).
     */
    private fun nothingLeftToStep(): Boolean = tracker.finished() && !shake.stillShaking(tracker.stepsTaken)

    /**
     * The end of the throw: every die is at rest, so every die that can be read
     * is read, and the rest are reported for the player's next shake.
     *
     * **This is where the roll used to throw them again by itself**, as often as
     * it took, lifting the dice it had read to make room. The player saw dice
     * leave the table and others go back up into the air with nobody's hand on
     * them — an honest re-throw, but the app's. It stops here instead, and the
     * dice that could not be read stay where they lie until a shake throws them
     * (`docs/architecture.adoc`, decision 70). Always false: there is nothing
     * left for this loop to step.
     */

    private fun closeOut(): Boolean {
        tossLog?.invoke(
            "roll over at step ${tracker.stepsTaken}, tossed $tossed times; " +
                "${shake.samplesAfterLetGo} moments came after the toss, the last at step ${shake.lastStepAfterLetGo}",
        )
        val reasons = count(states)
        val unread = reasons.keys.toList()
        val again = unread.isNotEmpty()

        result =
            SimulationOutcome(
                faces = countedFace.indices.filter { counted[it] }.associateWith { countedFace[it] },
                unread = unread,
                // Why, for the harness: what a re-throw is a re-throw of.
                unreadReasons = reasons,
                // Where they stopped, for the throw an explosion or a reroll adds
                // next: it is aimed at the floor this one left clear and drawn among
                // the dice standing on the rest of it, and neither is something the
                // screen could work out for itself
                // (`openspec/specs/roll-physics/design.adoc`).
                //
                // **None of them, when dice are left unread.** The throw that comes
                // next is theirs, and it lifts every die this one read to free the
                // floor they stood on — so handing those on would tell that throw two
                // untrue things at once: draw a die where another may land, and treat
                // as taken the room the lift made. That is what put two dice in one
                // place when an exploding roll came back for its next die.
                restingAt =
                if (again) {
                    emptyMap()
                } else {
                    countedAt.indices.associateWith { index ->
                        countedAt[index] ?: RestingPlace(states[index].position, states[index].orientation)
                    }
                },
                steps = tracker.stepsTaken,
                // Zero, and not by luck. There is no correction left in this loop to
                // count: a die is either read or left for the player to throw again,
                // and neither is a hand on a die
                // (`openspec/specs/roll-physics/design.adoc`, "Avoiding stacked and cocked dice").
                corrections = 0,
                // And nought here too: a loop throws once. Re-throws are counted by
                // whoever makes them (`Passes`).
                rethrows = 0,
                // Per die, not per way of failing: a die that was still moving when
                // the cap fired *and* was cocked when it was read is one die the
                // simulation had to finish for, not two.
                forcedSettles = forced.count { it },
                postRestCorrections = 0,
                // What says the dice rolled rather than were placed: the middle die's
                // turns after it first touched the table ([Tumble]).
                medianTurnsAfterLanding = tumble.medianTurns,
                // The dice left standing on another, which are all unread: a die
                // standing on another is never counted. Nought for a throw that read
                // everything, which is the number Step 5.5 wants at zero.
                stackedAtRest = states.filterIndexed { index, _ -> !counted[index] }.count(DieState::supportedByDie),
                deepestDiePenetrationMm = world.deepestDiePenetrationMm,
            )
        return false
    }

    /**
     * Counts what can be counted and says which dice could not be.
     *
     * **This is the whole of how a heap is cleared, and there is no hand in it.**
     * A die that came to rest showing a face is read, and that reading is its
     * answer for the rest of the roll. A die that finished cocked or standing on
     * another one is not read and not touched: it is handed back, by index, for
     * the player's next shake to throw — onto a table the counted dice have left,
     * which is what a player does when the dice land in a pile, and it is the
     * reason this converges instead of being tuned.
     *
     * Counting happens when the table has settled ([closeOut]), so no die is
     * ever read while another is still moving and nothing can knock a reading
     * out of date. Nothing comes off the table here at all: every die stays in
     * this world and in the picture, and the dice that were read leave only when
     * a shake throws the others, into a world they are not in.
     */
    private fun count(states: List<DieState>): Map<Int, UnreadReason> {
        val unread = linkedMapOf<Int, UnreadReason>()
        states.forEachIndexed { index, state ->
            if (counted[index]) return@forEachIndexed
            val face = readableFace(spec.dice[index].die, state)

            // At rest as well as readable. A die in mid-air can be showing a face
            // perfectly squarely and is not showing it to anybody — that only
            // matters when the roll gives up, because every other path here waits
            // until the dice have stopped.
            if (face != null && tracker.isAtRest(index)) {
                countedFace[index] = face
                countedAt[index] = RestingPlace(state.position, state.orientation)
                counted[index] = true
                // Its turning is a fact about the throw that was read; the rest of
                // the roll belongs to the dice still going.
                tumble.settled(index)
                return@forEachIndexed
            }
            unread[index] =
                UnreadReason.of(
                    onAnotherDie = state.supportedByDie,
                    atRest = tracker.isAtRest(index),
                    touchingDie = state.touchingDie,
                    touchingWall = state.touchingWall,
                )
        }
        return unread
    }

    companion object {
        /** A die that has not been read yet. Never reaches an outcome. */
        private const val NOT_YET = -1
    }
}

/**
 * The face [die] shows in [state], or null when it shows none worth reading.
 *
 * A die standing on another one is not read even when its face is perfectly
 * readable: it is resting on something that is about to be taken away, and a
 * reading taken from a die that is about to fall is not a reading of anything.
 * One rule for [RollLoop]'s counting and for its diagnostics, so the overlay's
 * "waiting" is exactly the dice the throw will hand back.
 */
internal fun readableFace(die: Die, state: DieState): Int? {
    if (state.supportedByDie) return null
    val reading = FaceReader.read(die, state.orientation)
    return if (reading is Reading.Face) reading.index else null
}
