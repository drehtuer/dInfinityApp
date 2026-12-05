## Why

The prototype's Settings and the app's Settings still differ in three places the owner has not ruled on, and the app describes its own Settings screen in words that are out of date: the menu row still promises a shake setting that decision 66 removed and leaves out what the screen now holds.

## What Changes

- Decide whether the design's two Settings rows the app lacks — *Example dice set on GitHub* (a link to `https://github.com/drehtuer/dInfinityApp/tree/main/examples`) and *Reset statistics for «session»…* (the prototype's confirm: every roll recorded in that session is deleted, counts, histograms and streaks back to zero) — are grown in the app or dropped from the prototype.
- Decide on the accent's hex inline in tabular numerals, as the design draws it, when the accent block is reconsidered as a whole. Today the app prints `#RRGGBB` above the grid (`app-settings`, `Accent shows the chosen colour`); the saved-roll editor's colour tag puts its hex on the line below for want of room (`docs/design-handover.adoc`, "One that has been closed").
- Fix the Settings menu row's description, `screen_settings_description` in `app/src/main/res/values/strings.xml`: "Appearance, shake, rounding, power saving." names a shake setting that no longer exists (decision 66) and leaves out accent, table view, and haptics and sound.
- Fix two stale comments: `navigation/Destination.kt` above `Settings` ("No haptics in the list: nothing plays anything yet") — haptics and sound are settings now; and `core/model/TableView.kt`'s KDoc, which lists "the shake" among the settings read when the roll screen opens.

Decided: the description and the comments are fixed (the app has no shake setting; it has haptics and sound). Still the owner's call: the two rows and the inline hex.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. `app-settings` requires "a one-line description per row" without stating its words, so the description fix is a task. If the owner grows either row, `app-settings`' `Settings screen contents` (and `statistics`' `Resets` for the reset row) gets its delta in this change first.

## Impact

- `app/src/main/res/values/strings.xml`, `app/.../navigation/Destination.kt`, `core/model/.../TableView.kt`; possibly `feature/settings` for new rows and the hex readout.
- `docs/architecture.adoc` ("Settings, and the screens with no presenter"), `design/` via a re-import if rows are dropped from the prototype, `README.adoc` if the feature list changes.
- No physics change, no fairness re-run; Robolectric covers the rows, no device run unless the owner wants to see the hex on the phone.

Source: docs/TODO.adoc, 4.10 Settings and menu, "The design's Settings has Example dice set on GitHub and Reset statistics for «session»…"
Source: docs/TODO.adoc, 4.10 Settings and menu, "The accent's hex inline in tabular numerals"
Source: findings (accessibility + app-settings), 6, "strings.xml screen_settings_description … stale"
Source: findings (accessibility + app-settings), 7, "Stale comments: Destination.kt Settings, TableView.kt KDoc mentions shake"
