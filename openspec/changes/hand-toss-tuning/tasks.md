## 1. Score the turns after the hand lets go

- [ ] 1.1 Count turns per die from the let-go step in `simulation/harness` (keep "turns after first touch" beside it) and print both — verified by JVM tests in `simulation/harness` (a synthetic throw with a known let-go step; a throw with no toss falls back to first touch), keeping function and branch coverage up
- [ ] 1.2 Document the new score in `docs/build-setup.adoc` ("The physics harness") — verified by review

## 2. Tune against the recordings

- [ ] 2.1 Collect the owner's slow-motion recordings of real throws — every shape, filmed from straight above, with a scale in frame — and read off release height, speed, spread and turns — verified by the figures written into `openspec/specs/shake-input/design.adoc`
- [ ] 2.2 Tune `Release.GAIN`, `Release.LEAST_MM_PER_SECOND`, `Release.MOST_MM_PER_SECOND`, `ShakeDriver.LET_GO_STEPS`, `ShakeDriver.PAUSE_MARGIN`, `ShakeDriver.MOST_LET_GO_STEPS` and `Toss`'s lift (`LEAST_LIFT_MM`, `MOST_LIFT_MM`) and spreads (`AIM_SPREAD_RADIANS`, `SPEED_SPREAD`) to the recordings; update `ShakeDriverTest`, `RollLoopTest` and the `Release`/`Toss` tests — verified by `./gradlew test coverageReport` and `tools/harness.sh --release 1200` on the Pixel 10a, figures in the design's table
- [ ] 2.3 Toss a crowded throw gentler (twenty d20 tossed one way: 3.9 % re-thrown against 1.2 % for a grid throw) — verified by `tools/harness.sh --release 1200 -c 20 -s d20` on the phone re-throwing no more than the grid throw, and a JVM test of the taper
- [ ] 2.4 Once the values are chosen, add MODIFIED deltas to this change for the `shake-input` requirements whose numbers moved ("The hand lets go once", "Toss direction and speed come from the last stroke", "Each die tossed from where it lies", "Dice leave the hand one after another", "Never tossed into a wall") and remove `skip_specs` — verified by `OPENSPEC_TELEMETRY=0 openspec validate hand-toss-tuning --strict`

## 3. The hop along the phone's length

- [ ] 3.1 Record a run on the Pixel 10a with the full shake record logged per roll (toss log on: `adb shell setprop log.tag.dinfinity.toss DEBUG`; extend `TossLog` if it lacks the record, with a unit test), shaking along y, filmed; line the hop up with the frames — verified by the finding written into `design.md`
- [ ] 3.2 Fix the cause, with a regression test driving the logged record through `ShakeDriver`/`Toss` on the JVM — verified by the test and by the owner seeing no hop on y on the phone

## 4. Judge on the phone

- [ ] 4.1 *Shake slowly*, two strokes a second or less — do the dice keep moving until the hand stops, and is the toss after a slow shake late enough to be the hand's and soon enough not to read as a pause? — verified by the owner's verdict
- [ ] 4.2 *Does the toss go the way the hand went*, does it come at the moment the hand stops, and does the tumble look like the recordings? — verified by the owner's verdict

## 5. One account of the shake

- [ ] 5.1 Fold "The hand lets go" into "Shake input" in `openspec/specs/shake-input/design.adoc`, and rewrite the stale bullet "A second shake at dice still in the air keeps them moving" (and its paragraphs on the pace coming off and not replacing the roll): every live throw is tossed once, and after the let-go a shake drives nothing; keep the still-true part about samples of a mid-roll shake numbering on from the running roll's clock — verified by review against `ShakeDriver` and the `shake-input` spec
- [ ] 5.2 Fix `ShakeDriver`'s class KDoc ("drives them no more until it shakes hard again") and the step comment ("drives nothing until it shakes hard again") to match `letGo` ("once per throw, and for good") — verified by `./gradlew detekt ktlintCheck lint` clean
- [ ] 5.3 Update decisions 65 and 87 in `docs/architecture.adoc` (and 105 with the tuned values), and `openspec/specs/roll-physics/design.adoc` ("The simulation clock": a roll is driven only until the hand lets go) — verified by review

## 6. Goldens toss — a physics change

- [ ] 6.1 Make the golden cases toss (`ThrowSpec.toss` on the shaken cases, `GoldenThrow`), keeping at least one untossed case — verified by `GoldenCasesTest` on the JVM
- [ ] 6.2 Re-record the goldens on one device and run the suite on the other (`docs/build-setup.adoc`, "Re-recording the golden cases") — verified by `GoldenDeterminismTest` passing on the emulator and the Pixel 10a (`./gradlew :simulation:jolt:connectedDebugAndroidTest`)
- [ ] 6.3 Re-run `FairnessTest` via `tools/fairness.sh` on the Pixel 10a (100,000 throws a shape) and commit `fairness/record.txt` — verified by a passing record for this physics

## Workflow follow-up

- Update `docs/STATUS.adoc` ("Where we are": the hand tosses the dice — tuned, y hop fixed; fairness record refreshed; `Last updated`).
- Archive the change (`openspec archive hand-toss-tuning`) in the pull request that finishes it.
