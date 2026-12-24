package de.drehtuer.dinfinity.render.filament

import de.drehtuer.dinfinity.core.model.DieInstance
import de.drehtuer.dinfinity.core.model.DieShape
import de.drehtuer.dinfinity.core.model.ShapeAtlas
import de.drehtuer.dinfinity.core.model.TableLook
import de.drehtuer.dinfinity.core.model.TableView
import de.drehtuer.dinfinity.fixtures.StandardDice
import de.drehtuer.dinfinity.render.headless.BodyTransform
import de.drehtuer.dinfinity.render.headless.RenderFrame
import de.drehtuer.dinfinity.simulation.api.DieAtRest
import de.drehtuer.dinfinity.simulation.api.Quaternion
import de.drehtuer.dinfinity.simulation.api.RestingPlace
import de.drehtuer.dinfinity.simulation.api.TableGeometry
import de.drehtuer.dinfinity.simulation.api.ThrowSpec
import de.drehtuer.dinfinity.simulation.api.Vector3
import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the renderer decides, asked where it is decided.
 *
 * None of this needs a GPU, which is the point: a device can show that a frame
 * was drawn, but only a test like this can say that the dice in it were the
 * right size, that the camera moved to them when they settled, and that a
 * second roll did not arrive on top of the first
 * (`docs/architecture.adoc`, decision 40).
 */
class FilamentDiceRendererTest {
    private val geometry = TableGeometry.referenceDevice()
    private val look = TableLook(id = "plain", name = "Plain")
    private val stage = FakeStage()
    private val renderer = FilamentDiceRenderer(stage)

    @Test
    fun `a throw puts a tray, its rim and every die in the scene`() {
        renderer.begin(spec(), geometry, look)

        assertTrue("a scene with no lights in it is a black picture", stage.lit)
        assertEquals("a floor, its walls, its rim and three dice", TRAY_PARTS + 3, stage.added.size)
    }

    @Test
    fun `each die is drawn at the size the capacity rule picked`() {
        val scale = 0.6
        renderer.begin(spec(scale), geometry, look)

        spec(scale).dice.forEachIndexed { index, instance ->
            val reach = instance.die.material.boundingRadiusMm * scale
            val drawn =
                stage.added[TRAY_PARTS + index]
                    .first.positions
                    .take(3)
            val corner = Vector3(drawn[0].toDouble(), drawn[1].toDouble(), drawn[2].toDouble())

            // The first corner drawn is the first corner of the unit mesh, which
            // sits a rounded edge's width inside the sphere the die reaches.
            val unit =
                DieMesh
                    .of(instance.die, scale)
                    .surfaces
                    .first()
                    .positions
                    .first()
            assertEquals("${instance.die.id} is drawn the wrong size", reach * unit.length, corner.length, TOLERANCE)
        }
    }

    @Test
    fun `a translucent die's resin is as thick as the die it is drawn as`() {
        // The capacity rule shrinks a die, and a ray through a shrunk die crosses
        // less resin: the thickness follows the drawn size, not the set's.
        val scale = 0.6
        val clear = StandardDice.d20.copy(material = StandardDice.d20.material.copy(translucency = 0.6))
        renderer.begin(
            ThrowSpec(
                dice = listOf(
                    DieInstance(index = 0, groupId = 0, setId = "builtin", requestedSetId = "builtin", die = clear),
                ),
                geometry = geometry,
                table = look,
                seed = 1L,
                dieScale = scale,
            ),
            geometry,
            look,
        )

        val resin = requireNotNull(stage.added[TRAY_PARTS].second.resin)
        assertEquals(clear.material.sizeMm * scale * Resin.THICKNESS_OF_SIZE, resin.thicknessMm, TOLERANCE)
    }

    @Test
    fun `a die with no artwork is given its numbers to print`() {
        renderer.begin(spec(), geometry, look)

        spec().dice.indices.forEach { index ->
            val parameters = stage.added[TRAY_PARTS + index].second
            assertTrue("a plain die was drawn blank", parameters.numbered)
        }
        assertFalse("the tray prints nothing", stage.added[0].second.numbered)
    }

    @Test
    fun `the same die's numbers are built once, however many are thrown`() {
        // `20d20` is twenty of the same die. Turning the same labels into the same
        // distance field twenty times is a pause between pressing Roll and the
        // dice appearing.
        val twenty = StandardDice.d20
        val many =
            spec().copy(
                dice =
                List(20) {
                    DieInstance(index = it, groupId = 0, setId = "builtin", requestedSetId = "builtin", die = twenty)
                },
            )

        renderer.begin(many, geometry, look)

        val fields = (0 until 20).map { stage.added[TRAY_PARTS + it].second.numbers }
        assertEquals("the field was rebuilt per body", 1, fields.distinct().size)
    }

    @Test
    fun `a die with artwork names it by package and path, and is printed as well`() {
        // An atlas may leave a face's cell clear, and that face carries its label
        // (`openspec/specs/dice-set-format/design.adoc`, "Textures"), so both are handed to the material
        // and the artwork's alpha decides between them per pixel.
        val painted = StandardDice.d6.copy(texturePath = "textures/d6.png")
        val throwSpec =
            spec().copy(
                dice = listOf(
                    DieInstance(index = 0, groupId = 0, setId = "brass", requestedSetId = "brass", die = painted),
                ),
            )

        renderer.begin(throwSpec, geometry, look)

        val parameters = stage.added[TRAY_PARTS].second
        assertTrue(parameters.textured)
        assertEquals(
            "a path with no package names two sets' pictures at once",
            AtlasKey.of("brass", "textures/d6.png"),
            parameters.texturePath,
        )
        assertTrue("a clear cell has nothing to show through to", parameters.numbered)
    }

    @Test
    fun `a face the artwork draws on is not printed, and a face it leaves clear is`() {
        // The face designer's Roll it threw a drawn die with the set's numbers
        // showing through every clear part of every drawing: the label went on
        // under the artwork and the artwork's alpha let it through.
        val painted = StandardDice.d6.copy(texturePath = "textures/d6.png")
        val key = AtlasKey.of("mine", "textures/d6.png")
        stage.drawn = mapOf(key to setOf(0, 2))
        val throwSpec =
            spec().copy(
                dice = listOf(
                    DieInstance(index = 0, groupId = 0, setId = "mine", requestedSetId = "mine", die = painted),
                ),
            )

        renderer.begin(throwSpec, geometry, look)

        assertEquals(listOf(key to 6), stage.askedAbout)
        val printed = requireNotNull(stage.added[TRAY_PARTS].second.numbers)
        val unpainted = requireNotNull(DieNumbers.fieldOf(StandardDice.d6))
        val cells = DieNumbers.plan(StandardDice.d6)

        fun inkIn(field: NumberField, cell: Int): Int {
            val at = cells[cell]
            val side = field.width / ShapeAtlas.gridFor(DieShape.Cube).columns
            return (0 until side).sumOf { row ->
                (0 until side).count { column ->
                    val x = at.column * side + column
                    val y = at.row * side + row
                    (field.pixels[y * field.width + x].toInt() and 0xFF) > INK_EDGE
                }
            }
        }
        assertEquals("a drawn face carries no number", 0, inkIn(printed, 0))
        assertEquals("nor does the other one", 0, inkIn(printed, 2))
        listOf(1, 3, 4, 5).forEach { cell ->
            assertEquals("face $cell is clear and keeps its number", inkIn(unpainted, cell), inkIn(printed, cell))
            assertTrue(inkIn(printed, cell) > 0)
        }
    }

    @Test
    fun `a die whose artwork draws on every face prints nothing`() {
        val painted = StandardDice.d6.copy(texturePath = "textures/d6.png")
        stage.drawn = mapOf(AtlasKey.of("mine", "textures/d6.png") to (0 until 6).toSet())
        val throwSpec =
            spec().copy(
                dice = listOf(
                    DieInstance(index = 0, groupId = 0, setId = "mine", requestedSetId = "mine", die = painted),
                ),
            )

        renderer.begin(throwSpec, geometry, look)

        assertTrue(stage.added[TRAY_PARTS].second.textured)
        assertFalse("a number under a drawing is a number nobody drew", stage.added[TRAY_PARTS].second.numbered)
    }

    @Test
    fun `a die with no artwork is not asked about`() {
        renderer.begin(spec(), geometry, look)

        assertTrue(stage.askedAbout.isEmpty())
    }

    @Test
    fun `a die already down wears its own package's artwork`() {
        // A die an explosion landed among came from some set, and the throw that
        // draws it is not that set's: the resting die carries its own.
        val painted = StandardDice.d6.copy(texturePath = "textures/d6.png")
        val resting = DieAtRest(painted, "brass", RestingPlace(Vector3(0.0, 0.0, 8.0), Quaternion.Identity))

        renderer.begin(added(listOf(resting)), geometry, look)

        assertEquals(AtlasKey.of("brass", "textures/d6.png"), stage.added[TRAY_PARTS].second.texturePath)
    }

    @Test
    fun `the tray takes the table's colours and pictures, and the rim takes the wall's`() {
        val felt =
            look.copy(
                floorTexturePath = "tables/felt.png",
                wallTexturePath = "tables/oak.png",
                floorColorArgb = 0xFF1F5E3A.toInt(),
                packageId = "brass",
            )

        renderer.begin(spec(), geometry, felt)

        assertEquals(Colour.of(felt.floorColorArgb), stage.added[0].second.colour)
        val (floor, wall) = stage.added.take(2).map { it.second.maps }
        assertEquals("brass::tables/felt.png", floor?.albedo)
        assertEquals("brass::tables/oak.png", wall?.albedo)
        // The wall's colour only comes out right times the wall's picture, so a
        // rim in the colour alone would be a band of something else.
        assertEquals(stage.added[1].second, stage.added[2].second)
    }

    @Test
    fun `a plain table is drawn exactly as it was, with no picture anywhere`() {
        renderer.begin(spec(), geometry, look)

        stage.added.take(TRAY_PARTS).forEach { (_, parameters) ->
            assertNull(parameters.maps)
            assertFalse(parameters.textured)
            assertEquals(DiceMaterial.Variant.OPAQUE, DiceMaterial.variantOf(parameters))
        }
    }

    @Test
    fun `no part of the tray throws a shadow, and every die does`() {
        // The device session's complaint: the rim's band across the top of the
        // wall cast a stripe down its own felt. What a shadow is for here is
        // saying a die is on the table rather than over it, and the furniture
        // says nothing (`openspec/specs/roll-screen/design.adoc`, "What is drawn over the
        // table").
        renderer.begin(spec(), geometry, look)

        assertEquals(
            "the floor, the wall or the rim was still casting",
            List(TRAY_PARTS) { false },
            stage.casting.take(TRAY_PARTS),
        )
        assertEquals(
            "a die stopped casting its shadow with the tray",
            List(spec().dice.size) { true },
            stage.casting.drop(TRAY_PARTS),
        )
    }

    @Test
    fun `a glass table's tray is drawn like any other, and still casts nothing`() {
        renderer.begin(spec(), geometry, look.copy(roughness = 0.1))

        val tray = stage.added.take(TRAY_PARTS).map { it.second }
        assertTrue(tray.all { DiceMaterial.variantOf(it) == DiceMaterial.Variant.OPAQUE })
        assertEquals(0.1, tray[0].roughness, 1e-9)
        assertEquals(List(TRAY_PARTS) { false }, stage.casting.take(TRAY_PARTS))
    }

    @Test
    fun `and the tray is still shadowless once it has been rebuilt`() {
        // A second throw — and a die an explosion adds — throws the scene away
        // and builds it again, so the flag has to travel with the mesh rather
        // than be something the first build happened to do.
        renderer.begin(spec(), geometry, look)

        renderer.begin(spec(), geometry, look)

        assertEquals(List(TRAY_PARTS) { false }, stage.casting.take(TRAY_PARTS))
        assertTrue("a die was rebuilt shadowless", stage.casting.drop(TRAY_PARTS).all { it })
    }

    @Test
    fun `a roll starts with the whole tray in shot`() {
        renderer.begin(spec(), geometry, look)

        assertEquals(TrayCamera.framingTheTray(geometry, ASPECT), stage.shots.single())
    }

    @Test
    fun `a renderer told to look straight down looks straight down`() {
        // The player's **Table view**, carried as far as the one line that aims
        // the camera. Everything else about the scene is the same: this is a
        // camera, not a projection (`openspec/specs/roll-physics/design.adoc`).
        val flatStage = FakeStage()
        val flat = FilamentDiceRenderer(flatStage, TableView.StraightDown)

        flat.begin(spec(), geometry, look)
        renderer.begin(spec(), geometry, look)

        assertEquals(
            TrayCamera.framingTheTray(geometry, ASPECT, tiltDegrees = TrayCamera.NO_TILT_DEGREES),
            flatStage.shots.single(),
        )
        assertTrue("the two positions took the same shot", flatStage.shots.single() != stage.shots.single())
        assertEquals("the same table, with the same things in it", stage.added.size, flatStage.added.size)
        assertTrue("a scene with no lights in it is a black picture", flatStage.lit)
    }

    @Test
    fun `looking closer keeps the lean the player chose`() {
        // Pinching in is the player moving, not the setting changing: the shot is
        // still the straight-down one, closer.
        val flatStage = FakeStage()
        val flat = FilamentDiceRenderer(flatStage, TableView.StraightDown)
        val closer = TrayView(zoom = 2.0).within(geometry)
        flat.begin(spec(), geometry, look)

        flat.look(closer)

        assertEquals(
            TrayCamera.framingTheTray(geometry, ASPECT, closer, TrayCamera.NO_TILT_DEGREES),
            flatStage.shots.last(),
        )
    }

    @Test
    fun `every die is put where the frame says, blended`() {
        renderer.begin(spec(), geometry, look)
        val moving =
            RenderFrame(
                previous = List(3) { at(it, Vector3.Zero) },
                current = List(3) { at(it, Vector3(10.0, 0.0, 0.0)) },
                interpolation = 0.5,
            )

        renderer.show(moving)

        assertEquals("a frame was not drawn", 1, stage.frames)
        stage.placed.values.forEach {
            assertEquals("a die halfway between two steps is halfway", 5.0f, it[TRANSLATION_X], FLOAT_TOLERANCE)
        }
    }

    @Test
    fun `settling leaves the camera where it was, with the whole tray in shot`() {
        // A camera that closes in on the dice when they land takes the table away
        // with it, and a player cannot then tell four dice from two, or see that
        // one has finished against the far wall. Looking closer is a thing the
        // player does, by pinching (`openspec/changes/`, Step 4.1).
        renderer.begin(spec(), geometry, look)
        val framing = stage.shots.single()

        renderer.settled(RenderFrame.still(List(3) { at(it, Vector3(it * 40.0 - 40.0, 0.0, 8.0)) }))

        assertEquals("the camera moved when the dice stopped", listOf(framing), stage.shots)
        assertEquals(TrayCamera.framingTheTray(geometry, ASPECT), framing)
    }

    @Test
    fun `a die the frame stops mentioning is taken out of the scene`() {
        // A counted die is off the table and its floor is free, so the next throw
        // may land exactly where it was standing. Leaving it drawn there would put
        // two dice in one place (`openspec/changes/`, Step 5.5).
        renderer.begin(spec(), geometry, look)
        renderer.show(RenderFrame.still(List(3) { at(it, Vector3.Zero) }))
        val onTheTable = stage.placed.keys.toSet()

        // The middle die has been counted: the frame no longer carries it.
        renderer.show(RenderFrame.still(listOf(at(0, Vector3.Zero), at(2, Vector3.Zero))))

        assertEquals("one die was counted, so one die leaves the scene", 1, stage.taken.size)
        assertEquals(
            "the die taken out of the scene was not the one the frame dropped",
            onTheTable - stage.placed.keys,
            stage.taken.toSet(),
        )
    }

    @Test
    fun `a die already taken out is not taken out again`() {
        renderer.begin(spec(), geometry, look)
        renderer.show(RenderFrame.still(List(3) { at(it, Vector3.Zero) }))
        val fewer = RenderFrame.still(listOf(at(0, Vector3.Zero), at(2, Vector3.Zero)))

        renderer.show(fewer)
        renderer.show(fewer)
        renderer.show(fewer)

        assertEquals("the same die left the scene more than once", 1, stage.taken.size)
    }

    @Test
    fun `a die the first frame leaves out is not drawn where it was built`() {
        // A die on the board still waiting its turn to be let go: built with the
        // rest, but there is nowhere it is yet, and left in the scene it would be
        // drawn in the middle of the floor.
        renderer.begin(spec(), geometry, look)

        renderer.show(RenderFrame.still(listOf(at(0, Vector3.Zero))))

        assertEquals(listOf(TRAY_PARTS + 2, TRAY_PARTS + 3), stage.taken.sorted())
        assertTrue("a die was put back that never left", stage.put.isEmpty())
    }

    @Test
    fun `and is put back into the scene the frame it is let go, once`() {
        renderer.begin(spec(), geometry, look)
        renderer.show(RenderFrame.still(listOf(at(0, Vector3.Zero))))

        renderer.show(RenderFrame.still(listOf(at(0, Vector3.Zero), at(1, Vector3.Up))))
        renderer.show(RenderFrame.still(listOf(at(0, Vector3.Zero), at(1, Vector3.Up))))

        assertEquals(listOf(TRAY_PARTS + 2), stage.put)
        assertTrue("the die let go was not drawn", stage.placed.containsKey(TRAY_PARTS + 2))
    }

    @Test
    fun `a die the stage would not take is not moved either`() {
        // `add` hands back "no entity" for a mesh with nothing in it, and nought
        // is not an entity anything may be done to.
        stage.refuse = GpuMesh.of(DieMesh.of(StandardDice.d6, 1.0).surfaces, scale = radiusOf(StandardDice.d6))
        renderer.begin(spec(), geometry, look)

        renderer.show(RenderFrame.still(List(3) { at(it, Vector3.Zero) }))

        assertFalse("the stage refused this die and it was moved anyway", stage.placed.containsKey(Stage.NOTHING))
    }

    @Test
    fun `a second roll does not land on top of the first`() {
        renderer.begin(spec(), geometry, look)
        val first = stage.added.size

        renderer.begin(spec(), geometry, look)

        assertEquals("one roll's dice were left in the scene for the next", first, stage.added.size)
        assertEquals(2, stage.clears)
    }

    @Test
    fun `the end of a roll takes it out of the scene`() {
        renderer.begin(spec(), geometry, look)

        renderer.end()

        assertTrue(stage.added.isEmpty())
        // And nothing is left pointing at entities that have gone.
        renderer.show(RenderFrame.still(List(3) { at(it, Vector3.Zero) }))
        assertTrue(stage.placed.isEmpty())
    }

    @Test
    fun `a throw with no dice in it still draws the tray`() {
        renderer.begin(spec().copy(dice = emptyList()), geometry, look)

        assertEquals(TRAY_PARTS, stage.added.size)
        renderer.settled(RenderFrame.still(emptyList()))
        assertEquals(
            "with nothing to look at, the tray is what is framed",
            TrayCamera.framingTheTray(geometry, ASPECT),
            stage.shots.last(),
        )
    }

    private fun at(index: Int, position: Vector3): BodyTransform = BodyTransform(
        index = index,
        position = position,
        orientation = Quaternion.about(Vector3(0.0, 0.0, 1.0), PI / 4),
    )

    private fun radiusOf(die: de.drehtuer.dinfinity.core.model.Die): Double = die.material.boundingRadiusMm

    @Test
    fun `a die an explosion adds is drawn among the dice that set it off`() {
        // They are not in the throw's world — their faces are read and they are
        // finished — but they are still on the table, and a tray that showed only
        // the new die would be a tray that had swept the roll away
        // (`openspec/specs/roll-physics/design.adoc`, "The dice an explosion or a reroll
        // adds").
        val down = listOf(at(Vector3(-40.0, 0.0, 8.0)), at(Vector3(40.0, 0.0, 8.0)))

        renderer.begin(added(down), geometry, look)

        assertEquals("the dice already down were swept off the table", TRAY_PARTS + 3, stage.added.size)
        assertEquals("a settled die was not put back where it stopped", 2, stage.placed.size)
        assertEquals(-40.0f, stage.placed.getValue(TRAY_PARTS + 1)[TRANSLATION_X], FLOAT_TOLERANCE)
        assertEquals(40.0f, stage.placed.getValue(TRAY_PARTS + 2)[TRANSLATION_X], FLOAT_TOLERANCE)
    }

    @Test
    fun `a settled die is placed once and never moved again`() {
        // Nothing touches a die that has come to rest, and that includes the
        // picture of one (`.claude/CLAUDE.md`).
        val down = listOf(at(Vector3(-40.0, 0.0, 8.0)))
        renderer.begin(added(down), geometry, look)
        val where = stage.placed.getValue(TRAY_PARTS + 1)

        renderer.show(RenderFrame.still(listOf(BodyTransform(0, Vector3(90.0, 0.0, 8.0), Quaternion.Identity))))

        assertTrue("a settled die was drawn somewhere else", where === stage.placed.getValue(TRAY_PARTS + 1))
    }

    /** A throw of one die into a tray that already holds [down]. */
    private fun added(down: List<DieAtRest>): ThrowSpec = ThrowSpec(
        dice =
        listOf(
            DieInstance(index = 0, groupId = 0, setId = "builtin", requestedSetId = "builtin", die = StandardDice.d6),
        ),
        geometry = geometry,
        table = look,
        seed = 2L,
        among = down,
    )

    private fun at(position: Vector3): DieAtRest =
        DieAtRest(StandardDice.d6, "builtin", RestingPlace(position, Quaternion.Identity))

    private fun spec(scale: Double = 1.0): ThrowSpec = ThrowSpec(
        dice =
        listOf(StandardDice.d20, StandardDice.d6, StandardDice.d4).mapIndexed { index, die ->
            DieInstance(index = index, groupId = 0, setId = "builtin", requestedSetId = "builtin", die = die)
        },
        geometry = geometry,
        table = look,
        seed = 1L,
        dieScale = scale,
    )

    private companion object {
        /** The floor, the walls and the rim. */
        const val TRAY_PARTS = 3

        /** Where a distance field crosses from paper to ink: a byte past half. */
        const val INK_EDGE = 127

        const val ASPECT = 320.0 / 640.0
        const val TOLERANCE = 1e-6
        const val FLOAT_TOLERANCE = 1e-4f

        /** Where the position sits in a column-major 4x4. */
        const val TRANSLATION_X = 12
    }
}
