## 1. Is the first throw of a session different?

- [ ] 1.1 On the Pixel 10a (`dinfinity-phone`, debug build, developer tools on): force-stop the app, open it, throw `4d6!` three times and read the overlay's `dropped <roll> · visit <total>` line after each; repeat for three cold starts, then three warm throws — verified by the nine cold and three warm readings written into `design.md`
- [ ] 1.2 Note on each cold throw whether the owner sees overlap or a chain that looks as though it threw itself, and whether the "Preparing the dice" plate was up — verified by the owner's verdict beside each reading

## 2. Which lag is the start of a shake?

- [ ] 2.1 Turn the toss log on (`adb shell setprop log.tag.dinfinity.toss DEBUG`, then `adb logcat -s dinfinity.toss`), and throw about thirty shakes of `4d6` and `20d20`, filmed in slow motion with the screen in frame — verified by the log and the film kept with the finding
- [ ] 2.2 For each throw the owner marks as laggy, line up: the frame the dice appear, the frame of the toss, the log's let-go step, the overlay's dropped count — and say whether the lag is before the dice appear (the 100 ms threshold, the spawn impulse) or at the toss — verified by the owner agreeing with the finding
- [ ] 2.3 If the existing log or overlay cannot answer, add the missing line (debug tooling only, off by default, never a seed or a face), with a unit test for it so coverage does not sink — verified by `./gradlew test coverageReport` and `./gradlew lint detekt ktlintCheck`

## 3. Write the finding

- [ ] 3.1 Write the cause, the figures and the procedure into `openspec/specs/roll-physics/design.adoc` (and `openspec/specs/shake-input/design.adoc` if it is the start threshold or the toss), and correct the stale statement that nothing shows dropped steps — verified by review
- [ ] 3.2 Put the fix options in `design.md`'s Open Questions to the owner and open the fix as its own change (with goldens and `tools/fairness.sh` if it touches the physics) — verified by the owner's choice and the new change's name recorded here

## Workflow follow-up

- Update `docs/STATUS.adoc` ("Next" and "Blocked / waiting on": the lag's cause; drop "nothing shows it yet"; `Last updated`).
- Archive the change (`openspec archive shake-start-lag`) in the pull request that records the finding.
