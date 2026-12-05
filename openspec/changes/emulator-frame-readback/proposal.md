## Why

Since 2026-10-10 every `render/filament` device test that reads a frame back (`AtlasTextureTest`, `PrintedNumbersDeviceTest`, …) kills the test process on the container's emulator: Filament's `blitLow` program does not compile on SwiftShader (`cannot convert from 'float' to 'out mediump 4-component vector'`). The Pixel 10a passes them. The emulator is the fast first tier of device testing, and an aborted process hides every result after it. The emulator has since changed — it is now an API 37 test image from the shared build containers (decision 113) — so the fault has to be re-checked before anything else.

## What Changes

- Re-run the pixel-reading tests on today's emulator (`dinfinity-emulator`, the API 37 `google_atd` image, decision 113) and record whether the abort still happens.
- If it does: find which change brought it — Filament 1.76.1, the emulator image, or the room light (decision 89), the candidates the plan named; 4× MSAA (also decision 89) is worth checking too, since a multisample resolve is a blit — and fix it if it is ours to fix.
- If it cannot be fixed here: skip the frame-reading tests on a software backend *by name*, reported as skipped with the reason, so the rest of the suite runs on the emulator and the phone still runs them all.
- Update `docs/build-setup.adoc` (the wrinkle in "Drawn frames" and "As of 2026-10-10 that is the phone's alone again") and remove the known risk from `docs/STATUS.adoc`.
- Behaviour of the app: none. The tray's "Software backend" scenario (`tray-rendering`, "Highlights roll off instead of clipping") already draws straight to the screen without the post pass on such a backend.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None.

## Impact

- Code: `render/filament`'s `androidTest` (a shared assumption for a software backend, applied to the frame-reading tests), possibly `FilamentStage.capture` or the stage's readback options if a fix is found; `gradle/libs.versions.toml` if a Filament release fixes it.
- Tests affected: every `render/filament` device test that reads pixels — `AtlasTextureTest`, `PrintedNumbersDeviceTest`, `FilamentStageTest`, `StudioLightDeviceTest`, `TableTextureDeviceTest`, `TableThumbnailDeviceTest`, `DieGlintDeviceTest`, `RenderGalleryTest` (opt-in).
- Coverage: device tests are outside the JaCoCo figure; their results are reported separately, and a skip must show as a skip, not a pass.
- Physics and fairness: none.
- Docs: `docs/build-setup.adoc`, `docs/STATUS.adoc` (Known risks).

Source: docs/TODO.adoc, Step 2, "The emulator's readback aborts"
Source: docs/STATUS.adoc, Known risks, "The emulator can no longer read a frame back"
