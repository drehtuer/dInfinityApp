## Why

Prevention is the only tool against stacked and cocked dice (decision 70: nothing corrects a die, and only the player's shake throws one again), and its levers have not been tuned since the throw became livelier. The owner has also not yet judged whether a throw that stops with a cocked die reads as the app asking for a shake or as the roll hanging, nor looked through recorded throws frame by frame.

## What Changes

- Tune the prevention levers — spawn spread, dice-on-dice friction, throw energy, and the capacity rule's scale — against the harness, to bring re-throws and die-into-die overlap down without losing tumble. Five spawn height bands instead of three was tried and was neutral; it is not repeated.
- With the owner: a frame-by-frame review of 50 recorded 20-dice rolls, noting every stack, lean, overlap and anything that looks placed rather than thrown.
- With the owner's hand on the phone: does a throw that stops with a cocked die read as the app asking rather than the roll hanging, and are the plate, the shake prompt and the heap left as it lay enough to know which die the shake is for — or does the waiting die want marking on the tray (`docs/design-handover.adoc`)?
- If the owner wants waiting dice marked, that is a follow-up change: the prototype in `design/` first, then `roll-screen` and `tray-rendering` deltas.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. "Stacking is avoided by prevention only" names the levers this change tunes; "A throw with unread dice stops and asks for a shake" already says what the screen shows. A marking for waiting dice would be a later delta.

## Impact

- Physics: any tuned value is a physics change. Every golden case moves and is re-recorded; `FairnessTest` re-runs at 20,000 a shape; `fairness/record.txt` goes stale and `tools/fairness.sh` re-runs before the next release.
- Code: `simulation/jolt` (spawn layout, throw), `core/model` (default friction), `simulation/api` (`TableCapacity`, the scale); plain-Kotlin changes get JVM tests for every branch so coverage does not sink.
- Device runs: `tools/harness.sh` on the Pixel 10a (20d20, 60d20, 20d6, 20d4) with `--friction` and the re-throw breakdown; `tools/harness.sh --capture` for the review.
- The owner's time: the 50-roll review and the cocked-die judgement.
- Overlaps with `long-d4-stacking`, `coin-stacking` and `die-overlap`, which pull the same levers for one shape or one symptom; whichever lands first, the others re-measure on top.

Source: docs/TODO.adoc, Step 5.5, "Tune prevention — spawn spread, dice-on-dice friction, throw energy, scale"
Source: docs/TODO.adoc, Step 5.5, "With the user: frame-by-frame review of 50 recorded 20-dice rolls"
Source: docs/TODO.adoc, Step 5.5, "With a hand: does a throw that stops with a cocked die read as the app asking"
Source: docs/design-handover.adoc, "A plate for dice that landed where they cannot be read", "Should the dice that are waiting be marked on the tray"
