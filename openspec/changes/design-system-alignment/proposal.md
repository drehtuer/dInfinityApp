## Why

The prototype in `design/` is the visual half of the specification, and in a long list of places it and the app still say different things: questions the design asked of itself, screens whose structure differs, things the design system does not yet say, and the roll screen's top and throw states, where the app moved ahead on device sessions. Until each is answered by the owner (and the designer) and one side is changed, the two halves of the specification disagree. Two contrast shortfalls are measured and held by a ratchet test rather than fixed.

## What Changes

- Take every open question in the design decision log of 2026-09-17 ("The design's own"; none blocks code) and in `docs/design-handover.adoc` ("Still open" and its subsections, "The shake is the throw, and the prototype half-says so", "Screens whose shape still differs", "Things the design system does not yet say") to an answer, recorded in the design project, the matching `design.adoc` and, where worth finding later, a numbered decision.
- **Contrast**: a filled button's label is 3.65:1 on the default accent (light ground), wanting 4.5:1 — fill with the 700 step, darken the label, or outline the primary action (`ModernistContrastTest` holds today's ratio as a floor). The divider is 2.41:1 on light and doubles as a control border, where 3:1 applies; ~55 % would clear it.
- Fix `docs/architecture.adoc`'s "Contrast" table, which prints Modernist red's figures (3.76:1 light, 3.95:1 dark for the accent and the filled-button label) as if they were the default accent's (3.65:1 in `ModernistContrastTest`, `DEFAULT_BUTTON_ON_LIGHT`), and `docs/STATUS.adoc`'s "3.76:1" with it.
- Make decision 76's text in the key decisions log say plainly, in its decision column, that the pick ring's two inks were superseded by decision 84 (ringed in the accent on a halo of the ground), so no reader takes 76 as current.
- Prototype edits already decided by the app's decisions, made in the Claude Design project and re-imported whole: delete the shake switch from Settings (option `1y`; decision 66); take "or tap the tray" off the welcome's "Shake the phone or tap the tray to roll"; a word on the board that a tray tap is a browser's substitute for a shake (decision 66); draw the designer's Opacity slider (decision 102) in `dzSteps` between Colour and Edges; add the fifth, glowing Halloween set to `1s` (decision 111).
- Repoint `ModernistContrastTest`'s comments, which cite `docs/TODO.adoc` for their recorded floors, at this change's design and `docs/architecture.adoc`.

Decided: the contrast table fix, decision 76's note, the prototype edits listed above, and keeping `switched off` rather than `disabled` on set rows. Every other item is the owner's or the designer's call (design.md, Open Questions).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None yet. An answer that changes a screen's behaviour or structure adds its delta to this change first — `accessibility` (contrast bars), `statistics` (layout, History grouping), `roll-screen` (ready plate, banner, pick state), `face-designer` (stamp, sprite glyphs, opacity ticks), `tables` (picker grid), `saved-rolls` (session-name kicker), `app-settings` (narrow row).

## Impact

- `design/` (re-import from the Claude Design project; the hand edits listed in `docs/design-handover.adoc` must survive), `design/README.adoc`'s map.
- `ui/common` (`ModernistButton`, `Sheet`, `ColourPicker` sliders, kicker), `core/model` (`Modernist` palette, `AccentRamp`), `feature/stats`, `feature/tables`, `feature/designer`, `feature/roll`, `app/src/test/.../ModernistContrastTest.kt`.
- `docs/architecture.adoc` ("Contrast", decisions 76 and 84, "Settings"), `docs/design-handover.adoc` (emptied as items close), each capability's `design.adoc`.
- No physics change, no fairness re-run. Robolectric for layout; the owner's eye on the Pixel 10a for anything drawn.

Source: docs/TODO.adoc, Open questions / The design's own, "Uppercase on a session-name kicker"
Source: docs/TODO.adoc, Open questions / The design's own, "Statistics is three axes on one screen"
Source: docs/TODO.adoc, Open questions / The design's own, "History grouped by day, by saved roll, or by session"
Source: docs/TODO.adoc, Open questions / The design's own, "Make-default on the set list rows"
Source: docs/TODO.adoc, Open questions / The design's own, "An oversized stamp clips at the edge of a narrow face"
Source: docs/TODO.adoc, Open questions / The design's own, "A filled button's label is 3.65:1 on its accent"
Source: docs/TODO.adoc, Open questions / The design's own, "The divider is 2.41:1 on light"
Source: docs/TODO.adoc, Open questions / The design's own, "A neutral tag has no dark-ground rule"
Source: docs/TODO.adoc, Open questions / The design's own, "Statistics and History filter with a row of accent words"
Source: docs/TODO.adoc, Open questions / The design's own, "The table picker is a list; 1u is a grid of cards"
Source: docs/STATUS.adoc, Decisions pending, "Filled-button label contrast (3.76:1 against 4.5:1)"
Source: docs/design-handover.adoc, Still open, "The design asked six of its own"
Source: docs/design-handover.adoc, Still open, "Two the app is waiting on" (carried by v1-release, referenced here)
Source: docs/design-handover.adoc, Still open, "One the prototype cannot draw"
Source: docs/design-handover.adoc, Still open, "Five the pass did not reach"
Source: docs/design-handover.adoc, Still open, "The roll screen's top, after the second device session"
Source: docs/design-handover.adoc, Still open, "One that has been closed" (the hex's place)
Source: docs/design-handover.adoc, "The shake is the throw, and the prototype half-says so"
Source: docs/design-handover.adoc, "Screens whose shape still differs"
Source: docs/design-handover.adoc, "Things the design system does not yet say"
Source: findings (accessibility + app-settings), 3, "architecture Contrast table uses Modernist red values (3.76/3.95) not default accent (3.65)"
Source: findings (accessibility + app-settings), 9, "Decision 76 (picked die ringed in two inks) vs 84 (ringed in accent)"
Source: findings (shake-input/roll-screen), "Throw again plate not drawn in prototype (design-handover)"
Source: findings (face-designer), "Opacity slider not in prototype (design sync)"
