## Context

The bar of 0.05 % dice re-thrown was set when a roll handled a troubled die by a ladder: prevention, then a bias while the die still moved, then a visible re-throw of that one die as a last resort. A re-throw was the ladder failing twice, so a tiny budget made sense (`CorrectionLadder.RETHROW_BUDGET = 0.0005`, read by `HarnessTargets.rethrownShare`).

Decision 70 changed what a re-throw is. A throw that leaves dice unread stops; the dice lie where they fell; the player is asked to shake, and the shake throws those dice only. So the share of dice re-thrown is now how often the app asks for a second shake. At 2.65 % of dice, at twenty dice a roll that is a second shake on roughly two rolls in five (1 − 0.9735²⁰ ≈ 0.42). The bar fails on every run, and failing it says nothing about whether the experience is acceptable.

Measured shares, all Pixel 10a. The figures from before decision 70 were measured while the roll still threw unread dice again by itself; the harness's scripted hand (`Passes.scripted`) throws them the same way now, so they stay comparable:

| run | dice re-thrown |
| --- | --- |
| 20d20, `main` at #336 (before the livelier tumble) | 2.65 % |
| 20d20, 2026-10-03 (livelier tumble) | 1.18 % |
| 20d20, 50,000 rolls after decision 81 (fillets) | 1.03–1.06 % |
| 60d20, 50,000 rolls after decision 81 | 2.20–2.22 % |
| 20d4, long d4 (decision 109) | 3.68 % |
| 100d4, long d4 | 5.28 % |

### The 1–100 d6 sweep

Under counting (decision 70), Pixel 10a, 2026-10-04, at #349; 200 rolls at each count up to 20 dice, 60 rolls at each count above. No roll gave up at any count, no die was read while standing on another, p99 step at most 1.23 ms (60 dice) against 8.33 ms.

| dice | 1 | 2 | 5 | 10 | 20 | 40 | 60 | 80 | 100 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| re-thrown | 0 % | 0.25 % | 0.10 % | 0.20 % | 1.10 % | 1.42 % | 1.83 % | 1.38 % | 1.22 % |
| settle median / p99 (s) | 0.68 / 0.92 | 0.75 / 0.96 | 0.81 / 0.98 | 0.83 / 1.54 | 0.86 / 1.70 | 0.88 / 1.64 | 1.45 / 1.73 | 1.40 / 1.68 | 1.43 / 1.64 |
| deepest overlap (mm) | 0 | 3.6 | 5.6 | 4.4 | 6.4 | 5.3 | 6.0 | 6.4 | 4.8 |
| turns after landing | 2.73 | 2.90 | 2.96 | 2.90 | 2.54 | 2.02 | 2.03 | 1.94 | 1.82 |

A per-die share is roughly flat from twenty dice up, but what a player meets is per roll: at 1.22 % a `100d6` asks for a second shake on nearly every roll (1 − 0.9878¹⁰⁰ ≈ 0.71), where `1d6` almost never does.

### The settle bars and big rolls

`HarnessTargets` holds every run to a median settle of 2 s and a p99 of 4 s, stated at twenty dice. The sweep shows d6 meeting them up to a hundred; `100d4` and `60d20` are the counts that come near them (60d20's slowest roll 10.5 s after the livelier tumble), and the harness applies the same bar whatever the count.

## Goals / Non-Goals

**Goals:**

- A bar that says whether the app asks for a second shake too often, in the terms the player meets it.
- A decided answer for big rolls' settle bars.

**Non-Goals:**

- Lowering re-throws. That is `stacking-prevention-tuning`, `long-d4-stacking` and `coin-stacking`.
- Moving a bar to meet today's engine: a new bar is chosen for what it should mean, and may still fail.

## Decisions

- **Per roll, not per die.** The thing to bound is how often a roll needs a second shake and how many it needs; the per-die share and its breakdown stay as reported rows with no bar.
- **The bar lives in `simulation/harness`.** It is a measurement target, not a property of the physics, and it should not sit in a physics file the fairness fingerprint covers.

## Risks / Trade-offs

- [A per-roll bar depends on the dice count, so one number cannot fit 1 and 100 dice] → state it at twenty dice, as the settle bars are, and decide separately what holds above.
- [Changing the scorecard breaks comparisons with older runs] → the per-die share stays printed, so old figures still have a comparable row.

## Open Questions

**What does the re-throw bar bound?** Options from the old plan and STATUS ("duration and passes, probably"):

- **Share of rolls that need a second shake**, at twenty dice. Close to the player's experience; needs the harness to count rolls with more than one pass (a headless roll already runs its passes through `Passes.scripted`; the report does not yet keep the count per roll). A number to choose: one roll in ten? one in twenty?
- **Passes a roll needs**, as a p99 (for example at most two at twenty dice). Bounds the worst experience, not the frequency.
- **Time from shake to total, re-throws included**, as a median and p99 at twenty dice, with the wait for the shake excluded. Folds re-throws into the settle bars.
- Any combination; each costs a few scorecard rows and their JVM tests.

**Is `100d4` fairly held to the twenty-dice settle bars?**

- **Yes, one bar for every count.** Simple; big rolls fail when they are slow, which is honest, and the scorecard says so.
- **Bars scale with the count** (for example from the d6 sweep's settle curve). Fairer to a big roll; needs a rule that is not tuned to pass today's numbers.
- **Twenty-dice bars only at twenty; bigger counts reported, not scored.** Cheapest; leaves big rolls unwatched.
