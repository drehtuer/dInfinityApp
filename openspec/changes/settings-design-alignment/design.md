## Context

`app-settings`' `Settings screen contents` fixes the screen at eight blocks: Appearance, Table view, Accent colour, Haptics and sound, Division, Power saving, About, Developer tools. The prototype's Settings (`design/dInfinityPhone.dc.html`) also has a link to the example dice set on GitHub and a *Reset statistics for «session»…* row whose confirm deletes every roll recorded in that session. The app resets elsewhere: the statistics screen forgets one die or everything, the history forgets the filtered session's or saved roll's rolls (`statistics`, `Resets`). The prototype also still lists a shake switch (option `1y`), which `docs/design-handover.adoc` already asks to delete; that is carried by `design-system-alignment`.

## Goals / Non-Goals

**Goals:** the app and the prototype show the same Settings; the menu row describes what is there.

**Non-Goals:** the sound question ("Does the sound go?" — another change owns it), the accent clamp itself.

## Decisions

- **Menu description.** Replace "Appearance, shake, rounding, power saving." with words naming what the screen holds, e.g. "Appearance, accent, table view, haptics and sound, rounding, power saving." — final wording checked against the menu's one-line width at the phone's width.
- **Comments.** `Destination.kt`'s comment goes (haptics and sound are settings, decision log), `TableView.kt`'s list becomes power saving, haptics, sound, rounding and the debug overlay, matching `app-settings`' `Roll-screen settings apply at the next visit`.

## Risks / Trade-offs

- A reset row in Settings duplicates the history's per-session forget and puts a destructive action on a screen of preferences; the design-system question "does a destructive action get a colour?" (`design-system-alignment`) bears on it.
- A link out to GitHub is the app's first link to a web page from Settings; About already names the project.

## Open Questions

1. **Example dice set on GitHub — grow the row or drop it from the prototype?** Growing costs a row in About or a block of its own, a `strings.xml` entry and a Robolectric test; dropping costs a design-project edit and re-import.
2. **Reset statistics for «session»… — grow or drop?** Growing costs a new requirement in `app-settings` and a second entry point to `statistics`' resets (whose semantics differ: the prototype deletes the session's rolls, counts, histograms and streaks; the app's history forget leaves die records), plus a confirm and its tests. Dropping costs a design edit and keeps resets where the data is.
3. **The accent's hex inline in tabular numerals?** Taken when the accent block is reconsidered as a whole. Inline costs width beside the swatches on a phone (thirteen 48 dp targets already wrap in the saved-roll editor); keeping it above the grid costs a design edit.
