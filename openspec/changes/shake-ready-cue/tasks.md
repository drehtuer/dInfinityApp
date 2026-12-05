## 1. Decide the cue

- [ ] 1.1 Put the options in `design.md` ("Open Questions") to the owner and record the choice: which cue, in which of the three moments (after a settle, during a board drop, after typing a formula), and how long it stays — verified by the owner's verdict, written into `design.md` "Decisions"
- [ ] 1.2 Give the decision a number in `docs/architecture.adoc`'s key decisions log (or amend decision 84 if the shake prompt is extended) — verified by review of the log entry

## 2. Prototype first

- [ ] 2.1 Draw the chosen cue in the prototype (`design/`) for each chosen moment, beside the ready, settled and board-drop states of the roll screen — verified by the owner's verdict on the prototype
- [ ] 2.2 Update `design/README.adoc`'s map and the link from `openspec/specs/roll-screen/design.adoc` to the new screens — verified by `markdownlint`/link check in CI

## 3. Specification

- [ ] 3.1 Write the decided behaviour as a delta in this change (`specs/roll-screen/spec.md`, and `specs/impact-feedback/spec.md` if a haptic is chosen), remove `skip_specs` from `.openspec.yaml` — verified by `OPENSPEC_TELEMETRY=0 openspec validate shake-ready-cue --strict`
- [ ] 3.2 Update `openspec/specs/roll-screen/design.adoc` ("What is drawn over the table") and `openspec/specs/shake-input/design.adoc` ("What the screen says before the throw") with the reasoning — verified by review

## 4. Build

- [ ] 4.1 Implement the cue in `feature/roll` (`ShakePrompt.of` / `ShakePromptBanner` / the ready plate in `TrayPlates`, as chosen; `feedback` for a haptic), with unit tests for every new state mapping so function and branch coverage do not sink — verified by `./gradlew test coverageReport` (JVM and Robolectric), function and branch counters not below `main`
- [ ] 4.2 Robolectric tests: the cue appears in each chosen moment and goes with the shake; a screen reader hears it once (polite live region); no cue on an empty formula unless chosen; no new way to throw (no click action on the cue) — verified by `./gradlew :feature:roll:testDebugUnitTest`
- [ ] 4.3 Run the linters (ktlint/detekt, Android Lint) clean — verified by `./gradlew lint detekt ktlintCheck`
- [ ] 4.4 Emulator run of the roll screen's instrumented tests — verified by `dinfinity-emulator` then `./gradlew :feature:roll:connectedDebugAndroidTest`, all passing
- [ ] 4.5 Judge on the Pixel 10a: type `3d6`, let a roll settle, and add dice from the picker while a board drops — in each moment, is it obvious without being told that a shake will throw now, and does the cue get in the way of reading a die? — verified by the owner's verdict

## Workflow follow-up

- Update `docs/STATUS.adoc` (move the item to Done, refresh `Last updated`).
- Archive the change (`openspec archive shake-ready-cue`) in the pull request that finishes it.
