## 1. System back and the menu (`docs/architecture.adoc`, "Navigation")

- [ ] 1.1 Record the owner's answer to the Open Question "Should system back from a screen opened from the menu go straight to Roll?" in this change's design.md; if B or C, open a follow-up change with a MODIFIED `app-settings` "Choosing a menu row" delta and stop this group at 1.3 — verified by the owner's verdict written down
- [ ] 1.2 Add a Robolectric test in `app` (beside `ClimbingTest`) that drives the real menu entries: Roll → menu → History → menu → Tables, then system back shows History and a second back shows Roll; and that choosing the current screen from the menu leaves one copy of it on the stack — verified by `./gradlew :app:testDebugUnitTest` green, and by app function and branch coverage not falling (it covers the menu's `open` lambda, untested today)
- [ ] 1.3 Rewrite the paragraph "*Back off the roll screen is two presses, not one.*": drop "From anywhere else, back goes to Roll and clears the stack, which is what the diagram has always said" and say back pops to the screen beneath, which after a menu choice is the screen the menu was opened from — verified by reading it beside `app-settings`' "Choosing a menu row" and by `./gradlew asciidocLint`
- [ ] 1.4 In the mermaid diagram, remove the `Graph`/`Screen`/`Developer`/`Menu --> Roll: system back` edges (keep `Roll --> [*]: system back twice leaves the app`), and add a note that back returns to the screen beneath — verified by the documentation site build (`docs.yml`, Kroki) drawing it without a warning

## 2. Menu count and the diagram's screen box

- [ ] 2.1 Replace "it lists the other eleven" with twelve screens — thirteen while Developer is listed — and not the menu itself, matching `Destination.inTheMenu` and `app-settings`' "Menu contents" — verified by reading it against `DestinationTest` ("every screen the menu lists says what it is for") and `DeveloperToggleTest`
- [ ] 2.2 Add Saved-roll statistics to the diagram's `Screen` box (`Saved · Stats · History · Sessions · Saved-roll stats · Sets · Tables · Designer · Settings · Notation`), and either draw the set details and collection import screens or say in the text that the diagram leaves out the screens reached from another screen's row — verified by the documentation site build and by reading the box against `Destination.inTheMenu`

## 3. When settings take effect (`docs/architecture.adoc`, "Settings, and the screens with no presenter")

- [ ] 3.1 Change the Down / Nearest / Up row from "which way division rounds on the next throw" to "from the next visit to the roll screen", leaving the outcome-graph half to the change that owns graph rounding — verified by reading it against `ScreenWiring.presenters()` (`rounding = settings.rounding`) and `app-settings`' "Division rounding"
- [ ] 3.2 Replace "The power-saving row is the one setting that does not take effect where it is pressed" with a sentence that it is one of the six named above, keeping the reason and the link to `openspec/specs/power-saving/design.adoc` — verified by `./gradlew asciidocLint verifyDocsLinks`
- [ ] 3.3 Add a Robolectric case to `ScreenWiringTest` pinning that the roll presenter is built with the rounding the settings were read at (as "the roll screen is built with the lean the settings were read at" does for the table view) — verified by `./gradlew :app:testDebugUnitTest` green, coverage not falling

## 4. Debug tooling (`openspec/specs/debug-tooling/design.adoc`, overlay)

- [ ] 4.1 In "The anomaly log", describe *Clear the log*: it empties the in-memory log and returns the screen to "No anomalies. This is what a working build looks like." — verified by reading it against `DeveloperScreenTest` ("an anomaly is a line with its seed on it, and can be shared or cleared", "clearing the log puts the screen back to the state a working build is in")
- [ ] 4.2 Take `corr` off the overlay: `roll_debug_ladder` becomes `waiting %1$d · hits %2$d` and `DebugOverlay` stops passing `diagnostics.corrections`; update `DebugOverlayTest` ("the overlay counts the corrections, …" becomes the waiting dice and contacts only). Skip if `correction-ladder-cleanup` has already removed the field — verified by `./gradlew :feature:roll:testDebugUnitTest lint ktlintCheck detekt` clean, coverage not falling
- [ ] 4.3 In "The overlay", replace "like power saving, the shake, the haptics and the sound" with the settings actually read at the visit (power saving, haptics, sound, rounding, table view; decision 66 removed the shake setting) — verified by reading it against `app-settings`' "Roll-screen settings apply at the next visit" and `./gradlew asciidocLint`

## 5. Power saving (`openspec/specs/power-saving/design.adoc`)

- [ ] 5.1 Replace the bullet "The UI shows the formula, a short progress indicator, then the result and breakdown as plain text/graphics" with what the screen does: `PowerSavingPanel` stands where the tray would be, and the result arrives on the same result sheet as a rendered roll, with the total, breakdown and expected range — verified by reading it against `RollScreenTest` ("power-saving mode puts no tray on the screen at all", "power-saving still throws the dice, and the total arrives") and `./gradlew asciidocLint`

## 6. `ShakeDriver` KDoc (`simulation/jolt/.../ShakeDriver.kt`)

- [ ] 6.1 Correct the class KDoc ("drives them no more until it shakes hard again"), `lettingGo`'s KDoc ("a hand that went quiet and shook hard again lets go a second time, after its second stretch") and the comment in `advance` ("drives nothing until it shakes hard again") to the code's rule: the hand lets go once per throw and for good; a later shake drives and tosses nothing — verified by `ShakeDriverTest` ("a hand lets go once per throw, and a shake after that drives nothing") still green and `./gradlew :simulation:jolt:testDebugUnitTest ktlintCheck detekt` clean. Comments only, so no behaviour changes, but `physicsFingerprint` covers `simulation/jolt`, comments included: the record goes stale
- [ ] 6.2 Re-run `tools/fairness.sh` on the Pixel 10a (100,000 throws a shape) and commit the `fairness/record.txt` it writes, in the release pull request, or batched with the next physics change — verified by `./gradlew verifyFairnessRecord` accepting the record at the new `./gradlew physicsFingerprint`

## Workflow follow-up

- Update `docs/STATUS.adoc` if the system-back answer changes behaviour, and refresh *Last updated*.
- Archive this change in the pull request that finishes it.
