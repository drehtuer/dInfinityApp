## 1. Stale comments in the physics

- [ ] 1.1 `SettleRule.HARD_CAP_SECONDS`: drop "runs until every die has been read and taken off the table" and "a backstop for the runs nobody is watching"; say it is each pass's backstop, on screen too, where `RollLoop.advance` gives up at 1,440 steps and the screen offers the unsettled dice back (requirements "Each pass has a twelve-second backstop", "A roll that cannot finish says so") — verified by review against `RollLoop.advance`
- [ ] 1.2 `RollLoop`: `run`'s KDoc no longer implies the backstop is headless only; `countedSoFar` no longer says dice leave the table as they are counted (they stay until a re-throw lifts them); `driven` no longer mentions a tap-to-roll throw (a shake is the only way to throw, decision 66); the class KDoc's `CorrectionLadder.mayTouch` sentence follows the decision of group 3 — verified by review and `./gradlew :simulation:jolt:test` passing unchanged
- [ ] 1.3 `FaceReader`: "rung 3 of the ladder" and "rung 4: Never" replaced by what happens (a cocked die waits for the player's shake, decision 70) — verified by review
- [ ] 1.4 `RollPace.WATCHED`: the "It is flat, deliberately, rather than easing" paragraph rewritten for the ease-in over 36 steps after the let-go (requirement "Pace eases in after the hand lets go") — verified by review against `RollPace`'s easing code
- [ ] 1.5 `PhysicsWorld.applyBias` ("rung 2 of the correction ladder"), if it survives group 3 — verified by review

## 2. Stale comments elsewhere

- [ ] 2.1 `simulation/harness`: `HarnessReport`'s "@param rethrows dice picked up and thrown again (rung 3)"; `HarnessTargets`' KDoc (a correction rate near 45 %, `100d4` running out the cap, pointers to `docs/TODO.adoc` Steps 5.3–5.7) — verified by review and `./gradlew :simulation:harness:test`
- [ ] 2.2 `feature/roll`: "read and taken off the table" in `RollScreen` (the counting plate's comment), `TrayPlates`, `RollPresenter` and `RollMachine`'s `read` parameter; "tap-to-roll" in `RollMachine`; the same phrases in `RollScreenTest`, `RollProgressTest` and `RollMachineTest`'s assertion message — verified by `grep -rn "taken off the table\|leave the table as\|tap-to-roll" --include=*.kt` finding none that describe counting, and `./gradlew :feature:roll:testDebugUnitTest` passing
- [ ] 2.3 `openspec/specs/roll-physics/design.adoc`, "The simulation clock": replace "nothing in the app shows the count yet — putting it on the debug overlay is an open item" with the overlay's `dropped <roll> · visit <total>` line (`DebugOverlay`, `DroppedTally`), unless `shake-start-lag` has already — verified by `tools/build-docs.sh`

## 3. The ladder

- [ ] 3.1 Record the owner's answer to "Should the ladder go?" — verified by the owner's recorded verdict
- [ ] 3.2 If deleted: remove `CorrectionLadder.bias`, `BIAS_SHARE_OF_SPEED`, `mayTouch`, `withinBudget`, `Seeds.BIAS` (no other purpose renumbered), `PhysicsWorld.applyBias`, `JoltWorld.applyBias`, `FakeWorld.applyBias`, `JoltNative.nativeApplyBias`, `World::ApplyBias` and its JNI entry; move `CORRECTION_BUDGET` (and `RETHROW_BUDGET`, unless `rethrow-bar` has replaced it) into `simulation/harness`; delete the matching tests — verified by `./gradlew build test lint detekt ktlintCheck` clean and `SeedsTest` passing with the remaining purposes' values unchanged
- [ ] 3.3 If kept as a gate: call `mayTouch` before every motion applied to a die and test the gate's use — verified by JVM tests in `simulation/jolt` covering both answers
- [ ] 3.4 If kept as is: rewrite `CorrectionLadder`'s KDoc as the record of the ladder decision 70 replaced, saying its members are test-only — verified by review
- [ ] 3.5 Add a decision to `docs/architecture.adoc` recording the answer (amending decision 70's note on what has no caller) — verified by reading the log

## 4. Prove nothing moved

- [ ] 4.1 Run the golden suite on the emulator and on the Pixel 10a — verified by `./gradlew :simulation:jolt:connectedDebugAndroidTest` passing on both with no case re-recorded
- [ ] 4.2 Run `tools/fairness.sh` on the Pixel 10a (the fingerprinted files changed) and commit `fairness/record.txt` — verified by every count matching the 2026-11-06 record and the script saying a release would accept it
- [ ] 4.3 Coverage: compare function and branch coverage against `main`; if deleting tested code lowers either, state the numbers and the reason in the pull request — verified by CI's coverage check or the stated exception

## Workflow follow-up

- Update `docs/STATUS.adoc` if the ladder's removal changes anything it says (the coverage line, the fairness record's commit).
- Archive the change (`openspec archive correction-ladder-cleanup`) in the pull request that finishes it.
