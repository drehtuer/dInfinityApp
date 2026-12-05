## Why

A die meeting the felt could read more firmly as *on* it with contact shading, and since decision 108 the renderer has a post pass of its own where such an effect could live. Filament's ambient occlusion was switched off because it is a property of the view and darkened the felt along every wall; a pass of our own could mask it to the dice. Nothing is decided: each effect has to be judged in the gallery and paid for against the frame budget.

## What Changes

- Prototype ambient occlusion caused by the dice alone — contact shading where a die meets the felt and where dice touch — in the renderer's own post pass, masked so the tray's own walls and rim never darken the felt.
- Judge it in `tools/gallery.sh` against today's pictures and measure it with `tools/harness.sh --rendered`; adopt only if the owner likes it and it fits the budget.
- Weigh any other screen-space effect the same way, one at a time.
- If adopted, the "No ambient occlusion" requirement of `tray-rendering` changes (a delta is written then); until the owner decides, no requirement moves. Owner's call: whether contact shading is wanted at all, given that the device session behind "There is no ambient occlusion" found the die's cast shadow was doing the work.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. If the owner adopts an effect, `tray-rendering` ("No ambient occlusion") is modified in this change before it is applied.

## Impact

- Code: `render/filament` — `TonePass` (the full-screen pass of our own), a dice mask like `GlowPass`'s (the glowing dice drawn alone, everything else black, half size), `FilamentStage` (depth available to the pass). Behind a switch until judged.
- Frame budget: one depth-aware full-screen pass and a mask draw on every frame with dice in view. Today's figures: the tone pass costs about 1 ms of GPU (p50 4.26 → 5.26 ms, p99 6.91 → 7.77 ms over 20 rolls of 20d20 on green felt); dark glass draws at 13.20 ms GPU p99 at 20d20; the target is 60 fps with p99 under 16.6 ms at twenty dice and 30 fps at the capacity limit.
- Tests: `StudioLightDeviceTest`'s wall strips (felt 3–50 mm out from each wall at ≥ 0.9 of the middle, before and after the post pass) must keep passing — that is what catches an occlusion band.
- Physics and fairness: none.
- Device runs: the `render/filament` device suite and the gallery on the Pixel 10a.

Source: docs/TODO.adoc, Step 5.9, "Other screen-space effects, now that there is a pass of our own"
