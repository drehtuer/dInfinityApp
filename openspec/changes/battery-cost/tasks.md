## 1. Frames after decision 89

- [ ] 1.1 Run `tools/harness.sh --rendered -n 100` (20d20) and `tools/harness.sh --rendered -n 10 -c 100 -s d6` on the Pixel 10a, unless `review-rendering-on-phone` has already recorded them on the same build — verified by both scorecards: 60 fps and p99 work under 16.6 ms at twenty dice, 30 fps at the capacity limit, GPU p99 recorded
- [ ] 1.2 Replace the 2026-10-04 table and the "Those figures predate decision 89" paragraph in `openspec/specs/tray-rendering/design.adoc`, "Performance, and how it is measured", with the new figures, date, commit and device; the paragraph's "variance shadow map" goes, as the code filters the shadow with PCF (`FilamentStage.kt`) — verified by reading the section against the scorecards and the code

## 2. Battery

- [ ] 2.1 If the harness should read the charge counter itself, add it to the rendered and plain harness reports in `simulation/harness`, with JVM tests for the difference and for a missing reading — verified by `./gradlew :simulation:harness:test`, every new branch covered
- [ ] 2.2 On the Pixel 10a over wireless debugging (`dinfinity-phone`), screen at a fixed brightness, phone cool: reset `adb shell dumpsys batterystats --reset`, read the charge counter, run `tools/harness.sh --rendered -n 100`, read it again and `adb shell dumpsys batterystats` — verified by the two counter readings and the app's estimated share, recorded with temperature and brightness
- [ ] 2.3 The same with `tools/harness.sh -n 100` (headless, the physics share) — verified by the two counter readings
- [ ] 2.4 Write both figures, per 100 rolls, into "Performance, and how it is measured" in `openspec/specs/tray-rendering/design.adoc`, and a one-line pointer in `openspec/specs/roll-physics/design.adoc`, "Timestep and determinism" or "The simulation clock" — verified by reading both
- [ ] 2.5 Document the method in `docs/build-setup.adoc`, beside "Drawn frames: the rendered harness" — verified by reading it and `tools/build-docs.sh` passing

## Workflow follow-up

- Update `docs/STATUS.adoc`, "Last device runs", with the rendered harness figures and the battery cost; drop the rendered-harness line that dates from 2026-10-04.
- Archive the change (`openspec archive battery-cost`) in the pull request that finishes it.
