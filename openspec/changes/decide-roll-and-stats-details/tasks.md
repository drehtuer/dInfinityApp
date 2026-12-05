## 1. Close what is already answered

- [ ] 1.1 Record that Nearest exists (Settings' Division offers Down, Nearest and Up; the result sheet re-rounds per throw) and close the question — verified by review of `docs/STATUS.adoc`
- [ ] 1.2 Add `MAX_LITERAL` (1,000,000,000), `MAX_SIDES` (1,000,000), the 60-character label and the half-of-64-bit result bound (`MAX_RESULT_MAGNITUDE`) to the limits table in `openspec/specs/dice-notation/design.adoc` — verified by review against `core/notation`'s `NotationLimits`

## 2. Rolls and the graph

- [ ] 2.1 Owner decides Open Question 1 (picker memory per group); document it in `openspec/specs/dice-notation/design.adoc`, and if built, store the set per group with a migration — verified by owner's verdict; if built, Robolectric tests of the picker after a group switch and a Room migration test
- [ ] 2.2 Owner decides Open Question 2 (refusal → graph); write the answer and its reason into `docs/architecture.adoc` and `openspec/specs/roll-screen/design.adoc`, and add the `roll-screen` delta if a control is added — verified by owner's verdict; if built, a `RollMachine` JVM test and a Robolectric test of the `TooMany` plate
- [ ] 2.3 Owner decides Open Question 7 (graph label, truncated mass); add `outcome-graph` deltas if shown — verified by owner's verdict; if built, `GraphMachine` JVM tests and a Robolectric test of the screen
- [ ] 2.4 Owner decides Open Question 8 (`d%` in the breakdown); fix the code or `dice-notation/design.adoc` ("d100 and d%") — verified by owner's verdict and a breakdown JVM test either way
- [ ] 2.5 Owner decides Open Question 9 (label-only message, `MissingSides`); change the parser or the KDoc — verified by `core/notation` JVM tests for `[Fire]` and `3d + 2`, branch coverage not lower than `main`

## 3. Statistics and saved rolls

- [ ] 3.1 Owner decides Open Question 4 (active group → default session); build it or strike the sentence in `openspec/specs/saved-rolls/design.adoc` — verified by owner's verdict; if built, a `StatsPresenter` JVM test
- [ ] 3.2 Owner decides Open Question 5 (roll-up of non-standard dice); change pooling or `openspec/specs/statistics/design.adoc` ("Per standard die type") — verified by owner's verdict; if changed, `FaceHistogram.ofPool` / roll-up JVM tests with a `dF` and a `skull-d6`
- [ ] 3.3 Owner decides Open Question 6 (last result, per-group roll-up); add `statistics` deltas and build, or drop the bullets from `statistics/design.adoc` ("Per saved roll and per group") — verified by owner's verdict; if built, `SavedStatsPresenter` JVM tests and a repository test on `group_id`
- [ ] 3.4 Owner decides Open Question 10 (history cap); drop "by default" from `statistics/design.adoc` or add a Settings row with its requirement — verified by owner's verdict; if a setting, a `StatisticsRepository` test at a lowered cap
- [ ] 3.5 Owner decides Open Question 11 (colour in exports); keep `What an export carries` or change the collection format and its validator — verified by owner's verdict; if changed, `core/collection` reader and export round-trip JVM tests
- [ ] 3.6 Owner decides Open Question 12 (`input_blob`); drop the column in the next migration or document it as reserved in `statistics/design.adoc` — verified by owner's verdict; if dropped, a Room migration test

## 4. Developer tools

- [ ] 4.1 Owner decides Open Question 3 (anomaly log across restarts) against decisions 13 and 56; record the answer as a numbered decision in `docs/architecture.adoc`, and if it changes, add the `debug-tooling` delta for `Anomaly log is in memory and bounded` — verified by owner's verdict; if built, a JVM test of the store and a Room migration test

## 5. Checks

- [ ] 5.1 For any code change: `./gradlew ktlintCheck detekt lint test coverageReport verifyCoverage` clean, with function and branch coverage not lower than `main` — verified by the command's output

## Workflow follow-up

- Update `docs/STATUS.adoc` (Decisions pending: remove the refusal → graph and anomaly-log lines once answered).
- Archive the change in the pull request that finishes it.
