## Context

Decision 100 set the edge-rounding range a set file and the face designer may use to 1.5 %–6 % of a die's size, from `FairnessTest` at 20,000 throws a shape on the Pixel 10a (2026-10-05):

| Rounding | Coin throws that never settled (bar: 2) | d18 worst face (bound: 1 %) | Every other shape |
| --- | --- | --- | --- |
| 1.5 % | 0 | 0.50 % | fair |
| 6 % | 0 | 0.62 % | fair |
| 8 % | 2, on the bar | 0.68 % | fair; d10 χ² 24.6 against 27.9 |
| 12 % | 42, fails | 0.98 % | fair |

The coin gives first: rounded enough, its rim is a wheel and a throw runs out the twelve-second backstop. The harness, which throws no coins, saw nothing wrong anywhere from 1.5 % to 12 %. So the ends of the range were chosen by a run a fifth the size of the release run, and the settle side of the claim has never seen the coin.

To measure past 6 % the range has to be widened on a branch first: the harness's `--rounding` and `FairnessTest`'s `edgeRounding` refuse anything a set file may not say.

## Goals / Non-Goals

**Goals:**

- Show both ends of the range fair at the release run's size, 100,000 throws a shape.
- Throw coins through the harness at the default and both ends.
- Make the fairness design say what is true today about the d18 and about seeds.

**Non-Goals:**

- Measuring past 6 %. That needs `DieMaterial.EdgeRoundingRange` widened on a throwaway branch and is only worth doing if the owner wants the range wider.
- Changing the d18 (decision 110).

## Decisions

- **The runs are recorded in the capability's design, not in `fairness/record.txt`.** The record is the release run at the default rounding and is tied to the physics fingerprint; a run at another rounding is evidence for the range, not a release.
- **A failure narrows the range rather than loosening a bar.** If the coin gives up more than twice at 6 %, the top of the range comes down to the last value that passes at 100,000, the owner confirming.

## Risks / Trade-offs

- [The 100,000 runs move the d18's worst face towards its bound at 6 % (0.62 % at 20,000)] → it is printed every run; past 1 % the top of the range comes down.
- [Coins through the harness may score re-throws that the d6 sweep never showed] → expected; the coin-stacking change owns the stacking share, this one only records it.

## Open Questions

**Is any d18 work left after decision 110?** "Where the d18's bias actually sits" still opens with "the sharpest clue, and the one to start from next", but decision 110 (owner, 2026-10-24) keeps the shape and holds it to the worst-face bound (0.609 % against 1 %), and the same section ends by explaining the bias as float32 hull asymmetry amplified by narrow basins.

- **None left (the text's own conclusion).** Reword the opening as the explanation it is, and close the investigation. Costs a paragraph.
- **One more experiment: a hull whose float32 corners are exactly symmetric** (built by rotating one kite's float32 corners by exact ninths, or snapping them to a symmetric lattice) to see whether χ² falls towards the d10's. Costs a physics change: every golden case moves, `FairnessTest` re-runs at 20,000 a shape and `tools/fairness.sh` before the next release. It would not change the decision unless the d18 then passed χ² outright.
- **Watch only.** Keep the χ² printed on every run (it already is) and compare against 267.30; no work unless it moves.
