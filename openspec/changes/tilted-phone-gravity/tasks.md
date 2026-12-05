## 1. Decide

- [ ] 1.1 Put `design.md`'s Open Questions to the owner (straight down / `TYPE_GRAVITY` / clamped tilt, and when a tilt would apply) and record the choice in `design.md` "Decisions" — verified by the owner's verdict
- [ ] 1.2 Give the choice a number in `docs/architecture.adoc`'s key decisions log — verified by review

## 2. If gravity stays straight down

- [ ] 2.1 Close the question in `openspec/specs/shake-input/design.adoc` (replace "deferred rather than answered", and its stale pointer to TODO Step 5.6) and in `openspec/specs/roll-physics/design.adoc` ("The table is horizontal"), naming the decision — verified by review
- [ ] 2.2 Confirm the existing tests still hold the rule: gravity straight down after a hard rotation (`shake-input` "The tray stays level" scenario) — verified by `./gradlew test` passing on the relevant `input/shake` and `simulation/jolt` tests

## 3. If a tilt is chosen

- [ ] 3.1 Write MODIFIED deltas in this change for `shake-input` "The tray stays level" and `roll-physics` "The tray stays horizontal" (when the tilt applies, its source, its clamp), remove `skip_specs` — verified by `OPENSPEC_TELEMETRY=0 openspec validate tilted-phone-gravity --strict`
- [ ] 3.2 Implement it in `input/shake` and `ShakeDriver`, never acting on a die at rest; unit tests for the clamp, the freeze and every branch so function and branch coverage do not sink — verified by `./gradlew test coverageReport` and `./gradlew lint detekt ktlintCheck`
- [ ] 3.3 Re-record the golden cases and run them on the other device (`docs/build-setup.adoc`, "Re-recording the golden cases") — verified by `GoldenDeterminismTest` on the emulator and the Pixel 10a
- [ ] 3.4 Run `ExtremeInputTest` and `tools/harness.sh` on the phone: no heap in a corner, re-throws no worse than the latest harness table — verified by the output
- [ ] 3.5 Re-run `tools/fairness.sh` on the Pixel 10a (100,000 throws a shape) and commit `fairness/record.txt` — verified by a passing record
- [ ] 3.6 Judge on the phone: hold the phone tilted and shake, then hold it tilted while the dice settle — do the dice go where a tilted table would send them while thrown, and does no die move once it has stopped? — verified by the owner's verdict

## Workflow follow-up

- Update `docs/STATUS.adoc` (the decision; `Last updated`).
- Archive the change (`openspec archive tilted-phone-gravity`) in the pull request that finishes it.
