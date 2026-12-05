## Why

Dice go 5–8 mm into each other while they tumble, against a harness bar of 0.2 mm, and the same penetration can show on the tray when a board die lands on a standing one, where nothing corrects it until the shake. Two collision sub-steps are kept (decision 77); sub-steps alone will not reach the bar, and the likelier source, a spinning die's corners that `LinearCast` does not sweep, has not been looked at.

## What Changes

- The owner judges on the phone whether a die sinking into another is visible while the dice tumble, and on the board.
- If it is visible: adopt eight collision sub-steps, the measured fix (one constant in `World::Step`), with the goldens re-recorded and `FairnessTest` re-run at 20,000 a shape, and a new decision superseding decision 77.
- Investigate the spinning-corner source: at 60–120 rad/s a die's corners travel far further per step than its centre, and the swept travel (`LinearCast`) covers only the centre's line.
- Decide what the 0.2 mm bar in `HarnessTargets` means if the overlap is judged invisible (see design.md).
- Point the documents at where the sub-step table now lives: `openspec/specs/shake-input/design.adoc`, "What a shake's spread currently rests on" (not `roll-physics`, as the old plan said), and carry the harness tables that were in the old plan into this change's design.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. No requirement states an overlap limit; the 0.2 mm bar is a harness target (`HarnessTargets.deepestDiePenetrationMm`). If the owner turns the bar into a promise about what a player sees, that is a follow-up delta to `roll-physics`.

## Impact

- Physics: eight sub-steps or any swept-rotation fix is a physics change. Every golden case moves and is re-recorded on one device and run on the other; `FairnessTest` re-runs at 20,000 a shape; `fairness/record.txt` goes stale and `tools/fairness.sh` re-runs before the next release. Measured cost of eight steps: settle two to four steps later at twenty dice and ten at sixty, re-throws 2.87 % against 2.62 % at sixty dice, p99 step 0.37–0.42 ms (1.63 ms at sixty) against 8.33 ms.
- Code: `simulation/jolt` native `World::Step` (one constant) or the bridge's motion quality settings; native code is outside the coverage figure, and its device results are reported separately.
- Device runs: `tools/harness.sh` on the Pixel 10a (20d20 and 60d20); `tools/harness.sh --capture 20` to step through frames.
- Docs: `openspec/specs/shake-input/design.adoc`, `openspec/specs/roll-physics/design.adoc`, `docs/architecture.adoc` (decision 77's pointer to the old plan; a new decision if adopted).

Source: docs/TODO.adoc, Step 5.4, "Dice go 5–8 mm into each other; the bar is 0.2 mm."
Source: docs/TODO.adoc, Step 5.4, "Judge on the phone: is a die sinking into another visible while the dice tumble?"
Source: docs/TODO.adoc, Step 5, "Latest harness run" (table carried into design.md)
Source: docs/STATUS.adoc, Known risks, "Die-into-die overlap is the solver's."
Source: docs/STATUS.adoc, Known risks, "A board die landing on another may show the solver's overlap."
Source: findings (roll-physics + dice-fairness + die-rethrow), "TODO 5.4 points at roll-physics for sub-step table but it's in shake-input design"
