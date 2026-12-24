package de.drehtuer.dinfinity.simulation.harness

import de.drehtuer.dinfinity.core.model.Die
import de.drehtuer.dinfinity.core.model.DieInstance
import de.drehtuer.dinfinity.core.model.DieMaterial
import de.drehtuer.dinfinity.core.model.DieShape
import de.drehtuer.dinfinity.core.model.TableLook
import de.drehtuer.dinfinity.simulation.api.CapacityVerdict
import de.drehtuer.dinfinity.simulation.api.Release
import de.drehtuer.dinfinity.simulation.api.Seeds
import de.drehtuer.dinfinity.simulation.api.TableCapacity
import de.drehtuer.dinfinity.simulation.api.TableGeometry
import de.drehtuer.dinfinity.simulation.api.ThrowSpec

/**
 * What a run was asked for, read off the instrumentation arguments.
 *
 * The arguments come from a device and the parsing of them does not: a
 * misspelt shape, a dice count past the engine's cap and a run of zero rolls
 * are all mistakes somebody makes at a terminal, and all three should be
 * answered by a sentence rather than by a phone. So the whole of it is here,
 * behind a lambda that stands in for `InstrumentationRegistry.getArguments()`,
 * and is tested on the JVM.
 *
 * The pattern of taking the numbers from instrumentation arguments is
 * `FairnessTest`'s (`openspec/specs/dice-fairness/design.adoc`, "Are the dice fair") — the
 * honest number of rolls and the affordable one are not the same, so the run
 * says which it wants.
 *
 * @param label a name for the run, and for the files it writes.
 * @param shape the catalogue solid every die in the throw is.
 * @param diceCount how many dice are in each throw.
 * @param length how much of a run there is: a number of throws, or a length of
 *   time to go on throwing for ([RunLength]).
 * @param seed the run's base seed. Every roll's own seed comes from it, so one
 *   number replays a whole run.
 * @param framePaced whether each roll is stepped the way the screen steps one —
 *   a `LiveRoll.advance` per display frame, timed — rather than run flat out
 *   with no clock at all. Off by default, because a paced run takes as long as
 *   the dice really take and a thousand of those is an hour
 *   ([FrameTimes]).
 * @param table the id of the built-in table look to throw onto, or null for
 *   [PLAIN]. Only the rendered harness reads it — a look is what a frame
 *   costs to draw, and a table drawn from pictures has a material of its own
 *   (`openspec/specs/tables/design.adoc`, "Textures"). Which
 *   looks exist is the built-in package's to say, and this module does not
 *   know it, so the id travels as it was typed and is looked up on the
 *   device.
 * @param edgeRounding how round every die is, as the share of its size a set
 *   file's `edge_rounding` would give, or null for the default every die has
 *   when nothing says otherwise (`docs/architecture.adoc`, decision 94). What
 *   lets a run measure a rounder die than the built-in set has.
 * @param friction the dice's friction, or null for the default. What lets a
 *   run measure the dice at a grip other than the one they ship with — the
 *   way to ask whether a setting tuned on one engine is still the best on
 *   another.
 * @param restitution and their bounce, the same way.
 * @param releaseMmPerSecond how fast a hand tosses the dice, for a run of
 *   throws shaken and then tossed (decision 105), or null for the grid throw
 *   the harness has always made. Each roll is shaken by [HandStroke] — four
 *   strokes, the last one the way its own seed says — and tossed when it goes
 *   quiet, through the same `ShakeDriver` a live shake does.
 */
data class HarnessRequest(
    val label: String,
    val shape: DieShape,
    val diceCount: Int,
    val length: RunLength,
    val seed: Long,
    val framePaced: Boolean = false,
    val table: String? = null,
    val edgeRounding: Double? = null,
    val releaseMmPerSecond: Double? = null,
    val friction: Double? = null,
    val restitution: Double? = null,
) {
    init {
        require(diceCount in 1..TableCapacity.MAX_DICE) {
            "$diceCount dice is outside the 1..${TableCapacity.MAX_DICE} the engine takes"
        }
    }

    /**
     * The throw this asks for, on [geometry], worked out down to the scale the
     * capacity rule gives it.
     *
     * Here rather than in the instrumented test because every line of it is a
     * decision — which dice, how far shrunk, refused or not — and a decision
     * belongs where a JVM test can reach it (`docs/architecture.adoc`, decision
     * 40).
     */
    fun plan(geometry: TableGeometry = TableGeometry.referenceDevice(), table: TableLook = PLAIN): HarnessPlan {
        val die = Die.standard(shape.id, shape, materialOf(edgeRounding, friction, restitution))
        val dice = List(diceCount) { die }
        val scale =
            when (val verdict = TableCapacity.check(dice, geometry)) {
                is CapacityVerdict.Fits -> verdict.scale
                // Refused before a body is created, and said in the words the roll
                // screen would use (`openspec/specs/tables/design.adoc`). A harness asked for a throw the
                // app would not make is measuring nothing.
                is CapacityVerdict.Refused ->
                    throw IllegalArgumentException("the harness asked for a throw the table refuses: ${verdict.reason}")
            }
        return HarnessPlan(
            dice =
            dice.mapIndexed { index, each ->
                DieInstance(index = index, groupId = 0, setId = BUILT_IN, requestedSetId = BUILT_IN, die = each)
            },
            dieScale = scale,
            geometry = geometry,
            table = table,
            seed = seed,
            tossMmPerSecond = releaseMmPerSecond,
        )
    }

    companion object {
        /** How many rolls to make. Absent, with [SOAK] absent too, means no run was asked for at all. */
        const val ROLLS: String = "harness.rolls"

        /**
         * How long to go on rolling for instead — soak mode. `300`, `300s`, `5m`
         * and `1h` are all the same run ([RunLength.secondsOf]).
         */
        const val SOAK: String = "harness.soak"

        /**
         * Whether to step each roll on a frame's cadence and time the frames
         * ([FrameTimes]). Anything but `0`, `false` or nothing turns it on.
         */
        const val FRAMES: String = "harness.frames"

        /** How many dice in each throw. */
        const val DICE: String = "harness.dice"

        /** Which solid they are: a catalogue id, or `d20`, or `20`. */
        const val SHAPE: String = "harness.shape"

        /** The run's base seed. */
        const val SEED: String = "harness.seed"

        /** What to call the run, and its files. */
        const val LABEL: String = "harness.label"

        /** Which built-in table look to throw onto, by id ([table]). */
        const val TABLE: String = "harness.table"

        /** How round the dice are, as `edge_rounding` would say it ([edgeRounding]). */
        const val EDGE_ROUNDING: String = "harness.edgeRounding"

        /** The dice's friction ([friction]). */
        const val FRICTION: String = "harness.friction"

        /** The dice's bounce ([restitution]). */
        const val RESTITUTION: String = "harness.restitution"

        /** How fast a hand lets the dice go, in mm/s ([releaseMmPerSecond]). */
        const val RELEASE: String = "harness.release"

        /** Twenty dice, because that is the count Step 5.5 states its settle targets at. */
        const val DEFAULT_DICE: Int = 20

        /** And the d20, because it is the die most rolls are made of. */
        val DEFAULT_SHAPE: DieShape = DieShape.Icosahedron

        /** A run with no seed given still replays: it is seeded, just not by hand. */
        const val DEFAULT_SEED: Long = 1L

        /**
         * The run [arguments] asks for, or null when it asks for none.
         *
         * Null rather than a default run, so that the harness can sit in the
         * ordinary device suite without adding minutes to it: no
         * `harness.rolls` and no `harness.soak`, no run (`docs/build-setup.adoc`).
         */
        fun from(arguments: (String) -> String?): HarnessRequest? {
            val length = RunLength.from(arguments(ROLLS), arguments(SOAK)) ?: return null
            val shape = arguments(SHAPE)?.let(::shapeOf) ?: DEFAULT_SHAPE
            val diceCount = arguments(DICE)?.trim()?.toIntOrNull() ?: DEFAULT_DICE
            val table = arguments(TABLE)?.trim()?.takeIf(String::isNotEmpty)
            val edgeRounding = edgeRoundingOf(arguments(EDGE_ROUNDING))
            val release = releaseOf(arguments(RELEASE))
            val friction = boundedOf(arguments(FRICTION), "friction", DieMaterial.FrictionRange)
            val restitution = boundedOf(arguments(RESTITUTION), "restitution", DieMaterial.RestitutionRange)
            return HarnessRequest(
                label =
                arguments(LABEL)?.trim()?.takeIf(String::isNotEmpty)
                    ?: labelOf(diceCount, shape, length, table, edgeRounding, release, friction, restitution),
                shape = shape,
                diceCount = diceCount,
                length = length,
                seed = arguments(SEED)?.trim()?.toLongOrNull() ?: DEFAULT_SEED,
                framePaced = asked(arguments(FRAMES)),
                table = table,
                edgeRounding = edgeRounding,
                releaseMmPerSecond = release,
                friction = friction,
                restitution = restitution,
            )
        }

        /**
         * The [name]d value [value] asks for, or null when it asks for none.
         * Refused outside [range] — what a set file may say — for the reason
         * [edgeRoundingOf] gives.
         */
        fun boundedOf(value: String?, name: String, range: ClosedFloatingPointRange<Double>): Double? {
            val text = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
            val number = text.toDoubleOrNull()
            require(number != null && number in range) {
                "a $name of \"$text\" is not a number between ${range.start} and ${range.endInclusive}"
            }
            return number
        }

        /**
         * How fast [value] asks a hand to let the dice go, or null when it asks for
         * the grid throw.
         *
         * Refused rather than clamped outside the speeds a release can have
         * ([Release.LEAST_MM_PER_SECOND]..[Release.MOST_MM_PER_SECOND]), for the
         * reason [edgeRoundingOf] gives: a measurement of a throw the app cannot
         * make is no measurement of the app.
         */
        fun releaseOf(value: String?): Double? {
            val text = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
            val speed = text.toDoubleOrNull()
            require(speed != null && speed in Release.LEAST_MM_PER_SECOND..Release.MOST_MM_PER_SECOND) {
                "a release at \"$text\" is not a speed between " +
                    "${Release.LEAST_MM_PER_SECOND} and ${Release.MOST_MM_PER_SECOND} mm/s"
            }
            return speed
        }

        /**
         * The share [value] asks the dice to be rounded by, or null when it asks
         * for nothing.
         *
         * Refused rather than clamped when it is outside what a set file may say
         * ([DieMaterial.EdgeRoundingRange]): a run is a measurement somebody asked
         * for at the terminal, and a measurement quietly made of a different die
         * is worse than a sentence saying why it was not made. `FairnessTest`
         * reads its own argument through this too.
         */
        fun edgeRoundingOf(value: String?): Double? {
            val text = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
            val share = text.toDoubleOrNull()
            require(share != null && share in DieMaterial.EdgeRoundingRange) {
                "an edge rounding of \"$text\" is not a share of the die's size between " +
                    "${DieMaterial.EdgeRoundingRange.start} and ${DieMaterial.EdgeRoundingRange.endInclusive}"
            }
            return share
        }

        /**
         * The material a die rounded by [edgeRounding], with [friction] and
         * [restitution], is made of: the default, but for whichever of them is
         * given.
         */
        fun materialOf(edgeRounding: Double?, friction: Double? = null, restitution: Double? = null): DieMaterial {
            val standard = DieMaterial()
            return standard.copy(
                edgeRounding = edgeRounding ?: standard.edgeRounding,
                friction = friction ?: standard.friction,
                restitution = restitution ?: standard.restitution,
            )
        }

        /**
         * What a run calls itself when nobody named it.
         *
         * A soak says so in its own name, because the files are named after the
         * label and a soak of `20d20` that overwrote the `20d20` run beside it
         * would be two measurements in one file name. A run on a named [table]
         * says that too, for the same reason. One parameter per thing a run can be
         * asked to vary, because the name has to say each of them: fewer would be
         * a label two different runs share.
         */
        @Suppress("LongParameterList")
        fun labelOf(
            diceCount: Int,
            shape: DieShape,
            length: RunLength,
            table: String? = null,
            edgeRounding: Double? = null,
            releaseMmPerSecond: Double? = null,
            friction: Double? = null,
            restitution: Double? = null,
        ): String = buildString {
            append(diceCount)
            append('d')
            append(shape.faceCount)
            if (table != null) append('-').append(table)
            if (edgeRounding != null) append("-round").append(edgeRounding)
            if (releaseMmPerSecond != null) append("-release").append(releaseMmPerSecond.toInt())
            if (friction != null) append("-friction").append(friction)
            if (restitution != null) append("-bounce").append(restitution)
            if (length is RunLength.Soak) append("-soak")
        }

        /**
         * Whether a flag argument means yes.
         *
         * Absent is no, and so are the two spellings of no that a shell or a
         * person produces — `0` and `false` — because `-e harness.frames 0` is
         * what somebody writes to turn a thing off and a flag that read it as yes
         * would be a switch with one position.
         */
        fun asked(value: String?): Boolean = when (value?.trim()?.lowercase()) {
            null, "", "0", "false", "no" -> false
            else -> true
        }

        /**
         * The catalogue solid [name] means.
         *
         * Three spellings, because all three are what somebody types: the
         * catalogue id (`icosahedron`), the die (`d20`) and the bare face count
         * (`20`). A name that is none of them is refused with the list, which is
         * shorter than the guess it would otherwise take.
         */
        fun shapeOf(name: String): DieShape {
            val wanted = name.trim().lowercase()
            val faces = wanted.removePrefix("d").toIntOrNull()
            return DieShape.entries.firstOrNull { it.id == wanted || it.faceCount == faces }
                ?: throw IllegalArgumentException(
                    "there is no die called \"$name\"; the catalogue has " +
                        DieShape.entries.joinToString { "${it.id} (d${it.faceCount})" },
                )
        }

        private const val BUILT_IN = "builtin"

        /** The tray's physics with none of its looks, which is all a headless run needs. */
        val PLAIN: TableLook = TableLook(id = "plain", name = "Plain")
    }
}

/**
 * The throw a request came to, ready to be run roll after roll.
 *
 * @param dice the dice, in throw order.
 * @param dieScale how far down the capacity rule shrank them.
 * @param geometry the tray they are thrown in.
 * @param table its friction and restitution.
 * @param seed the run's base seed.
 * @param tossMmPerSecond how fast a hand tosses every throw after shaking
 *   it ([HandStroke]), or null for the grid throw.
 */
data class HarnessPlan(
    val dice: List<DieInstance>,
    val dieScale: Double,
    val geometry: TableGeometry,
    val table: TableLook,
    val seed: Long,
    val tossMmPerSecond: Double? = null,
) {
    /**
     * The throw for roll [index].
     *
     * Its seed goes through [Seeds.derived] rather than being counted up,
     * because two seeds that differ in their low bits are not two independent
     * streams — a harness resting on rolls that are not independent cannot say
     * anything about the physics (`simulation/api`'s `Seeds`). The roll number
     * still decides it, so a run is as repeatable as the number it started from.
     */
    fun specFor(index: Int): ThrowSpec = ThrowSpec(
        dice = dice,
        geometry = geometry,
        table = table,
        seed = Seeds.derived(seed, index),
        dieScale = dieScale,
        shake = tossMmPerSecond?.let { HandStroke.of(it, Seeds.derived(seed, index)) } ?: emptyList(),
        toss = tossMmPerSecond != null,
    )
}
