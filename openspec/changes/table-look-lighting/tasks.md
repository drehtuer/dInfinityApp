## 1. Decide

- [ ] 1.1 Record the owner's choice — A implement, B1/B2/B3 drop, or C keep — and whether it is breaking — verified by the owner's verdict, written into design.md and a key decision in `docs/architecture.adoc`
- [ ] 1.2 Write the deltas the choice needs: `tables` ("Sound and light are named presets", "One lighting for every look", the photo table's look) and `dice-set-format` (the `[[table]]` keys); for A also `tray-rendering` ("Colours are shown as written"); remove `skip_specs` from `.openspec.yaml` — verified by `openspec validate table-look-lighting --strict`

## 2. If implemented

- [ ] 2.1 Give `TrayLighting` a key colour temperature and strength and a room strength per `TableLight`, with JVM tests for all four, so function and branch coverage cover every preset — verified by `./gradlew :render:filament:testDebugUnitTest`
- [ ] 2.2 Light the tray and the picker's thumbnails by the selected look's preset, and work `SurfaceLight` and `TableTint` out per preset — verified by `TrayLightingTest`, `SurfaceLightTest`, `TableTintTest` and a Robolectric or JVM test that the look's preset reaches the stage
- [ ] 2.3 Run `StudioLightDeviceTest` and `TableTextureDeviceTest` per preset on the Pixel 10a, each within its agreed tolerance — verified by `./gradlew :render:filament:connectedDebugAndroidTest`, 0 failed
- [ ] 2.4 Owner's verdict from `tools/gallery.sh` before and after: do warm, cool and dim read as such, are the felt and oak still their colours, do the dice and numbers stay legible on `plain` (dim) — verified by the owner's recorded verdict

## 3. If dropped

- [ ] 3.1 Remove `TableLight` and `TableLook.light`; make `TableLookReader` read `light` as chosen (B1 refuse, B2 warn, B3 ignore) with a JVM test of a file naming it — verified by `./gradlew :core:model:test :dicesets:format:testDebugUnitTest`
- [ ] 3.2 Stop writing it: `DiceSetToml`, `PhotoTable`, the built-in `diceset.toml`, `examples/diceset.toml`; update `DiceSetTomlTest`, `PhotoTableTest`, `BuiltinDiceSetTest`, `DiceSetReadingTest` — verified by `./gradlew testDebugUnitTest`
- [ ] 3.3 If B1: mark the release as a major version in the PR and `docs/STATUS.adoc` — verified by the PR description

## 4. Documents

- [ ] 4.1 Update `openspec/specs/tables/design.adoc` (the example `[[table]]`, "Your own photo"'s look) and, for A, `openspec/specs/tray-rendering/design.adoc` (the studio) — verified by `tools/build-docs.sh`

## Workflow follow-up

- Update `docs/STATUS.adoc` (decision taken).
- Archive the change in the pull request that finishes it.
