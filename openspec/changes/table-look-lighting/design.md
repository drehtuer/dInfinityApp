## Context

`core/model`'s `TableLight` has four entries, `Neutral("neutral")`, `Warm("warm")`, `Cool("cool")`, `Dim("dim")`; `TableLookReader` reads `light` (refusing any other name, as `sound`), `TableLook.light` defaults to `Neutral`, `DiceSetToml` writes it when it is not the default and `PhotoTable` sets `Neutral`. The built-in set names one per look: `felt-green` warm, `felt-black` neutral, `oak` warm, `dark-glass` cool, `plain` dim. Nothing in `render/` or `feature/` reads it. `tables` already records the gap: "One lighting for every look — a look's `light` preset is validated and kept but SHALL NOT change the lighting".

The light is one studio for every table (decision 89): a key at 80,000 lux (`TrayLighting.KEY_LUX`) at 6,500 K (`DAYLIGHT_KELVIN`), a photographed room, 25,000 lux of fill, exposure set so a white floor facing up is 0.95 of white. On it rest "Colours are shown as written" (a look's colours within ten levels of their hex, `StudioLightDeviceTest`, `TableTextureDeviceTest`), `SurfaceLight` (the sheen worked out from that key, room and exposure and taken out of a look's colour) and the tone curve's knee at 0.8.

A preset exists, rather than a package's own lighting, because an environment map is a big file and a decoder to attack (`TableLight`'s KDoc; `tables` "A package SHALL NOT be able to supply ... lighting environment maps").

## Goals / Non-Goals

**Goals:**

- The format and the renderer agree about `light`.

**Non-Goals:**

- Package-supplied lighting of any kind.

## Decisions

Pending the owner (Open Questions). Whatever is chosen gets a key decision in `docs/architecture.adoc`.

## Risks / Trade-offs

- *Implementing* fights "Colours are shown as written": a warm key tints the felt away from its `floor_color`, which is what the studio was calibrated to avoid. Each preset would need its own `SurfaceLight` and its own tolerances, or the requirement would be reworded ("as written under neutral light").
- *Implementing* a dim preset with the exposure held makes everything darker, including the dice and their numbers; compensated by exposure it looks like neutral. Only a lower key against an unchanged room (more contrast, softer shadow) gives "dim" a look of its own.
- *Dropping* removes a promise somebody may have relied on: a third-party package naming `light` keeps installing only if the reader tolerates the key.

## Open Questions

1. **Implement the presets or drop the field?** (owner)
   - *A. Implement.* Each preset is a key colour temperature and strength, and the room's strength: e.g. warm ≈ 4,000 K, cool ≈ 7,500 K, dim ≈ half the key with the exposure held. Cost: per-preset `SurfaceLight` and `TableTint`, thumbnails drawn under the look's own light, `StudioLightDeviceTest` and `TableTextureDeviceTest` run per preset, a gallery verdict, the "Colours are shown as written" requirement reworded; no shader compile; the four built-in looks change how they look (only `felt-black` stays). Not a format change.
   - *B. Drop the field.* Cost: the model, reader, writer, built-in set, example and tests above lose it; the docs' example file loses a line. How a file still naming `light` reads decides whether it is breaking:
     - *B1. Refused* like any bad value: **BREAKING** — every package written by today's designer for a photo table or a non-neutral look stops installing; a major version (`vX` under semver).
     - *B2. An unknown-key warning* ("Unknown keys are warnings" already says so for a `[[table]]`): not breaking; installs, with a warning line.
     - *B3. Accepted and ignored silently*, documented as retired: not breaking, no warning noise; the reader keeps a list of retired keys.
   - *C. Keep as today* (the spec's current "One lighting for every look"): costs nothing, keeps an inert field in the format.
