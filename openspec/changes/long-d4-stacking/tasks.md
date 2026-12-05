## 1. Baseline

- [ ] 1.1 Re-run the baseline on the Pixel 10a at the current `main`: `tools/harness.sh -n 200 -c 20 -s d4`, `tools/harness.sh -n 200 -c 100 -s d4`, and `tools/harness.sh -n 200 -c 20 -s d6` as a control, each with its re-throw breakdown — verified by the three scorecards, recorded in this change's design.md beside the 2026-10-24 figures

## 2. Try each lever alone

- [ ] 2.1 Spawn spread and orientation for long dice, on a branch; the plain-Kotlin spawn layout gets JVM tests for the new spacing and orientation branches — verified by `./gradlew :simulation:jolt:test` and the three harness runs of 1.1, compared on the breakdown
- [ ] 2.2 Lower dice-on-dice friction, on a branch — verified by the three harness runs of 1.1 plus `tools/harness.sh -n 1000 -c 20` (`20d20`) for turns after landing (at least 1.00) and settle
- [ ] 2.3 More throw energy for long dice, on a branch — verified by the same runs, with the deepest overlap compared against 1.1
- [ ] 2.4 Only if 2.1–2.3 do not move "on another die": a shorter prism or longer ends, keeping "cannot rest on an end", with `LongDieShape`'s JVM tests updated — verified by the same runs and `DieBodyTest` on the phone

## 3. Adopt

- [ ] 3.1 Record the owner's choice of lever from the measured table — verified by the owner's recorded verdict
- [ ] 3.2 Land it; re-record the golden cases on one device and run them on the other (`docs/build-setup.adoc`, "Re-recording the golden cases") — verified by `./gradlew :simulation:jolt:connectedDebugAndroidTest` passing on the emulator and on the Pixel 10a
- [ ] 3.3 Run `JoltBridgeTest`'s twenty-four `100d4` seeds — verified by all settling in under two seconds, as after decision 109
- [ ] 3.4 Run `FairnessTest` at 20,000 a shape on the Pixel 10a — verified by every shape passing (the d18 by its worst-face bound), no throw given up
- [ ] 3.5 Run `tools/fairness.sh` on the Pixel 10a and commit `fairness/record.txt` — verified by the script saying a release would accept the record
- [ ] 3.6 Update `openspec/specs/dice-fairness/design.adoc` (settling table, long-d4 paragraph) and `openspec/specs/roll-physics/design.adoc` ("Avoiding stacked and cocked dice", prevention), and add a decision to `docs/architecture.adoc` (amending 109 if the shape changed) — verified by reading them against the harness logs
- [ ] 3.7 Coverage: compare function and branch coverage against `main` in the pull request — verified by CI's coverage check passing

## Workflow follow-up

- Update `docs/STATUS.adoc`: replace "3.7 % of a `20d4`'s dice are re-thrown" with the new figure.
- Archive the change (`openspec archive long-d4-stacking`) in the pull request that finishes it.
