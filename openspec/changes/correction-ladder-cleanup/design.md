## Context

`CorrectionLadder` was written as "the rule that nothing touches a die which has come to rest, expressed as something a physics bridge can ask". Its KDoc describes four rungs: prevention; a bias while the die still moves (`bias`, sized by `BIAS_SHARE_OF_SPEED` = 0.15 of the remaining speed, seeded through `Seeds.BIAS`); a visible re-throw of one die; and never anything at rest, made mechanical by `mayTouch`. It also holds the budgets `CORRECTION_BUDGET` (0.005) and `RETHROW_BUDGET` (0.0005), and `withinBudget`.

Decision 70 removed rungs 2 and 3: a throw that leaves dice unread stops, and the player's shake throws them. Today:

| member | production callers |
| --- | --- |
| `mayTouch` | none (named in comments in `RollLoop` and `PhysicsWorld.applyBias`) |
| `bias`, `BIAS_SHARE_OF_SPEED`, `Seeds.BIAS` | none |
| `withinBudget` | none |
| `CORRECTION_BUDGET` | `HarnessTargets.correctedShare` |
| `RETHROW_BUDGET` | `HarnessTargets.rethrownShare` (being replaced by `rethrow-bar`) |
| `PhysicsWorld.applyBias` → `JoltWorld` → `JoltNative.nativeApplyBias` → `World::ApplyBias` (`AddLinearVelocity`) | none; implemented by the test `FakeWorld` |

The old plan left these in place on purpose, because whether a bridge should ask the ladder or the ladder should stop claiming one does is a question about `.claude/CLAUDE.md`'s "Nothing touches a die", not a coverage tidy-up.

## Goals / Non-Goals

**Goals:**

- Comments and documents that say what the code does.
- A decided answer on the ladder.

**Non-Goals:**

- Any change to how a die moves or lands.

## Decisions

- **The comment fixes are not optional and do not wait for the decision.** They describe behaviour that is already decided and specified.
- **If code is deleted, purpose constants in `Seeds` keep their values.** Removing `Seeds.BIAS` must not renumber `SPAWN`, `RETHROW`, `WAITING` or any other purpose, or every derived stream and every golden case would move.

## Risks / Trade-offs

- [Deleting the native bias function changes a fingerprinted file] → the fairness record is stale anyway from the comment edits; one `tools/fairness.sh` run covers both, and the counts must match exactly, which proves nothing moved.
- [The harness's "dice corrected" row loses its budget's home] → the budget moves into `HarnessTargets` (or the row's bar becomes zero, since corrections are zero by construction).

## Open Questions

**Should the ladder go?**

- **Delete it (recommended).** Remove `bias`, `BIAS_SHARE_OF_SPEED`, `mayTouch`, `withinBudget`, `Seeds.BIAS` and the whole bias path to `World::ApplyBias`; move the budgets the harness reads into `simulation/harness`; make the harness's "dice corrected" bar zero. Then there is no code that could push a die, so "a roll reports zero corrections by construction" is true of the source as well as of the loop. Costs a small, stated coverage drop and a fairness re-run (already owed).
- **Keep `mayTouch` as a gate and call it.** Every place that applies motion to a die (the toss, `BoardSettle`'s respawn) would assert it before acting. Costs little, but the gate guards actions that are by definition before rest, so it would never be false in practice; and the bias code stays dead.
- **Keep it as it is, documented as test-only.** Rewrite the KDoc as a record of the old ladder. Costs nothing beyond the comment, but leaves a native function that adds velocity to a die, unreachable but present.
