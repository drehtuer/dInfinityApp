## Context

Decision 111: a glowing die is Filament's emissive colour (`glow_color` or `color`, linear, × `glow` × 0.6 — `Glow.FULL` — × `1 − printed`, in the screen's units), plus a halo from a glow mask of its own (`GlowPass`: the glowing dice drawn again in their glow alone, everything else black, at half size, blurred by its mip chain and added by the tone pass). "No light is cast on the tray." On the phone, round one die on dark felt, 3,878 pixels of felt are lit by the halo and 97.5 % of the felt is untouched; `FilamentStageTest.aGlowingDieThrowsAHaloOntoTheFeltAroundIt` holds the halo (felt round a glowing die greener than round the same die not glowing; at least 80 % of the felt unchanged).

`openspec/specs/tray-rendering/design.adoc`, "What it does not do": "It lights nothing … A real light per die would be up to a hundred moving lights in Filament's froxel grid on every frame, and is left until somebody misses it." Decision 111's reasoning: "A light per glowing die (up to a hundred in Filament's froxels) was weighed and left for later."

## Goals / Non-Goals

**Goals (when it is built):**

- The felt round a glowing die, and the near side of a die beside it, are lit in the glow colour, faintly, falling off with distance.
- Nothing changes on a tray without a glowing die ("Effects cost nothing when unused").

**Non-Goals:**

- Shadows cast by the glow light.
- Lights for anything but glowing dice.

## Decisions

1. **Wait until it is missed.** The trigger is the owner or a player asking, not the plan.
2. **One point light per glowing die, no shadows, short range.** Its colour the die's glow colour, its strength in proportion to `glow`, its falloff radius a few die sizes so few froxels hold more than a handful of lights.

## Risks / Trade-offs

- A hundred moving lights a frame at the capacity limit; Filament culls lights per froxel, so dice spread over the tray cost less than a heap → measured, and if needed capped (the nearest N to the camera, or one light per cluster of glowing dice).
- A light on the felt near the walls could look like a rim effect; `StudioLightDeviceTest`'s wall strips have no glowing die, so they still hold.
- Lit felt and the halo together may double the glow on the floor.

## Open Questions

1. **The halo, once the floor is lit:** keep it (a glow still reads in the air round the die), tone it down, or drop it (one fewer pass)? Judged in the gallery.
2. **A cap on lights:** none, a fixed number, or one per cluster? Decided by the harness at the capacity limit.
