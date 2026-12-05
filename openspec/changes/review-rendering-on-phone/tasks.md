## 1. Pictures before and after

- [ ] 1.1 Draw the gallery from the commit before #410 into `build/before` and from `main` into `build/gallery` (`tools/gallery.sh --out build/before`, then `tools/gallery.sh`; every built-in shape twice on green felt, oak and dark glass, then on felt in metal and see-through) — verified by both PNG sets pulled from the Pixel 10a

## 2. The owner's verdicts (decisions 89–92, 106, 108)

- [ ] 2.1 Decision 89, lighting from a photographed room: does the tray look lit by a real room (Brown Photostudio 02, 25,000 lux of fill, f/16 1/125 s ISO 80, 4× MSAA) better than the old gradient — verified by the owner's verdict, written into the before/after table in `openspec/specs/tray-rendering/design.adoc`
- [ ] 2.2 Decision 90, refracting resin: do the milky and glassy ends need `DiceMaterial.Resin`'s constants turned (blur `0.6 × (1 − translucency)`, thickness 0.7, index 1.5)? Taken after `glass-and-resin` if that lands first, whose own verdict then answers it — verified by the owner's verdict
- [ ] 2.3 Decision 91, rounded edges at the solver's radius: does the bend's glint, now spread by specular anti-aliasing, read as a soft highlight — verified by the owner's verdict
- [ ] 2.4 Decision 92, felt and oak from CC0 pictures: does the green felt read as the old green, the black felt as black cloth rather than flat grey, the oak as warm oak (a little darker than before) and its walls as wood; is the felt's crinkle too strong (its normal map can be softened); does it shimmer as the dice settle; is plain unchanged — verified by the owner's verdict, and `TableTextureDeviceTest` still passing on the phone if a map or colour moves
- [ ] 2.5 Decision 106: do satin metal dice at roughness 0.6 read as metal — verified by the owner's verdict
- [ ] 2.6 Decision 108, the tone curve: do metal highlights read as bright metal rather than white patches, does the bone die's lit face look as it did, and with the curve in should Metal go back towards 0.4 (shinier)? The numbers are `ToneCurve.KNEE` (0.8) and `ToneCurve.DESATURATION` (0.15) — verified by the owner's verdict
- [ ] 2.7 Apply any number a verdict moves, with its spec delta (`tray-rendering`, `face-designer`, `tables`), its JVM test (`ToneCurveTest`, `TableTintTest`, the designer's material tests) and the changed sample set, removing `skip_specs` from `.openspec.yaml` once a delta exists; a moved Metal roughness changes `openspec/specs/face-designer/spec.md`'s Metal (0.60) and the steel sample set — verified by `./gradlew testDebugUnitTest` and `openspec validate --strict`
- [ ] 2.8 Re-run `DieGlintDeviceTest` (≤ 1 % of a face blown out at any tilt; a metal face at the mirror angle with no pixel at 255), `StudioLightDeviceTest` and `TableTextureDeviceTest` after any change — verified by `./gradlew :render:filament:connectedDebugAndroidTest` on the Pixel 10a, 0 failed

## 3. Frames after decision 89

- [ ] 3.1 Run `tools/harness.sh --rendered` for 100 rolls of 20d20 and 10 rolls of 100d6 on the Pixel 10a: 60 fps with p99 under 16.6 ms at twenty dice (GPU p99 had 4 ms of room at 12.6 ms), 30 fps at the capacity limit; also dark glass (13.20 ms GPU p99 at 20d20 on 2026-10-20) — verified by the harness output
- [ ] 3.2 Replace the 2026-10-04 table and the "Those figures predate decision 89" paragraph in "Performance, and how it is measured", and the matching lines of `docs/STATUS.adoc` — verified by `tools/build-docs.sh`

## 4. Shader compile times on the phone

- [ ] 4.1 Time each material's first compile on the Pixel 10a after a fresh install (`adb uninstall`, install, then the opaque and tone pass, a textured table, a translucent die, a glowing die), reading `noBackupFilesDir/shader-timings.txt` with `adb shell run-as` — verified by the file's `opaque`, `resin`, `table`, `tone` and `glow` lines, three installs each
- [ ] 4.2 Put the measured medians in `ShaderTimings.DEFAULTS` (today 2,400 / 2,000 / 2,000 / 200 / 300 ms) with `ShaderTimingsTest` updated — verified by `./gradlew :render:filament:testDebugUnitTest`
- [ ] 4.3 Update `tray-rendering`'s "Compile progress estimate" (a delta, removing `skip_specs` from `.openspec.yaml`: its defaults omit tone and glow today) and `openspec/specs/roll-screen/design.adoc`, "Preparing the dice" (drop "assumed") — verified by `openspec validate --strict` and `tools/build-docs.sh`

## 5. The table picker's thumbnail

- [ ] 5.1 Owner's verdict on the phone: in the table picker, does a 44 × 64 dp thumbnail (the real tray with a d20 standing on it) read as a table, for each built-in look and a photo table — verified by the owner's verdict; if no, a design change in `design/` (`1u`'s cards give a picture about five times the area, `docs/design-handover.adoc`) before code

## Workflow follow-up

- Update `docs/STATUS.adoc` (the last device runs, the verdicts, the frame figures).
- Archive the change in the pull request that finishes it.
