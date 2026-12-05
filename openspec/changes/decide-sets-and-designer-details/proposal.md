## Why

Five small questions about dice sets and the face designer have no work attached yet; each is the owner's (or the design's) call, and each answer either confirms what the app does or starts a change. Collecting them here keeps them from being lost when `docs/TODO.adoc` goes, and a sixth, already answered by the code, and one stale code comment are cleared up on the way.

## What Changes

- The owner decides, from the options in `design.md`:
  - whether a stamp can be dragged after it is put down, as in the prototype's `1v` (today it cannot: "a stamp is one mark … not movable once placed");
  - whether an oversized stamp on a narrow face (a long d4's, a d18's) clips at the edge as today or shrinks to fit;
  - whether "Doodle this die" is offered on the dice picker's long press as well as the result breakdown's;
  - whether an exported package carries the author's name, typed once in Settings or per export (`8c`) (today no `author` is written);
  - where a load-time texture report is shown: `AtlasDecoder`'s messages (`TextureWillNotDecode`, `AtlasCellsEmpty`) are read by nothing, and the set's details screen (`6b`) is the obvious home.
- Whether the designer's flat canvas should follow the app theme (`docs/design-handover.adoc`) is already answered by the code: since decision 97 the canvas, strip and Solid view are painted on the die's body colour, whatever the theme. The design confirms it, and the handover's question and `face-designer/design.adoc`'s "The flat editor draws every face on white" are corrected.
- `docs/STATUS.adoc` lists "more than one personal set" among decisions pending; decision 79 took it (named personal sets are built). What is left of it — whether a drawing saved into a named set should also stay in "My dice" — is a judgement in `review-sets-and-designer-on-phone` (3.5). The pending line is dropped.
- The stale KDoc on `SetDetailPresenter.personal` ("'My dice', which is the only set with anything to export") is corrected: named personal sets export too.
- Every answer that changes behaviour becomes its own OpenSpec change with delta specs; an answer that keeps today's behaviour is written into the capability's `design.adoc`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. Answers that change behaviour go into changes of their own (`face-designer`, `dice-set-validation`, `dice-set-format`, `app-settings` as they fall).

## Impact

- Code: one KDoc line in `feature/sets` (`SetDetailPresenter`); nothing else until a decision asks for it.
- Prototype: an answer that changes how a screen looks goes into `design/` first (the stamp handles, a Settings author row, the details screen's texture notes, the canvas paper).
- Docs: `openspec/specs/face-designer/design.adoc` ("The stamp", "Quick mode", "The licence, and why it is a gate", "The solid, not just the face"), `openspec/specs/dice-set-validation/design.adoc` (where load-time messages are shown), `docs/design-handover.adoc`, `docs/STATUS.adoc`.
- Physics: none.

Source: docs/TODO.adoc, Open questions, Product, "Should a stamp be draggable after it is put down, as in 1v?"
Source: docs/TODO.adoc, Open questions, The design's own, "An oversized stamp clips at the edge of a narrow face"
Source: docs/TODO.adoc, Open questions, Product, "\"Doodle this die\" on the picker's long press as well as the breakdown's?"
Source: docs/TODO.adoc, Open questions, Product, "Should an exported package carry the author's name"
Source: docs/TODO.adoc, Open questions, Sets and collections, "Where is a load-time texture report shown?"
Source: docs/STATUS.adoc, Decisions pending, "more than one personal set"
Source: docs/design-handover.adoc, open questions, "The designer's canvas paper is white"
Source: findings (dice-set-format/install/validation/face-designer agent), "SetDetailPresenter comment \"My dice only set to export\" stale"
