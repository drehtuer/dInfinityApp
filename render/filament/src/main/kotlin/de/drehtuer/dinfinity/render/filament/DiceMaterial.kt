package de.drehtuer.dinfinity.render.filament

import de.drehtuer.dinfinity.core.model.DieMaterial
import de.drehtuer.dinfinity.core.model.TableColorMode
import de.drehtuer.dinfinity.core.model.TableLook
import kotlin.math.sqrt

/**
 * The materials every surface of a roll is drawn with, and the values that
 * make each of them look different (`openspec/specs/tables/design.adoc`, "Table looks").
 *
 * Filament ships no default material: every surface needs one compiled from
 * source, and this app compiles its own on the device at launch
 * (`docs/architecture.adoc`, decision 46). The source is here as text, and the
 * *parameters* — which are the whole of what a dice set or a table look may
 * vary in v1 — are computed here as plain numbers.
 *
 * That split is what lets the interesting half be tested on a JVM. Whether a
 * green felt table comes out green is arithmetic over a colour; whether the
 * shader compiles is a question for a GPU.
 */
object DiceMaterial {
    /**
     * What every surface works out first, before anything decides how light
     * leaves it: the body colour, the label printed into it, the artwork over
     * that, and how much of the pixel is printed on rather than body.
     *
     * **The artwork is composited, not multiplied.** The body is worked out
     * first — the die's colour with its label printed into it — and the atlas is
     * then laid over it *by its own alpha*. Where an author drew something, that
     * is what the face carries; where they left it clear, the body shows
     * through, which is what a plain multiply could not do: multiplying by a
     * transparent pixel gives black, not the die. Which faces have a label to
     * show at all is decided before this runs — a face the artwork draws on is
     * left out of the number field ([PrintedDice]; `openspec/specs/dice-set-format/design.adoc`,
     * "Labels, and the artwork over them").
     *
     * **Where the artwork is opaque it is the artwork's colour, not a tint of
     * the body.** It used to be `baseColor * atlas`, from when a table's floor
     * picture went through this material and had to be tinted by its floor
     * colour; tables have their own material now ([TABLE_SOURCE]), and on a die
     * the multiply turned yellow pips on a black die black and red numbers on
     * a blue die nearly so — the face designer's colour never reached the tray
     * (`openspec/specs/face-designer/design.adoc`, "Material, colour and edges"). The atlas is
     * uploaded as sRGB, so `art.rgb` is linear here, as `base.rgb` is.
     */
    private const val SURFACE: String = """
        void material(inout MaterialInputs material) {
            prepareMaterial(material);
            vec4 base = materialParams.baseColor;
            vec3 body = base.rgb;
            // How much of this pixel is *printed on* rather than body. It is
            // what holds a numeral opaque on a die you can see through: ink is
            // paint on the outside of the resin, and paint does not go clear
            // because the die did.
            float printed = 0.0;
            if (materialParams.numbered > 0.5) {
                // A signed distance field, not a picture of a number: the
                // edge is wherever the field crosses a half, and how wide the
                // crossing is on screen is what a derivative says. That is
                // what keeps a 20 sharp when the player pinches all the way
                // in (`core/glyphs`'s SignedDistanceField).
                float ink = texture(materialParams_glyphs, getUV0()).r;
                float soft = max(fwidth(ink), 0.0001);
                printed = smoothstep(0.5 - soft, 0.5 + soft, ink);
                body = mix(body, materialParams.inkColor.rgb, printed);
            }
            vec3 colour = body;
            if (materialParams.textured > 0.5) {
                // Straight alpha, uploaded unpremultiplied on purpose: a cell
                // an author left clear is a cell the label shows through.
                vec4 art = texture(materialParams_atlas, getUV0());
                colour = mix(body, art.rgb, art.a);
                printed = max(printed, art.a);
            }
            material.baseColor = vec4(colour, 1.0);
            material.metallic = materialParams.metallic;
    """

    /** The glow, the lacquer, and the end of the function both materials share. */
    private const val COAT: String = """
            // Light the body gives off of its own ([Glow]): added after
            // the lighting, so a face turned from the lamp and the side in
            // the die's own shadow still glow, which is what tells a glowing
            // die from a pale one. In the screen's units rather than the
            // camera's (`w = 0`), so how bright a glow is does not move
            // with the lamps or the exposure. Ink does not glow: it is
            // paint on the outside of the body.
            material.emissive = vec4(materialParams.glow * (1.0 - printed), 0.0);
            // The lacquer on a die, which is a thin smooth layer over a
            // body that is not smooth at all. Without it the only way to
            // make a die shine is to make the resin itself glossy, and
            // glossy resin reflects its own colour where a varnish
            // reflects the room.
            //
            // Set on every surface, nought included: a material that has a
            // coat at all starts each pixel with a full one as smooth as a
            // mirror (`clearCoat = 1.0`, `clearCoatRoughness = 0.0`), so a
            // surface that skipped this was not uncoated but mirror-coated
            // (decision 106).
            material.clearCoat = materialParams.clearCoat;
            material.clearCoatRoughness = materialParams.clearCoatRoughness;
        }
    """

    /**
     * The opaque material, in Filament's own language.
     *
     * Deliberately dull: one lit, opaque, physically-based surface with a base
     * colour, a roughness and a metalness, with artwork laid over it. Dice are
     * dice. The tray is a tray. Nothing here is trying to be clever, and
     * everything a package is allowed to vary is a number going in rather than a
     * line of this changing (`openspec/changes/`, After v1).
     */
    const val SOURCE: String =
        SURFACE + """
            material.roughness = materialParams.roughness;
    """ + COAT

    /**
     * The material of a die light passes through: the same surface, and resin
     * under it.
     *
     * Filament's *screen-space refraction*: the opaque scene is drawn first, and
     * this surface then looks into that picture along a ray bent by the resin's
     * index and displaced through a body [Resin.thicknessMm] thick. What it sees
     * is the felt, the shadow and the opaque dice actually behind it, moved the
     * way a lens moves them — which is what makes a die read as a solid lump of
     * clear stuff rather than a see-through picture of one
     * (`openspec/specs/tray-rendering/design.adoc`, "A die you can see into").
     *
     * **The tint is applied once, by the base colour.** Filament multiplies what
     * it sees through a surface by that surface's base colour on its own, so the
     * bare body's base colour is moved towards [Resin.tint] — the colour one
     * pass through the resin leaves — by as much of it as light passes through.
     * Handing it the die's own colour *and* an absorption tinted the felt by the
     * colour and then again, and green felt through that much amber is black.
     *
     * The roughness is the resin's *scatter*, not its surface: Filament blurs
     * what is seen through a surface by its roughness, so a milky die is a rough
     * one inside a smooth lacquer, and the lacquer still gives the sharp
     * highlight a polished die has. Where something is printed the surface is
     * the author's colour and roughness and lets nothing through: ink is paint
     * on the outside of the resin, and a face you cannot read is not a die.
     */
    const val RESIN_SOURCE: String =
        SURFACE + """
            float bare = 1.0 - printed;
            float through = materialParams.transmission * bare;
            material.baseColor.rgb = mix(colour, materialParams.tint, through);
            material.roughness = mix(materialParams.roughness, materialParams.scatter, bare);
            material.transmission = through;
            material.ior = materialParams.ior;
            material.thickness = materialParams.thickness;
    """ + COAT

    /**
     * The material of a table drawn from pictures: felt, oak, a photograph
     * (`openspec/specs/tables/design.adoc`, "Textures").
     *
     * Its own material rather than a parameter of [SOURCE], for two reasons. A
     * normal map moves `material.normal`, and Filament fixes whether a material
     * does that when it compiles it — so every die would have paid for a lookup
     * none of them makes. And the dice stay exactly as they were: their source
     * is not touched, so their compiled packet and every pixel of them are what
     * they were before the tables had textures.
     *
     * **The colour multiplies the picture.** A photograph is itself because a
     * photo table's colour is white; a grey felt is green felt because its
     * colour is green — scaled first, for a look in `color_mode = "average"`,
     * so the floor averages out at the green the look names ([TableTint]). The
     * picture is uploaded as sRGB, so it is in light's own units by the time it
     * is multiplied — which a die's atlas, uploaded as it stands, is not, and
     * does not need to be.
     *
     * **The normal map is OpenGL's way up**: green points up the picture, which
     * is how Blender, ambientCG and Poly Haven's `nor_gl` all write one. A
     * texture coordinate `v` here grows *down* the picture — every image in this
     * app counts its rows from the top — and the surface's bitangent points the
     * way `v` grows ([TrayMesh]), so green is turned over to meet it.
     *
     * The roughness map is read from its red channel, grey being the same in
     * all three. In `color_mode = "average"` it is moved by `roughnessShift` so
     * that it averages out at the look's `roughness`, as the colour averages out
     * at the look's colour ([TableTint.roughnessShift]); a look that multiplies
     * takes the map as it stands, in place of its `roughness`.
     */
    const val TABLE_SOURCE: String = """
        void material(inout MaterialInputs material) {
            vec2 uv = getUV0();
            if (materialParams.hasNormal > 0.5) {
                vec3 bump = texture(materialParams_normalMap, uv).xyz * 2.0 - 1.0;
                bump.y = -bump.y;
                material.normal = normalize(bump);
            }
            prepareMaterial(material);
            vec3 picture = texture(materialParams_albedo, uv).rgb;
            material.baseColor = vec4(materialParams.baseColor.rgb * picture, 1.0);
            material.roughness = materialParams.hasRoughness > 0.5
                ? clamp(texture(materialParams_roughnessMap, uv).r + materialParams.roughnessShift, 0.0, 1.0)
                : materialParams.roughness;
            material.metallic = materialParams.metallic;
        }
    """

    /**
     * Which compiled material a surface is drawn with.
     *
     * How light leaves a surface — whether it is refracted, and so drawn after
     * the opaque scene and against a picture of it — is fixed when Filament
     * compiles a material, so a resin die is a second material rather than a
     * parameter of the first. [key] names it in [MaterialCache].
     */
    enum class Variant(val source: String, val key: String, val specularAntiAliasing: Boolean = true) {
        /** Every surface of the tray and every die nothing passes through. */
        OPAQUE(SOURCE, "opaque"),

        /** A die a set called translucent. */
        RESIN(RESIN_SOURCE, "resin"),

        /**
         * A surface of the tray drawn from pictures. Only ever compiled on a
         * phone that has drawn such a table: plain and dark glass never ask.
         *
         * **Without specular anti-aliasing.** Filament's filter widens a highlight
         * by how fast the *geometric* normal turns across a pixel — the mesh's,
         * not the normal-mapped one — and the tray's geometric normal is constant
         * across the floor and turns over centimetres at its corners. On this
         * surface the filter would change nothing but its cost, paid on the
         * surface that covers most of the screen. What keeps a felt's grain from
         * shimmering is what averages the normal map itself: its mip chain,
         * sampled trilinearly and anisotropically ([FilamentEngine.tableSampler]).
         */
        TABLE(TABLE_SOURCE, "table", specularAntiAliasing = false),

        /**
         * Not a surface: the full-screen pass that bends light past white and
         * writes the screen ([ToneCurve]). Here because it is compiled, cached
         * and announced exactly as the surfaces are — on the first launch it is
         * one more thing "Preparing the dice" waits for — and [variantOf] never
         * hands it to a surface.
         */
        TONE(ToneCurve.SOURCE, "tone", specularAntiAliasing = false),

        /**
         * Not a surface either: what a glowing die is drawn with a second time,
         * into the glow mask the halo is blurred from ([GlowPass],
         * [Glow.MASK_SOURCE]). Compiled the first time a glowing die is thrown.
         */
        GLOW(Glow.MASK_SOURCE, "glow", specularAntiAliasing = false),
        ;

        /**
         * Everything the compiled packet depends on that this app chooses: the
         * [source], and the builder settings that are not in it — today whether
         * the variant has specular anti-aliasing and with what
         * ([SPECULAR_AA_VARIANCE], [SPECULAR_AA_THRESHOLD]). A packet kept on
         * disk is found by this ([MaterialCache.keyOf]), so changing a setting
         * misses the cache rather than reading back a packet compiled without it.
         */
        val fingerprint: String
            get() =
                if (specularAntiAliasing) {
                    "$source\n// specularAntiAliasing $SPECULAR_AA_VARIANCE $SPECULAR_AA_THRESHOLD"
                } else {
                    "$source\n// specularAntiAliasing off"
                }
    }

    /**
     * How hard Filament's *geometric specular anti-aliasing* widens a highlight
     * where the surface's normal turns fast across a pixel
     * (`openspec/specs/tray-rendering/design.adoc`, "Rounded edges").
     *
     * A rounded edge turns a die's normal through up to ninety degrees in under
     * a millimetre — two to four pixels of a gallery frame — and the lacquer
     * ([DIE_COAT_ROUGHNESS]) reflects a light or the room's window from only a
     * few of those degrees. The glint is then thinner than a pixel, and a pixel
     * either lands on it or misses it: a broken white line along the edge,
     * brightest on a dark resin body. Filament's answer raises the roughness by
     * how much the normal changes between neighbouring pixels, so the glint is
     * spread over the pixels the bend really covers. A flat face's normal does
     * not change at all, so a face, its number and the felt are untouched.
     *
     * Filament's own defaults, stated so that the cache key and the device test
     * can name them.
     */
    const val SPECULAR_AA_VARIANCE: Float = 0.15f

    /** The most [SPECULAR_AA_VARIANCE] may add to a roughness squared, Filament's default. */
    const val SPECULAR_AA_THRESHOLD: Float = 0.2f

    /** Which of the surface [Variant]s [parameters] are drawn with: never [Variant.TONE] or [Variant.GLOW]. */
    fun variantOf(parameters: Parameters): Variant = when {
        parameters.resin != null -> Variant.RESIN
        parameters.maps != null -> Variant.TABLE
        else -> Variant.OPAQUE
    }

    /**
     * What a surface of the tray's floor is drawn with.
     *
     * A look that names no picture — plain, dark glass, a look made in code — is
     * the flat colour it always was, through the dice's own material, so the
     * cheapest table to draw is still the cheapest.
     *
     * That flat colour is what the floor draws as: the sheen the lamps put on
     * top of it is taken back out ([SurfaceLight.baseFor]), as a look drawn
     * from pictures in `average` has it taken out ([TableTint.colourFor]).
     * Until decision 106 a mirror coat nobody asked for did that by accident —
     * under a coat Filament reflects next to nothing off the body — and a
     * plain green felt drew its red 13 over without it.
     */
    fun floorOf(look: TableLook): Parameters {
        val maps = SurfaceMaps.of(look.packageId, look.floorTexturePath, look.floorNormalPath, look.floorRoughnessPath)
        val written = Colour.of(look.floorColorArgb)
        return Parameters(
            colour = if (maps == null) SurfaceLight.facingUp(look.roughness).baseFor(written) else written,
            roughness = look.roughness,
            metallic = look.metallic,
            texturePath = null,
            maps = maps,
            averaged = look.colorMode == TableColorMode.Average,
        )
    }

    /** And its walls, including the rim, which is the top of the wall. */
    fun wallOf(look: TableLook): Parameters = Parameters(
        colour = Colour.of(look.wallColorArgb),
        roughness = look.roughness,
        metallic = look.metallic,
        texturePath = null,
        maps = SurfaceMaps.of(look.packageId, look.wallTexturePath, look.wallNormalPath, look.wallRoughnessPath),
        averaged = look.colorMode == TableColorMode.Average,
    )

    /**
     * The pictures one surface of the tray is drawn from, each as an [AtlasKey]:
     * the package the look came from and the path inside it.
     *
     * @param albedo the colour picture, multiplied by the surface's colour.
     * @param normal the normal map.
     * @param roughness the roughness map.
     */
    data class SurfaceMaps(val albedo: String?, val normal: String?, val roughness: String?) {
        companion object {
            /**
             * The keys for these paths inside [packageId], or `null` when there is
             * nothing to draw: no picture named, or no package to look in.
             *
             * No package is a look made in code rather than read from one, and it
             * has nowhere its pictures could be. A path is never resolved on its
             * own: two packages may both ship `tables/felt.webp`, and a path that
             * reached the disk unqualified would be a package called `tables`.
             */
            fun of(packageId: String?, albedo: String?, normal: String?, roughness: String?): SurfaceMaps? {
                if (packageId == null) return null
                val maps =
                    SurfaceMaps(
                        albedo = albedo?.let { AtlasKey.of(packageId, it) },
                        normal = normal?.let { AtlasKey.of(packageId, it) },
                        roughness = roughness?.let { AtlasKey.of(packageId, it) },
                    )
                return maps.takeUnless { it == NONE }
            }

            /** No picture at all, which is a surface drawn in its colour. */
            private val NONE = SurfaceMaps(albedo = null, normal = null, roughness = null)
        }
    }

    /**
     * And a die.
     *
     * A die is drawn in its own colour with its labels printed over it in
     * [DieMaterial.numberColorArgb], and its author's artwork laid on top of
     * that where the author drew any. A face whose cell the atlas leaves clear
     * is printed exactly as a die with no atlas at all would be, and a face it
     * draws on is not (`openspec/specs/dice-set-format/design.adoc`, "Labels, and the artwork over
     * them"): [numbers] carries only the faces to print, and the artwork is laid
     * over the body by its alpha in [SOURCE].
     *
     * @param texturePath the atlas, as an [AtlasKey] — the package and the path
     *   inside it — or null for a die whose author supplied none.
     * @param scale what the throw's capacity rule shrank the die by, which is
     *   how thick the resin of a translucent one is drawn ([Resin.of]).
     */
    fun dieOf(
        material: DieMaterial,
        texturePath: String?,
        numbers: NumberField? = null,
        scale: Double = 1.0,
    ): Parameters = Parameters(
        colour = Colour.of(material.colorArgb),
        roughness = material.roughness,
        metallic = material.metallic,
        texturePath = texturePath,
        numbers = numbers,
        ink = Colour.of(material.numberColorArgb),
        resin = Resin.of(material, scale),
        clearCoat = coatOver(material.metallic),
        glow = Glow.of(material),
    )

    /**
     * How much lacquer a die whose body is [metallic] metal carries: all of
     * [DIE_COAT] over a dielectric, none over a metal, and the share between
     * for a body that is partly one and partly the other.
     *
     * A metal die is not varnished; its shine is the metal's own. And Filament
     * never draws a body smoother than the coat over it, so with the lacquer a
     * metal could not be any more polished than [DIE_COAT_ROUGHNESS] — a 0.3
     * metal drew exactly as a 0.4 one (decision 106).
     */
    fun coatOver(metallic: Double): Double = DIE_COAT * (1.0 - metallic.coerceIn(0.0, 1.0))

    /**
     * What one surface's material instance is set to.
     *
     * @param texturePath a die's atlas, as an [AtlasKey], or null for a surface
     *   that takes [colour] alone. A table's pictures are [maps].
     * @param numbers the die's labels as a distance field, or null for a surface
     *   with nothing printed on it — which is every surface of the tray.
     * @param ink what [numbers] is printed in.
     * @param resin what light does inside a die it passes through, or null for
     *   everything but a die a set called translucent (`openspec/specs/dice-set-format/design.adoc`).
     * @param clearCoat the lacquer over the body, nought for a surface with
     *   none. A tray has none: varnished felt is a table nobody owns.
     * @param clearCoatRoughness how polished that lacquer is.
     * @param maps the pictures a surface of the tray is drawn from, or null for
     *   everything else — a die, and a table drawn in its colours alone.
     * @param averaged whether [colour] is what the colour picture in [maps]
     *   should average out to, rather than what multiplies it ([TableTint]).
     * @param glow the light a die gives off of its own, linear, in the units
     *   the screen shows ([Glow]); black for everything else.
     */
    data class Parameters(
        val colour: Colour,
        val roughness: Double,
        val metallic: Double,
        val texturePath: String?,
        val numbers: NumberField? = null,
        val ink: Colour = Colour.of(DieMaterial.DEFAULT_NUMBER_COLOR_ARGB),
        val resin: Resin? = null,
        val clearCoat: Double = 0.0,
        val clearCoatRoughness: Double = DIE_COAT_ROUGHNESS,
        val maps: SurfaceMaps? = null,
        val averaged: Boolean = false,
        val glow: Colour = Glow.NONE,
    ) {
        /** True when this surface samples an atlas rather than taking a flat colour. */
        val textured: Boolean get() = texturePath != null

        /** True when this surface has the built-in font printed over it. */
        val numbered: Boolean get() = numbers != null
    }

    /**
     * How polished a die's lacquer is.
     *
     * Not nought: a perfect mirror reflects the room as a hard-edged picture of
     * it, and a die is a moulded thing that has been in a bag with other dice.
     *
     * And not much below this. The key light is a lamp with no size, so a
     * lacquer that reflects it from only a degree or two turns a whole face
     * white for the frame in which a tumbling die passes through that angle —
     * the dice "blinked" at 0.12 (`DieGlintDeviceTest`, which found half a d6's
     * face and most of a white one blown out). Anywhere from 0.35 the highlight
     * swells and fades over twenty degrees and never reaches white; this keeps
     * a margin over that edge.
     */
    const val DIE_COAT_ROUGHNESS: Double = 0.4

    /** And how much of one there is. A die is varnished, unless it is metal ([coatOver]); nothing else here is. */
    const val DIE_COAT: Double = 1.0
}

/**
 * What light does inside a translucent die, worked out from the three numbers
 * a set already writes — `translucency`, `color` and `size_mm`
 * (`openspec/specs/dice-set-format/design.adoc`). Nothing here is a field of its own in the format:
 * every resin a set can describe is one of these, and the constants below are
 * what turn a word an author understands into the ones Filament does.
 *
 * @param transmission how much of the light leaving the bare body came
 *   through it rather than off it ([transmissionOf]).
 * @param scatter how blurred what is seen through the die is, as a roughness:
 *   a milky die scatters, a glassy one does not, and an author who made the
 *   die rough frosted it.
 * @param ior how sharply the resin bends light.
 * @param thicknessMm how far through the die a ray travels, in the scene's
 *   millimetres, which is how far what is seen through it is displaced.
 * @param tint what one pass through the resin leaves of white light, linear
 *   ([tintOf]).
 */
data class Resin(
    val transmission: Double,
    val scatter: Double,
    val ior: Double,
    val thicknessMm: Double,
    val tint: Colour,
) {
    companion object {
        /**
         * Cast acrylic and epoxy, the two things dice are made of, are 1.49 to
         * 1.55. Half a hundredth either way is not something an eye can tell.
         */
        const val IOR: Double = 1.5

        /**
         * How blurred the view through a die at the very bottom of the
         * translucency scale is, as a roughness. A die that is barely translucent
         * is milky — light gets in and is scattered — and one that is wholly clear
         * is glass; between them the blur falls away in a straight line.
         */
        const val MILKY_SCATTER: Double = 0.6

        /**
         * How thick a die is to a ray through it, as a share of its size across.
         * A die is a polyhedron rather than the sphere Filament's model assumes,
         * and between a d6's inscribed sphere (0.58 of its corner-to-corner size)
         * and a d20's (0.79) this is the middle.
         */
        const val THICKNESS_OF_SIZE: Double = 0.7

        /** The resin of [material] at [scale], or null for a die nothing passes through. */
        fun of(material: DieMaterial, scale: Double): Resin? {
            val clamped = material.clampedToLimits()
            val translucency = clamped.translucency
            if (translucency <= 0.0) return null
            return Resin(
                transmission = transmissionOf(translucency),
                scatter = maxOf(clamped.roughness, MILKY_SCATTER * (1.0 - translucency)),
                ior = IOR,
                thicknessMm = clamped.sizeMm * scale * THICKNESS_OF_SIZE,
                tint = tintOf(Colour.of(material.colorArgb)),
            )
        }

        /**
         * How much of the bare body's light is light that came through it, for a
         * set's [translucency].
         *
         * Not the translucency as it stands. Filament splits a pixel between the
         * body's own diffuse colour and what is seen through it, and the body is
         * lit by a key light while what is under it is felt in the die's own
         * shadow: weighed in a straight line, a die at 0.6 was the body's colour
         * with the felt a few per cent under it, which reads as an opaque die. So
         * the share the body keeps falls as a square — `(1 − translucency)²` — and
         * the ends stay where they were: nought is solid, one is glass, and 0.6
         * lets 84 % through, which is where the felt starts to show.
         */
        fun transmissionOf(translucency: Double): Double {
            val kept = 1.0 - translucency.coerceIn(0.0, 1.0)
            return 1.0 - kept * kept
        }

        /**
         * What one pass through a resin of [colour] leaves of white light.
         *
         * A set's `color` is what the die *looks* like, and a clear die on a pale
         * table looks its colour because the light that shows it has crossed the
         * resin twice — down to the table and back up to the eye. One pass is then
         * the square root, channel by channel, and that is what tints the felt
         * seen through it: an amber that passes a quarter of the green twice
         * passes half of it once, and green felt under it is olive rather than
         * black.
         */
        fun tintOf(colour: Colour): Colour = Colour(
            red = sqrt(colour.red.coerceIn(0.0, 1.0)),
            green = sqrt(colour.green.coerceIn(0.0, 1.0)),
            blue = sqrt(colour.blue.coerceIn(0.0, 1.0)),
            alpha = 1.0,
        )
    }
}

/**
 * The light a glow-in-the-dark die gives off of its own, worked out from the
 * two fields a set writes for it — `glow` and `glow_color`
 * (`openspec/specs/dice-set-format/design.adoc`; `openspec/specs/tray-rendering/design.adoc`, "A die that glows").
 *
 * It is handed to Filament as an *emissive* colour in the units the screen
 * shows, one being white, rather than in the camera's: the tray is lit by an
 * 80,000-lux lamp and a photographed room, and a glow given in physical units
 * would have to be re-tuned with every change to either. On the screen's
 * scale a glow is a glow whatever the lamps do.
 */
object Glow {
    /**
     * What a die at full glow adds to the screen, as a share of white, before
     * its colour. Enough that the side of a die in its own shadow comes out its
     * glow colour rather than dark, and a face the lamp lights goes past the
     * tone curve's knee towards the glow colour's own white, not so much that a
     * pale die under the lamp is one flat patch of it. The halo round the die
     * is [GlowPass]'s and has its own strength ([HALO_STRENGTH]).
     */
    const val FULL: Double = 0.6

    /**
     * How much of the blurred glow is laid round a glowing die, as a share of
     * the glow itself ([GlowPass]). The halo is the glow and nothing else, so
     * this is the whole of how bright it is.
     */
    const val HALO_STRENGTH: Double = 1.0

    /**
     * How the halo is made of the glow mask's blurs: one weight per mip level,
     * from the first halving, each level twice as wide and as soft as the one
     * before. Most of it close to the die and a little far out, which is the
     * shape a glow has. They add up to one, so [HALO_STRENGTH] alone says how
     * bright it is.
     */
    val HALO_WEIGHTS: List<Double> = listOf(0.3, 0.3, 0.2, 0.12, 0.08)

    /** The glow mask is drawn at one over this of the screen's size, each way: the blur is far wider than a pixel. */
    const val MASK_SCALE: Int = 2

    /**
     * How many levels the mask needs: the full size and one more for each
     * blur [HALO_WEIGHTS] reads, and never more than halving can make.
     */
    fun maskLevels(width: Int, height: Int): Int {
        var halvings = 0
        var side = maxOf(width, height)
        while (side > 1) {
            side /= 2
            halvings++
        }
        return minOf(HALO_WEIGHTS.size + 1, halvings + 1)
    }

    /**
     * The glow mask, in Filament's material language: unlit, a surface's glow
     * and nothing else, so that what [GlowPass] blurs is the light the dice give
     * off and not every bright thing on the tray. What is printed is worked out
     * as [DiceMaterial.SOURCE] works it out and gives off nothing.
     */
    const val MASK_SOURCE: String = """
        void material(inout MaterialInputs material) {
            prepareMaterial(material);
            float printed = 0.0;
            if (materialParams.numbered > 0.5) {
                float ink = texture(materialParams_glyphs, getUV0()).r;
                float soft = max(fwidth(ink), 0.0001);
                printed = smoothstep(0.5 - soft, 0.5 + soft, ink);
            }
            if (materialParams.textured > 0.5) {
                printed = max(printed, texture(materialParams_atlas, getUV0()).a);
            }
            material.baseColor = vec4(materialParams.glow * (1.0 - printed), 1.0);
        }
    """

    /** Whether a surface drawn with [parameters] glows, and so is drawn into the glow mask as well. */
    fun glows(parameters: DiceMaterial.Parameters): Boolean = parameters.glow != NONE

    /** No light of its own: every surface that does not glow. */
    val NONE: Colour = Colour(red = 0.0, green = 0.0, blue = 0.0, alpha = 1.0)

    /** What [material] gives off, linear, or [NONE] for a die that does not glow. */
    fun of(material: DieMaterial): Colour {
        val clamped = material.clampedToLimits()
        if (!clamped.isGlowing) return NONE
        val colour = Colour.of(clamped.glowingColorArgb)
        val level = clamped.glow * FULL
        return Colour(red = colour.red * level, green = colour.green * level, blue = colour.blue * level, alpha = 1.0)
    }
}

/**
 * A colour as the renderer wants it: linear, nought to one, with its alpha.
 *
 * A package writes `#1f5e3a`, which is sRGB — the space a screen shows and a
 * person picks colours in. A renderer lights linear colours, because that is
 * the space light actually adds up in, and handing it sRGB makes everything
 * washed out in the midtones in a way nobody can point at but everybody sees.
 * The conversion is the standard sRGB transfer function, and it belongs here
 * rather than in a shader so that it can be checked against known values.
 */
data class Colour(val red: Double, val green: Double, val blue: Double, val alpha: Double) {
    companion object {
        /** The colour packed into [argb], converted out of sRGB. */
        fun of(argb: Int): Colour = Colour(
            red = linear(channel(argb, RED_SHIFT)),
            green = linear(channel(argb, GREEN_SHIFT)),
            blue = linear(channel(argb, BLUE_SHIFT)),
            // Alpha is coverage rather than colour, so it is not a light level and
            // is not converted.
            alpha = channel(argb, ALPHA_SHIFT),
        )

        private fun channel(argb: Int, shift: Int): Double = ((argb shr shift) and BYTE) / BYTE.toDouble()

        /** The sRGB transfer function, which is a line near black and a curve above it. */
        private fun linear(value: Double): Double =
            if (value <= KNEE) value / KNEE_SLOPE else StrictMath.pow((value + OFFSET) / (1 + OFFSET), EXPONENT)

        private const val BYTE = 0xFF
        private const val ALPHA_SHIFT = 24
        private const val RED_SHIFT = 16
        private const val GREEN_SHIFT = 8
        private const val BLUE_SHIFT = 0

        private const val KNEE = 0.04045
        private const val KNEE_SLOPE = 12.92
        private const val OFFSET = 0.055
        private const val EXPONENT = 2.4
    }
}
