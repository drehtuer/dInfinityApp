## Context

`openspec/specs/tray-rendering/design.adoc`, "Performance, and how it is measured", holds Step 5.7's bar (60 fps sustained at twenty dice, p99 frame under 16.6 ms, 30 fps at the capacity limit) and three instruments: `tools/harness.sh --frames` (headless simulation per frame), `tools/harness.sh --rendered` (simulation and draw on the roll thread plus the GPU's time, through the shipping tray onto a screen-sized surface; decision 80), and the debug overlay's `fps · p99` line.

The last measured figures (Pixel 10a, 2026-10-04, at #350, 1080 × 2424 surface):

| run | frames drawn | work p50 / p99 | GPU p50 / p99 | rate | steps dropped |
| --- | --- | --- | --- | --- | --- |
| 100 rolls of 20d20 | 13,886 | 3.6 / 8.3 ms | 6.6 / 12.6 ms | 60.3 fps | 0 |
| 10 rolls of 100d6 | 1,346 | 9.6 / 24.3 ms | 6.2 / 13.7 ms | 57.3 fps | 0 |

They predate decision 89, which added 4× MSAA (dropping FXAA), a shadow map with its mip chain for the soft shadow, and a 256-pixel reflection cube in place of a 32-pixel one. By estimate the shadow map is the dearest, a millisecond or two of GPU at 2,048 pixels; the GPU p99 at twenty dice had 4 ms of room. The section said the harness would be re-run before that work merged; the table was not replaced. `MemoryTest` holds the native heap across 500 rolls (1,440 bytes left behind).

## Goals / Non-Goals

**Goals:**

- A repeatable figure for the battery cost of 100 watched rolls, and of the physics alone.
- Frame figures that describe the renderer as it is.

**Non-Goals:**

- A battery target; the owner sets one, if any, after seeing the figure.
- Optimising anything.

## Decisions

- **Written in tray-rendering's performance section**, with a pointer from roll-physics. A watched roll's energy is mostly display and GPU; the rendered harness is the instrument; the frame bars are already there. Alternative: roll-physics, as the old plan said; rejected because the physics is the small share and would be quoted out of its context.
- **Measured over wireless debugging, screen on at a fixed brightness, from a charge-counter difference** (the battery's charge counter, in µAh, read before and after the run), with `dumpsys batterystats` reset before and read after as a cross-check of the app's share. USB would charge the phone during the run.
- **Headless harness for the physics share.** `tools/harness.sh -n 100` steps the same rolls with nothing drawn; the difference from the rendered run is the drawing and the display.

## Risks / Trade-offs

- [A hundred rolls may drain too little to read above the counter's resolution] → repeat until the difference is clear (for example 1,000 rolls) and report per 100.
- [Thermal state changes power draw] → note the starting temperature from `dumpsys battery`, and run after the phone has cooled, as the 0.20 ms "cooler phone" step figure showed matters.
