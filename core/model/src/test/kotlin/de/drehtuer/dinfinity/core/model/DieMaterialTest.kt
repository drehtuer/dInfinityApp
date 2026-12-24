package de.drehtuer.dinfinity.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DieMaterialTest {
    @Test
    fun `the default die is a 16 mm acrylic one`() {
        val material = DieMaterial()
        assertEquals(16.0, material.sizeMm)
        assertEquals(1.2, material.density)
    }

    @Test
    fun `a die is solid until a set says otherwise`() {
        val material = DieMaterial()
        assertEquals(0.0, material.translucency)
        assertEquals(1.0, material.opacity)
    }

    @Test
    fun `translucency and opacity are the two ends of one number`() {
        val glass = DieMaterial(translucency = 0.18)
        assertEquals(0.82, glass.opacity, 1e-12)
    }

    @Test
    fun `a die cannot be more than wholly see-through, or less than solid`() {
        assertEquals(1.0, DieMaterial(translucency = 4.0).clampedToLimits().translucency)
        assertEquals(0.0, DieMaterial(translucency = -1.0).clampedToLimits().translucency)
        assertEquals(0.0, DieMaterial(translucency = Double.NaN).clampedToLimits().translucency)
    }

    @Test
    fun `a die gives off no light until a set says otherwise`() {
        val material = DieMaterial()
        assertEquals(0.0, material.glow)
        assertFalse(material.isGlowing)
    }

    @Test
    fun `a die glows in its own colour unless the set names another`() {
        val pale = 0xFFDDE8D2.toInt()
        val green = 0xFF7CFFB0.toInt()
        assertEquals(pale, DieMaterial(colorArgb = pale, glow = 0.5).glowingColorArgb)
        assertEquals(green, DieMaterial(colorArgb = pale, glow = 0.5, glowColorArgb = green).glowingColorArgb)
        assertTrue(DieMaterial(glow = 0.5).isGlowing)
    }

    @Test
    fun `a glow is held between none and full, and a glow that is not a number is none`() {
        assertEquals(1.0, DieMaterial(glow = 3.0).clampedToLimits().glow)
        assertEquals(0.0, DieMaterial(glow = -0.5).clampedToLimits().glow)
        assertEquals(0.0, DieMaterial(glow = Double.NaN).clampedToLimits().glow)
        val green = 0xFF7CFFB0.toInt()
        assertEquals(green, DieMaterial(glow = 0.5, glowColorArgb = green).clampedToLimits().glowColorArgb)
    }

    @Test
    fun `the bounding radius is half the size, which is what capacity sums`() {
        assertEquals(8.0, DieMaterial(sizeMm = 16.0).boundingRadiusMm)
    }

    @Test
    fun `a value already inside its range is left alone`() {
        val material = DieMaterial(roughness = 0.4, sizeMm = 20.0, friction = 0.7)
        assertEquals(material, material.clampedToLimits())
    }

    @Test
    fun `an oversized die is clamped down to the largest a die may be`() {
        assertEquals(40.0, DieMaterial(sizeMm = 400.0).clampedToLimits().sizeMm)
    }

    @Test
    fun `a die smaller than the minimum is clamped up`() {
        assertEquals(8.0, DieMaterial(sizeMm = 0.5).clampedToLimits().sizeMm)
    }

    @Test
    fun `a frictionless die is clamped, because dice are not ball bearings`() {
        assertEquals(0.1, DieMaterial(friction = 0.0).clampedToLimits().friction)
    }

    @Test
    fun `a die that would never settle is clamped to the bounciest that does`() {
        assertEquals(0.8, DieMaterial(restitution = 5.0).clampedToLimits().restitution)
    }

    @Test
    fun `density, roughness and metallic are clamped too`() {
        val clamped = DieMaterial(density = 99.0, roughness = 4.0, metallic = -1.0).clampedToLimits()
        assertEquals(8.0, clamped.density)
        assertEquals(1.0, clamped.roughness)
        assertEquals(0.0, clamped.metallic)
    }

    @Test
    fun `a non-finite value falls back to the default rather than reaching the solver`() {
        val poisoned =
            DieMaterial(
                roughness = Double.NaN,
                metallic = Double.POSITIVE_INFINITY,
                sizeMm = Double.NaN,
                density = Double.NEGATIVE_INFINITY,
                restitution = Double.NaN,
                friction = Double.NaN,
                edgeRounding = Double.NaN,
            ).clampedToLimits()
        assertEquals(DieMaterial(), poisoned)
        assertTrue(poisoned.sizeMm.isFinite())
    }

    @Test
    fun `colours survive clamping untouched`() {
        val painted = DieMaterial(colorArgb = 0x11223344, numberColorArgb = 0x55667788)
        assertEquals(painted.colorArgb, painted.clampedToLimits().colorArgb)
        assertEquals(painted.numberColorArgb, painted.clampedToLimits().numberColorArgb)
    }

    @Test
    fun `a die is rounded by three per cent of its size unless a set says otherwise`() {
        assertEquals(0.03, DieMaterial().edgeRounding)
        assertEquals(DieMaterial.DEFAULT_EDGE_ROUNDING, DieMaterial().edgeRounding)
    }

    @Test
    fun `edge rounding is clamped between half and twice the default`() {
        assertEquals(0.015, DieMaterial(edgeRounding = 0.0).clampedToLimits().edgeRounding)
        assertEquals(0.06, DieMaterial(edgeRounding = 0.5).clampedToLimits().edgeRounding)
        assertEquals(0.06, DieMaterial(edgeRounding = 0.12).clampedToLimits().edgeRounding)
        assertEquals(0.045, DieMaterial(edgeRounding = 0.045).clampedToLimits().edgeRounding)
        assertEquals(0.03, DieMaterial(edgeRounding = Double.POSITIVE_INFINITY).clampedToLimits().edgeRounding)
    }
}
