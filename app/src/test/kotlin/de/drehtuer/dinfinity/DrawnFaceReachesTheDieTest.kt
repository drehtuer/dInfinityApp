package de.drehtuer.dinfinity

import de.drehtuer.dinfinity.core.model.AtlasImage
import de.drehtuer.dinfinity.core.model.Die
import de.drehtuer.dinfinity.core.model.DieShape
import de.drehtuer.dinfinity.core.model.ShapeAtlas
import de.drehtuer.dinfinity.designer.BitmapAtlas
import de.drehtuer.dinfinity.designer.Draft
import de.drehtuer.dinfinity.designer.FaceFill
import de.drehtuer.dinfinity.designer.Fill
import de.drehtuer.dinfinity.designer.MinePackage
import de.drehtuer.dinfinity.dicesets.builtin.BuiltinDiceSet
import de.drehtuer.dinfinity.dicesets.install.InstalledArtwork
import de.drehtuer.dinfinity.dicesets.install.InstalledPackage
import de.drehtuer.dinfinity.dicesets.install.InstalledSets
import de.drehtuer.dinfinity.render.filament.AtlasCache
import de.drehtuer.dinfinity.render.filament.AtlasKey
import de.drehtuer.dinfinity.simulation.api.SolidFace
import de.drehtuer.dinfinity.simulation.api.SolidFaces
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/**
 * A face somebody drew reaches the die that is thrown — all of it, where the
 * die shows it (`openspec/specs/face-designer/design.adoc`, "Export details";
 * `openspec/specs/dice-set-format/design.adoc`, "Textures").
 *
 * **This is the check that was missing, and it is why a device session found
 * the fault instead.** The chain from a drawing to a pixel on the tray runs
 * through six modules — `Atlas` plans it, `BitmapAtlas` paints it,
 * `MinePackage` writes the file, `InstalledSets` validates the folder,
 * `InstalledArtwork` reads it back, [DieArtwork] answers the renderer's
 * [AtlasKey] — and every link of it had tests of its own. What nothing
 * asserted was the thing a player sees: that the pixels come out where the
 * *mesh samples them*.
 *
 * They did not. A cell is sampled in the face's own frame, with the face's up
 * taken as `+z` flattened onto it (`openspec/specs/dice-set-format/design.adoc`, "Up is `+z`"), and
 * the canvas masks every cell into one canonical outline — a triangle on its
 * point, a square on an edge, a kite with its short tip up. Those are not the
 * same polygon: a d20's is turned by up to 60°, a d10's by up to 154°, and
 * every one of them is drawn at 0.96 of the size the die shows. So a bucket
 * fill of a whole face came out covering part of the face, and the printed
 * label showed through the rest — which is exactly "shows the face numbers
 * and does not show the face colour".
 *
 * The test is therefore written as the promise rather than as the bug: fill a
 * face, and every point the die shows of that face carries the fill.
 *
 * It needs Robolectric's native graphics, because the one thing in the export
 * that cannot be arithmetic is putting the pixels down ([BitmapAtlas]) and the
 * one thing in the read-back that cannot is taking them up again
 * (`AtlasDecoder`). Everything between them is plain Kotlin, and this is what
 * holds the two ends to each other.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DrawnFaceReachesTheDieTest {
    private lateinit var root: File

    @Before
    fun setUp() {
        root = Files.createTempDirectory("dicesets").toFile()
    }

    @Test
    fun `the cell somebody drew is not empty in the atlas the renderer is handed`() {
        val die = builtin("d20")
        val atlas = atlasOf(filled(die, face = 7))

        assertEquals(emptyList<Int>(), listOf(7).filter { it in atlas.emptyCells(die.faces.size) })
    }

    @Test
    fun `and the cells nobody drew are clear, so those faces print their labels`() {
        // The documented half of the behaviour, which is not the bug: a clear
        // cell is a face that shows its number, deliberately (`openspec/specs/dice-set-format/design.adoc`,
        // "Labels, and the artwork over them").
        val die = builtin("d20")
        val atlas = atlasOf(filled(die, face = 7))

        assertEquals(die.faces.indices.toList() - 7, atlas.emptyCells(die.faces.size))
    }

    @Test
    fun `a whole-face fill covers the whole of the face the die shows`() {
        // The one that failed, and the one worth keeping. Every shape at once
        // rather than one assertion each, so that a run says
        // which shapes are wrong and by how much rather than stopping at the
        // first — the difference between "the exporter is off" and "the exporter
        // is off by a different turn on every solid", which is what it was.
        val missed =
            DieShape.entries.mapNotNull { shape ->
                val die = builtinOf(shape) ?: return@mapNotNull null
                val atlas = atlasOf(filledThroughout(die))
                // Every face, not the first: the turn is a property of where the
                // face sits on the solid, so a d12 whose face 0 happens to be
                // upright says nothing at all about its other eleven.
                val bare = die.faces.indices.sumOf { face -> bareSamples(atlas, shape, face).size }
                val of = die.faces.indices.sumOf { face -> samplesIn(SolidFaces.of(shape)[face]).size }
                if (bare == 0) null else "${shape.id} $bare/$of"
            }

        assertTrue(
            "points the die shows and a fill of every face does not cover: $missed",
            missed.isEmpty(),
        )
    }

    @Test
    fun `and it fits the face rather than spilling past it`() {
        // Covering is half of fitting. The d10 and the d18 used to share one
        // canvas kite that was neither die's face, and the exporter grew it until
        // it covered — 1.20 and 1.37 times what fitted — so a fill reached past
        // every edge of the face and a drawing came out larger than it was drawn.
        // With each die's own polygon as the canvas outline the paint stops at the
        // face: a little way outside each edge the cell is clear again. The coin
        // is left out, its canvas being a disc and its cell copied square on.
        val spilled =
            (DieShape.entries - DieShape.Coin).mapNotNull { shape ->
                val die = builtinOf(shape) ?: return@mapNotNull null
                val atlas = atlasOf(filledThroughout(die))
                val painted =
                    die.faces.indices.sumOf { face ->
                        samplesOutside(SolidFaces.of(shape)[face]).count { at ->
                            val (x, y) = pixelOf(atlas, shape, face, at)
                            atlas.alphaAt(x, y) > AtlasImage.CLEAR_ALPHA
                        }
                    }
                if (painted == 0) null else "${shape.id} $painted"
            }

        assertTrue("points outside a face that a fill of every face painted: $spilled", spilled.isEmpty())
    }

    @Test
    fun `and it is the colour that was drawn rather than the die's own`() {
        val die = builtin("d20")
        val atlas = atlasOf(filled(die, face = 0))
        val middle = pixelOf(atlas, die.shape, face = 0, at = 0.5 to 0.5)

        assertEquals(0xCC, red(atlas, middle))
        assertEquals(0x22, green(atlas, middle))
        assertEquals(0x22, blue(atlas, middle))
        assertEquals(0xFF, atlas.alphaAt(middle.first, middle.second))
    }

    /** The bundled die called [id], which is what a drawing is started from. */
    @Test
    fun `a drawing rolled again is the new drawing, not the one the tray saw first`() {
        // What the owner saw on the Pixel 10a: eyes on a d6, cleared in the
        // designer, rolled again — and the tray still threw the eyes, because the
        // engine's atlas cache keyed the picture by package and path alone and
        // *Roll it* rewrites "My dice" under both unchanged.
        val die = builtin("d6")
        val installed = InstalledSets(root)
        val artwork = InstalledArtwork(installed)
        val drawn = DieArtwork(stamped = artwork::stamp, read = artwork::read)
        val cache = AtlasCache(artwork = drawn, upload = { it }, destroy = {}, stamp = drawn::stamp)

        val key = install(filled(die, face = 0))
        val first = cache.of(key) ?: error("nothing was drawn the first time")
        assertTrue("face 0 was drawn", 0 !in first.emptyCells(die.faces.size))

        // Face 0 cleared and face 1 drawn instead: a package with nothing drawn
        // at all has no die in it to throw.
        val rewritten = install(filled(die, face = 1))
        File(File(root, MinePackage.ID), AtlasKey.split(rewritten)!!.second).apply {
            setLastModified(lastModified() + REWRITTEN_LATER_MS)
        }
        val second = cache.of(rewritten)

        assertEquals("the same package and path both times", key, rewritten)
        val now = second ?: error("nothing was drawn the second time")
        assertTrue("the cleared face came back drawn", 0 in now.emptyCells(die.faces.size))
        assertTrue("the new stroke is missing", 1 !in now.emptyCells(die.faces.size))
    }

    private fun builtin(id: String): Die = BuiltinDiceSet.set.die(id) ?: error("the bundled set has no '$id'")

    /** The first bundled die of [shape], or null when the set has none. */
    private fun builtinOf(shape: DieShape): Die? = BuiltinDiceSet.set.dice.firstOrNull { it.shape == shape }

    /** [die] with the bucket run over one face, which is the ordinary use of it. */
    private fun filled(die: Die, face: Int): Draft =
        Draft(die = die).onFace(face) { it.draw(Fill(dots = FaceFill.FACE, colorArgb = PAINT)) }

    /** And with it run over every face, which is a die somebody has coloured in. */
    private fun filledThroughout(die: Die): Draft = die.faces.indices.fold(Draft(die = die)) { draft, face ->
        draft.onFace(face) { it.draw(Fill(dots = FaceFill.FACE, colorArgb = PAINT)) }
    }

    /**
     * The atlas [draft] ends up as, by the road the app actually takes.
     *
     * Painted on a device, written into a package, validated as a stranger's
     * package is, installed in a folder, found again by set id, and read back
     * through the key the renderer would hand over. Nothing is short-circuited,
     * because every one of those steps is a step that could drop the picture.
     */
    private fun atlasOf(draft: Draft): AtlasImage {
        val key = install(draft)
        val installed = InstalledSets(root)
        val artwork = DieArtwork(read = InstalledArtwork(installed)::read)
        return artwork(key) ?: error("the renderer would be handed nothing for '$key'")
    }

    /**
     * [draft] written into "My dice" the way *Roll it* writes it, and the key
     * the renderer would ask for its die's atlas by.
     */
    private fun install(draft: Draft): String {
        val files =
            MinePackage.of(
                drawings = listOf(draft),
                license = "CC0-1.0",
                author = null,
                painter = BitmapAtlas(),
            )
        files.forEach { (path, bytes) ->
            val file = File(File(root, MinePackage.ID), path)
            file.parentFile?.mkdirs()
            file.writeBytes(bytes)
        }
        val installed = InstalledSets(root)
        val ready = installed.find(MinePackage.ID) as? InstalledPackage.Ready ?: error("the package did not install")
        val die = ready.set.die(draft.die.id) ?: error("'${draft.die.id}' is not in the package")
        val path = die.texturePath ?: error("'${die.id}' came out of the exporter with no texture")
        return AtlasKey.of(MinePackage.ID, path)
    }

    /** The points of [face]'s cell the die shows that the atlas leaves clear. */
    private fun bareSamples(atlas: AtlasImage, shape: DieShape, face: Int): List<Pair<Double, Double>> =
        samplesIn(SolidFaces.of(shape)[face]).filter { at ->
            val (x, y) = pixelOf(atlas, shape, face, at)
            atlas.alphaAt(x, y) <= AtlasImage.CLEAR_ALPHA
        }

    /**
     * Points well inside the polygon the mesh samples for [face], in cell
     * coordinates.
     *
     * Corners and edge midpoints, pulled in a twentieth of the way to the
     * middle so that nothing here is a question about the last pixel of a hard
     * clip. Every one of them is a place the die really does show.
     */
    private fun samplesIn(face: SolidFace): List<Pair<Double, Double>> {
        val corners = face.corners.map(face::cellOf)
        val middles =
            corners.indices.map { at ->
                val next = corners[(at + 1) % corners.size]
                (corners[at].first + next.first) / 2 to (corners[at].second + next.second) / 2
            }
        return (corners + middles).map { (u, v) ->
            MIDDLE + (u - MIDDLE) * INSIDE to MIDDLE + (v - MIDDLE) * INSIDE
        }
    }

    /**
     * Points just outside the polygon the mesh samples for [face]: the middle
     * of each edge, pushed a tenth further from the middle of the face.
     *
     * Edge middles rather than corners, because a corner can sit on the edge of
     * the cell and a tenth past it is the next cell over. Anything that still
     * lands at the rim of the cell is dropped for the same reason.
     */
    private fun samplesOutside(face: SolidFace): List<Pair<Double, Double>> {
        val corners = face.corners.map(face::cellOf)
        return corners.indices
            .map { at ->
                val next = corners[(at + 1) % corners.size]
                val (u, v) = (corners[at].first + next.first) / 2 to (corners[at].second + next.second) / 2
                MIDDLE + (u - MIDDLE) * OUTSIDE to MIDDLE + (v - MIDDLE) * OUTSIDE
            }.filter { (u, v) -> u in RIM..1 - RIM && v in RIM..1 - RIM }
    }

    /** Where [at] in [face]'s cell lands in the whole image. */
    private fun pixelOf(atlas: AtlasImage, shape: DieShape, face: Int, at: Pair<Double, Double>): Pair<Int, Int> {
        val grid = ShapeAtlas.gridFor(shape)
        val (column, row) = ShapeAtlas.cellOf(shape, face)
        val cellWidth = atlas.width.toDouble() / grid.columns
        val cellHeight = atlas.height.toDouble() / grid.rows
        return ((column + at.first) * cellWidth).toInt().coerceIn(0, atlas.width - 1) to
            ((row + at.second) * cellHeight).toInt().coerceIn(0, atlas.height - 1)
    }

    private fun red(atlas: AtlasImage, at: Pair<Int, Int>): Int = channel(atlas, at, 0)

    private fun green(atlas: AtlasImage, at: Pair<Int, Int>): Int = channel(atlas, at, 1)

    private fun blue(atlas: AtlasImage, at: Pair<Int, Int>): Int = channel(atlas, at, 2)

    private fun channel(atlas: AtlasImage, at: Pair<Int, Int>, offset: Int): Int {
        assertNotNull(atlas)
        val index = (at.second * atlas.width + at.first) * AtlasImage.CHANNELS + offset
        return atlas.pixels[index].toInt() and BYTE
    }

    private companion object {
        /** A colour no die is, so a pixel carrying it came from the drawing. */
        const val PAINT = 0xFFCC2222.toInt()

        /** Later than the first write by more than any file system's clock step. */
        const val REWRITTEN_LATER_MS = 2_000L

        /** The middle of a cell, which every sample is measured from. */
        const val MIDDLE = 0.5

        /** How far out the samples go: all but a twentieth of the way to the edge. */
        const val INSIDE = 0.95

        /** How far out the outside samples go: a tenth past the edge. */
        const val OUTSIDE = 1.10

        /** How near the rim of a cell a sample may be before it could be the neighbour's. */
        const val RIM = 0.03

        const val BYTE = 0xFF
    }
}
