## 1. Decide the open parts

- [ ] 1.1 Owner answers Pearl's density, how a person changes the weight (Material-step control, details stepper, or both) and whether an off-material weight shows Custom — verified by the answers recorded in `design.md` and a new numbered decision in `docs/architecture.adoc`
- [ ] 1.2 If a Weight control is chosen, draw it on the Material step of `design/dInfinityPhone.dc.html` and update `design/README.adoc` — verified by the owner opening the prototype

## 2. Weight in the finish, draft and package

- [ ] 2.1 Give `MaterialPreset` its density (Plastic 1.2, Pearl as decided, Resin 1.2, Glass 2.5, Stone 2.7, Metal 7.8) and `DieFinish` an optional density kept by `madeOf` and the weight change — verified by JVM tests in `designer` for every preset and for a die with and without its own density (function and branch coverage)
- [ ] 2.2 Base-die choice keeps the set's density (`steel` d20 as fixture) — verified by a JVM presenter test
- [ ] 2.3 `DraftFile` reads and writes density; absent means none of its own; out-of-range clamps to 0.5–8 — verified by JVM tests with a pre-change draft fixture and an edited out-of-range draft
- [ ] 2.4 `DiceSetToml` writes `density` per die over `[defaults]`; the Physical block counts each die at its own density — verified by JVM tests that validate the written package with `DiceSetValidator` and check the weight range of a mixed metal/plastic "My dice"
- [ ] 2.5 Build the chosen way of changing the weight (Material-step control and/or stepper), with its TalkBack text — verified by Robolectric tests of the screen
- [ ] 2.6 Update `openspec/specs/face-designer/design.adoc` ("Material, colour and edges": a density column) and `openspec/specs/dice-set-format/design.adoc` ("Weight, translucency and size, as a person sets them") — verified by review in the PR
- [ ] 2.7 Linters and the JVM and Robolectric suites; `designer` and `feature/sets` coverage must not fall — verified by `./gradlew check` and CI's coverage comparison

## 3. Fairness and the harness for a heavy die

- [ ] 3.1 Give `FairnessTest` and `tools/fairness.sh` a density argument (default unchanged, so the release record is made as before), documented in `docs/build-setup.adoc` ("Fairness before a release") — verified by a run at the default that writes the same record format
- [ ] 3.2 Run `tools/fairness.sh` with density 7.8 on the Pixel 10a, 100,000 throws a shape; every shape passes as at the default (chi-squared at p = 0.001 and no face more than one point off its share; the d18 to the worst-face bound, decision 110) — verified by the run's output, kept in the PR description and beside `fairness/record.txt`
- [ ] 3.3 Give `tools/harness.sh` a `--density` argument like `--friction`, run `tools/harness.sh -c 20 -s d20 --density 7.8`, and a mixed metal/plastic throw, on the Pixel 10a; no die read while standing on another, no settled die twitching, settle and re-throw figures recorded against the plastic ones — verified by the run's output
- [ ] 3.4 Device suites `./gradlew :designer:connectedDebugAndroidTest :simulation:jolt:connectedDebugAndroidTest` on the emulator, then the phone; all pass — verified by the run's output

## 4. Is the weight felt

- [ ] 4.1 Owner's verdict on the phone: *Roll it* a Metal d20 and a Plastic d20 of the same colour on green felt and on oak, haptics and sound on. Does the metal one bounce lower and settle sooner, and do the knock and its sound say heavy? — verified by the owner's answer, recorded in `design.md`
- [ ] 4.2 Owner decides "Should a heavy die sound heavier?" from 4.1 (options in `design.md`); if yes, open an `impact-feedback` change for mass in the sound and haptic tick — verified by the decision recorded in `docs/architecture.adoc` or by the new change's name

## Workflow follow-up

- Update `docs/STATUS.adoc` (weight per die done; the metal fairness run in "Last device runs").
- Archive the change in the PR that finishes it.
