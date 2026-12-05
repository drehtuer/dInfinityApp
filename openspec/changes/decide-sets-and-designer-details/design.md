## Context

Each question below was left open on purpose when the feature it touches was built; the app's current behaviour is written in the specification and is the default answer. The prototype in `design/` is the design's half of each.

## Goals / Non-Goals

**Goals:**

- One recorded answer per question, and a change opened for every answer that moves behaviour.

**Non-Goals:**

- Building any of the answers in this change.

## Decisions

- **"More than one personal set" is no longer pending.** Decision 79 built named personal sets (`face-designer`, "Naming a new set"; `dice-set-format`, "Named personal sets"); the remaining question about copies staying in "My dice" is a judgement in `review-sets-and-designer-on-phone`. The STATUS line goes.
- **The `SetDetailPresenter.personal` comment is fixed here**, since it is documentation and wrong today.
- **The flat canvas already follows the die, not the theme.** `docs/design-handover.adoc` asks whether the canvas's white paper, "a literal, not a token", should follow the theme. Since decision 97 it is neither: `DesignerScreen` paints the canvas, the strip's thumbnails and the Solid view on the die's body colour (`state.bodyArgb`, bone `#e8dcc0` by default; `face-designer`, "Body colour"), whatever the theme. The question is answered by the code; what is left is for the design to confirm it and for two stale texts to go: the handover's question and `openspec/specs/face-designer/design.adoc`'s "The flat editor draws every face on white" ("The solid, not just the face").

## Open Questions

- **Should a stamp be draggable after it is put down, as in `1v`?** Today a stamp is one mark, placed where the finger taps and removed by one undo; it cannot be moved. (a) Keep: simplest, undo-and-retap is the move. (b) Draggable until the next mark: needs a selected-mark state, handles drawn in `1v`'s idiom, and an undo step per drag; the draft format already stores the stamp as one mark, so no format change.
- **An oversized stamp clips at the edge of a narrow face (a long d4's, a d18's) — keep, or shrink to fit?** Stamps come at 0.6, 1 and 1.4 times the die's printed number size and are clipped by the face mask. (a) Keep clipping: what you see is what is printed, and Small exists for narrow faces. (b) Shrink Large (or every size) to the room `LabelRoom` gives that face: never clipped, but "Large" means different sizes on different dice.
- **"Doodle this die" on the picker's long press as well as the breakdown's?** The picker's long press takes a die off the formula, a fast edit made in twos and threes (`openspec/specs/roll-screen/design.adoc`, "Picking dice without typing"). (a) Breakdown only, as today. (b) Both: a menu in front of the picker's long press, slowing the common edit for a monthly action. (c) A different gesture on the picker (a double tap, say), at the cost of a gesture nobody discovers.
- **Should an exported package carry the author's name, typed once in Settings or per export (`8c`)?** Today `author` is left out: the app cannot read a device user name without the contacts permission, and "You" would be a name on somebody else's phone. (a) Keep it out. (b) A Settings row "Your name for exported sets", written into every export: typed once, but a stored personal datum. (c) A field on the export sheet beside the licence, per export: no stored name, typed each time. (b) and (c) need drawing in `design/` (Settings, `8c`).
- **Where is a load-time texture report shown?** `AtlasDecoder` raises `TextureWillNotDecode` (error) and `AtlasCellsEmpty` (warning) when an atlas is first decoded; nothing reads them, so a die silently prints its labels. (a) The set's details screen (`6b`), in the report's place, the obvious home. (b) A note on the roll screen the first time such a die is thrown. (c) Both. (a) needs `InstalledArtwork` to keep the messages per set and the details screen to read them.
