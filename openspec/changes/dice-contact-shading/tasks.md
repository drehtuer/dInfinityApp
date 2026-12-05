## 1. A masked occlusion prototype

- [ ] 1.1 Record the owner's answer to Open Question 1 (masked pass, analytic disc, or not wanted) before building — verified by the owner's verdict, written into design.md
- [ ] 1.2 Build occlusion from the dice alone in the post pass (a dice mask as `GlowPass` draws one), off by default — verified by a device test: the felt beside a standing die is darker with the effect on than off
- [ ] 1.3 Keep the tray from shading itself: `StudioLightDeviceTest`'s wall strips (≥ 0.9 of the felt's middle, before and after the post pass) pass with the effect on — verified by `./gradlew :render:filament:connectedDebugAndroidTest` on the Pixel 10a
- [ ] 1.4 Test the switch and any pure parameters (radius, strength, the mask's size) with JVM tests, so function and branch coverage rise with the code — verified by `./gradlew :render:filament:testDebugUnitTest`

## 2. Judged and paid for

- [ ] 2.1 Draw `tools/gallery.sh --out build/before` with the effect off and `tools/gallery.sh` with it on — verified by both PNG sets pulled from the Pixel 10a
- [ ] 2.2 Owner's verdict on the phone: does a die read as down on the felt, is there any band along a wall or the rim, does the shading shimmer as dice settle or once they are still — verified by the owner's recorded verdict
- [ ] 2.3 Measure with `tools/harness.sh --rendered` on 20d20 (green felt and dark glass) and at the capacity limit: 60 fps with p99 under 16.6 ms at twenty dice, 30 fps at the limit — verified by the harness output

## 3. Adopt or drop

- [ ] 3.1 If adopted: write a delta modifying `tray-rendering`'s "No ambient occlusion", rewrite "There is no ambient occlusion" in `openspec/specs/tray-rendering/design.adoc`, add a key decision to `docs/architecture.adoc`, and put the cost in "Performance, and how it is measured", and remove `skip_specs` from `.openspec.yaml` — verified by `openspec validate --strict` and `tools/build-docs.sh`
- [ ] 3.2 If dropped: remove the prototype and add one sentence to "There is no ambient occlusion" saying the masked pass was tried and why it went — verified by `tools/build-docs.sh` and the coverage check not dropping

## Workflow follow-up

- Update `docs/STATUS.adoc` with the outcome.
- Archive the change in the pull request that finishes it.
