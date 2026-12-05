## 1. Build, once somebody misses it

- [ ] 1.1 Record who asked and what they missed — verified by the owner's note, written into design.md
- [ ] 1.2 Add a point light per glowing die, in its glow colour and in proportion to `glow`, moved with the die each frame and absent on trays without a glowing die; JVM-test the light's colour, strength and range as pure functions so function and branch coverage rise with the code — verified by `./gradlew :render:filament:testDebugUnitTest`
- [ ] 1.3 A device test: the felt beside a glowing die is lit in its glow colour with the post pass off (so it is light, not halo), and a tray without a glowing die reads back as before — verified by `./gradlew :render:filament:connectedDebugAndroidTest` on the Pixel 10a, 0 failed
- [ ] 1.4 Write the deltas: `tray-rendering` "Glow halo" and `dice-set-format` "Glow"; remove `skip_specs` from `.openspec.yaml` — verified by `openspec validate glow-lights-felt --strict`

## 2. Judged and paid for

- [ ] 2.1 Measure `tools/harness.sh --rendered` with the Halloween set at 20 dice and at the capacity limit: 60 fps with p99 under 16.6 ms at twenty dice, 30 fps at the limit — verified by the harness output
- [ ] 2.2 Owner's verdict from `tools/gallery.sh` before and after: does the floor round a glowing die look lit by it, does a neighbouring die catch it, and is the halo still wanted (Open Question 1) — verified by the owner's recorded verdict

## 3. Documents

- [ ] 3.1 Rewrite "What it does not do" in `openspec/specs/tray-rendering/design.adoc` and add a key decision superseding decision 111's "No light is cast on the tray" in `docs/architecture.adoc` — verified by `tools/build-docs.sh`

## Workflow follow-up

- Update `docs/STATUS.adoc` when it is built.
- Archive the change in the pull request that finishes it.
