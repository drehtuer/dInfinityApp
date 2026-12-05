## Why

The harness holds the share of dice re-thrown to 0.05 % (`CorrectionLadder.RETHROW_BUDGET`), a bar written when a re-throw was the last resort after two rungs of correction. Since decision 70 a re-throw is a second shake the player is asked for, so the share measures how often the app asks, and at 2.65 % of dice (two rolls in five at twenty dice) it fails every run without saying whether that is acceptable.

## What Changes

- Decide, with the owner, what the re-throw bar bounds now: per roll rather than per die — the share of rolls that need a second shake, the passes a roll needs, and how long a roll takes from shake to total (see design.md).
- Decide whether `100d4` (and every count above twenty) is held to the twenty-dice settle bars in `HarnessTargets` (median 2 s, p99 4 s), or to bars of its own.
- Implement the decided bars in `HarnessTargets` and the harness report: per-roll figures recorded and scored, the per-die share kept as a reported row with no bar (like the re-throw breakdown).
- Take the re-throw budget out of `CorrectionLadder` (a correction budget for a ladder that no longer exists) and give the bar its own home in `simulation/harness`.
- Record the decision in `docs/architecture.adoc` (a new decision number) and in `openspec/specs/roll-physics/design.adoc`, "Avoiding stacked and cocked dice"; document the new scorecard rows in `docs/build-setup.adoc`, "The physics harness".

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. The harness bars are measurement targets, not behaviour a player relies on; no requirement states the 0.05 % bar. What the player sees, a throw that stops and asks for a shake, is already "A throw with unread dice stops and asks for a shake".

## Impact

- Code: `simulation/harness` (`HarnessTargets`, `HarnessReport`, `HarnessSummary`), `simulation/api` (`CorrectionLadder.RETHROW_BUDGET` removed or moved). Every new scoring branch gets a JVM test, so function and branch coverage rise rather than sink.
- Physics: no change to how a die lands. But `simulation/api/src/main` is in the physics fingerprint, so moving the budget out of `CorrectionLadder` makes `fairness/record.txt` stale: `tools/fairness.sh` re-runs on the Pixel 10a before the next release (every count will match).
- Device runs: `tools/harness.sh -n 1000` (20d20) and `-c 100 -s d4` on the Pixel 10a to show the new scorecard.
- Shared with `correction-ladder-cleanup`, which removes the rest of the ladder: whichever lands second builds on the first.

Source: docs/TODO.adoc, Step 5.5, "Decide what the re-throw bar means now."
Source: docs/TODO.adoc, Open questions, Rendering and physics, "Is 100d4 fairly held to the twenty-dice settle bars (HarnessTargets)?"
Source: docs/TODO.adoc, Step 5.3, the 1–100 d6 sweep table (carried into design.md)
Source: docs/STATUS.adoc, Known risks, "The re-throw bar measures a mechanism that no longer exists."
Source: docs/STATUS.adoc, Decisions pending, "What the re-throw bar should bound — duration and passes, probably."
