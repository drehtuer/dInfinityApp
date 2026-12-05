## 1. Decide

- [ ] 1.1 Record the owner's answer to "What does the re-throw bar bound?", with the chosen figures — verified by the owner's recorded verdict
- [ ] 1.2 Record the owner's answer to "Is `100d4` fairly held to the twenty-dice settle bars?" — verified by the owner's recorded verdict
- [ ] 1.3 Add the decision to `docs/architecture.adoc`'s key decisions log (next free number), naming both answers — verified by reading the log

## 2. Score it

- [ ] 2.1 Record per-roll passes (and, if chosen, shake-to-total time) in `HarnessSummary`/`HarnessReport` — verified by JVM tests in `simulation/harness` covering a one-pass roll, a multi-pass roll, a given-up roll and an empty run
- [ ] 2.2 Replace `HarnessTargets.rethrownShare` with the decided per-roll bars, keep the per-die share as an unscored row, and apply the decided rule for counts above twenty; rewrite the class KDoc, which still describes a correction rate near 45 % and `100d4` running out the cap — verified by `HarnessTargetsTest` covering pass, on-the-bar and fail for every new row and both sides of the count rule
- [ ] 2.3 Remove `CorrectionLadder.RETHROW_BUDGET` (and its assertion in `CorrectionLadderTest`) once nothing reads it — verified by `./gradlew :simulation:api:test :simulation:harness:test` and `./gradlew lint detekt ktlintCheck` clean
- [ ] 2.4 Coverage: compare function and branch coverage against `main` in the pull request — verified by CI's coverage check passing

## 3. Show it on the phone

- [ ] 3.1 Run `tools/harness.sh -n 1000` (20d20) and `tools/harness.sh -n 200 -c 100 -s d4` on the Pixel 10a — verified by both scorecards printing the new rows with the expected verdicts
- [ ] 3.2 Run `tools/fairness.sh` on the Pixel 10a (the edit to `simulation/api` makes the record stale) and commit `fairness/record.txt` — verified by every count matching the 2026-11-06 record and the script saying a release would accept it

## 4. Documents

- [ ] 4.1 Update `docs/build-setup.adoc`, "The physics harness", with the new scorecard rows and what each bar means — verified by reading it against the 3.1 output
- [ ] 4.2 Update `openspec/specs/roll-physics/design.adoc`, "Avoiding stacked and cocked dice", with what the bar now bounds and the d6 sweep from this change's design — verified by reading the section
- [ ] 4.3 Run `prek run --all-files` and `tools/build-docs.sh` — verified by both passing

## Workflow follow-up

- Update `docs/STATUS.adoc`: drop the known risk "The re-throw bar measures a mechanism that no longer exists" and the pending decision "What the re-throw bar should bound"; add the new bar's first result.
- Archive the change (`openspec archive rethrow-bar`) in the pull request that finishes it.
