## 1. The owner's verdict

- [ ] 1.1 Record `tools/harness.sh --capture 20` of a few `20d20` throws on the Pixel 10a and pull the video — verified by the capture file in `build/harness/`
- [ ] 1.2 The owner watches a few live `20d20` throws and steps through the capture: is a die sinking into another visible while the dice tumble? — verified by the owner's recorded verdict, naming the throws looked at
- [ ] 1.3 The owner drops board dice onto standing ones (pick dice into the board until one lands on another) and judges whether the overlap shows at rest — verified by the owner's recorded verdict

## 2. The spinning-corner hypothesis

- [ ] 2.1 Log, for the deepest-overlap contact of a 1,000-roll `20d20` run, the two dice's linear and angular speeds at first contact — verified by the log showing whether spin (corner speed = ω × corner radius) or centre travel dominates
- [ ] 2.2 Find out what Jolt 5.3.0 offers for rotational sweeps (motion quality, speculative contact distance) and measure the most promising setting with `tools/harness.sh -n 1000 -c 20` and `-c 60` — verified by the scorecards against this change's design.md table (overlap, settle, re-throws, turns after landing)
- [ ] 2.3 Record the findings in `openspec/specs/shake-input/design.adoc`, "What a shake's spread currently rests on" — verified by reading it against the logs

## 3. If the overlap is visible: adopt a fix

- [ ] 3.1 Record the owner's choice between eight collision sub-steps and the setting from 2.2 — verified by the owner's recorded verdict
- [ ] 3.2 Change the constant in `World::Step` (or the setting) — verified by `tools/harness.sh -n 1000 -c 20` and `-n 1000 -c 60` on the Pixel 10a matching the measured figures within noise
- [ ] 3.3 Re-record the golden cases on one device and run them on the other (`docs/build-setup.adoc`, "Re-recording the golden cases") — verified by `./gradlew :simulation:jolt:connectedDebugAndroidTest` passing on the emulator and the Pixel 10a
- [ ] 3.4 Run `FairnessTest` at 20,000 a shape on the Pixel 10a — verified by every shape passing (the d18 by its worst-face bound), no throw given up
- [ ] 3.5 Run `tools/fairness.sh` and commit `fairness/record.txt` — verified by the script saying a release would accept it
- [ ] 3.6 Add a decision to `docs/architecture.adoc` superseding 77, and update the sub-step table in `openspec/specs/shake-input/design.adoc` — verified by reading them against the logs; device results reported in the pull request, the native change being outside the coverage figure

## 4. The bar, and the pointers

- [ ] 4.1 Record the owner's answer on what the 0.2 mm bar means; if it changes, update `HarnessTargets` (its KDoc says why) and `HarnessTargetsTest` — verified by the owner's recorded verdict and `./gradlew :simulation:harness:test`, with the changed branch covered
- [ ] 4.2 Replace the pointers to the old plan's 5.4 and 5.5 in `openspec/specs/shake-input/design.adoc` ("Both are measured, with numbers, in `docs/TODO.adoc`", "(`docs/TODO.adoc`, 5.4)") and in decision 77 with pointers to this change or, once archived, to the shake-input design — verified by `grep -n "TODO.adoc" openspec/specs/shake-input/design.adoc` showing none for 5.4/5.5
- [ ] 4.3 Run `prek run --all-files` and `tools/build-docs.sh` — verified by both passing

## Workflow follow-up

- Update `docs/STATUS.adoc`: rewrite the known risk "Die-into-die overlap is the solver's" (its "Next is four or eight collision sub-steps" is already done) and the board-overlap risk with the owner's verdict and what was adopted.
- Archive the change (`openspec archive die-overlap`) in the pull request that finishes it.
