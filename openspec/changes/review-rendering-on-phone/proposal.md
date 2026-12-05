## Why

The realistic-rendering work (decisions 89–92, 104, 106) and the tone pass (decision 108) are merged and in `v0.3.0`, but the owner's verdict on the pictures, the post-89 frame figures and the shader-compile estimates the "Preparing the dice" plate relies on are still owed. They need the Pixel 10a and a person; none of it can run on CI.

## What Changes

- Judge the tone curve on the phone (decision 108): metal highlights as bright metal rather than white patches, the bone die's lit face as before, and whether Metal goes back towards 0.4 (decision 106). The numbers are `ToneCurve.KNEE` (0.8) and `ToneCurve.DESATURATION` (0.15).
- Finish "Rendering polish and the optimisation pass" (Step 5.6, `feature/realistic-rendering`, merged as #410 on 2026-10-21): the owner's before-and-after verdict from `tools/gallery.sh` on decisions 89, 90, 91, 92 and 106, with each sub-question listed in tasks.md.
- Re-measure frames after decision 89 with `tools/harness.sh --rendered`: `openspec/specs/tray-rendering/design.adoc`'s figures (2026-10-04, at #350) predate 4× MSAA, the 2,048-pixel shadow map and the 256-pixel reflection cube.
- Time the shader compiles the plate only assumes: table (assumed 2 s, as resin), tone pass (assumed 0.2 s), glow mask (assumed 0.3 s); only opaque (2.4 s) and resin (2 s) were measured. Put the measured figures in `ShaderTimings.DEFAULTS` and the specs.
- Judge the table picker's 44 × 64 dp thumbnail (Step 4.5).
- Any constant the owner moves (`KNEE`, `DESATURATION`, Metal's roughness, the felt's normal strength, `Resin`'s constants) is changed in this change with its spec delta written then; until a verdict, no requirement moves. Decision 90's "are the full shadows of clear dice acceptable" is already answered by the owner (2026-10-21: lighter shadows) and is built by `glass-and-resin`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None until a verdict moves a number. Then, as applies: `tray-rendering` ("Highlights roll off instead of clipping", "Compile progress estimate"), `roll-screen` ("Compile times remembered across updates"), `face-designer` (the Metal material's roughness), `tables` (a look's colours or maps).

## Impact

- Code: possibly `render/filament` (`ToneCurve`, `ShaderTimings.DEFAULTS`, `DiceMaterial.Resin`, the felt's normal map strength), `designer` (Metal's roughness), `sample-sets/` (the steel set), and nothing if every verdict is "keep".
- Physics and fairness: none — roughness and the tone curve are looks. Metal's roughness does not reach the physics.
- Device runs: `tools/gallery.sh` before and after, `tools/harness.sh --rendered`, `TableTextureDeviceTest`, `StudioLightDeviceTest`, `DieGlintDeviceTest`, the `render/filament` suite; all on the Pixel 10a.
- Docs: `openspec/specs/tray-rendering/design.adoc` (the decision 89 before/after table, "Performance, and how it is measured", the compile figures), `openspec/specs/roll-screen/design.adoc` ("Preparing the dice"), `openspec/specs/tables/design.adoc` (the thumbnail), `docs/architecture.adoc` if a decision moves.

Source: docs/TODO.adoc, Step 5.9, "Judge on the phone: do metal highlights read as bright metal now"
Source: docs/TODO.adoc, Step 5.6, "Rendering polish and the optimisation pass"
Source: docs/TODO.adoc, Step 4.5, "Judge on the phone: does a 44 × 64 dp thumbnail read as a table?"
Source: findings (tray-rendering + tables), "decision 89 gallery judgement pending", "performance figures predate decision 89 -> re-measure owed", "shader compile estimates assumed (table 2 s, tone 0.2 s, glow 0.3 s) not timed"
