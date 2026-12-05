## Why

The roll screen is built, and what is left of TODO Step 4.1 is the owner's judgement on the Pixel 10a: twelve questions about whether gestures, pull-ups, prompts and rings read as intended. They have to survive the move from `docs/TODO.adoc` to OpenSpec, together with three implementation notes that were recorded only there.

## What Changes

- One task per judgement, saying exactly what to do and what to look at; the owner's verdict is recorded against each, and anything the owner wants changed becomes its own change.
- The 4.1 "Done when" check: every example in `openspec/specs/dice-notation/design.adoc` typed, rolled and read on the roll screen, and a seed giving the same result with the renderer on and off.
- The three implementation notes recorded only in the TODO (the result pull-up's component, a pull-up's test tag inside `Modifier.offset`, the arrival waiting inside the coroutine) move into `design.md` and from there into `openspec/specs/roll-screen/design.adoc`.
- Two judgements are re-worded where the old text no longer matches the code (see `design.md`): the second shake (after the hand lets go a shake drives nothing) and power-saving (the app shows the panel and the normal result sheet).

Nothing here is decided behaviour; every judgement is the owner's call.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. A verdict that asks for different behaviour opens its own change with its own delta.

## Impact

- Code: none, unless a verdict asks for a change (then its own change).
- Docs: `openspec/specs/roll-screen/design.adoc` gains the implementation notes ("Two pull-ups, one bottom edge"); `openspec/specs/power-saving/design.adoc`'s stale bullet ("a short progress indicator, then the result and breakdown as plain text/graphics") is noted for whichever change rewrites it.
- Physics: none. No fairness re-run.
- Device runs: a debug build on the Pixel 10a (`dinfinity-phone`), with the developer tools on for the overlay; the renderer-on/off seed check on the emulator and the phone.

Source: docs/TODO.adoc, Step 4.1 Roll screen, "Implementation notes recorded only here"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "A second shake at dice in the air"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "Pinch and pan"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "The result pull-up and the saved-roll pull-up"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "The formula tab at the right edge"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "The formula's ×"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "The empty tray says nothing"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "The dice pull-down"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "No tray shadow"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "Power-saving leaves the formula"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "Picking a die up"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "Clearing the table"
Source: docs/TODO.adoc, Step 4.1 Roll screen, Judgement on the phone, "The shake prompt"
Source: docs/TODO.adoc, Step 4.1 Roll screen, "Done when every example in openspec/specs/dice-notation/design.adoc can be typed"
Source: docs/STATUS.adoc, Blocked / waiting on, "What needs a person with the phone is judgement, all of it in docs/TODO.adoc (4.1 and 5.6)"
