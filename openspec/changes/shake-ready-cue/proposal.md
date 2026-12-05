## Why

Nothing on the tray says clearly that it is ready for the next throw — after a roll has settled, while the board's dice are still dropping, or once a formula has been typed. The owner asked on 2026-10-11 for the screen to show better when a shake can start; how it should say so is not decided yet.

## What Changes

- Decide what says "shake now" in the three moments: after a roll has settled, while the board's dice are still dropping, and once a formula has been typed. The candidates the owner named are the ready plate, the shake prompt of decision 84, a haptic, and the dice themselves (see `design.md`).
- Draw the chosen cue in the prototype (`design/`) first, and only then build it on the roll screen.
- Once decided, write the behaviour into the `roll-screen` specification (and `impact-feedback` if the cue is a haptic) as a delta in this change, and record the decision in `docs/architecture.adoc`'s key decisions log.

What the owner has decided: the ready state needs a clearer cue, and the prototype changes first. What is still the owner's call: which cue, in which of the three moments, and whether it is one cue or several.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None yet. The decision will modify `roll-screen` (ready plate, shake prompt, board drop) and possibly `impact-feedback` (a haptic cue); those deltas are written when the owner has chosen.

## Impact

- Prototype: `design/` (the roll screen's ready state, `1a`–`1j`, and the prompt drawn by hand as `rollState` `unread` / `picked`), then `design/README.adoc`'s map.
- Code: `feature/roll` (`ShakePrompt`, `ShakePromptBanner`, the ready plate, `TrayPlates`), and `feedback` if a haptic is chosen. Robolectric tests for any new plate or prompt state; accessibility (a polite live region, read once).
- Docs: `openspec/specs/roll-screen/design.adoc` ("What is drawn over the table"), `openspec/specs/shake-input/design.adoc` ("What the screen says before the throw"), `docs/architecture.adoc` (a new decision, or decision 84 amended).
- Physics: none. A cue says a shake can start; it never throws and never touches a die. No fairness re-run.
- Device runs: the emulator for the Robolectric-uncovered parts, then the owner's verdict on the Pixel 10a.

Source: docs/TODO.adoc, Step 4.1 Roll screen, "Show better when a shake can start"
