## 1. What the app says about Settings

- [ ] 1.1 Rewrite `screen_settings_description` in `app/src/main/res/values/strings.xml` to name what the screen holds (no shake; accent, table view, haptics and sound, rounding, power saving) and check it fits the menu row on one line — verified by a Robolectric test of the menu row's description and by Android Lint clean
- [ ] 1.2 Remove the stale "No haptics in the list" comment in `app/src/main/kotlin/de/drehtuer/dinfinity/navigation/Destination.kt` and correct `core/model/.../TableView.kt`'s KDoc list (no shake) — verified by `./gradlew ktlintCheck detekt` clean and review

## 2. The two rows

- [ ] 2.1 Put design.md Open Questions 1 and 2 to the owner and record the answers (a number in `docs/architecture.adoc`'s key decisions log if a row is grown) — verified by owner's verdict
- [ ] 2.2 If a row is grown: add the `app-settings` delta (`Settings screen contents`, and `statistics`' `Resets` for the reset row), drop `skip_specs`, build the row in `feature/settings` — verified by Robolectric tests of the row and its confirm, `OPENSPEC_TELEMETRY=0 openspec validate settings-design-alignment --strict`, coverage not lower than `main`
- [ ] 2.3 If a row is dropped: remove it in the Claude Design project and re-import `design/` whole, keeping the hand edits `docs/design-handover.adoc` lists — verified by review of the re-import diff
- [ ] 2.4 Update `docs/architecture.adoc` ("Settings, and the screens with no presenter") and `README.adoc` if the feature list changes — verified by review

## 3. The accent's hex

- [ ] 3.1 When the accent block is reconsidered, put design.md Open Question 3 to the owner — verified by owner's verdict
- [ ] 3.2 If inline: set the hex in tabular numerals beside the swatches in `feature/settings`, keeping `app-settings`' `Accent shows the chosen colour` (chosen, not clamped, colour; `#RRGGBB` upper case) — verified by a Robolectric test of the readout at phone width and the owner's look on the phone

## Workflow follow-up

- Update `docs/STATUS.adoc` with the decisions taken.
- Archive the change in the pull request that finishes it.
