## Why

A table look's `light` preset (`neutral`, `warm`, `cool`, `dim`) is validated, stored in `TableLook.light` and written back by the designer, but nothing in `render/` reads it: every look is lit by the same studio light. `tables` says so today ("One lighting for every look"), so the spec is honest, but the format promises authors something the app does not do. Either the presets are built or the field goes.

## What Changes

- Decide between implementing the four presets and dropping `light` from the format; design.md sets out both, with what each costs and breaks.
- *Implement*: each preset sets the key light's colour temperature and strength (and the room's) for the looks that name it; the built-in looks already do (`felt-green` and `oak` warm, `felt-black` neutral, `dark-glass` cool, `plain` dim). Not a format change.
- *Drop*: `light` leaves the format; the built-in set, `examples/diceset.toml`, the designer's writer (`DiceSetToml`) and the photo table (`PhotoTable`) stop writing it. Whether that is **BREAKING** depends on the reading rule chosen (design.md): refused would be breaking (a major version under the project's semver); an unknown-key warning or silently ignored is not.
- Owner's call: which, and if dropped, how a file still naming `light` is read.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None until the owner decides. Then `tables` ("Sound and light are named presets", "One lighting for every look", "Use a photo"'s look) and `dice-set-format` (the `[[table]]` keys) get deltas in this change; implementing also touches `tray-rendering` ("Colours are shown as written", "Exposure").

## Impact

- Implement: `render/filament` (`TrayLighting`, `FilamentStage.light`, `SurfaceLight` and `TableTint` per preset, the thumbnail renderer), `feature/roll` (passing the look's preset), device tests (`StudioLightDeviceTest`, `TableTextureDeviceTest` per preset), the gallery. No new material, so no compile.
- Drop: `core/model` (`TableLight`, `TableLook.light`), `dicesets/format` (`TableLookReader`), `designer` (`DiceSetToml`, `PhotoTable`), `dicesets/builtin` and `examples/diceset.toml`, their JVM tests (`TableLookTest`, `DiceSetReadingTest`, `DiceSetTomlTest`, `PhotoTableTest`, `BuiltinDiceSetTest`), `openspec/specs/tables/design.adoc` (the example file).
- Physics and fairness: none.

Source: findings (tray-rendering + tables), "TableLook.light (warm/cool/dim) validated + written but never read by render -> all looks same studio light (doc or code to change)"
