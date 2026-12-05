## 1. Baseline

- [ ] 1.1 Run `CornerCasesTest` on the Pixel 10a and read the `CoinStack` log line (coins left standing on another, by seed, seeds 1–8) — verified by the logged counts, recorded against 18–29 (2026-10-04; four to ten under the old ladder, which re-threw them itself)
- [ ] 1.2 Run `tools/harness.sh -n 200 -c 100 -s d2` on the Pixel 10a with its re-throw breakdown — verified by the scorecard; "on another die" is the share to move

## 2. Prevention for coins

- [ ] 2.1 Try, each alone on a branch: coin spawn spread and height stagger at capacity, lower coin-on-coin friction, a throw that keeps coins on edge longer while they move; plain-Kotlin changes get JVM tests for their branches — verified by 1.1 and 1.2 re-run, compared seed by seed
- [ ] 2.2 Record the owner's choice from the measured table — verified by the owner's recorded verdict
- [ ] 2.3 Land it and lower `CornerCasesTest.COINS_STACKED_ALLOWED` to the new worst seed (never above 29), updating the constant's KDoc and the test comment that points at `docs/TODO.adoc` — verified by `CornerCasesTest` passing on the Pixel 10a and on the emulator

## 3. Physics re-validation

- [ ] 3.1 Re-record the golden cases on one device and run them on the other — verified by `./gradlew :simulation:jolt:connectedDebugAndroidTest` passing on both
- [ ] 3.2 Run `FairnessTest` at 20,000 a shape on the Pixel 10a — verified by every shape passing and no more than two coin throws given up
- [ ] 3.3 Run `tools/fairness.sh` and commit `fairness/record.txt` — verified by the script saying a release would accept it
- [ ] 3.4 Update `openspec/specs/roll-physics/design.adoc`, "Avoiding stacked and cocked dice", with the coin figures and the lever; add a decision to `docs/architecture.adoc` — verified by reading them against the logs
- [ ] 3.5 Coverage: compare function and branch coverage against `main` in the pull request — verified by CI's coverage check passing

## Workflow follow-up

- Update `docs/STATUS.adoc` with the new coin-stacking figure, or drop it once it is zero.
- Archive the change (`openspec archive coin-stacking`) in the pull request that finishes it.
