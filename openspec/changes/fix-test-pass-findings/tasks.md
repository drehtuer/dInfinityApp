## 1. Typing over an earned throw

- [ ] 1.1 Write a failing JVM test in `feature/roll`'s `RollMachineTest`: land `1d6!` on a six, type `2d20`, shake — two d20s are thrown, not the d6, and the machine reaches a result rather than staying in `Rolling` — verified by the test failing on `main`
- [ ] 1.2 Clear `earned` in `RollMachine.type` with the rest of the abandoned roll — verified by 1.1 passing and the whole `feature/roll` JVM suite green
- [ ] 1.3 Check it on the emulator, then with a real shake on the Pixel 10a: `1d6!` until a six, type `2d20`, shake — verified by `./gradlew :feature:roll:connectedDebugAndroidTest` passing on `dinfinity-emulator` and the owner seeing two d20s thrown on the phone
- [ ] 1.4 Update `openspec/specs/roll-screen/design.adoc` where it describes editing during a roll — verified by review

## 2. Rounding in the graph and the editor

- [ ] 2.1 Write failing tests: a Robolectric or JVM test that the graph opened with Settings at Up draws `1d6 / 2` as 1, 2, 3 at 33.3 % each, and an `EditorPresenter` test that `1d6 / 2` at Up reads `mean 2.0 · 1 to 3` — verified by the tests failing on `main`
- [ ] 2.2 Pass the Settings rounding into `RollWiring.graph()` (`GraphMachine(catalog, rounding)`) and the saved-roll editor, read when each screen opens, and drop `GraphMachine`'s default `rounding` argument — verified by 2.1 passing and an `app` wiring test
- [ ] 2.3 Make sure `openspec/specs/outcome-graph/design.adoc` ("Division uses the rounding from Settings, always") and `docs/architecture.adoc`'s Settings table agree on when the rounding is read (findings: the table says "on the next throw", the code reads it at the next roll-screen visit) — verified by review

## 3. Messages that promise a fallback

- [ ] 3.1 Reword `saved_broken` and the `import_warnings` plurals in `feature/saved/src/main/res/values/strings.xml`, and `CollectionReader`'s `UnknownDiceSet` warning, to say the roll is kept as written and cannot be rolled until the set is installed — verified by `CollectionReader` JVM tests and an `ImportScreen` Robolectric test asserting no "fall back" text, Android Lint clean

## 4. The outcome graph's state

- [ ] 4.1 Write a failing JVM test: graph `1d6!`, switch to at-least and back (and tap a bar) — the state's `truncatedMass` equals the computed one — verified by the test failing on `main`
- [ ] 4.2 Hold `graphed` and `formula` as one nullable computed result so `redraw` keeps `truncatedMass` and the impossible `formula ?: return` branch is gone — verified by 4.1 passing and `feature/graph` branch coverage not lower than before

## 5. Statistics, designer, data

- [ ] 5.1 `SavedStatsPresenter`: deleting the roll whose chart is open closes the chart — verified by a JVM test reproducing the run probe
- [ ] 5.2 `StatsPresenter.filterBy` and `rollUp` clear `watching` with `selected`, so the next throw does not reopen the die — verified by a JVM test: open a die, change the filter, record a throw, no die is open
- [ ] 5.3 `DesignerPresenter`: a New set sheet shut while the create is running stays shut when it succeeds — verified by a JVM test with a create that completes after the dismissal
- [ ] 5.4 `PackageFolder.swap` with no previous package returns false instead of throwing `NoSuchFileException`, and leaves no `.mine.writing` behind — verified by a JVM test on a temporary folder reproducing the run probe
- [ ] 5.5 `Breakdown`: a JSON `null` `notation` reads as absent, not the text "null", and a non-list `adjustments` keeps the readable groups — verified by `data` JVM tests for both
- [ ] 5.6 `RollProgress.complete` honours `range.more` (an exploding six is not complete), or is deleted if nothing in production reads it — verified by a JVM test, or by its removal with the tests that covered it

## 6. Guards no input reaches

- [ ] 6.1 Put design.md Open Question 3 to the owner and record the answer per guard — verified by owner's verdict
- [ ] 6.2 Apply it: make `GroupRoller`'s groups non-empty by type, delete `PlanSpot.onThePlan` if it still has no production caller, and for `RollMachine:366,694,798` and `TablesPresenter:261,286` delete or comment each guard — verified by the JVM suites green and coverage not lower than `main`
- [ ] 6.3 Leave `RollLoop:363,467,516` unchanged unless other physics work touches the file; if it is edited, re-run `tools/fairness.sh` on the Pixel 10a (100,000 throws a shape) and commit `fairness/record.txt` — verified by a passing record, or by `git diff` showing no change under `simulation/jolt`

## 7. Coverage

- [ ] 7.1 Put design.md Open Questions 1 and 2 to the owner (raise the floor; floor vs comparison against `main`) and make `.claude/CLAUDE.md`, `docs/build-setup.adoc` ("Coverage") and `gradle.properties` say the same thing — verified by owner's verdict, review, and `./gradlew physicsFingerprint` unchanged after any `gradle.properties` edit
- [ ] 7.2 Where a fix above touches a screen (`DesignerScreen`, `RollScreen`, `DInfinityApp`, `SavedScreen`, `StatsScreen`), extract the decision from its draw lambda into a tested function, and test shared components on their own — verified by `./gradlew coverageReport verifyCoverage` with function and branch coverage not lower than `main`
- [ ] 7.3 Put the branch and function figures before and after in every PR description of this change, and refresh the figure in `docs/STATUS.adoc` — verified by review
- [ ] 7.4 Run ktlint, detekt and Android Lint — verified by `./gradlew ktlintCheck detekt lint` clean

## Workflow follow-up

- Update `docs/STATUS.adoc` (Known risks: the coverage line; Decisions pending: the floor) and remove the fixed items from `docs/TODO.adoc` if it still exists.
- Archive the change in the pull request that finishes it, syncing the three delta specs into `openspec/specs/`.
