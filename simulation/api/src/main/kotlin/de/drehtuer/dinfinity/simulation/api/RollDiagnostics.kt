package de.drehtuer.dinfinity.simulation.api

/**
 * A roll as a developer sees it, mid-throw: where every die is, how long each
 * has been still, what it is touching, and how often the correction ladder has
 * had to act (`openspec/specs/debug-tooling/design.adoc`, "Debug tooling").
 *
 * **It is a reading and never an input.** Nothing here reaches the solver,
 * nothing here is consulted by the ladder, and the same seed comes to the same
 * faces whether anybody is watching or not — the same promise `Renderer` makes
 * and for the same reason (`docs/architecture.adoc`, decision 38).
 * `simulation/jolt`'s `RollDiagnosticsTest` asserts it rather than assuming
 * it.
 *
 * It is a snapshot, computed when somebody asks for one. A roll nobody is
 * watching computes none of this, which is what keeps the developer toggle
 * free when it is off — and it is off on every install
 * (`AppSettings.developerTools`).
 *
 * @param steps how many fixed steps the roll has taken. Simulated time, so it
 *   means the same thing on every device.
 * @param dice one entry per die, in throw order.
 * @param corrections how many dice have been nudged while still moving
 *   (rung 2).
 * @param waiting how many dice have come to rest where they cannot be read —
 *   cocked, or standing on another die — and so will wait for the player's
 *   shake (`docs/architecture.adoc`, decision 70). It replaced a count of the
 *   dice the roll threw again by itself, which has been nought within a throw
 *   since the roll stopped doing that.
 * @param forcedSettles dice the simulation had to finish for. Should always be
 *   zero; one is a bug (`openspec/changes/`, Step 5.5).
 * @param postRestCorrections dice touched after they had come to rest. Must
 *   always be zero. Anything else is the invisible hand this app exists not to
 *   have.
 * @param contacts where the dice have hit something recently, newest last.
 * @param droppedSteps steps a frame was too late to pay for, so far in this
 *   roll ([FrameClock.droppedSteps]). The roll is unaffected — the same steps
 *   are taken in the same order and come to the same faces — so it is a
 *   smoothness figure, and the one the "is the first throw of a session
 *   different?" question needs on screen (`openspec/changes/`, Step 5.6). Nought
 *   from a roll that keeps no clock.
 */
data class RollDiagnostics(
    val steps: Int = 0,
    val dice: List<DieDiagnostic> = emptyList(),
    val corrections: Int = 0,
    val waiting: Int = 0,
    val forcedSettles: Int = 0,
    val postRestCorrections: Int = 0,
    val contacts: List<ContactPoint> = emptyList(),
    val droppedSteps: Int = 0,
) {
    init {
        require(droppedSteps >= 0) { "a roll cannot have dropped $droppedSteps steps" }
    }

    /** How many dice are in the throw. */
    val diceCount: Int get() = dice.size

    /** How many of them have come to rest. */
    val atRest: Int get() = dice.count(DieDiagnostic::atRest)

    /**
     * True when nothing has gone wrong so far.
     *
     * The same question [SimulationOutcome.clean] answers about a finished roll,
     * asked of one still in the air — so an overlay can go red the moment it
     * happens rather than once the total is on screen.
     */
    val clean: Boolean get() = forcedSettles == 0 && postRestCorrections == 0

    companion object {
        /** No roll, which is what a tray with nothing on it has to report. */
        val NONE: RollDiagnostics = RollDiagnostics()

        /**
         * How many contacts a snapshot carries.
         *
         * A hundred dice landing at once produce a hundred, and an overlay drawing
         * more dots than the tray has dice is an overlay nobody can read. The
         * newest are kept, because what is being looked for is what just happened.
         */
        const val MAX_CONTACTS: Int = 128
    }
}

/**
 * One die, as the overlay draws it.
 *
 * @param index which die, in throw order.
 * @param position where it is, in the tray's millimetres.
 * @param acrossMm how wide its collision shape is at the scale it was thrown —
 *   the footprint the overlay draws, not a picture of the solid
 *   (`openspec/specs/tables/design.adoc`, the capacity rule).
 * @param stillForSteps how long it has been slow enough to count as stopped.
 *   The rest timer: it reaches [SettleRule.REST_STEPS] and the die is read.
 * @param atRest true once it has, after which nothing may touch this die.
 * @param touchingFloor resting on or bouncing off the floor.
 * @param touchingWall against a wall.
 * @param supportedByDie standing on another die — half of what rung 2 acts on.
 * @param corrected whether this die has had its one nudge.
 *
 * It is a long list because it is a list of *facts about one die*, each of
 * which the overlay draws differently, and grouping them into a shape of their
 * own would be inventing a type nobody else has a use for.
 */
@Suppress("LongParameterList")
data class DieDiagnostic(
    val index: Int,
    val position: Vector3,
    val acrossMm: Double,
    val stillForSteps: Int,
    val atRest: Boolean,
    val touchingFloor: Boolean = false,
    val touchingWall: Boolean = false,
    val supportedByDie: Boolean = false,
    /**
     * True once this die has been read.
     *
     * What used to be here was whether the die had been *corrected*, and there
     * is no correction left in a roll to report: a die is read, or left where it
     * lies for the player's shake. This is the state that replaced it, and it is
     * the one the overlay wants — a die drawn as counted has its answer.
     */
    val countedOut: Boolean = false,
) {
    init {
        require(index >= 0) { "a die is numbered from zero, not $index" }
        require(acrossMm > 0.0) { "a die is wider than nothing, not $acrossMm mm" }
        require(stillForSteps >= 0) { "a die cannot have been still for $stillForSteps steps" }
    }

    /**
     * How far this die is through its rest timer, `0` to `1`.
     *
     * What the overlay fills the ring with. It is a fraction rather than a count
     * of steps because a quarter of a second is the thing being watched and 30
     * is an implementation of it.
     */
    val restProgress: Double get() = (stillForSteps.toDouble() / SettleRule.REST_STEPS).coerceIn(0.0, 1.0)

    /**
     * True when this die is standing on another one, and therefore has no face
     * worth reading: it is resting on something that is about to be taken away.
     * A die in this state is not counted; it waits for the player's shake.
     */
    val stacked: Boolean get() = supportedByDie
}

/**
 * Somewhere a die hit something, as the overlay marks it.
 *
 * The position is the die's own at the step it hit, rather than the contact
 * manifold the solver computed: the manifold never crosses the bridge
 * (`docs/architecture.adoc`, decision 52 — a velocity vector per die per step is
 * three floats a hundred and forty thousand times a roll), and a dot on the
 * die that hit something is what a person looking for stacking wants anyway.
 *
 * @param stepIndex which fixed step it happened on.
 * @param dieIndex which die, in throw order.
 * @param position where that die was, in the tray's millimetres.
 * @param struck what it hit.
 * @param strength how hard, `0` to `1`.
 */
data class ContactPoint(
    val stepIndex: Int,
    val dieIndex: Int,
    val position: Vector3,
    val struck: Struck,
    val strength: Double,
) {
    init {
        require(stepIndex >= 0) { "a step is counted from zero, not $stepIndex" }
        require(dieIndex >= 0) { "a die is numbered from zero, not $dieIndex" }
        require(strength in 0.0..1.0) { "$strength is not a strength between 0 and 1" }
    }
}

/**
 * Something that watches a roll's diagnostics — the debugging counterpart of
 * `Renderer` and [Impacts].
 *
 * The same sentence holds as for drawing and hearing: it is handed what
 * happened and asked for nothing back, so watching a roll cannot change it.
 * There is one implementation that relays and one that does nothing, and the
 * one that does nothing is what every install has until somebody turns the
 * developer toggle on.
 *
 * [watching] is why the toggle costs nothing when it is off: building a
 * snapshot means walking every die, so a tray asks this first and skips the
 * work entirely rather than computing a snapshot for [NONE] to drop.
 */
fun interface DebugWatch {
    /** One snapshot of the roll in progress. Returns nothing, on purpose. */
    fun saw(diagnostics: RollDiagnostics)

    /** Whether a snapshot is worth building at all. */
    val watching: Boolean get() = true

    /**
     * One displayed frame came [intervalNanos] after the one before it — the
     * frame-rate readout on the overlay (`openspec/specs/debug-tooling/design.adoc`,
     * "Debug tooling"; `docs/architecture.adoc`, decision 72).
     *
     * Only ever called for two frames in a row, never across a pause in which
     * the tray asked for none: a gap while nothing moved is not a slow frame.
     * Asked of a watcher only when [watching] is true, so a tray with the
     * developer toggle off measures nothing. Returns nothing, like [saw].
     */
    fun framed(intervalNanos: Long) = Unit

    companion object {
        /** Watches nothing, and is what a tray has until the toggle is on. */
        val NONE: DebugWatch =
            object : DebugWatch {
                override val watching: Boolean get() = false

                override fun saw(diagnostics: RollDiagnostics) = Unit
            }
    }
}
