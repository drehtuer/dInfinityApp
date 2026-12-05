## Context

`docs/build-setup.adoc`, "Drawn frames": the frame is read back with Filament's post-processing turned off, because on the emulator's software backend (SwiftShader, feature level 1) the post pass's blit never reaches a readable headless swap chain (every pixel comes back opaque black). As of 2026-10-10 the readback itself aborts the test process on the emulator: Filament's `blitLow` program fails to compile on SwiftShader with `cannot convert from 'float' to 'out mediump 4-component vector'`. The Pixel 10a passes every such test (`render:filament`'s device suite, 2026-11-06: 68 passed, 0 failed, 2 skipped).

Since then the devcontainer moved to the shared build containers (decision 113): `android-emulator` plus the NDK, an API 37 automated-test image (`google_atd`) on x86_64. Filament is 1.76.1 (`gradle/libs.versions.toml`). Decision 89 (2026-10) brought the photographed room's cube, 4× MSAA and a larger shadow map, all around the date the abort was first seen.

## Goals / Non-Goals

**Goals:**

- The emulator tier runs `render/filament`'s device suite to the end, every test passing or skipped by name with a reason.
- The phone tier still runs every pixel test.

**Non-Goals:**

- Making SwiftShader draw the post pass (the "opaque black" wrinkle stays documented).

## Decisions

1. **Re-check first.** The image changed; the fault may be gone. Nothing is changed before the suite has been run on today's emulator.
2. **Bisect by the three candidates, then MSAA.** Filament 1.76.1 against the version before it; the old emulator image against the new; the room light (decision 89's cube) and the 4× MSAA resolve toggled in a local build. One variable at a time.
3. **If skipping, skip by name and by backend, not by device.** One shared assumption (`assumeFalse` on the GL renderer string naming SwiftShader, or on the stage reporting a software backend) is applied to each frame-reading test, so a real GPU on an emulator image would still run them, and the skip reason appears in the report.

## Risks / Trade-offs

- A skip removes the emulator's say on pixels; the phone's run becomes the only one → the Pixel 10a stays the tier that must pass before a rendering PR, as `.claude/CLAUDE.md` requires anyway.
- A fix found in Filament's shader generation may only come with a newer Filament → a Filament upgrade is its own change, with the gallery and the device suite on the phone.

## Open Questions

None for the owner; the choice between fix and skip follows from what the bisection finds.
