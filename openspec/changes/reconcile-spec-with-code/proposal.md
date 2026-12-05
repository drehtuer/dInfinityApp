## Why

Moving the specification into OpenSpec turned up six places where the prose and the code disagree, in navigation, Settings, the debug tooling, power saving and the shake. In each, the requirements in `openspec/specs/` already say what the code does (or say nothing either way); the stale text is in `docs/architecture.adoc`, a capability's `design.adoc` or a KDoc. This change brings the text into line with the code. Where the gap shows a real choice, the choice goes to the owner.

## What Changes

- **System back (`docs/architecture.adoc`, "Navigation").** The section says, in one place, that back from anywhere but Roll "goes to Roll and clears the stack, which is what the diagram has always said". The diagram has a `system back` edge from every screen to Roll. A few lines earlier it says back goes where the menu was opened from. The code pops the back stack normally: choosing a menu row removes the menu (`popUpTo(Menu) { inclusive = true }`, `launchSingleTop`), so Roll → menu → X → menu → Y → back shows X. `app-settings`' "Choosing a menu row" requirement already specifies that. The text is corrected to the code. Whether back *should* go straight to Roll is put to the owner (design.md, Open Questions); changing it would be a follow-up with an `app-settings` delta.
- **Menu count and diagram.** The text says the menu lists "the other eleven". `Destination.inTheMenu` lists twelve (Roll, Outcome graph, Saved rolls, Statistics, History, Sessions, Saved-roll statistics, Dice sets, Table, Face designer, Settings, Notation), and thirteen with Developer, as `app-settings`' "Menu contents" says. The diagram's screen box omits Saved-roll statistics.
- **When settings take effect (`docs/architecture.adoc`, "Settings, and the screens with no presenter").** One paragraph names six settings that take effect when the roll screen next opens. A later one says "the power-saving row is the one setting that does not take effect where it is pressed". The rounding row says "on the next throw", but `ScreenWiring.presenters()` hands `settings.rounding` to the roll presenter when the screen opens (`ScreenWiring.kt:72`), as `app-settings`' "Division rounding" and "Roll-screen settings apply at the next visit" say.
- **Debug tooling (`openspec/specs/debug-tooling/design.adoc`).** The anomaly log's *Clear the log* action (`developer_anomalies_clear`, pinned by `DeveloperScreenTest`) is not described. The overlay still draws `corr N` (`roll_debug_ladder`, `RollDiagnostics.corrections`), a figure that is nought by construction: `RollLoop` sets `corrections = 0`, and neither the requirement "Overlay roll counters" nor the design lists it. The figure is taken off the overlay. The design also still lists "the shake" among the settings read when the roll screen opens, though the shake setting is gone (decision 66).
- **Power saving (`openspec/specs/power-saving/design.adoc`).** One bullet describes "the formula, a short progress indicator, then the result and breakdown as plain text/graphics". The screen draws `PowerSavingPanel` where the tray would be, and the result arrives on the ordinary result sheet. The requirements "The panel says what the mode is" and "Result shown as in the rendered mode" already say so.
- **`ShakeDriver` KDoc (`simulation/jolt/.../ShakeDriver.kt`).** The class KDoc says the hand "drives them no more until it shakes hard again". `lettingGo`'s KDoc says a hand that shook hard again "lets go a second time", and a comment in `advance` says the hand "drives nothing until it shakes hard again". The code's `letGo` is "once per throw, and for good", pinned by `ShakeDriverTest` ("a hand lets go once per throw, and a shake after that drives nothing").
- No requirement changes (`skip_specs`): in every case the specification already says what the code does. Only the system-back question could change behaviour, and that waits on the owner.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None.

## Impact

- Docs: `docs/architecture.adoc` ("Navigation" text and its mermaid diagram; "Settings, and the screens with no presenter" rounding row and power-saving paragraph); `openspec/specs/debug-tooling/design.adoc` ("The overlay", "The anomaly log"); `openspec/specs/power-saving/design.adoc` ("Power-saving mode").
- Code: `feature/roll` `DebugOverlay.kt` and `roll_debug_ladder` in `feature/roll/src/main/res/values/strings.xml` (drop `corr`); `simulation/jolt` `ShakeDriver.kt` (comments only).
- Tests: new Robolectric navigation test in `app` (menu rows and system back), a Robolectric `ScreenWiringTest` case for rounding read at the visit, `DebugOverlayTest` updated. Function and branch coverage do not fall: no production branch is added, and the overlay loses one argument, not a branch.
- No physics behaviour changes and no golden case moves, but `ShakeDriver.kt` is in `simulation/jolt`, and `physicsFingerprint` hashes every file there, comments included: the edit makes `fairness/record.txt` stale, so the next release needs `tools/fairness.sh` re-run on the phone (100,000 throws a shape). Land it with or before another physics change so it costs no run of its own. No other device run needed.
- Overlap: `correction-ladder-cleanup` owns the `corrections` counter as a whole. If it removes `RollDiagnostics.corrections`, task 4.2 is done there.
- Decided: every text fix and the overlay's `corr`. The owner's call: whether system back from a screen opened from the menu should go to Roll.

Source: findings (accessibility + app-settings agent), 1, "architecture "Navigation": system back said to go to Roll and clear stack"
Source: findings (accessibility + app-settings agent), 2, "architecture says menu lists "the other eleven""
Source: findings (accessibility + app-settings agent), 4, ""Settings": six settings apply on next roll screen open"
Source: findings (accessibility + app-settings agent), 5, "Rounding: architecture table "on the next throw""
Source: findings (shake-input … debug-tooling agent), "anomaly log "Clear the log" action undocumented; overlay still shows `corr` figure"
Source: findings (shake-input … debug-tooling agent), "power-saving text (progress indicator, plain text result) stale"
Source: findings (shake-input … debug-tooling agent), "ShakeDriver KDoc "drives no more until shakes hard again""
