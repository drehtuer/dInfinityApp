## Context

A die with `translucency` above zero is drawn today by the resin material (decision 90, `Variant.RESIN`): Filament's screen-space refraction (`MaterialDeclarations`, `RefractionMode.SCREEN_SPACE`, `RefractionType.SOLID`) looks into a copy of the *opaque* scene with blurred levels. Every input comes from fields a set already writes (`DiceMaterial.Resin`):

| Filament input | Today |
| --- | --- |
| `transmission` | `1 − (1 − translucency)²`: 0.6 lets 84 % through, 0.2 lets 36 % |
| `roughness` (blur of what is seen through) | the larger of `roughness` and `0.6 × (1 − translucency)` |
| `ior` | 1.5 |
| `thickness` | 0.7 of the die's drawn size |
| `baseColor` | the body colour moved towards its square root by the share let through |

`openspec/specs/tray-rendering/design.adoc` ("A die you can see into", "What it costs and what it cannot do") writes down what that cannot do: the copy holds the opaque scene, so *a translucent die seen through another translucent die is not there* (the felt shows instead); *a resin die casts a whole shadow*, because Filament's shadows have no partial coverage for an opaque material; and *the light that would pool inside a real die (a caustic) is not modelled*. `FilamentStageTest.aGlassyDieTakesTheColourOfTheFloorUnderIt` holds the see-through (≥ 30 % of a near-white glass d20's body pixels take a red, then a blue, floor's hue).

The owner, 2026-10-21: *glass* is nearly transparent, with a little diffusion — the die's far side and the felt show through it, softened. *Resin* scatters light inside — neither the felt nor the far side shows, at most a blurred shade of its colour, and it looks lit from within. Both let more light through than a solid die, so *both cast a lighter shadow*, in proportion.

The designer's materials (`openspec/specs/face-designer/spec.md`): Plastic (0.35, 0, 0 %), Pearl (0.35, 0, 25 %), Resin (0.15, 0, 60 %), Glass (0.05, 0, 100 %), Metal (0.60, 1, 0 %), Stone (0.80, 0, 0 %). The sample sets (decision 107) carry resin, glass and metal on every shape; the Halloween set is glowing frosted resin (decision 111).

## Goals / Non-Goals

**Goals:**

- Glass shows its own far side and the felt through it, softened a little.
- Resin hides both, shows at most a blurred shade, and looks lit from within.
- Both cast a lighter shadow, in proportion to the light they let through; an opaque die's shadow is untouched.
- Frames without a translucent die cost nothing more ("Effects cost nothing when unused"); frames with one stay inside Step 5.7's targets.

**Non-Goals:**

- Caustics: light focused through a die onto the felt. Not modelled, and not asked for.
- Any physics: `translucency` stays a look. No fairness re-run.
- A translucent die seen through another translucent die, unless the owner asks for it (Open Questions).

## Decisions

1. **The lighter shadow from Filament's transparent shadows.** The candidate the TODO named. Filament can let a material write a dithered, partial coverage into the shadow map (`transparentShadow`); the share written is the light the die stops, `1 − transmission`, so glass at 100 % writes least and an opaque die writes all of it. To be confirmed in Filament 1.76.1: the option is defined for blended materials, and the resin material is opaque-blended with screen-space refraction. If the two do not combine, the alternative is a shadow-only proxy of each translucent die (same mesh, `castShadows(true)`, not drawn to the colour pass) in a material that writes the partial coverage. Either way the PCF map stays (decision 89's reasons hold: PCSS brought the rim's shadow back) and the tray still casts nothing ("Only the dice cast shadows").
2. **Glass sees its own back by drawing its back faces into what it refracts.** The refraction copy is taken after the opaque pass; drawing each glass die's back faces (front faces culled) into the opaque pass, tinted once, puts the far side into the copy, so the front surface refracts it with the floor. Costs one more draw of the translucent dice on a frame where one is in view.
3. **Resin scatters by blurring harder and adds light from within.** Resin's transmitted image is sampled from a much blurrier level of the copy (the roughness term towards 1 for the transmitted lobe, not for the coat), so the felt's pattern and the far side dissolve into a shade of colour; and a share of the key and room light reaching the body is added back as an inside glow in the body colour, so the side turned from the key is not dark. Not Filament's `SUBSURFACE` model: decision 90 ruled it out (it cannot refract and has no clear coat). Not the `glow` field either: glow is the author's (decision 111) and independent of translucency.
4. **The clear coat and the opaque print stay as they are.** "Printing on translucent dice stays opaque" and the coat over the whole surface are untouched.
5. **A decision number.** The look of glass and resin and the lighter shadow get a key decision in `docs/architecture.adoc` beside 90 and 111.

## Risks / Trade-offs

- Dithered transparent shadows under a four-tap PCF may read as stippled at 0.44 mm a texel → judged in the gallery; the "Shadow quality" requirement (about a millimetre of softening, no gap at the base) must still hold.
- The back-face pass draws translucent dice twice → measured with `tools/harness.sh --rendered`; if it costs too much at 100 dice, it can be limited to glass dice.
- The resin source changes, so every phone recompiles it once (about 2 s, "Preparing the translucent dice"); a new variant needs a `ShaderTimings.DEFAULTS` entry and a plate title.
- `StudioLightDeviceTest`'s wall strips, `TableTextureDeviceTest` and `DieGlintDeviceTest` must keep passing: none of them has a translucent die, so a failure there means the change leaked.

## Open Questions

1. **What is a die between glass and resin?** The owner described the two ends; Pearl (25 %), the sample sets and any set file's own figure lie between.
   - *A continuum over `translucency` and `roughness`* (glass at the clear, smooth end, resin towards the milky end): no format change, every existing set keeps its meaning; but "resin" at 60 % and "glass" at 100 % are only two points on a curve someone has to shape, and a clear rough die is ambiguous.
   - *A new key, e.g. `material = "glass" | "resin"`*: an author says which; a format change (new key, so not breaking for existing files, which would default to one of them), the validator, the designer's writer and `dice-set-format`'s "Translucency" requirement change with it.
2. **A translucent die seen through another**: keep the documented limit (the felt shows instead), or pay for it (sorting the translucent dice and a copy per layer, or drawing translucent dice into the copy in a second pass)? With decision 2 a die's *own* back shows; another die's still does not.
3. **How light is "lighter"**: the shadow strength as `1 − transmission` (glass almost no shadow), or with a floor so a glass die still reads as standing on the felt? The owner's eye in the gallery decides.
