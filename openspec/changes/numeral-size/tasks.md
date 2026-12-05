## 1. Decide the size

- [ ] 1.1 Draw `tools/gallery.sh --out build/before` at today's size and a second gallery at 0.78 applied once (a local build), and show both on the Pixel 10a — verified by both PNG sets pulled from the phone
- [ ] 1.2 Owner's verdict at arm's length: A (keep ≈ 0.61), B (0.78 once, 28 % bigger) or C (a fraction between), looking at every shape, the long d4's narrow faces and the d18's kites — verified by the owner's recorded verdict, written into design.md

## 2. One fraction, applied once

- [ ] 2.1 Apply the chosen fraction once in `LabelRoom.centred` and `LabelRoom.on`, with `DieNumbers.FACE_SHARE` following it, and reword the KDoc — verified by `LabelRoomTest` (printed height = fraction × room) and `DieNumbersTest` under `./gradlew :core:glyphs:test :render:filament:testDebugUnitTest`
- [ ] 2.2 Keep the designer's stamps inside the face: if the printed size grows, lower `StampSize.LARGE` to at most 1 / fraction and write a `face-designer` "Stamp" delta (removing `skip_specs` from `.openspec.yaml`); test Large in the middle of every shape's face — verified by the designer's JVM tests and `openspec validate --strict`
- [ ] 2.3 Every printed number inside its face, the d18's and d10's kites included — verified by `PrintedNumbersDeviceTest` in `./gradlew :render:filament:connectedDebugAndroidTest` on the Pixel 10a
- [ ] 2.4 Keep function and branch coverage up: the changed branches of `centred` (empty text, no room, marked) stay covered — verified by the CI coverage check not dropping

## 3. Documents

- [ ] 3.1 Update the labels section of `openspec/specs/tray-rendering/design.adoc`, "The stamp" in `openspec/specs/face-designer/design.adoc`, and decision 45 in `docs/architecture.adoc` if its wording moves; say that older drawings keep their size — verified by `tools/build-docs.sh`

## Workflow follow-up

- Update `docs/STATUS.adoc` (decision taken; remove it from pending).
- Archive the change in the pull request that finishes it.
