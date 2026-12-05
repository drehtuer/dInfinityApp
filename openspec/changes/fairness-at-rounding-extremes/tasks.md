## 1. Fairness at both ends of the range, at full strength

- [ ] 1.1 Run `./gradlew :simulation:jolt:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=de.drehtuer.dinfinity.simulation.jolt.FairnessTest -Pandroid.testInstrumentationRunnerArguments.rolls=100000 -Pandroid.testInstrumentationRunnerArguments.edgeRounding=0.06` on the Pixel 10a (`dinfinity-phone`) — verified by the run's output: every shape but the d18 passes χ², the d18's worst face under 1 %, no more than two coin throws given up
- [ ] 1.2 The same with `edgeRounding=0.015` — verified by the same three conditions in the run's output
- [ ] 1.3 Add both 100,000-throw tables to `openspec/specs/dice-fairness/design.adoc`, "How round a die may be", with date, commit and device, beside the 20,000-throw table — verified by reading the section against the two run logs

## 2. Coins through the harness

- [ ] 2.1 Run `tools/harness.sh -n 200 -c 20 -s d2` at the default, `--rounding 0.015` and `--rounding 0.06` on the Pixel 10a — verified by each run's scorecard and re-throw breakdown, none given up
- [ ] 2.2 Add a coin column to the settling table in "How round a die may be" (re-thrown, median settle, turns after landing at each rounding) and drop "it throws no coins" from the text — verified by reading the section against the three scorecards

## 3. If an end fails

- [ ] 3.1 If 1.1, 1.2 or 2.1 fails, record the failing figures in the design, ask the owner for the new end of the range, and open a follow-up change for `DieMaterial.EdgeRoundingRange`, the Edges slider and the set-format clamp (with decision 100 amended in `docs/architecture.adoc`) — verified by the owner's recorded answer and the follow-up change existing

## 4. Correct the fairness design

- [ ] 4.1 In "Are the dice fair", replace "That the seeds themselves need stirring is a bug of its own, and has its own task" with what is true: `Seeds.stir` (SplitMix64) stirs every stream since 2026-09-15, as the roll-physics requirement "Seeds are stirred" says — verified by reading `simulation/api/.../Seeds.kt` against the text
- [ ] 4.2 In "The d18 is not fair, and the shape is not why", say which run the χ² 135.86 and 197.34 come from (throw count, date) and that the release record of 2026-11-06 puts it at 267.30 over 100,000 — verified by reading `fairness/record.txt` against the text
- [ ] 4.3 Record the owner's answer to the open question on d18 work and reword "Where the d18's bias actually sits" accordingly (no longer "the one to start from next" if nothing is left) — verified by the owner's recorded verdict
- [ ] 4.4 Run `prek run --all-files` (markdown and AsciiDoc hygiene) and the documentation build (`tools/build-docs.sh`) — verified by both passing

## Workflow follow-up

- Update `docs/STATUS.adoc`: the fairness half of 5.2 is then fully done; drop any line this change made stale.
- Archive the change (`openspec archive fairness-at-rounding-extremes`) in the pull request that finishes it.
