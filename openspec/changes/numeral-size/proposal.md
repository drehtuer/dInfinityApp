## Why

`LabelRoom.FACE_SHARE` (0.78) is applied twice in `LabelRoom.centred`, so a printed numeral is about 0.61 of the room its face has, not 0.78 — what the tray has always done and what the size on the Pixel 10a was judged against. Whether to apply it once, and re-judge the fraction, is an open decision; the code says so and keeps the squared share on purpose.

## What Changes

- Decide between keeping today's size (0.78², about 0.61) and applying the share once (0.78, every number about 28 % bigger), or applying it once with a new fraction; design.md gives the options and their costs.
- Tray and designer move together: both print through `LabelRoom.centred` (`render/filament`'s `DieNumbers`, `designer`'s `FaceStamp`), decision 45.
- Whatever is chosen, make the code say what it does: one named fraction applied in one place, or the squared share named as such.
- Owner's call: which option, judged at arm's length on the Pixel 10a (the "Legibility at arm's length" judgement of Step 5.6 reads the same constant).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. "Label size fits the face" in `tray-rendering` already says "scaled by one fraction common to all dice" and holds under every option; if the stamp sizes move (Risks), `face-designer`'s "Stamp" requirement gets a delta in this change.

## Impact

- Code: `core/glyphs` (`LabelRoom.FACE_SHARE`, `LabelRoom.centred`, `LabelRoom.on`), `render/filament` (`DieNumbers.FACE_SHARE`), `designer` (`FaceStamp`, `StampSize`).
- Tests: `LabelRoomTest` (asserts `FACE_SHARE * room`), `DieNumbersTest`, the designer's stamp tests; `PrintedNumbersDeviceTest` on the Pixel 10a (every number inside its face, the d18's kites included).
- Physics and fairness: none.
- Docs: `openspec/specs/tray-rendering/design.adoc` (labels), `openspec/specs/face-designer/design.adoc` ("The stamp"), `docs/architecture.adoc` decision 45 if the rule is reworded.

Source: docs/TODO.adoc, Open questions, Rendering and physics, "A numeral at 0.78 of its face, or 0.78 squared?"
