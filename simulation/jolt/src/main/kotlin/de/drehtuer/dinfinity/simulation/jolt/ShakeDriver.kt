package de.drehtuer.dinfinity.simulation.jolt

import de.drehtuer.dinfinity.simulation.api.Release
import de.drehtuer.dinfinity.simulation.api.ShakeSample
import de.drehtuer.dinfinity.simulation.api.Vector3
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Turns a recorded shake into the one thing the world is told each step: which
 * way, and how hard, down is (`openspec/specs/shake-input/design.adoc`, "Shake input").
 *
 * The tray never moves, and it cannot: the tray *is* the phone's screen, so in
 * the frame the player is looking at it is nailed down. What a shake does is
 * load everything inside it. That is the phone's acceleration applied
 * **inverse**, added to gravity — a die feels a hand yanking the tray sideways
 * as a force throwing it the other way, which is exactly what it is, and it is
 * why dice slam into the walls the way they do in a cupped hand.
 *
 * A tray that moved instead would be a moving wall, and a moving wall is the
 * one thing an engine cannot protect a small body from: continuous collision
 * detection sweeps a fast *die* against the world, never a fast wall against a
 * die. At the speed a hand shakes, a wall crosses more than its own thickness
 * in one step, arrives already inside a die, and the solver pushes that die out
 * of whichever face is nearer — which half the time is the outside. It was
 * written that way first, and the dice escaped the tray.
 *
 * The samples are indexed by simulation step, not by wall-clock moment, which
 * is what lets the same record drive normal mode, where it arrives as it
 * happens, and power-saving mode, where it is replayed as a batch afterwards,
 * and get the same roll out of both.
 *
 * **And it says when the hand lets go** ([lettingGo]), for a throw that is
 * tossed (`openspec/specs/shake-input/design.adoc`, "The hand lets go"; decision 105):
 * a moment after the last hard stroke, the hand throws the dice and drives
 * them no more until it shakes hard again.
 *
 * This is a state machine over the step index and nothing else: no clock, no
 * sensor, no engine. That is why it is tested on the JVM.
 *
 * @param tosses whether the hand lets go of the dice when it stops. False
 *   for a throw recorded before there was a toss, which then drives exactly
 *   as it always did.
 */
class ShakeDriver(samples: List<ShakeSample>, private val tosses: Boolean = false) {
    // Filtered on the way in for the same reason [add] filters: a sample naming
    // a step past the twelve-second cap has no step to drive, so it is neither
    // kept nor reported as part of what threw these dice.
    private val byStep: MutableMap<Int, ShakeSample> =
        samples.filter(ShakeSample::drivesAStep).associateByTo(mutableMapOf(), ShakeSample::stepIndex)

    /**
     * Which way down is on the table, which is always straight down.
     *
     * **The virtual table is horizontal, whatever the phone is doing.** The
     * gyroscope's reading is still recorded with every sample — it costs nothing
     * and a decision taken later may want it — but nothing turns the world by it.
     *
     * It was turned by it, and the cost was not subtle. `GravityTracker` starts
     * each shake at "straight down relative to the screen" and integrates
     * gyroscope rates with nothing to re-anchor them, so a vigorous shake could
     * leave down pointing sideways in the tray — and it stayed there for the
     * rest of the roll, because the last sample's direction is the one that
     * sticks. A tray whose down points at a wall is a chute: the dice slide into
     * that wall, pack against it and stop tumbling, which is what a hundred d6
     * heaped into one corner looked like on the phone
     * (`openspec/specs/roll-physics/design.adoc`).
     */
    private val down: Vector3 = DEFAULT_GRAVITY

    /** The hand's part, held between samples. See [advance]. */
    private var hand: Vector3 = Vector3.Zero
    private var handFromStep: Int = Int.MIN_VALUE

    private var lastSampleStep: Int = byStep.keys.maxOrNull() ?: -1

    /** The first and the last step a sample was hard enough to be shaking ([isShaking]). */
    private var firstActiveStep: Int = Int.MIN_VALUE
    private var lastActiveStep: Int = Int.MIN_VALUE

    /**
     * The longest this shake has gone quiet between two of its hard moments, in
     * steps — the hand's own rhythm, which says how long a quiet must last
     * before it is the hand stopping rather than a stroke turning ([quietToLetGo]).
     */
    private var longestPause: Int = 0

    /** The recent moments' strength, by step, for what "hard" means just now ([isShaking]). */
    private val recent: ArrayDeque<Pair<Int, Double>> = ArrayDeque()

    /**
     * True once the hand has let go: **once per throw, and for good.** The dice
     * have left it; a shake after that drives nothing and tosses nothing. A hand
     * that could take the dice back let go between two slow strokes and grabbed
     * them again on the next, and every round of that was a hop and a lurch on
     * the phone.
     */
    private var letGo: Boolean = false

    /**
     * How many moments arrived after the hand let go, and the step of the last:
     * a hand still shaking when it was let go of, which is what a toss that came
     * too soon looks like from here ([TossLog]).
     */
    var samplesAfterLetGo: Int = 0
        private set
    var lastStepAfterLetGo: Int = -1
        private set

    /**
     * Which way down is and how hard, in mm/s²: gravity as the gyroscope has
     * turned it, plus the inverse of whatever the hand is doing.
     */
    var gravity: Vector3 = DEFAULT_GRAVITY
        private set

    /** True when there is no shake at all and this is a tap-to-roll throw. */
    val isStill: Boolean get() = byStep.isEmpty()

    /**
     * Every moment that drove this roll, in step order — the record of the
     * throw, as opposed to the `ThrowSpec` it started as.
     *
     * This is the only place the whole of a live shake exists. A shake-driven
     * throw is spawned the instant the shake is confirmed, so its spec goes into
     * the world with an empty `shake` and the moments arrive afterwards, one at
     * a time, through [add]. Reading them back off the driver that consumed them
     * is what lets a finished roll be described as the spec that would replay it
     * — `spec.copy(shake = recorded())` — rather than as a spec that is missing
     * the half of itself that decided the answer
     * (`openspec/specs/shake-input/design.adoc`, "Shake input").
     *
     * In step order because a step is the only clock a sample has, and the map
     * it is held in has none. Deduplicated by step for free, because a step has
     * one gravity: what comes out is what went in to the world, not what came
     * off the sensors.
     */
    fun recorded(): List<ShakeSample> = byStep.values.sortedBy(ShakeSample::stepIndex)

    /**
     * True while the hand is still throwing these dice.
     *
     * A roll may not be declared over while this holds, however still the dice
     * look for a moment. A player who is still shaking has not finished throwing,
     * and dice that stopped in their hand would be a roll that ended because the
     * phone happened to be at the top of a swing (`openspec/specs/shake-input/design.adoc`,
     * "Shake input").
     *
     * It is a question about the *record*, so it answers the same during a live
     * roll and during a replay of one: a live sample is filed on the step the
     * world is about to take ([add]), and a replayed one on the step it drove
     * the first time, which is the same step.
     */
    fun stillShaking(step: Int): Boolean = !isStill && !letGo && step <= lastSampleStep + HOLD_STEPS

    /**
     * True on the one step at which the hand lets go of the dice: [LET_GO_STEPS]
     * after the last hard moment of a shake, for a driver that [tosses]
     * (`openspec/specs/shake-input/design.adoc`, "The hand lets go").
     *
     * Asked once per step, after [advance]. It answers from the record and
     * nothing else, so a live roll and its replay let go on the same step: the
     * quiet that ends a shake is moments the detector still records, filed on
     * the steps they arrived at, and a hand that went quiet and shook hard again
     * lets go a second time, after its second stretch.
     *
     * Sooner than the shake detector ends a shake, on purpose. The detector
     * waits `ShakeThresholds.STOP_MILLIS` of quiet before it says the shake is
     * over, which is right for deciding a roll may end and far too late for a
     * throw: dice that lay still for half a second and then leapt would be dice
     * thrown by something other than the hand.
     */
    fun lettingGo(step: Int): Boolean {
        val due =
            tosses &&
                !letGo &&
                lastActiveStep != Int.MIN_VALUE &&
                step - lastActiveStep >= quietToLetGo() &&
                // Never before the shake has properly begun: a shake that starts
                // softly dips under the threshold in its first strokes.
                lastActiveStep - firstActiveStep >= LEAST_SHAKE_STEPS
        if (!due) return false
        letGo = true
        hand = Vector3.Zero
        gravity = down
        return true
    }

    /** The moments of the shake up to [step], which is all a hand letting go there has felt. */
    fun recordedUpTo(step: Int): List<ShakeSample> = recorded().filter { it.stepIndex <= step }

    /**
     * Takes one more moment of a shake that is still happening, and puts it on
     * the next step the world will take.
     *
     * The dice are spawned when the shake begins, so most of a shake arrives
     * *after* the roll has started and has to reach it as it comes. The step
     * index a live sample carries is `ShakeRecorder`'s, counted in wall-clock
     * milliseconds from the start of the shake — and **that is a different clock
     * from the world's step counter.** They ran together while a watched roll
     * was stepped at real time; they do not once it is paced
     * ([de.drehtuer.dinfinity.simulation.api.RollPace]), and they never quite
     * did while a frame was late enough to drop steps
     * ([de.drehtuer.dinfinity.simulation.api.FrameClock.droppedSteps]).
     *
     * So a live sample is not filed under the step its own clock names. It is
     * filed under [atStep], the step the world is about to take, which is the
     * only meaning "the hand is doing this *now*" can have to a simulation. A
     * sample kept at a step the world passed a second ago drives nothing at all,
     * which is what shaking a phone at tumbling dice used to do
     * (`openspec/specs/shake-input/design.adoc`, "Shake input"); one kept at a step the
     * world will not reach for a second arrives a second late, which is what
     * pacing would otherwise have made of a second shake.
     *
     * The sample is **rewritten** to the step it was filed under rather than
     * merely stored there, so [recorded] is a record that replays: the record of
     * a throw is what actually drove it, not what came off the sensors.
     *
     * A sample for a step already held replaces it: sensors deliver faster than
     * 120 Hz and a step has one gravity.
     *
     * A sample past [ShakeSample.MAX_RECORDED] is dropped rather than kept. The
     * roll is given up at the twelve-second cap, so that sample names a step
     * that will never be taken; keeping it would let a hand that goes on shaking
     * grow this map — and the record handed out with the result — for as long as
     * it liked.
     *
     * @param atStep the next step the world will take, which the caller knows
     *   and this does not: a driver has no clock, by design.
     */
    fun add(sample: ShakeSample, atStep: Int) {
        val placed = sample.copy(stepIndex = atStep)
        if (!placed.drivesAStep) return
        if (letGo) {
            samplesAfterLetGo++
            lastStepAfterLetGo = atStep
        }
        byStep[atStep] = placed
        lastSampleStep = maxOf(lastSampleStep, atStep)
    }

    /**
     * Takes the sample belonging to [step], if there is one.
     *
     * Call this once per step, before the world is stepped: [gravity] then holds
     * the value for the step about to be taken. A step with no sample keeps the
     * direction the last one left and drops the hand's part of it — a phone that
     * has stopped being sampled has not been put down, but it is no longer being
     * shaken either.
     */
    fun advance(step: Int) {
        val sample = byStep[step]
        if (sample != null && !letGo) {
            if (isShaking(step, sample.accelerationMmPerSecond2.length)) {
                if (firstActiveStep == Int.MIN_VALUE) firstActiveStep = step
                if (lastActiveStep != Int.MIN_VALUE) longestPause = maxOf(longestPause, step - lastActiveStep)
                lastActiveStep = step
            }
        }
        when {
            // A hand that has let go drives nothing until it shakes hard again:
            // the quiet end of a shake is still recorded, but the dice are out of
            // the hand.
            letGo -> hand = Vector3.Zero
            sample != null -> {
                hand = capped(sample.accelerationMmPerSecond2)
                handFromStep = step
            }
            // The hand does not stop between sensor readings, so neither does its
            // force. It is let go only once the readings have actually stopped
            // coming, which is what ends a shake rather than what falls between two
            // moments of one.
            step - handFromStep > HOLD_STEPS -> hand = Vector3.Zero
        }
        gravity = down - hand
    }

    /**
     * The shake as it stood at [step], in a line: its first and last hard
     * moment, the quiet since, its longest pause and the quiet it waited for,
     * and how hard the hand pushed over the last [TRACE_STEPS], a tenth of a
     * gravity to the figure ([TossLog]).
     */
    fun describe(step: Int): String {
        val trace =
            (step - TRACE_STEPS..step)
                .mapNotNull { byStep[it]?.accelerationMmPerSecond2?.length }
                .joinToString(" ") { (it / TENTH_OF_A_G).roundToInt().toString() }
        return "hard $firstActiveStep..$lastActiveStep, quiet ${step - lastActiveStep}, " +
            "longest pause $longestPause, waited for ${quietToLetGo()}, pushes $trace"
    }

    /**
     * How many quiet steps after its last hard moment the hand has stopped:
     * [LET_GO_STEPS], or [PAUSE_MARGIN] times the longest quiet this shake has
     * already had between two hard moments if that is longer, and never more
     * than [MOST_LET_GO_STEPS].
     *
     * **A slow shake goes quiet in the middle of every stroke.** Its
     * acceleration passes through nought between one end of a stroke and the
     * other, and at two strokes a second it stays under the threshold for about
     * a tenth of a second each time — longer than [LET_GO_STEPS]. Measured
     * against that alone the hand let go mid-shake, the dice were tossed once
     * and driven no more, and they settled while the phone was still being
     * shaken (the owner, on the Pixel 10a). A quiet the hand has already shown
     * it makes between strokes is not the hand stopping; one half as long again
     * is. A fast shake's pauses are a step or two, so it still lets go after
     * [LET_GO_STEPS], as before.
     */
    internal fun quietToLetGo(): Int =
        ceil(longestPause * PAUSE_MARGIN).toInt().coerceIn(LET_GO_STEPS, MOST_LET_GO_STEPS)

    /**
     * Whether a moment of [strength] at [step] is the hand still shaking rather
     * than coming to a stop: over the shake detector's threshold
     * ([Release.ACTIVE_MM_PER_SECOND2]), and at least [STRONG_SHARE] of the
     * hardest moment in the last [RECENT_STEPS]. Relative as well as absolute,
     * because a hand braking from several gravities takes a sixth of a second to
     * fall under 0.6 g, and measured against the threshold alone the dice were
     * tossed after the hand had stopped and jumped.
     */
    private fun isShaking(step: Int, strength: Double): Boolean {
        while (recent.isNotEmpty() && recent.first().first < step - RECENT_STEPS) recent.removeFirst()
        recent.addLast(step to strength)
        val hardest = recent.maxOf { it.second }
        return strength >= maxOf(Release.ACTIVE_MM_PER_SECOND2, hardest * STRONG_SHARE)
    }

    /**
     * Harder than [MAX_SHAKE_MM_PER_SECOND2] is not a hand; it is a sensor fault
     * or a phone that has been dropped. Letting it through would fire the dice at
     * the walls faster than any thickness of wall survives.
     */
    private fun capped(acceleration: Vector3): Vector3 {
        val size = acceleration.length
        return if (size <= MAX_SHAKE_MM_PER_SECOND2) {
            acceleration
        } else {
            acceleration * (MAX_SHAKE_MM_PER_SECOND2 / size)
        }
    }

    companion object {
        /** Standard gravity in the units the tray is measured in. */
        const val GRAVITY_MM_PER_SECOND2: Double = 9_806.65

        /** Down, when nothing has said otherwise. */
        val DEFAULT_GRAVITY: Vector3 = Vector3(0.0, 0.0, -GRAVITY_MM_PER_SECOND2)

        /** About four gravities: harder than anyone shakes a fistful of dice. */
        const val MAX_SHAKE_MM_PER_SECOND2: Double = 40_000.0

        /**
         * How many steps the hand's last reading stands for before it is let go.
         *
         * A tenth of a second, which is a long time for a sensor and no time at
         * all for an arm. It has to be at least the gap between readings —
         * `SENSOR_DELAY_GAME` is about 50 Hz against the simulation's 120, so most
         * steps have no reading of their own and would otherwise be handed plain
         * gravity, leaving the dice driven on two steps in five and coasting
         * through the rest.
         */
        const val HOLD_STEPS: Int = 12

        /**
         * How long after its last hard moment the hand lets go, in steps (a
         * fifteenth of a second).
         * A first guess, to be set against the owner's recordings
         * (`openspec/changes/`, Step 5.8).
         */
        const val LET_GO_STEPS: Int = 8

        /**
         * How much longer than its longest pause between strokes a quiet has to
         * be before the hand has stopped ([quietToLetGo]).
         */
        const val PAUSE_MARGIN: Double = 1.5

        /**
         * The longest the hand waits before letting go, in steps (0.3 s): a shake
         * whose strokes pause longer than that is a hand that has stopped and
         * started again, and dice lying still that long before a toss would be
         * thrown by something other than the hand.
         */
        const val MOST_LET_GO_STEPS: Int = 36

        /** How far back [describe] traces the hand: about one slow stroke. */
        const val TRACE_STEPS: Int = 72

        private const val TENTH_OF_A_G: Double = GRAVITY_MM_PER_SECOND2 / 10

        /** What share of the hardest recent moment still counts as shaking ([isShaking]). */
        const val STRONG_SHARE: Double = 0.25

        /** How far back "recent" reaches, in steps: about one stroke. */
        const val RECENT_STEPS: Int = 42

        /**
         * How long a shake has to have gone on before the hand may let go, in
         * steps (0.3 s, from its first hard moment to its last).
         */
        const val LEAST_SHAKE_STEPS: Int = 36
    }
}
