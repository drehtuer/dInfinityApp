## Why

A photo table is drawn (decision 92), but the photo is stretched over the floor by `[1, 1]` tiling, so any photo whose aspect is not the tray's is squashed — and the tray's aspect changes from phone to phone (its short side is 0.40 to 0.75 of its 240 mm long side). How a photo should sit on the tray — centred, fit to width, fit to height, as the prototype's `1u` leaves open — is undecided.

## What Changes

- Decide how a photo sits on the floor; design.md sets out the options from `docs/TODO.adoc` (centre, fit width, fit height) and `docs/design-handover.adoc` (crop at import, or map at draw time), with what each costs.
- Build the chosen fit, draw it the same way in the tray and the picker's thumbnail, and change `tables`' "Photo table look" (today "[1, 1] tiling, stretched to the floor") with a delta written once decided.
- Owner's call: which fit, whether a landscape photo is turned to lie along the tray's long side, and whether the fit is a per-photo choice the player makes or one rule.
- No physics change: a photo changes how the tray looks and nothing about how it rolls.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None until the owner decides; then `tables` ("Photo table look", and "Photo size and format" if the crop moves to import) and, if a key is added, `dice-set-format`'s `[[table]]` keys.

## Impact

- Code: `render/filament` (floor texture coordinates in `TrayMesh` or the table material's tiling, `TrayThumbnails`), `designer` (`PhotoTable`, `PhotoScaling` if cropping at import), possibly `dicesets/format` (`TableLookReader`) for a fit key; the design in `design/` (`1u`) first if the picker gains a control.
- Tests: JVM tests of the texture-coordinate maths for each tray aspect (0.40, 0.75) and photo aspect (portrait, landscape, square); `TableThumbnailDeviceTest` and a device test of a photo table on the Pixel 10a.
- Physics and fairness: none.
- Docs: `openspec/specs/tables/design.adoc` ("Your own photo", "What a photo table is, as a look"), `docs/design-handover.adoc` (the open question closes), a key decision in `docs/architecture.adoc`.

Source: docs/TODO.adoc, Open questions, Tables and photos, "How should a photo sit on the tray — centre, fit width, fit height (1u)?"
Source: docs/design-handover.adoc, Five the pass did not reach, "How does a photograph sit on the tray?"
