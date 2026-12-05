## Why

`CorrectionLadder` still documents a four-rung ladder — a bias while a die moves, a visible re-throw of one die — that decision 70 removed: nothing in production calls `mayTouch`, `bias` or `withinBudget`, and the bias path down to the native `World::ApplyBias` is reachable only from tests. Around it, comments across the physics and the roll screen still describe dice taken off the table as they are counted, a backstop for headless runs only, tap-to-roll, rung 3 and a flat pace, none of which is true; code that says otherwise than the app does misleads the next change.

## What Changes

- Correct every stale comment listed in tasks.md (`SettleRule`, `RollLoop`, `FaceReader`, `RollPace`, `PhysicsWorld`, `HarnessReport`, `HarnessTargets`, and the roll screen's `RollScreen`, `TrayPlates`, `RollPresenter`, `RollMachine` and their tests), and the roll-physics design's "nothing in the app shows the count yet" about dropped steps, which the debug overlay does show.
- Decide with the owner whether the ladder goes (see design.md). The recommended option deletes `CorrectionLadder.bias`, `BIAS_SHARE_OF_SPEED`, `mayTouch`, `withinBudget`, `Seeds.BIAS`, and the bias path `PhysicsWorld.applyBias` → `JoltWorld.applyBias` → `JoltNative.nativeApplyBias` → `World::ApplyBias`, so that no code exists that could push a die; the budgets the harness still reads move to `simulation/harness`.
- No behaviour changes: no roll calls any of it today, so every golden case stays as recorded.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. "Nothing touches a die at rest" already requires zero corrections by construction; this change removes code that contradicts its spirit and comments that contradict the code.

## Impact

- Code: `simulation/api` (`CorrectionLadder`, `Seeds`, `SettleRule`, `FaceReader`, `RollPace`), `simulation/jolt` (`PhysicsWorld`, `JoltWorld`, `JoltNative`, `RollLoop`, native `world.cpp`/`world.h`/`dinfinity_jolt.cpp`, test `FakeWorld`), `simulation/harness` (`HarnessTargets`, `HarnessReport`), `feature/roll` (comments and test messages).
- Physics: behaviour unchanged, goldens unchanged. But `simulation/api/src/main` and `simulation/jolt/src/main` are in the physics fingerprint, so even a comment edit makes `fairness/record.txt` stale: `tools/fairness.sh` re-runs on the Pixel 10a before the next release, and every count must match the 2026-11-06 record.
- Coverage: deleting `bias`, `mayTouch` and `withinBudget` deletes well-covered code with its tests, which can lower the function and branch percentages slightly; that is the legitimate drop `.claude/CLAUDE.md` allows, and the pull request states it with the numbers. The native bias path is outside the coverage figure.
- Shared with `rethrow-bar` (which moves `RETHROW_BUDGET`) and `shake-start-lag` (which also corrects the dropped-steps sentence): whichever lands second builds on the first.

Source: docs/TODO.adoc, Coverage, "Nothing in production calls CorrectionLadder.mayTouch or bias"
Source: findings (roll-physics + dice-fairness + die-rethrow), "CorrectionLadder comment describes rungs 2/3; bias()/BIAS_SHARE_OF_SPEED/Seeds.BIAS only from tests", "roll-physics design says nothing shows dropped steps but DebugOverlay does", "RollPace.WATCHED comment 'flat, not easing' stale", "SettleRule.HARD_CAP_SECONDS / RollLoop.run comments say backstop headless only", "SettleRule 'taken off the table', RollLoop.countedSoFar 'dice leave the table', RollLoop.driven 'tap-to-roll', FaceReader 'rung 3' stale"
