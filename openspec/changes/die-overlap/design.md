## Context

The solver checks collisions at discrete moments. At 1/120 s a die travelling a metre a second crosses half its own width between checks, so two dice can be first seen already inside each other. The harness records the deepest die-into-die penetration of a run against a bar of 0.2 mm (`HarnessTargets.deepestDiePenetrationMm`).

How the deepest overlap has moved (20d20, Pixel 10a):

| when | what changed | deepest overlap |
| --- | --- | --- |
| first measured | — | 9.02 mm |
| 2026-09-18 | two collision sub-steps and a tapering throw | 5.04 mm |
| 2026-10-03 | #321's spawn fix (a re-throw spawn could start two dice inside each other) | 5.29 mm |
| 2026-10-03 | the livelier tumble (60–120 rad/s, die restitution 0.55) | 7.76 mm (p99 roll 4.67 → 5.68 mm) |

So the spawn was not the source; what is left is the solver's discrete detection, and bouncier dice meet harder.

### The latest harness run

Pixel 10a, 1,000 rolls of 20d20, 2026-10-03, after the livelier tumble; the before column is `main` at #336:

| target | bar | before | measured |
| --- | --- | --- | --- |
| dice at rest on another die / corrections after rest | 0 / 0 | 0 / 0 | 0 / 0 |
| dice corrected | 0.5 % | 0.000 % | 0.000 % |
| dice re-thrown | 0.05 % | 2.65 % | 1.18 % |
| median / p99 settle | 2 s / 4 s | 0.83 s / 1.53 s | 0.96 s / 1.76 s |
| rolls that gave up / forced settles | 0 / 0 | 0 / 0 | 0 / 0 |
| deepest die-into-die overlap | 0.2 mm | 5.29 mm | 7.76 mm (p99 roll 4.67 → 5.68 mm) |
| turns after landing | ≥ 1.00 | 1.55 | 2.70 |
| p99 step time | 8.33 ms | 0.22 ms | 0.38 ms (0.20 ms on a cooler phone, same physics) |

Re-run at the stack's tip on 2026-10-04, before trying collision sub-steps: the same within noise — re-throws 1.19 %, settle 0.96 s / 1.96 s, overlap 7.76 mm, 2.72 turns, p99 step 0.23 ms. Over 5,000 rolls each on seeds 2 and 3: overlap 6.94 mm and 7.90 mm, re-throws 1.23 % and 1.21 %.

60d20 over 1,000 rolls: turns 1.16 → 2.06, median settle 1.28 s → 1.52 s, re-throws 5.11 % → 2.64 %, none gave up, slowest roll 10.5 s (4.7 s before). `100d6` still gave up within its first 200 rolls, before and after.

After the rounded-corner fillets (decision 81, 50,000 rolls a count, seeds 1–5) the deepest overlap by seed was 7.2–7.9 mm at 20d20 and 6.1–8.3 mm at 60d20; the 10,000-roll 20d20 run of 2026-10-04 (#349) measured 7.76 mm. The 1–100 d6 sweep (`rethrow-bar`'s design) measured 0–6.4 mm across counts.

### Collision sub-steps (decision 77)

Four and eight sub-steps were measured on 2026-10-04 (20d20 over seeds 1–3, 1,000 + 5,000 + 5,000 rolls; 60d20 over 1,000). The full table is in `openspec/specs/shake-input/design.adoc`, "What a shake's spread currently rests on". In short: four gives 4.7–5.0 mm, eight 2.5–2.7 mm; the shaken-heap count is 7 of 16 at 2, 4 and 8; but eight settles a few steps later on every seed and re-throws 2.87 % against 2.62 % at sixty dice, so two stays. Eight still misses 0.2 mm by twelve times.

### The likelier source

The dice already sweep their travel (`LinearCast` motion quality), but a linear cast sweeps the centre's straight line, not a spinning die's corners. At 60–120 rad/s a corner 8 mm from the centre moves 4–8 mm in one 1/120 s step from the spin alone, which is the size of the overlap measured.

### The board

The dice waiting on the board are not dice of a roll and have no correction by design. A dropped board die that lands on a standing one can show the same penetration, and it stays until the shake.

## Goals / Non-Goals

**Goals:**

- The owner's verdict on whether the overlap is visible, in a throw and on the board.
- If visible, the measured fix adopted with its full validation.
- The spinning-corner hypothesis tested.

**Non-Goals:**

- Separating dice after they rest. Nothing touches a die at rest.

## Decisions

- **The verdict comes first.** Eight sub-steps cost settle time and a quarter point of re-throws at sixty dice; they are only worth it if the overlap shows.
- **A fix is judged on the harness and on the tray.** The overlap figure, settle, re-throws and turns after landing must not regress beyond run-to-run noise, the rule decision 77 used.

## Risks / Trade-offs

- [Eight sub-steps move every golden case and cost a fairness run] → done once, with the re-record procedure in `docs/build-setup.adoc`.
- [Swept rotation may not exist as an engine option in Jolt 5.3.0 (decision 112 keeps that version)] → the investigation says so and records it; a smaller timestep is the alternative with the same cost profile as more sub-steps.

## Open Questions

**What does the 0.2 mm bar mean if the overlap is invisible?**

- **Keep it as the target.** The harness keeps failing the row; honest, but the scorecard never passes and the row stops being read.
- **Raise it to what the eye cannot see, measured on the phone.** Costs a judgement session to find that depth; changes `HarnessTargets` and must say why (the bar is not moved to meet the engine).
- **Score overlap only on dice at rest.** A die tumbling through another for one frame may be invisible where a resting overlap is not; needs the harness to measure the two separately.

**If the overlap is visible, eight sub-steps or a swept-rotation fix?** Eight is measured and one constant away; swept rotation is unmeasured and may cut deeper. The owner picks once the investigation has a number.
