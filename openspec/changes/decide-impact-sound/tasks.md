## 1. Decide

- [ ] 1.1 Put `design.md`'s Open Questions to the owner, with the verdict from `review-feel-on-phone` task 4.2 (do the tables sound like their surfaces) if it is in — verified by the owner's choice recorded in `design.md` "Decisions"
- [ ] 1.2 Give the decision a number in `docs/architecture.adoc`'s key decisions log and close "There is no longer a sound switch in the design" and the "Does the sound go?" pointer in "Settings, and the screens with no presenter" — verified by review

## 2. If the row goes back into the design

- [ ] 2.1 Add "Hear the dice land" beside "Feel the dice land" in the prototype's Settings (`design/dInfinityPhone.dc.html`) and update `design/README.adoc` and `docs/design-handover.adoc` — verified by the owner's verdict on the prototype

## 3. If the sound stays without a switch, or goes

- [ ] 3.1 Write MODIFIED/REMOVED deltas in this change for `app-settings` ("Settings screen contents", "Sound switch", "Feedback switches share one section", "Roll-screen settings apply at the next visit"), `impact-feedback` ("Haptics and sound settings", "Nothing recorded when both outputs are off", and the sound requirements if it goes), `power-saving` ("Impacts played back after the throw") and, if it goes, `tables` ("Sound and light are named presets"); remove `skip_specs` — verified by `OPENSPEC_TELEMETRY=0 openspec validate decide-impact-sound --strict`
- [ ] 3.2 Implement in `feature/settings`, `SettingsRepository` and `feedback` (and the table validator if the key changes), deleting the tests of removed code and adding tests for the new paths so function and branch coverage do not sink; say any legitimate coverage drop with numbers in the PR — verified by `./gradlew test coverageReport` and `./gradlew lint detekt ktlintCheck`
- [ ] 3.3 Update `openspec/specs/impact-feedback/design.adoc` ("Sound"), `docs/architecture.adoc` ("Settings…", the `feedback/` row of the module list) and `README.adoc`'s feature list if sound goes — verified by review
- [ ] 3.4 If the `sound` key is refused, bump the major version and note it as breaking — verified by review of the release notes
- [ ] 3.5 On the Pixel 10a: open Settings and throw `5d6` — the Settings screen shows what was decided, and a roll sounds (or is silent) accordingly — verified by `SettingsScreenTest` under Robolectric (`./gradlew :feature:settings:testDebugUnitTest`) and the owner's check on the phone

## Workflow follow-up

- Update `docs/STATUS.adoc` (drop "Does the impact sound go?" from "Decisions pending"; `Last updated`).
- Archive the change (`openspec archive decide-impact-sound`) in the pull request that finishes it.
