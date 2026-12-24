package de.drehtuer.dinfinity.feature.designer

import de.drehtuer.dinfinity.core.model.Die
import de.drehtuer.dinfinity.core.model.DieMaterial
import de.drehtuer.dinfinity.core.model.DieShape
import de.drehtuer.dinfinity.designer.DieFinish
import de.drehtuer.dinfinity.designer.Draft
import de.drehtuer.dinfinity.designer.Drafts
import de.drehtuer.dinfinity.designer.MaterialPreset
import de.drehtuer.dinfinity.dicesets.builtin.BuiltinDiceSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Material menu and the Edges control, behind the screen
 * (`openspec/specs/face-designer/design.adoc`, "Material, colour and edges").
 */
class DesignerFinishTest {
    @Test
    fun `a built-in die opens as standard plastic`() {
        val presenter = DesignerPresenter(d6)

        assertEquals(MaterialPreset.Plastic, presenter.state.preset)
        assertEquals(0.03, presenter.state.edgeRounding, 0.0)
        assertNull(presenter.state.draft.finish)
    }

    @Test
    fun `a die copied from somebody else's set opens as custom`() {
        val brass =
            Die.standard(
                "brass-d6",
                DieShape.Cube,
                DieMaterial(metallic = 0.8, roughness = 0.2, edgeRounding = 0.05),
            )

        val presenter = DesignerPresenter(brass)

        assertNull(presenter.state.preset)
        assertEquals(0.05, presenter.state.edgeRounding, 0.0)
    }

    @Test
    fun `choosing a material changes what the die is made of and is written down`() {
        val drafts = Remembered()
        val presenter = DesignerPresenter(d6, drafts = drafts)

        presenter.madeOf(MaterialPreset.Glass)

        assertEquals(MaterialPreset.Glass, presenter.state.preset)
        assertEquals(0.03, presenter.state.edgeRounding, 0.0)
        assertEquals(presenter.state.draft, drafts.load(d6))
    }

    @Test
    fun `choosing a body colour changes the paper and is written down`() {
        val drafts = Remembered()
        val presenter = DesignerPresenter(d6, drafts = drafts)
        presenter.madeOf(MaterialPreset.Metal)

        presenter.coloured(0xFF1F5E3A.toInt())

        assertEquals(0xFF1F5E3A.toInt(), presenter.state.bodyArgb)
        assertEquals(MaterialPreset.Metal, presenter.state.preset)
        assertEquals(presenter.state.draft, drafts.load(d6))
    }

    @Test
    fun `choosing the edges changes how round it is and keeps the material`() {
        val drafts = Remembered()
        val presenter = DesignerPresenter(d6, drafts = drafts)
        presenter.madeOf(MaterialPreset.Metal)

        presenter.rounded(0.0503)

        assertEquals(MaterialPreset.Metal, presenter.state.preset)
        assertEquals(0.05, presenter.state.edgeRounding, 0.0)
        assertEquals(0.05, drafts.load(d6).finish?.edgeRounding)
    }

    @Test
    fun `a built-in die opens wholly opaque`() {
        assertEquals(1.0, DesignerPresenter(d6).state.opacity, 0.0)
    }

    @Test
    fun `moving the opacity makes the die see-through and is written down`() {
        val drafts = Remembered()
        val presenter = DesignerPresenter(d6, drafts = drafts)
        presenter.coloured(0xFF1F5E3A.toInt())
        presenter.rounded(0.05)

        presenter.opaque(0.4)

        assertEquals(0.4, presenter.state.opacity, 1e-12)
        assertEquals(0.6, drafts.load(d6).finish?.translucency)
        assertEquals("the colour stays", 0xFF1F5E3A.toInt(), presenter.state.bodyArgb)
        assertEquals("the rounding stays", 0.05, presenter.state.edgeRounding, 0.0)
    }

    @Test
    fun `the menu and the opacity slider move each other`() {
        val presenter = DesignerPresenter(d6)

        presenter.madeOf(MaterialPreset.Glass)
        assertEquals(0.0, presenter.state.opacity, 0.0)

        presenter.opaque(0.5)
        assertNull("between the names is custom", presenter.state.preset)

        presenter.madeOf(MaterialPreset.Plastic)
        presenter.opaque(0.75)
        assertEquals("plastic a quarter through is pearl", MaterialPreset.Pearl, presenter.state.preset)
    }

    @Test
    fun `the opacity dragged within one step writes nothing new`() {
        val drafts = Remembered()
        val presenter = DesignerPresenter(d6, drafts = drafts)
        presenter.opaque(0.5)
        val saves = drafts.saves

        presenter.opaque(0.51)
        presenter.opaque(0.49)

        assertEquals(saves, drafts.saves)
    }

    @Test
    fun `a slider dragged within one step writes nothing new`() {
        val drafts = Remembered()
        val presenter = DesignerPresenter(d6, drafts = drafts)
        presenter.rounded(0.04)
        val saves = drafts.saves

        presenter.rounded(0.041)
        presenter.rounded(0.0395)

        assertEquals(saves, drafts.saves)
    }

    @Test
    fun `the rounding is said in millimetres as the solver gives it, the d4's included`() {
        val cube = DesignerPresenter(d6)
        val d4 = DesignerPresenter(BuiltinDiceSet.set.dice.first { it.shape == DieShape.ElongatedSquareBipyramid })

        // 3 % of a 16 mm die is 0.48 mm, and the long d4's points are blunt enough
        // to take all of it (`openspec/specs/tray-rendering/design.adoc`, "Rounded edges").
        assertEquals(0.48, cube.state.roundedMm, 1e-9)
        assertEquals(0.48, d4.state.roundedMm, 1e-9)
        cube.rounded(0.06)
        assertEquals(0.96, cube.state.roundedMm, 1e-9)
    }

    @Test
    fun `choosing what is already shown makes it a choice, once`() {
        val drafts = Remembered()
        val presenter = DesignerPresenter(d6, drafts = drafts)

        presenter.madeOf(MaterialPreset.Plastic)
        val saves = drafts.saves
        presenter.madeOf(MaterialPreset.Plastic)

        assertEquals(DieFinish.STANDARD, presenter.state.draft.finish)
        assertEquals("a second press of the same name wrote again", saves, drafts.saves)
    }

    @Test
    fun `a custom die keeps its own rounding when a material is chosen`() {
        val brass =
            Die.standard(
                "brass-d6",
                DieShape.Cube,
                DieMaterial(metallic = 0.8, roughness = 0.2, edgeRounding = 0.05),
            )
        val presenter = DesignerPresenter(brass)

        presenter.madeOf(MaterialPreset.Stone)

        assertEquals(MaterialPreset.Stone, presenter.state.preset)
        assertEquals(0.05, presenter.state.edgeRounding, 0.0)
    }

    @Test
    fun `the finish belongs to the die, and another die has its own`() {
        val drafts = Remembered()
        val presenter = DesignerPresenter(d6, choosable = listOf(d6, d20), drafts = drafts)
        presenter.madeOf(MaterialPreset.Resin)

        presenter.base(d20)
        assertEquals(MaterialPreset.Plastic, presenter.state.preset)

        presenter.base(d6)
        assertEquals(MaterialPreset.Resin, presenter.state.preset)
    }

    @Test
    fun `the swatch lets the chequer through as far as light goes through the die`() {
        val plastic = SwatchLook.of(DieFinish.STANDARD)
        val glass = SwatchLook.of(DieFinish.STANDARD.madeOf(MaterialPreset.Glass))
        val metal = SwatchLook.of(DieFinish.STANDARD.madeOf(MaterialPreset.Metal))
        val stone = SwatchLook.of(DieFinish.STANDARD.madeOf(MaterialPreset.Stone))

        assertEquals(1f, plastic.body, 0f)
        assertTrue("glass hid the chequer", glass.body < plastic.body)
        assertTrue("glass vanished", glass.body > 0f)
        assertTrue("metal did not shine more than plastic", metal.glint > plastic.glint)
        assertTrue("stone shone like plastic", stone.glint < plastic.glint)
        assertTrue("stone's highlight was not broader", stone.spread > glass.spread)
    }

    /** Drafts that outlive a presenter but not the test, counting what was written. */
    private class Remembered : Drafts {
        private val kept = mutableMapOf<String, Draft>()
        var saves = 0
            private set

        override fun load(die: Die): Draft = kept[die.id] ?: Draft(die = die)

        override fun save(draft: Draft) {
            saves++
            kept[draft.die.id] = draft
        }
    }

    private val d6 = BuiltinDiceSet.set.dice.first { it.shape == DieShape.Cube }
    private val d20 = BuiltinDiceSet.set.dice.first { it.shape == DieShape.Icosahedron }
}
