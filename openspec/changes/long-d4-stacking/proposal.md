## Why

The long d4 (decision 109) ended the tetrahedron's pile-ups, but 3.68 % of a `20d4`'s dice and 5.28 % of a `100d4`'s are re-thrown, against 2.35 % and 3.07 % for the tetrahedron, and the largest share is a long d4 coming to rest on another one. Every one of those is a second shake the player is asked for.

## What Changes

- Find, with the harness's re-throw breakdown, which prevention lever moves long d4s off each other while they still move: spawn spread and orientation for long dice, dice-on-dice friction, throw energy, or the die's proportions.
- Bring the `20d4` and `100d4` re-throw shares down towards the d6's and the tetrahedron's, first the "on another die" share, then "cocked against a die".
- Only prevention, before and while the dice move: nothing touches a die at rest, and nothing in this change reads or moves a die that has stopped.
- Record the measurements and the chosen fix in `openspec/specs/dice-fairness/design.adoc` ("How round a die may be", settling table) and `openspec/specs/roll-physics/design.adoc` ("Avoiding stacked and cocked dice"), with a decision number if a constant or the shape changes.
- The lever to pull is the owner's call once the measurements are in; changing the d4's proportions would amend decision 109.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. "Stacking is avoided by prevention only" already says how; this change tunes it for one shape. If the fix changes the d4's proportions, the roll-physics requirement "Dice are convex catalogue solids" is unaffected, but the dice-set-format design's description of the long d4 changes with it.

## Impact

- Physics: any lever is a physics change. Every golden case that throws a d4 moves and is re-recorded; `FairnessTest` re-runs at 20,000 a shape (the long d4 passed at χ² 12.11 against 16.27 in the release record, the closest of the fair shapes to its limit); `fairness/record.txt` goes stale and `tools/fairness.sh` re-runs on the Pixel 10a before the next release.
- Code: `simulation/jolt` (spawn, friction, throw) or `core/model` (`LongDieShape` proportions), with JVM tests for every new branch in the plain-Kotlin parts so coverage does not sink.
- Device runs: `tools/harness.sh` on the Pixel 10a for `20d4`, `100d4` and, as a control, `20d6` and `20d20`; `JoltBridgeTest`'s twenty-four `100d4` seeds.
- Overlaps with `stacking-prevention-tuning`, which tunes the same levers for every shape: whichever lands first, the other re-measures on top of it.

Source: docs/TODO.adoc, Step 5.3, "Long d4s are re-thrown more than the tetrahedron was"
Source: docs/STATUS.adoc, Where we are, "The d4 is a long die … 3.7 % of a 20d4's dice are re-thrown"
