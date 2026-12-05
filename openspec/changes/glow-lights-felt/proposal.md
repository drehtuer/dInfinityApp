## Why

A glowing die (decision 111) lights nothing: the felt next to it is lit by the lamps alone, and what looks like light on it is the screen-space halo, laid over the picture rather than shining on the floor — so it does not pick out the side of a neighbouring die. A faint light per glowing die would put the glow on the floor. It was left out on purpose — up to a hundred moving lights — until somebody misses it, and that has not happened yet.

## What Changes

- Nothing until the owner, or a player, misses it. This change holds the item and the reasoning so it is not lost when `docs/TODO.adoc` goes.
- When it is wanted: a faint light per glowing die, in its glow colour and in proportion to its `glow`, so the felt round it and the near sides of neighbouring dice are lit by it; the halo is then kept, toned down or dropped (design.md).
- When built, two requirements that today forbid it change: `tray-rendering`'s "Glow halo" ("the halo SHALL NOT light the floor or other dice") and `dice-set-format`'s "Glow" ("it SHALL NOT light anything around the die"). Their deltas are written then.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None until it is built; then `tray-rendering` ("Glow halo", possibly "Effects cost nothing when unused") and `dice-set-format` ("Glow").

## Impact

- Code: `render/filament` (`FilamentStage`: a point light per glowing die, moved with it every frame; `GlowPass` and `TonePass` if the halo changes).
- Frame budget: up to a hundred moving lights in Filament's froxel grid on every frame with glowing dice — the reason it was left out. Measured with `tools/harness.sh --rendered` on the Halloween set at 20 dice and at the capacity limit.
- Physics and fairness: none — glow is a look only.
- Device runs: the `render/filament` suite (`FilamentStageTest`'s glow tests, `StudioLightDeviceTest`'s wall strips) and the gallery on the Pixel 10a.
- Docs: `openspec/specs/tray-rendering/design.adoc` ("A die that glows", "What it does not do"), decision 111 in `docs/architecture.adoc` ("No light is cast on the tray").

Source: docs/TODO.adoc, After v1, "A glow that lights the felt (decision 111)"
Source: findings (tray-rendering + tables), "glow lights nothing (after v1)"
