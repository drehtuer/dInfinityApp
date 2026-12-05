## Why

Step 5.7's performance targets are met on the Pixel 10a, but what a hundred rolls cost in battery has never been measured, and the frame figures it would sit beside predate decision 89 (4× MSAA, the shadow map, the 256-pixel reflection cube), so they too are owed a re-measure.

## What Changes

- Measure the battery cost of 100 watched rolls of `20d20` on the Pixel 10a, through the shipping tray (`tools/harness.sh --rendered -n 100`), and of 100 headless rolls as the physics-only share, with the phone on wireless debugging so it is not charging.
- Write the figures into `openspec/specs/tray-rendering/design.adoc`, "Performance, and how it is measured", **not** `openspec/specs/roll-physics/design.adoc` as the old plan said: a watched roll's energy is the display and the GPU far more than the solver (p99 step 0.2–0.4 ms against 8.33 ms), the rendered harness is the instrument, and that section already holds the frame bars it is measured beside. `roll-physics`' design gets a one-line pointer for the physics-only figure.
- Re-measure the frame figures after decision 89 with `tools/harness.sh --rendered` (20d20, and `-n 10 -c 100 -s d6` at the capacity limit), in the same session, and replace the 2026-10-04 table and its "Those figures predate decision 89" paragraph.
- Add the method to `docs/build-setup.adoc`, next to "Drawn frames: the rendered harness", so the measurement can be repeated.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. "Frame-rate targets" in `tray-rendering` stays as it is; no battery target is set by this change (setting one is the owner's call once the figure exists).

## Impact

- Code: possibly a small addition to the rendered harness or `tools/harness.sh` to read the battery's charge counter before and after a run; if so it is plain Kotlin in `simulation/harness` with JVM tests (outside the physics fingerprint), so coverage does not sink.
- No physics or rendering change; goldens and `fairness/record.txt` unaffected.
- Device runs on the Pixel 10a only (the emulator has no meaningful battery).
- Overlaps with `review-rendering-on-phone` task 3.2, which owes the same post-decision-89 re-measure: whichever change runs first takes it, and the other cites those figures; the battery figure should come from the same build.

Source: docs/TODO.adoc, Step 5.7, "Battery cost of 100 rolls, written into the physics document"
Source: findings (tray-rendering + tables), "performance figures predate decision 89 -> re-measure owed (harness --rendered)"
