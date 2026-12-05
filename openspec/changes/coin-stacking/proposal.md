## Why

A hundred coins thrown at once leave 18 to 29 coins a seed lying on another coin (Pixel 10a, 2026-10-04), each one unread and waiting for a second shake. The target is zero; today's worst is only bounded so that it cannot get worse unnoticed.

## What Changes

- Find a prevention that keeps coins off each other while they still move: a coin that lands flat on a coin is stable there, where a cube or an icosahedron rolls off, so the levers that work for other shapes do not work for it.
- Lower `CornerCasesTest.COINS_STACKED_ALLOWED` (today 29, the worst of eight seeds) to each new worst as prevention improves, never raising it; zero is the target.
- Keep the rule that holds today: no coin standing on another is read (decision 70), and nothing moves a coin at rest.
- Record the measurements in `openspec/specs/roll-physics/design.adoc`, "Avoiding stacked and cocked dice", and remove the pointer to `docs/TODO.adoc`, Step 5.3, from `CornerCasesTest`'s comments.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. "Stacking is avoided by prevention only" and "Counting a throw" already state the behaviour; this is tuning towards it.

## Impact

- Physics: any lever (coin spawn spread, coin-on-coin friction, the coin's throw, its rim) is a physics change. Golden cases that throw coins move and are re-recorded; `FairnessTest` re-runs at 20,000 a shape with the coin's give-ups watched (bar: two); `fairness/record.txt` goes stale and `tools/fairness.sh` re-runs before the next release.
- Code: `simulation/jolt` spawn or throw setup, or `core/model` for the coin's material; JVM tests for new plain-Kotlin branches keep coverage up.
- Device runs: `CornerCasesTest` on the Pixel 10a (the hundred-coin case, eight seeds); `tools/harness.sh -n 200 -c 100 -s d2` for the share over more seeds.
- Interacts with `fairness-at-rounding-extremes` (the first harness runs of coins) and `stacking-prevention-tuning` (the same levers for every shape).

Source: docs/TODO.adoc, Step 5.3, "A hundred coins stack: 18–29 a seed are left on another coin by one throw"
