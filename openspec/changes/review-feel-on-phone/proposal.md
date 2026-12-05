## Why

How a roll *feels* — its pace, its sound, its haptics, whether a number reads at arm's length, whether a dropped die looks dropped — is the owner's call on the Pixel 10a, not a metric (TODO Step 5.6). These judgements, and the hand-held shake tests a machine cannot drive (Step 5.3), have to survive the move from `docs/TODO.adoc` with every constant they name.

## What Changes

- One task per judgement, with what to throw, what to look or listen for, and the constants that would move if the answer is no:
  - the watched pace (`RollPace.WATCHED` 0.4);
  - a big roll's quicker tail (decision 88: `RollPace.TAIL_FROM_DICE` 10, `TAIL_STARTS` 0.25, `TAIL_ENDS` 0.10);
  - the keyboard over the lower half of the tray (`2a`);
  - haptics (the 45 ms rate limit) and sound (the five tables, die size);
  - legibility at arm's length (`DieNumbers.FACE_SHARE`, the long d4's narrow faces, the d18's small numbers);
  - power-saving feeling instant and giving the same answer;
  - exploding rolls (the wait between links, the 25 mm drop, `ClearSpace`, the stop line);
  - board drops (every `BoardDrops` constant, and `BoardSettlerTest`'s timings);
  - with a hand: shaking vertical and upside down for real, and whether a real swing spreads the dice (decision 87).
- A verdict that asks for a different number becomes its own change; a pacing change touches only when steps are shown, a board-drop change touches only the board, but anything that reaches a throw's physics carries a golden re-record and a `tools/fairness.sh` re-run.
- One question is re-worded where the old text no longer matches the code: "does a second shake at tumbling dice still answer instantly?" — after the hand lets go, a shake drives nothing (decision 105).

Nothing here is decided behaviour; every judgement is the owner's call.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. A verdict that changes a number in a requirement (`roll-physics` "Watched rolls are paced" / "A big roll's tail is quickened", `roll-screen` board drops, `impact-feedback`) is its own change with its own delta.

## Impact

- Code: none, unless a verdict asks for a change (then its own change).
- Docs: the verdicts go into `openspec/specs/roll-physics/design.adoc` ("The simulation clock"), `openspec/specs/impact-feedback/design.adoc`, `openspec/specs/roll-screen/design.adoc` ("The dice waiting to be thrown"), `openspec/specs/tray-rendering/design.adoc` (legibility) and decisions 65, 87 and 88 in `docs/architecture.adoc` where they leave a question to the owner.
- Physics: none from the judgements themselves.
- Device runs: a debug build on the Pixel 10a; `BoardSettlerTest` and `ExtremeInputTest` on the phone (`./gradlew :simulation:jolt:connectedDebugAndroidTest`).

Source: docs/TODO.adoc, Step 5.6 Feel, "The pace. The tumble (60–120 rad/s, restitution 0.55) is approved"
Source: docs/TODO.adoc, Step 5.6 Feel, "A big roll's quicker tail (decision 88)"
Source: docs/TODO.adoc, Step 5.6 Feel, "The keyboard over the lower half of the tray"
Source: docs/TODO.adoc, Step 5.6 Feel, "Haptics: a knock or a rattle"
Source: docs/TODO.adoc, Step 5.6 Feel, "Sound: do felt-green, oak, dark-glass and plain sound like their surfaces"
Source: docs/TODO.adoc, Step 5.6 Feel, "Legibility at arm's length"
Source: docs/TODO.adoc, Step 5.6 Feel, "Power-saving feels instant and gives the same answer"
Source: docs/TODO.adoc, Step 5.6 Feel, "Exploding rolls: does the wait between links read as part of the roll"
Source: docs/TODO.adoc, Step 5.6 Feel, "Does a die the picker adds read as dropped and tumbled?"
Source: docs/TODO.adoc, Step 5.3 Capacity and corner cases, "With a hand: shake vertical and upside down for real"
Source: docs/STATUS.adoc, Blocked / waiting on, "Whether the dice now travel at the right speed"
Source: docs/STATUS.adoc, Blocked / waiting on, "Whether the five tables sound like their materials, and whether the haptics read as knocks"
Source: docs/architecture.adoc, decision 87, "whether a real one spreads the dice is the owner's to judge"
