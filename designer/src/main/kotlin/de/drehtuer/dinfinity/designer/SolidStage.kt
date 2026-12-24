package de.drehtuer.dinfinity.designer

import de.drehtuer.dinfinity.simulation.api.Quaternion
import de.drehtuer.dinfinity.simulation.api.SolidFace
import de.drehtuer.dinfinity.simulation.api.SolidFaces
import de.drehtuer.dinfinity.simulation.api.Vector3
import kotlin.math.max
import kotlin.math.sqrt

/**
 * How the die is turned on the stage, in degrees
 * (`openspec/specs/face-designer/design.adoc`, "The solid, not just the face").
 *
 * Two angles rather than a quaternion, because they are what a finger does:
 * [yaw] is the drag across, [pitch] the drag down. The pitch stops short of
 * straight up so that the die can never be looked at exactly edge-on, which is
 * the one view in which a polyhedron disappears.
 */
data class SolidTurn(val held: Quaternion = TILTED) {
    /**
     * Turned by a drag of [across] and [down], both in fractions of the stage.
     *
     * About the **reader's** axes rather than the die's: across swings it about
     * the upright of the screen and down tips it about the horizontal, wherever
     * the die happens to be pointing. That is what makes a drag do the same
     * thing twice — with the die's own axes, a die already turned a quarter
     * round answers a sideways drag by rolling.
     */
    fun dragged(across: Float, down: Float): SolidTurn = SolidTurn(swing(across * SWEEP) * tip(down * SWEEP) * held)

    /**
     * Turned by [seconds] of the spin the die does on its own.
     *
     * **About the upright of the screen, always, and from wherever the die has
     * been left.** The two halves of that are one line: composing on the left
     * means the axis is the reader's, and composing *onto* [held] means the spin
     * carries on from the orientation a drag put the die in rather than from
     * some pose of its own.
     *
     * It used to be a yaw angle applied before a lean, which is the same thing
     * as spinning about an axis carried by the die: lean the die towards you and
     * its spin axis leaned too, so a die tipped right over span like a coin on a
     * table rather than turning in the hand.
     */
    fun spun(seconds: Float): SolidTurn = SolidTurn(swing(seconds * SPIN) * held)

    /** [point] where this turn puts it. */
    fun turnedTo(point: Vector3): Vector3 = held.rotate(point)

    /** About the upright of the screen, which is the tray's `+z`. */
    private fun swing(degrees: Float): Quaternion = Quaternion.about(Vector3.Up, radiansOf(degrees))

    /** And about the horizontal of the screen, which is the tray's `+x`. */
    private fun tip(degrees: Float): Quaternion = Quaternion.about(ACROSS, radiansOf(degrees))

    companion object {
        /** The horizontal of the screen, which is the tray's `+x`. */
        private val ACROSS = Vector3(1.0, 0.0, 0.0)

        /** How far from level a die is looked at before anybody has touched it. */
        private const val LOOKED_DOWN_ON = 16.0

        /**
         * Where the die stands before anybody has touched it: looked at slightly
         * from above.
         */
        val TILTED: Quaternion = Quaternion.about(ACROSS, LOOKED_DOWN_ON * Math.PI / HALF_TURN)

        /** How far a drag across the whole stage turns the die. */
        private const val SWEEP = 176f

        /** Degrees a second of the turn the die makes on its own: once round in sixteen seconds. */
        private const val SPIN = 360f / 16

        private fun radiansOf(degrees: Float): Double = degrees * Math.PI / HALF_TURN

        private const val HALF_TURN = 180.0
    }
}

/**
 * A point on the stage, in fractions of it: `(0, 0)` is its top-left corner.
 *
 * Fractions rather than pixels for the reason a [Dot] is: what is decided here
 * is tested on a JVM and drawn on a phone, and neither of those two knows how
 * big the other's stage is.
 */
data class StagePoint(val x: Float, val y: Float)

/**
 * One closed shape on a face of the die, as it is seen.
 *
 * Rings rather than one path, and drawn under the even-odd rule, because that
 * is what a mark on a face already is: a stamped `0` is its outline and the
 * counter that leaves its hole open ([Rings]).
 *
 * @param union true for a stroke of the pen, whose rings are the discs and
 *   bands its ink covers, all wound one way ([StrokeOutline]): they are drawn
 *   under the non-zero rule, as their union, where even-odd would cut a hole
 *   wherever two of them overlap.
 * @param erases true for the eraser, which is drawn in the face's own paper
 *   rather than in [colorArgb] — on the stage as on the canvas.
 */
data class StageShape(
    val rings: List<List<StagePoint>>,
    val colorArgb: Int,
    val union: Boolean = false,
    val erases: Boolean = false,
)

/**
 * One face of the die, as it is seen.
 *
 * @param cell which face of the die this is, so the screen can say which of
 *   them is the one being drawn on.
 * @param outline the face's flat part, projected: its own polygon, pulled in
 *   to where the rounded edges begin ([RoundedSolid]).
 * @param marks what is drawn on it, furthest back first.
 * @param reach the face's sharp polygon, projected — what its marks are
 *   clipped to. A drawing that runs to the edge of a face runs round the bend
 *   on the tray, as paint would (`openspec/specs/tray-rendering/design.adoc`, "Rounded
 *   edges"), so it is not cut off where the flat part ends.
 * @param light how much of the light this face catches, `0..1`.
 * @param depth how far the middle of the face is from the eye. What the stage
 *   is sorted by, and the only thing here that is not a picture.
 */
data class StageFace(
    val cell: Int,
    val outline: List<StagePoint>,
    val marks: List<StageShape>,
    val light: Float,
    val depth: Double,
    val reach: List<StagePoint> = outline,
)

/**
 * A piece of the rounding, as it is seen: a band across an edge or a patch over
 * a corner, in the die's body colour ([RoundedSolid]).
 */
data class StageBend(val outline: List<StagePoint>, val light: Float, val depth: Double)

/**
 * The die as it is seen: its silhouette, the rounded edges and corners, and
 * the faces turned towards the viewer, each furthest first.
 */
data class Stage(
    val silhouette: List<StagePoint>,
    val faces: List<StageFace>,
    val bends: List<StageBend> = emptyList(),
)

/**
 * The die in the hand: the real polyhedron, turned, projected and drawn flat
 * (`openspec/specs/face-designer/design.adoc`, "The solid, not just the face").
 *
 * **The arithmetic is here and the picture is not.** Where a corner lands,
 * which faces are facing away, what order the rest are drawn in and how much
 * light each catches are all decisions a JVM test can hold; "does this look
 * like a die" is not, and there is nothing left in the draw lambda but paths
 * and colours (`docs/architecture.adoc`, decision 55).
 *
 * The solid itself is `simulation/api`'s ([SolidFaces]) — the same corners the
 * solver collides and the same faces the renderer's mesh is poured from — and
 * it is rounded by the radius the solver gives the die ([RoundedSolid]), so
 * moving the Edges slider is something the turning die shows.
 */
object SolidStage {
    /** [draft]'s die as it is seen when it is turned by [turn]. */
    fun of(draft: Draft, turn: SolidTurn): Stage {
        val shape = draft.die.shape
        // A long d4's ends as well as its cells, numbered after them: drawn in the
        // die's colour with nothing on them ([endOf]).
        val drawn = RoundedSolid.facesOf(shape)
        val rounded = RoundedSolid(drawn, draft.shownFinish.on(draft.die.material))
        val facing = drawn.filter { facesTheEye(it, turn) }.map(SolidFace::index).toSet()
        val seen = drawn.mapNotNull { face -> faceOf(face, draft, turn, rounded) }
        val bends =
            (rounded.bands + rounded.patches)
                .filter { bend -> bend.faces.any { it in facing } }
                .map { bend -> bendOf(bend, turn) }
        return Stage(
            // The outline of the rounded die ([RoundedSolid.outlinePoints]).
            silhouette = hullOf(rounded.outlinePoints.map { point -> pointOf(turn.turnedTo(point)) }),
            bends = bends.sortedByDescending(StageBend::depth),
            // Furthest first, which is the order paint goes on. A convex solid with
            // its back faces already dropped has nothing left that can overlap, so
            // this decides nothing about what is seen — it is what makes the stage
            // right for a solid whose faces could overlap, and it costs one sort of
            // twenty things.
            faces = seen.sortedByDescending(StageFace::depth),
        )
    }

    /**
     * [face] as it is seen, or null when it is facing away.
     *
     * The test is whether the eye is on the outward side of the face's own
     * plane, which for a convex solid is exactly "is this face one of the ones
     * you can see".
     */
    private fun faceOf(face: SolidFace, draft: Draft, turn: SolidTurn, rounded: RoundedSolid): StageFace? {
        if (!facesTheEye(face, turn)) return null
        val middle = turn.turnedTo(face.centre)
        // A long d4's ends come after its cells ([RoundedSolid.facesOf]): drawn in
        // the die's colour with nothing on them, and [SolidFace.BARE] for a cell,
        // which no cell of the canvas is, so an end is never shown as chosen.
        val cell = face.index.takeIf { it in draft.die.faces.indices }
        return StageFace(
            cell = cell ?: SolidFace.BARE,
            outline = rounded.flats.getValue(face.index).map { corner -> pointOf(turn.turnedTo(corner)) },
            marks = cell?.let {
                shapesOf(draft.face(it).marks, FaceOnSolid.basisOf(face, draft.outline), turn)
            }.orEmpty(),
            light = lightOn(turn.turnedTo(face.normal)),
            depth = (EYE - middle).length,
            reach = face.corners.map { corner -> pointOf(turn.turnedTo(corner)) },
        )
    }

    /** Whether the eye is on the outward side of [face]'s plane, which for a convex solid is "can it be seen". */
    private fun facesTheEye(face: SolidFace, turn: SolidTurn): Boolean =
        ((EYE - turn.turnedTo(face.centre)) dot turn.turnedTo(face.normal)) > 0

    /**
     * A band or a corner patch as it is seen: the outline of its corners on the
     * stage — a patch's corners come in no particular order round the corner,
     * and the outline of their projections is the patch — lit by the way it
     * faces.
     */
    private fun bendOf(bend: RoundedSolid.Bend, turn: SolidTurn): StageBend {
        val turned = bend.outline.map(turn::turnedTo)
        val middle = turned.reduce(Vector3::plus) * (1.0 / turned.size)
        return StageBend(
            outline = hullOf(turned.map(::pointOf)),
            light = lightOn(turn.turnedTo(bend.normal)),
            depth = (EYE - middle).length,
        )
    }

    /**
     * Everything drawn on a face, as the stage can show it, in the order it was
     * put down.
     *
     * **Every mark is drawn as closed shapes.** A fill, a stamped numeral and a
     * face of pips already are closed rings, and a closed ring under a
     * projection is still a closed ring with its corners in the right places —
     * so what is drawn is the shape itself rather than an impression of it. A
     * stroke of the pen is a line of a width, which a projection does not keep:
     * a width on a tilted face is wider one way than the other. So a stroke is
     * handed over as the shapes its ink covers ([StrokeOutline]) and those are
     * projected like any other ring — the line on the die is the line on the
     * canvas, foreshortened as the face is.
     *
     * It used to leave strokes out and say so under the stage, which on a die
     * drawn with the pen was a die with blank faces.
     */
    private fun shapesOf(marks: List<Mark>, basis: FaceBasis, turn: SolidTurn): List<StageShape> = marks.map { mark ->
        val rings =
            when (mark) {
                is Fill -> listOf(mark.dots)
                is Rings -> mark.rings
                is Stroke -> StrokeOutline.ringsOf(mark)
            }
        StageShape(
            rings = rings.map { ring -> ring.map { dot -> pointOf(turn.turnedTo(basis.pointOf(dot))) } },
            colorArgb = mark.colorArgb,
            union = mark is Stroke,
            erases = (mark as? Stroke)?.erases == true,
        )
    }

    /**
     * How much light a face pointing [normal] catches, `0..1`.
     *
     * One light, over the viewer's left shoulder, and a floor under it so that a
     * face turned away from it is still a face rather than a hole. What the die
     * is *made of* is the renderer's business and this is not a renderer
     * (`openspec/specs/roll-physics/design.adoc`); all this has to do is say which face is
     * which at a glance.
     */
    private fun lightOn(normal: Vector3): Float = (AMBIENT + (1 - AMBIENT) * max(0.0, normal dot LAMP)).toFloat()

    /** Where [point] lands on the stage. */
    private fun pointOf(point: Vector3): StagePoint {
        val away = point.y + EYE_DISTANCE
        return StagePoint(
            x = (HALF + REACH * point.x / away).toFloat(),
            // Up on the die is up on the stage, and a stage counts down the screen.
            y = (HALF - REACH * point.z / away).toFloat(),
        )
    }

    /**
     * The outline of [points], anticlockwise.
     *
     * What the die's silhouette is: the projection of a convex solid is the
     * convex hull of the projections of its corners. The faces cover it for
     * every solid in the catalogue but one — a coin's rim belongs to no face at
     * all, and without this a d2 turned on its side would be a disc with nothing
     * behind it (`render/filament`'s `DieMesh`, "The band around the outside of
     * a coin").
     */
    fun hullOf(points: List<StagePoint>): List<StagePoint> {
        if (points.size < TRIANGLE) return points
        val sorted = points.sortedWith(compareBy(StagePoint::x, StagePoint::y))
        val below = sideOf(sorted)
        val above = sideOf(sorted.reversed())
        return below.dropLast(1) + above.dropLast(1)
    }

    /** One side of the hull, walked in the order [points] are given in. */
    private fun sideOf(points: List<StagePoint>): List<StagePoint> {
        val walk = mutableListOf<StagePoint>()
        points.forEach { point ->
            while (walk.size >= 2 && cornerOf(walk[walk.size - 2], walk.last(), point) <= 0f) {
                walk.removeAt(walk.lastIndex)
            }
            walk.add(point)
        }
        return walk
    }

    /** Which way the corner at [b] turns, going from [a] to [c]. */
    private fun cornerOf(a: StagePoint, b: StagePoint, c: StagePoint): Float =
        (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)

    /**
     * How far the eye is from the middle of the die, in die radii.
     *
     * Far enough that the near face is not stretched out of recognition, near
     * enough that a d20 reads as a solid rather than as a flat badge.
     */
    private const val EYE_DISTANCE = 4.0

    /** Where the eye is. The stage looks along `+y`, with `+z` up and `+x` across. */
    private val EYE = Vector3(0.0, -EYE_DISTANCE, 0.0)

    /**
     * How much of the stage the die may fill at its widest.
     *
     * Left at the die's widest rather than measured off the picture: a die whose
     * size changed as it turned would be a die breathing, and the widest a
     * corner on the unit sphere can ever project to is a number this can be
     * worked out from exactly.
     */
    private const val FILLS = 0.45

    /**
     * What a die radius projects to, so that the widest of them is [FILLS].
     *
     * `1 / sqrt(d² − 1)` is the largest offset any point of a unit sphere can
     * project to from a distance `d` — the point where the line of sight grazes
     * it — so this is the exact scale rather than one somebody tried until it
     * stopped clipping.
     */
    private val REACH = FILLS * sqrt(EYE_DISTANCE * EYE_DISTANCE - 1)

    /** Which way the light comes from: over the viewer's left shoulder, from above. */
    private val LAMP = Vector3(-0.35, -0.9, 0.45).normalised()

    /** How lit a face pointing straight away from the lamp still is. */
    private const val AMBIENT = 0.45

    private const val HALF = 0.5
    private const val TRIANGLE = 3
}
