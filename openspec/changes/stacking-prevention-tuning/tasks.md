## 1. The owner's review

- [ ] 1.1 Record 50 throws of `20d20` on the Pixel 10a with `tools/harness.sh --capture` (as many 20-second captures as it takes) and pull them — verified by the capture files in `build/harness/`
- [ ] 1.2 The owner steps through the 50 frame by frame and notes every stack, lean, overlap and anything that looks placed rather than thrown, with the throw and time — verified by the owner's recorded notes
- [ ] 1.3 The owner throws until a throw stops with a cocked die, a few times, and answers: does it read as the app asking rather than the roll hanging; is it clear which die the shake is for without a marking? Look at the plate, the "Shake to re-throw N dice" prompt and the heap as it lies — verified by the owner's recorded verdict
- [ ] 1.4 Record the owner's answer on marking waiting dice; if yes, open a follow-up change (prototype in `design/` first, then `roll-screen` and `tray-rendering` deltas) and update `docs/design-handover.adoc` — verified by the verdict and the change or handover entry existing

## 2. Tune

- [ ] 2.1 Baseline on the Pixel 10a: `tools/harness.sh -n 1000 -c 20`, `-n 1000 -c 60`, `-n 200 -c 20 -s d6`, `-n 200 -c 20 -s d4`, each with its re-throw breakdown — verified by the four scorecards, recorded here
- [ ] 2.2 Friction: the same runs with `--friction` at 0.3 and 0.4 — verified by the scorecards against 2.1 (re-throws, overlap, turns after landing at least 1.00)
- [ ] 2.3 Spawn spread and throw energy, each on a branch, with JVM tests for any new spawn-layout branch — verified by `./gradlew :simulation:jolt:test` and the runs of 2.1 compared
- [ ] 2.4 Scale (the capacity rule's free floor), only if 2.2–2.3 do not help, with the owner judging legibility of numbers at arm's length — verified by the runs of 2.1 and the owner's recorded verdict
- [ ] 2.5 Record the owner's choice from the measured table — verified by the owner's recorded verdict

## 3. Adopt and re-validate

- [ ] 3.1 Land the chosen values; re-record the golden cases on one device and run them on the other — verified by `./gradlew :simulation:jolt:connectedDebugAndroidTest` passing on the emulator and the Pixel 10a
- [ ] 3.2 Run `FairnessTest` at 20,000 a shape — verified by every shape passing (the d18 by its worst-face bound), no throw given up
- [ ] 3.3 Run `tools/fairness.sh` and commit `fairness/record.txt` — verified by the script saying a release would accept it
- [ ] 3.4 Update "Avoiding stacked and cocked dice" in `openspec/specs/roll-physics/design.adoc` with the measurements and chosen values, and add a decision to `docs/architecture.adoc` — verified by reading them against the logs
- [ ] 3.5 Coverage: compare function and branch coverage against `main` in the pull request — verified by CI's coverage check passing

## Workflow follow-up

- Update `docs/STATUS.adoc` with the new re-throw and overlap figures.
- Archive the change (`openspec archive stacking-prevention-tuning`) in the pull request that finishes it.
