## Why

The rounding range a set may ask for (1.5 % to 6 %, decision 100) rests on 20,000 throws a shape at each end, a fifth of what the release record uses, and the harness has never thrown coins, which are the shape that gave first. The fairness design also still quotes figures and open bugs that are no longer true, and calls the d18 bias "the one to start from next" after decision 110 closed it.

## What Changes

- Run `FairnessTest` at 100,000 throws a shape with `edgeRounding=0.06` and with `edgeRounding=0.015` on the Pixel 10a, and record both tables in `openspec/specs/dice-fairness/design.adoc`, "How round a die may be", beside the 20,000-throw table they confirm (or overturn).
- Run the physics harness with coins (`tools/harness.sh -s d2`) at the default, 1.5 % and 6 %, which the rounding sweep did not throw, and add a coin column to the settling table.
- If either end fails at 100,000 (a coin giving up more than the bar of two, the d18's worst face past 1 %, any other shape failing χ²), the range narrows; that is the owner's call and a follow-up change to `DieMaterial.EdgeRoundingRange`, the face designer's Edges slider and the set-format clamp.
- Fix the stale passages in `openspec/specs/dice-fairness/design.adoc`: the d18's χ² 135.86 quoted without saying which run it is from, against 267.30 in the release record; the seed stirring called "a bug of its own, with its own task", though `Seeds.stir` has stirred every stream since 2026-09-15; and "Where the d18's bias actually sits" opening as "the one to start from next" after decision 110.
- Settle with the owner whether any d18 work is left after decision 110 (see design.md).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. The requirements "Fairness at a chosen edge rounding" and "The d18 is held to the worst-face bound only" already say what holds; this change measures them harder and corrects the reasoning beside them.

## Impact

- No code or physics change unless a run fails; then the range change is a follow-up and touches `core/model` (`DieMaterial.EdgeRoundingRange`), `feature/designer` and `dicesets/format`, and is a breaking-looking clamp for sets that ask for the old top.
- Device time on the Pixel 10a: two 100,000-a-shape runs, about twenty minutes each (800,000 throws, as `tools/fairness.sh` takes), plus three harness runs of coins.
- Docs: `openspec/specs/dice-fairness/design.adoc` only (and `docs/architecture.adoc` decision 100 if the range moves).
- The release record `fairness/record.txt` is not touched: these runs are at non-default rounding and are not the release run.
- Coverage: no code changes, so function and branch coverage stay where they are.

Source: docs/TODO.adoc, Step 5.2, "Fairness at the roundest edges at full strength"
Source: findings (roll-physics + dice-fairness + die-rethrow), "fairness at 1.5%/6% at 100k + coins harness", "d18 bias 'start from next' vs decision 110", "d18 chi2 135.86 cited vs record 267.30", "seed stirring called open bug but Seeds.stir done since 2026-09-15"
