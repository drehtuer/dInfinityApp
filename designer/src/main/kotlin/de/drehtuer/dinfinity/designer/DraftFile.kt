package de.drehtuer.dinfinity.designer

import de.drehtuer.dinfinity.core.model.Die
import de.drehtuer.dinfinity.core.model.DieMaterial
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * One draft as text, and back (`openspec/specs/face-designer/design.adoc`, "Drawing tools").
 *
 * Through the JSON DOM with every field taken by hand, the way
 * `core/collection` and `dicesets/format` read their files. A draft is the
 * app's own and not a stranger's, so there is no report and no list of
 * problems: anything that does not read is simply not a draft, and the
 * drawing somebody starts is a blank one. The reason for reading it this way
 * anyway is the other one — a deserializer's idea of the file is the class
 * shape of the day, and a draft has to survive the class changing under it.
 *
 * **What is stored is the strokes, not the undo stack.** Undo is unlimited
 * *within a session*, which is what `openspec/specs/face-designer/design.adoc` promises, and a
 * history restored from disk would be a history of a sitting that ended —
 * pressing undo and watching a drawing rewind past the point you opened it is
 * not what that button means.
 *
 * **The die is stored as its id**, not copied whole. A draft is a drawing *on*
 * a die and the die belongs to a dice set; carrying a copy would let a draft
 * go on describing a die whose set has been changed under it. A draft whose
 * die is not installed is not offered — and its file is kept rather than
 * deleted, so re-installing the package brings the drawing back, which is the
 * rule the default set and the default table already follow
 * (`openspec/specs/dice-set-format/design.adoc`).
 */
object DraftFile {
    /**
     * What [FORMAT] a reader can make sense of.
     *
     * Bumped when the shape changes — and **not** when it is merely extended. A
     * fill is a new kind of entry in the list that was already there, so every
     * draft written before fills existed reads exactly as it did, and a build
     * that predates them drops a fill it cannot draw rather than losing the
     * drawing around it. Bumping the number instead would blank every drawing on
     * the device to spare an older build one shape, which is not a trade.
     *
     * **Format 2 is a change of meaning, not of shape.** The fields are the
     * same, but on a d10 or a d18 the numbers are fractions of a different
     * canvas: format 1 masked both into one shared kite, format 2 masks each
     * into its own face ([SharedKite], `docs/architecture.adoc` decision 86). An
     * older build reading a format-2 kite drawing would draw it in the wrong
     * place, which is worse than not reading it; this build reads format 1 and
     * carries a kite drawing across on the way in, and every draft is written
     * back as format 2 the next time it is saved.
     */
    const val FORMAT: Int = 2

    /** The format before the kites were split, which is still read ([read]). */
    const val SHARED_KITE_FORMAT: Int = 1

    private val json = Json { ignoreUnknownKeys = true }

    /** [draft] as the text of its file. */
    fun write(draft: Draft): String {
        val faces =
            draft.faces
                .filterValues { it.marks.isNotEmpty() }
                .toSortedMap()
                .map { (cell, drawing) ->
                    JsonObject(
                        mapOf(
                            CELL to JsonPrimitive(cell),
                            STROKES to JsonArray(drawing.marks.map(::markOf)),
                        ),
                    )
                }
        return json.encodeToString(
            JsonElement.serializer(),
            JsonObject(
                buildMap {
                    put(FORMAT_KEY, JsonPrimitive(FORMAT))
                    put(DIE, JsonPrimitive(draft.die.id))
                    put(FACES, JsonArray(faces))
                    draft.finish?.let { put(FINISH, finishOf(it)) }
                },
            ),
        )
    }

    /**
     * What the die is made of and how round it is, as four named numbers
     * (`openspec/specs/face-designer/design.adoc`, "Material, colour and edges").
     *
     * A field of its own beside the faces rather than a new format: a draft
     * without it reads exactly as before, and a build that predates it drops it
     * and keeps the drawing — the rule fills and stamps already follow.
     */
    private fun finishOf(finish: DieFinish): JsonObject = JsonObject(
        mapOf(
            ROUGHNESS to JsonPrimitive(finish.roughness),
            METALLIC to JsonPrimitive(finish.metallic),
            TRANSLUCENCY to JsonPrimitive(finish.translucency),
            EDGE_ROUNDING to JsonPrimitive(finish.edgeRounding),
            COLOUR to JsonPrimitive(finish.colorArgb),
            NUMBER_COLOUR to JsonPrimitive(finish.numberColorArgb),
        ),
    )

    /** Which die [text] is a drawing on, or null when it is not a draft at all. */
    fun dieOf(text: String): String? = root(text)?.get(DIE)?.string()

    /**
     * [text] as a drawing on [die], or null when it is not one.
     *
     * [die] is passed in rather than built from the file, so a draft can only
     * ever be read back onto the die it was drawn on. A cell the die does not
     * have is dropped rather than refused: a die whose set gained a face is a
     * die somebody can go on drawing, and the alternative is losing the whole
     * drawing over one cell.
     *
     * A format-1 draft reads too. On every die but the d10 and the d18 the two
     * formats mean the same thing; on those two its marks are carried off the
     * shared kite they were drawn against onto the die's own ([SharedKite]), so
     * the drawing lands on the die where it always did.
     */
    fun read(text: String, die: Die): Draft? {
        val root = root(text)?.takeIf { it[DIE]?.string() == die.id } ?: return null
        val format = root.int(FORMAT_KEY)?.takeIf { it == FORMAT || it == SHARED_KITE_FORMAT } ?: return null
        val faces =
            (root[FACES] as? JsonArray).orEmpty().mapNotNull { face ->
                val cell = (face as? JsonObject)?.int(CELL)?.takeIf { it in die.faces.indices }
                val read = cell?.let { (face[STROKES] as? JsonArray).orEmpty().mapNotNull(::markFrom) }
                val marks = if (read != null &&
                    format == SHARED_KITE_FORMAT
                ) {
                    SharedKite.carried(read, die.shape)
                } else {
                    read
                }
                if (cell == null ||
                    marks.isNullOrEmpty()
                ) {
                    null
                } else {
                    cell to FaceDrawing(marks = FaceDrawing.sunk(marks))
                }
            }
        return Draft(die = die, faces = faces.toMap(), finish = finishFrom(root[FINISH]))
    }

    private fun root(text: String): JsonObject? = runCatching {
        json.parseToJsonElement(text)
    }.getOrNull() as? JsonObject

    /**
     * One mark.
     *
     * The dots are a flat list of numbers rather than a list of pairs: it is
     * half the file for the same drawing, and a stroke is a path rather than a
     * collection of objects. A fill is the same list standing for the boundary
     * of its region, told apart by [FILLS] — the one field a stroke never
     * carries, so a reader that does not know about fills drops them and keeps
     * the rest.
     *
     * A stamp is the same list again, every ring of the glyph end to end, with
     * [RINGS] saying how long each one is. The lengths rather than a list of
     * lists, so that the dots of every kind of mark are written and read the one
     * way — and so that a reader that predates stamps drops them and keeps the
     * drawing around them, exactly as it does a fill.
     *
     * A d6's pips are rings too, and carry [EYES] beside them to say they are
     * pips rather than a glyph — which is the one thing a drawing cannot work
     * out from the shapes, and the thing "fill all with eyes" and "fill all
     * with numbers" both need to know (`FaceEyes`). A reader that predates them
     * reads them as a stamp of six circles, which is what they look like;
     * nothing is lost and nothing is drawn wrongly.
     */
    private fun markOf(mark: Mark): JsonObject = JsonObject(
        buildMap {
            put(COLOUR, JsonPrimitive(mark.colorArgb))
            when (mark) {
                is Stroke -> {
                    put(WIDTH, JsonPrimitive(mark.width))
                    put(ERASES, JsonPrimitive(mark.erases))
                }

                is Fill -> put(FILLS, JsonPrimitive(true))

                is Rings -> {
                    put(RINGS, JsonArray(mark.rings.map { JsonPrimitive(it.size) }))
                    if (mark is Eyes) put(EYES, JsonPrimitive(true))
                }
            }
            put(DOTS, JsonArray(mark.dots.flatMap { listOf(JsonPrimitive(it.x), JsonPrimitive(it.y)) }))
        },
    )

    /**
     * One mark back, or null when it is not one.
     *
     * Everything is read first and judged afterwards, in one `when`, rather than
     * abandoned field by field: what makes a stroke and what makes a fill differ
     * by two fields, and the difference is easier to see written out than spread
     * across five early exits.
     */
    private fun markFrom(element: JsonElement): Mark? {
        val mark = element as? JsonObject ?: return null
        val colour = (mark[COLOUR] as? JsonPrimitive)?.content?.toIntOrNull()
        val fills = (mark[FILLS] as? JsonPrimitive)?.content?.toBooleanStrictOrNull() ?: false
        // Nothing at all for a mark that carries no rings, and a ring of zero for
        // one whose lengths are not numbers — which `Stamp.of` refuses like any
        // other ring that encloses nothing.
        val rings = (mark[RINGS] as? JsonArray)?.map { (it as? JsonPrimitive)?.content?.toIntOrNull() ?: 0 }
        val eyes = (mark[EYES] as? JsonPrimitive)?.content?.toBooleanStrictOrNull() ?: false
        val dots = dotsOf(mark, least = if (fills || rings != null) DOTS_OF_A_REGION else DOTS_OF_A_STROKE)
        if (colour == null || dots == null) return null
        return when {
            rings != null && eyes -> Eyes.of(rings, dots, colour)
            rings != null -> Stamp.of(rings, dots, colour)
            fills -> Fill(dots = dots, colorArgb = colour)
            else -> strokeFrom(mark, dots, colour)
        }
    }

    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.content?.toIntOrNull()

    private fun JsonElement.string(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonArray?.orEmpty(): List<JsonElement> = this ?: emptyList()
}

// The draft file's own keys, and the two counts that say what a path is.
// File-private rather than the object's, so the small readers below can see
// them without being members of it.

/** Two numbers to a dot, and a stroke of one dot is a tap rather than a line. */
private const val DOTS_OF_A_STROKE = 4

/** A region needs three corners before it is a region. */
private const val DOTS_OF_A_REGION = 6

private const val FORMAT_KEY = "format"
private const val DIE = "die"
private const val FACES = "faces"
private const val CELL = "cell"
private const val STROKES = "strokes"
private const val COLOUR = "color"
private const val WIDTH = "width"
private const val ERASES = "erases"
private const val FILLS = "fill"
private const val RINGS = "rings"
private const val EYES = "eyes"
private const val DOTS = "dots"
private const val FINISH = "finish"
private const val ROUGHNESS = "roughness"
private const val METALLIC = "metallic"
private const val TRANSLUCENCY = "translucency"
private const val EDGE_ROUNDING = "edge_rounding"
private const val NUMBER_COLOUR = "number_color"

// Where each of the four is in the list `finishFrom` reads them into.
private const val FINISH_ROUGHNESS = 0
private const val FINISH_METALLIC = 1
private const val FINISH_TRANSLUCENCY = 2
private const val FINISH_EDGE_ROUNDING = 3

/**
 * The die's finish, or null when the draft carries none or one that does not
 * read.
 *
 * All four numbers or nothing: a finish with one missing is not one this
 * wrote, and filling the gap with a default would be choosing a material on
 * somebody's behalf. The two colours are another matter: a finish written
 * before there was a colour to choose has none, and the die it describes was
 * the built-in colour — which is what it reads as. What does read is clamped
 * to the set file's limits ([DieFinish.of]), so a draft edited on disk cannot
 * hand the package a value the validator would have to bring back.
 */
private fun finishFrom(element: JsonElement?): DieFinish? {
    val finish = element as? JsonObject ?: return null
    val numbers =
        listOf(ROUGHNESS, METALLIC, TRANSLUCENCY, EDGE_ROUNDING).map { key ->
            (finish[key] as? JsonPrimitive)?.content?.toDoubleOrNull()?.takeIf(Double::isFinite)
        }
    val read = numbers.filterNotNull().takeIf { it.size == numbers.size } ?: return null

    fun colour(key: String): Int? = (finish[key] as? JsonPrimitive)?.content?.toIntOrNull()
    return DieFinish.of(
        DieMaterial(
            roughness = read[FINISH_ROUGHNESS],
            metallic = read[FINISH_METALLIC],
            translucency = read[FINISH_TRANSLUCENCY],
            edgeRounding = read[FINISH_EDGE_ROUNDING],
            colorArgb = colour(COLOUR) ?: DieMaterial.DEFAULT_COLOR_ARGB,
            numberColorArgb = colour(NUMBER_COLOUR) ?: DieMaterial.DEFAULT_NUMBER_COLOR_ARGB,
        ),
    )
}

/**
 * The dots of one mark, or null when they are not dots.
 *
 * An odd count is half a point, and a `null` is something that was not a
 * number. Either way the path is not the path that was drawn.
 */
private fun dotsOf(mark: JsonObject, least: Int): List<Dot>? {
    val numbers = (mark[DOTS] as? JsonArray).orEmpty().map { (it as? JsonPrimitive)?.content?.toFloatOrNull() }
    if (numbers.size < least || numbers.size % 2 != 0 || numbers.any { it == null }) return null
    return numbers.filterNotNull().chunked(2) { Dot(x = it[0], y = it[1]) }
}

/**
 * The one kind of mark that carries a width, or null when it does not.
 *
 * Out here rather than inside [DraftFile] for the reason [dotsOf] is: reading
 * a mark is a handful of small questions about JSON, and an object that
 * answers all of them is an object with a dozen functions on it. Out here they
 * are file-private either way.
 */
private fun strokeFrom(mark: JsonObject, dots: List<Dot>, colour: Int): Mark? {
    val width = (mark[WIDTH] as? JsonPrimitive)?.content?.toFloatOrNull() ?: return null
    return Stroke(
        dots = dots,
        colorArgb = colour,
        width = width,
        erases = (mark[ERASES] as? JsonPrimitive)?.content?.toBooleanStrictOrNull() ?: false,
    )
}
