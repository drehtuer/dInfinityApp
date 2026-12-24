package de.drehtuer.dinfinity.render.filament

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import de.drehtuer.dinfinity.core.model.Die
import de.drehtuer.dinfinity.core.model.DieInstance
import de.drehtuer.dinfinity.core.model.TableLook
import de.drehtuer.dinfinity.dicesets.builtin.BuiltinDiceSet
import de.drehtuer.dinfinity.simulation.api.TableGeometry
import de.drehtuer.dinfinity.simulation.api.ThrowSpec
import de.drehtuer.dinfinity.simulation.jolt.JoltDiceSimulator
import java.io.File
import java.nio.ByteBuffer
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pictures of real throws, for a person to look at.
 *
 * Nothing here asserts what a die *looks* like — that is a judgement, and it
 * belongs to somebody holding the phone (`.claude/CLAUDE.md`). What this does
 * is make the judgement repeatable: the same seeded throws on the same tables,
 * settled by the real physics and drawn through the real renderer onto a
 * surface the size of the screen, written out as PNGs. Run it before and after
 * a rendering change and the two sets are the comparison
 * (`openspec/specs/tray-rendering/design.adoc`, "Rendering (normal mode)").
 *
 * **Opt-in, like the harness.** It draws every step of every throw, which is
 * minutes rather than seconds, so the ordinary device suite skips it; pass
 * `-e gallery 1` (`tools/gallery.sh`) to run it.
 */
@RunWith(AndroidJUnit4::class)
class RenderGalleryTest {
    private val geometry = TableGeometry.referenceDevice()

    @Test
    fun drawTheGallery() {
        assumeTrue(
            "no gallery was asked for; pass -e gallery 1 (tools/gallery.sh)",
            InstrumentationRegistry.getArguments().getString(ARGUMENT) == "1",
        )
        FilamentStage.ready()
        val out = outDirectory()
        // The bundled package's own pictures, so felt is drawn as felt and oak as
        // oak (`openspec/specs/tables/design.adoc`, "Textures").
        FilamentEngine(artwork = BundledPictures).use { filament ->
            scenes().forEach { scene ->
                filament.stage(surface = null, width = WIDTH, height = HEIGHT).use { stage ->
                    val renderer = FilamentDiceRenderer(stage)
                    JoltDiceSimulator().start(scene.spec, renderer, listening = false).use { it.runToEnd() }
                    val picture = requireNotNull(stage.capture()) { "Filament skipped the frame of ${scene.name}" }
                    write(picture, File(out, "${scene.name}.png"))
                }
            }
        }
    }

    private class Scene(val name: String, val spec: ThrowSpec)

    /**
     * Every built-in shape on each of the five bundled tables — the two felts,
     * the oak, the glass and plain, so a picture-drawn floor can be put beside a
     * flat one — and the same throw again on felt in metal and see-through at
     * three strengths — milky, the default and glassy — which are the
     * materials a rendering change is likeliest to move; and glowing, on felt
     * and on black felt.
     */
    private fun scenes(): List<Scene> {
        val set = BuiltinDiceSet.set
        val shapes = set.dice.filter { it.id in SHAPES }.sortedBy { SHAPES.indexOf(it.id) }
        val tables = TABLES.mapNotNull { set.table(it) }
        val onTables = tables.map { look -> Scene(look.id, throwOf(shapes + shapes, look)) }
        val felt = tables.first()
        val metal = shapes.map { it.copy(material = it.material.copy(metallic = 1.0, roughness = METAL_ROUGHNESS)) }
        val clear =
            shapes.map {
                it.copy(material = it.material.copy(translucency = CLEAR, colorArgb = AMBER, numberColorArgb = WHITE))
            }
        val milky = clear.map { it.copy(material = it.material.copy(translucency = MILKY)) }
        val glassy = clear.map {
            it.copy(material = it.material.copy(translucency = 1.0, roughness = GLASSY_ROUGHNESS))
        }
        // The Halloween set's glow-in-the-dark resin (`sample-sets/halloween`),
        // on felt and on the darkest table, where a glow shows most.
        val glowing =
            shapes.map {
                it.copy(
                    material =
                    it.material.copy(
                        colorArgb = GLOW_BODY,
                        numberColorArgb = GLOW_INK,
                        roughness = GLOW_ROUGHNESS,
                        translucency = GLOW_TRANSLUCENCY,
                        glow = GLOW,
                        glowColorArgb = GLOW_COLOUR,
                    ),
                )
            }
        val dark = tables.firstOrNull { it.id == "felt-black" } ?: felt
        return onTables +
            Scene("${felt.id}-metal", throwOf(metal + metal, felt)) +
            Scene("${felt.id}-translucent", throwOf(clear + clear, felt)) +
            Scene("${felt.id}-milky", throwOf(milky + milky, felt)) +
            Scene("${felt.id}-glassy", throwOf(glassy + glassy, felt)) +
            Scene("${felt.id}-glowing", throwOf(glowing + glowing, felt)) +
            Scene("${dark.id}-glowing", throwOf(glowing + glowing, dark))
    }

    private fun throwOf(dice: List<Die>, look: TableLook): ThrowSpec = ThrowSpec(
        dice =
        dice.mapIndexed { index, die ->
            DieInstance(
                index = index,
                groupId = 0,
                setId = BuiltinDiceSet.set.id,
                requestedSetId = BuiltinDiceSet.set.id,
                die = die,
            )
        },
        geometry = geometry,
        table = look,
        seed = SEED,
    )

    private fun outDirectory(): File {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val root = requireNotNull(context.getExternalFilesDir(null)) { "no external files directory to write into" }
        return File(root, DIRECTORY).apply {
            deleteRecursively()
            mkdirs()
        }
    }

    /** The frame as it came off the GPU — rows from the top, RGBA — as a PNG. */
    private fun write(picture: Snapshot, file: File) {
        val bitmap = Bitmap.createBitmap(picture.width, picture.height, Bitmap.Config.ARGB_8888)
        bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(picture.pixels))
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
        bitmap.recycle()
    }

    private companion object {
        const val ARGUMENT = "gallery"
        const val DIRECTORY = "gallery"

        /** The Pixel 10a's screen, upright. */
        const val WIDTH = 1080
        const val HEIGHT = 2424

        const val SEED = 20261004L
        const val PNG_QUALITY = 100
        const val METAL_ROUGHNESS = 0.6
        const val CLEAR = 0.6
        const val MILKY = 0.2
        const val GLASSY_ROUGHNESS = 0.05
        const val AMBER = 0xFFD9822B.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()

        /** `sample-sets/halloween`'s material, kept in step with its `[defaults]` by hand. */
        const val GLOW_BODY = 0xFFDFE9D6.toInt()
        const val GLOW_INK = 0xFF141414.toInt()
        const val GLOW_COLOUR = 0xFF74F0C0.toInt()
        const val GLOW_ROUGHNESS = 0.5
        const val GLOW_TRANSLUCENCY = 0.3
        const val GLOW = 0.7

        val SHAPES = listOf("d4", "d6", "d8", "d10", "d12", "d20")
        val TABLES = listOf("felt-green", "felt-black", "oak", "dark-glass", "plain")
    }
}
