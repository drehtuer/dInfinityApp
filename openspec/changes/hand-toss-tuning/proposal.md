## Why

The hand's toss (decision 105, adopted by the owner on 2026-10-20) made the dice tumble like real ones, but every constant in it is a first guess, a shake along the phone's length still hops now and then, a crowded toss re-throws three times as often as a grid throw, and the harness scores turns from the wrong moment. The design text also still describes the shake as it was before the toss.

## What Changes

- Tune `Release.GAIN` (1.5), `Release.LEAST_MM_PER_SECOND` (600), `Release.MOST_MM_PER_SECOND` (1,600), `ShakeDriver.LET_GO_STEPS` (8), `ShakeDriver.PAUSE_MARGIN` (1.5), `ShakeDriver.MOST_LET_GO_STEPS` (36) and `Toss`'s lift (`LEAST_LIFT_MM` 15, `MOST_LIFT_MM` 60) and spreads (`AIM_SPREAD_RADIANS` 0.3, `SPEED_SPREAD` 0.15) against the owner's slow-motion recordings of real throws (every shape, filmed from straight above, with a scale in frame); re-run `tools/harness.sh --release`.
- Find and fix the hop that still shows on some shakes along the phone's length (y); x and z are fixed.
- Toss a crowded throw gentler: twenty d20 tossed one way are re-thrown 3.9 % of the time against 1.2 % for a grid throw.
- Score the turns *after the hand lets go* in the harness, rather than from the first touch, which for a shaken throw is under the hand.
- Two judgements on the phone: a slow shake, and whether the toss looks like the recordings.
- Fold "The hand lets go" into "Shake input" in `openspec/specs/shake-input/design.adoc`, and into decisions 65 and 87; rewrite the stale "Shake input" bullet that says a second shake at dice in the air keeps them moving (the code tosses every live throw once and drives nothing after); fix the matching stale `ShakeDriver` comments.
- Make the golden cases toss. **Physics change:** goldens re-recorded, `FairnessTest` / `tools/fairness.sh` re-run.

What the owner has decided: the toss stays (decision 105); the constants are to be set from the owner's recordings. Still the owner's call: the new values, and whether the slow shake and the toss look right on the phone.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None yet. Tuning changes numbers that `shake-input` states ("The hand lets go once", "Toss direction and speed come from the last stroke", "Each die tossed from where it lies", "Dice leave the hand one after another", "Never tossed into a wall"); once the values are chosen, this change adds MODIFIED deltas for exactly those requirements.

## Impact

- Code: `simulation/api` (`Release`), `simulation/jolt` (`ShakeDriver`, `Toss`, `TossLog`), `simulation/harness` (`HandStroke`, the turns-after-let-go score), golden fixtures (`test-fixtures/.../golden/cases.tsv`, `GoldenThrow`).
- **Physics change.** New constants and tossing goldens move every shaken throw: goldens re-recorded on one device and checked on the other, `tools/fairness.sh` re-run on the Pixel 10a (100,000 throws a shape) and `fairness/record.txt` committed before the next release.
- Docs: `openspec/specs/shake-input/design.adoc` ("Starting a roll", "The hand lets go", "Shake input"), `openspec/specs/roll-physics/design.adoc` ("The simulation clock"), `docs/architecture.adoc` (decisions 65, 87, 105), `docs/build-setup.adoc` ("The physics harness") for the new score.
- Device runs: `tools/harness.sh --release` on the phone, the golden determinism suite on the emulator and the phone, recordings and the owner's verdicts.

Source: docs/TODO.adoc, Step 5.8 The hand tosses the dice, "Tune Release.GAIN, LEAST_MM_PER_SECOND"
Source: docs/TODO.adoc, Step 5.8 The hand tosses the dice, "Shaking along the phone's length (y) still jumps now and then"
Source: docs/TODO.adoc, Step 5.8 The hand tosses the dice, "Toss a crowded throw gentler"
Source: docs/TODO.adoc, Step 5.8 The hand tosses the dice, "Score the turns after the hand lets go"
Source: docs/TODO.adoc, Step 5.8 The hand tosses the dice, "Judge on the phone: shake slowly"
Source: docs/TODO.adoc, Step 5.8 The hand tosses the dice, "Judge on the phone: does the toss go the way the hand went"
Source: docs/TODO.adoc, Step 5.8 The hand tosses the dice, "Fold "The hand lets go" into "Shake input""
Source: docs/STATUS.adoc, Where we are, "The hand tosses the dice (decision 105, docs/TODO.adoc 5.8)"
Source: findings, shake-input, "Shake input" section says a second shake keeps dice moving; ShakeDriver KDoc "drives no more until shakes hard again"
