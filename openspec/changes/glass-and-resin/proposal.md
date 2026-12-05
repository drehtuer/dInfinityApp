## Why

A translucent die refracts today (`FilamentStageTest` passes) but reads as solid: its shadow is a solid die's, and Filament's screen-space refraction sees only the opaque scene, never the die's own back. The owner decided on 2026-10-21 that glass and resin are different materials and should look it.

## What Changes

- *Glass* (the designer's Glass: translucency 100 %, roughness 0.05) is nearly transparent with a little diffusion: the die's own far side and the felt show through it, softened.
- *Resin* (the designer's Resin: translucency 60 %, roughness 0.15) scatters light inside: neither the felt nor the die's far side shows through it, at most a blurred shade of its colour, and it looks lit from within.
- Both let more light through than a solid die, so *both cast a lighter shadow*, in proportion to the light they let through. Today every die, translucent or not, casts an opaque die's whole shadow.
- The "Translucent dice refract" requirement is rewritten: "the opaque scene shows through" is true of glass only.
- The limits written in `openspec/specs/tray-rendering/design.adoc` ("A die you can see into", "What it costs and what it cannot do") are revisited: the whole shadow goes; a translucent die seen through another translucent die (the felt shows instead) and caustics (light pooling inside a real die) stay out unless the owner asks otherwise (design.md, Open Questions).
- Decided by the owner: the look of both materials and the lighter shadow. Still the owner's call: how a die in between (Pearl at 25 %, a set file's 40 %) is drawn, and whether the set format gains a key to choose (design.md).
- No physics change: `translucency` stays a look; the physics never reads it.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `tray-rendering`: translucent dice draw as glass or resin by the decided intent, and cast a shadow lightened by the light they let through.

## Impact

- Code: `render/filament` — `DiceMaterial` (`SOURCE`, the `Resin` inputs), `MaterialDeclarations` (the resin variant's refraction and shadow settings), `FilamentStage` (shadow casting of translucent dice, a back-face draw of glass dice into what the refraction copy holds). Possibly `designer` and `dicesets/format` if the owner chooses a new format key.
- Materials: the resin material's source changes, so its cache key moves and every phone recompiles it once ("Preparing the translucent dice", about 2 s); a new back-face pass may add a material or a variant with its own `ShaderTimings` default.
- Frame budget: one more draw of the translucent dice (back faces) on frames with a glass die in view; translucent shadow casting into the PCF map. Measured with `tools/harness.sh --rendered` against Step 5.7's targets (60 fps at 20d20, p99 under 16.6 ms; 30 fps at the capacity limit); still nothing on a frame without a translucent die ("Effects cost nothing when unused").
- Physics and fairness: none. `fairness/record.txt` stays valid.
- Device runs: `render/filament`'s device suite on the Pixel 10a (the emulator cannot read a frame back, change `emulator-frame-readback`), `tools/gallery.sh` before and after, and the owner's verdict on the phone.
- Docs: `openspec/specs/tray-rendering/design.adoc` ("A die you can see into"), `docs/architecture.adoc` (a new key decision beside 90 and 111), `openspec/specs/face-designer/design.adoc` if the material menu's meaning moves, `openspec/specs/dice-set-format` if a key is added.

Source: docs/TODO.adoc, Step 5.9, "Glass and resin are different materials (owner, 2026-10-21)"
Source: findings (tray-rendering + tables), "resin limits (die through die, whole shadow, caustics) -> glass-and-resin"
Source: docs/STATUS.adoc, Where we are, "Next: glass and resin as the two materials they are, with lighter shadows"
