## 1. Reproduce and trace

- [ ] 1.1 Replay the four give-ups on the Pixel 10a (`20d20` seed 1 roll 9996, seed 2 roll 5193; `60d20` seed 2 roll 4518, seed 4 roll 8361) as `StuckRollTest` cases expected to give up today — verified by each running out the 1,440-step backstop with one die turning about a two-contact axis in the log
- [ ] 1.2 Trace `JoltBridgeTest`'s sideways-shake seed 9 with every die's motion and contacts logged over its last second — verified by the log saying whether it is a pinched spin or a heap still moving, recorded in this change's design.md

## 2. Measure both options

- [ ] 2.1 On a branch, a per-contact spin resistance in the native contact listener — verified by the four replays settling, `tools/harness.sh -n 10000 -c 20` and `-n 10000 -c 60` at seeds 1–5 giving the give-up count, re-throws, settle and turns after landing
- [ ] 2.2 On a branch, more angular damping — verified by the same runs
- [ ] 2.3 Put both result tables beside the decision-81 table in `openspec/specs/roll-physics/design.adoc`, "Why a die could rock for ever" — verified by reading them against the harness logs

## 3. Decide and adopt

- [ ] 3.1 The owner throws `20d20` a dozen times on each branch and says whether the tumble still looks like the approved one (watch the first second after landing: do dice still roll over onto a face, or stop dead) — verified by the owner's recorded verdict
- [ ] 3.2 Record the owner's choice and add a decision to `docs/architecture.adoc`, closing the question decision 81 left open — verified by reading the log
- [ ] 3.3 Land the choice; turn the four replays in `StuckRollTest` into cases that must settle; lower `SHAKE_UNRESOLVED_ALLOWED` to zero if 1.2 showed the same mechanism and it now settles — verified by `./gradlew :simulation:jolt:connectedDebugAndroidTest` on the Pixel 10a
- [ ] 3.4 Re-record the golden cases on one device and run them on the other — verified by the golden suite passing on the emulator and the Pixel 10a
- [ ] 3.5 Run `FairnessTest` at 20,000 a shape on the Pixel 10a — verified by every shape passing (the d18 by its worst-face bound), no throw given up
- [ ] 3.6 Run `tools/fairness.sh` and commit `fairness/record.txt` — verified by the script saying a release would accept it
- [ ] 3.7 Rewrite the end of "Why a die could rock for ever" (no longer an open question) and the "What it costs is time" paragraph of "Avoiding stacked and cocked dice" with the sideways-shake outcome — verified by reading them; device results reported in the pull request, the native change being outside the coverage figure

## Workflow follow-up

- Update `docs/STATUS.adoc`: rewrite or drop "One throw in sixteen under a hard sideways shake can run out the twelve-second cap", and the last device-run note on rounded corners.
- Archive the change (`openspec archive pinched-die-spin`) in the pull request that finishes it.
