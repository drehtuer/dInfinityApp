package de.drehtuer.dinfinity.core.model

/**
 * How a die looks and how it behaves when it hits something — the `defaults`
 * table of a set file, with any per-die overrides already applied
 * (`openspec/specs/dice-set-format/design.adoc`).
 *
 * Every field is bounded. The ranges live here rather than in the validator
 * because two places need them and they must agree: `:dicesets:format` clamps
 * when a set is installed, and the simulation clamps again when it is loaded,
 * so a folder edited on disk after installation still cannot hand the physics
 * a frictionless die (`openspec/specs/dice-set-validation/design.adoc`, "Runtime isolation").
 *
 * @param colorArgb the body colour.
 * @param numberColorArgb the colour labels are printed in.
 * @param roughness PBR roughness, `0` mirror to `1` matte.
 * @param metallic PBR metalness.
 * @param sizeMm the die's nominal size across, before the table's capacity rule
 *   shrinks it (`openspec/specs/tables/design.adoc`).
 * @param density grams per cm³; ~1.2 is acrylic.
 * @param translucency how much light goes *through* the body, `0` for a solid
 *   die and `1` for one you could read a newspaper through. It is a look
 *   rather than a physical property — nothing in the solver reads it — and the
 *   numbers printed on a die stay opaque whatever it is, because a face you
 *   cannot read is not a die (`openspec/specs/dice-set-format/design.adoc`).
 * @param restitution bounciness. 0.55 by default: it is what keeps a die
 *   tumbling from one face to the next after it lands, and at 0.3 a die
 *   stopped turning soon after its first contact
 *   (`openspec/specs/roll-physics/design.adoc`, "Dice bodies").
 * @param friction surface friction. Never zero: dice-on-dice friction is what
 *   stops a pile from behaving like ball bearings
 *   (`openspec/specs/roll-physics/design.adoc`).
 * @param edgeRounding how far the die's edges and corners are rounded off, as
 *   a share of [sizeMm]: the solver's convex radius, which the renderer draws
 *   the die with (`openspec/specs/tray-rendering/design.adoc`, "Rounded edges";
 *   `docs/architecture.adoc`, decisions 91 and 94). A physical property rather
 *   than a look, because what is drawn is what collides — so it is clamped
 *   like friction is, to [EdgeRoundingRange].
 * @param glow how much light the body gives off of its own, `0` for a die
 *   that only reflects and `1` for glow-in-the-dark at full charge. Like
 *   [translucency] it is a look — nothing in the solver reads it — and what
 *   is printed on a die does not glow: ink is paint on the outside of the
 *   body (`openspec/specs/dice-set-format/design.adoc`, `glow`; `openspec/specs/tray-rendering/design.adoc`,
 *   "A die that glows").
 * @param glowColorArgb the colour it gives off, or null for [colorArgb]. A
 *   glow-in-the-dark die is pale in daylight and green in the dark, so the
 *   two are a set's to choose apart.
 */
data class DieMaterial(
    val colorArgb: Int = DEFAULT_COLOR_ARGB,
    val numberColorArgb: Int = DEFAULT_NUMBER_COLOR_ARGB,
    val roughness: Double = 0.35,
    val metallic: Double = 0.0,
    val sizeMm: Double = 16.0,
    val density: Double = 1.2,
    val translucency: Double = 0.0,
    val restitution: Double = 0.55,
    val friction: Double = 0.5,
    val edgeRounding: Double = DEFAULT_EDGE_ROUNDING,
    val glow: Double = 0.0,
    val glowColorArgb: Int? = null,
) {
    /**
     * The radius of the sphere that contains this die at scale 1, in
     * millimetres. It is what the table's capacity rule sums
     * (`openspec/specs/tables/design.adoc`), so it is derived from [sizeMm] once, here.
     */
    val boundingRadiusMm: Double get() = sizeMm / 2.0

    /**
     * How much of what is behind this die shows through it, nought to one.
     *
     * The same number as [translucency] with a name the renderer thinks in: what
     * a shader wants is the coverage it writes into the alpha channel, which is
     * the *opposite* end of the same scale. Having both ends spelled out here
     * keeps the subtraction in one place instead of in every surface that has to
     * do it, and keeps `openspec/specs/dice-set-format/design.adoc`'s word — translucency — the one an
     * author writes.
     */
    val opacity: Double get() = 1.0 - translucency

    /** True for a die that gives off light of its own. */
    val isGlowing: Boolean get() = glow > 0.0

    /** The colour the die glows in: [glowColorArgb], or the body's own when the set named none. */
    val glowingColorArgb: Int get() = glowColorArgb ?: colorArgb

    /**
     * The same material with every value forced inside its range.
     *
     * The validator already clamps when a set is installed, so this is the
     * second of the two clamps `openspec/specs/dice-set-format/design.adoc` asks for: it runs at load
     * time, on data that has been sitting in a folder on disk since. A
     * non-finite value cannot be clamped into anything meaningful, so it falls
     * back to the default rather than propagating a `NaN` into the solver.
     */
    fun clampedToLimits(): DieMaterial = DieMaterial(
        colorArgb = colorArgb,
        numberColorArgb = numberColorArgb,
        roughness = clamp(roughness, UnitRange, DieMaterial().roughness),
        metallic = clamp(metallic, UnitRange, DieMaterial().metallic),
        sizeMm = clamp(sizeMm, SizeMmRange, DieMaterial().sizeMm),
        density = clamp(density, DensityRange, DieMaterial().density),
        translucency = clamp(translucency, UnitRange, DieMaterial().translucency),
        restitution = clamp(restitution, RestitutionRange, DieMaterial().restitution),
        friction = clamp(friction, FrictionRange, DieMaterial().friction),
        edgeRounding = clamp(edgeRounding, EdgeRoundingRange, DEFAULT_EDGE_ROUNDING),
        glow = clamp(glow, UnitRange, DieMaterial().glow),
        glowColorArgb = glowColorArgb,
    )

    companion object {
        /** Bone-coloured resin, the built-in set's body colour. */
        const val DEFAULT_COLOR_ARGB: Int = 0xFFE8DCC0.toInt()

        /** The built-in set's numerals. */
        const val DEFAULT_NUMBER_COLOR_ARGB: Int = 0xFF2B2B2B.toInt()

        /** `roughness`, `metallic`, `translucency` and `glow`: plain unit ranges. */
        val UnitRange: ClosedFloatingPointRange<Double> = 0.0..1.0

        /** A die smaller than 8 mm is unreadable; one over 40 mm is not a die. */
        val SizeMmRange: ClosedFloatingPointRange<Double> = 8.0..40.0

        /** Balsa to brass, roughly. */
        val DensityRange: ClosedFloatingPointRange<Double> = 0.5..8.0

        /** Above 0.8 a die never settles inside a 12-second cap. */
        val RestitutionRange: ClosedFloatingPointRange<Double> = 0.0..0.8

        /** Never 0: frictionless dice slide forever and pile like marbles. */
        val FrictionRange: ClosedFloatingPointRange<Double> = 0.1..1.0

        /**
         * How round a die's edges are when nothing says otherwise: 3 % of its
         * size, 0.48 mm on a 16 mm die — what every die has been rolled with
         * since the solver was first given a convex radius, and so what every
         * golden and every fairness figure was measured on.
         */
        const val DEFAULT_EDGE_ROUNDING: Double = 0.03

        /**
         * Half the default to twice it (`openspec/specs/dice-set-format/design.adoc`, `edge_rounding`).
         *
         * Not down to nought: a die with no convex radius at all catches on its
         * corners instead of tumbling off them, which is what the radius was
         * given to the solver to stop. Not past 6 %, because that is where the
         * Pixel 10a stopped saying yes: at 20,000 throws a shape every solid is
         * fair and every coin settles at 6 %, at 8 % the coin is already at its
         * bar for throws that never settle, and at 12 % it gives up 42 times and
         * the d18 is a hair inside its bound (`openspec/specs/dice-fairness/design.adoc`,
         * "How round a die may be"; `docs/architecture.adoc`, decisions 94 and 100).
         */
        val EdgeRoundingRange: ClosedFloatingPointRange<Double> = 0.015..0.06

        /**
         * [value] inside [range], or [fallback] when it is not a number at all.
         * `coerceIn` would happily return `NaN` for a `NaN` input, which is the
         * one case the physics must never see (`openspec/specs/dice-set-validation/design.adoc`, "Validation").
         */
        fun clamp(value: Double, range: ClosedFloatingPointRange<Double>, fallback: Double): Double =
            if (value.isFinite()) value.coerceIn(range) else fallback
    }
}
