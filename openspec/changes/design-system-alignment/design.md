## Context

The prototype (`design/dInfinity.dc.html`, `design/dInfinityPhone.dc.html`) is generated in the Claude Design project and re-imported whole (`design/README.adoc`, "Editing"); only small, local corrections are made by hand, and a re-import has to keep them (a Fudge face's printed label; the throw plates and buttons of "The shake is the throw"). The handover of 2026-09-17 asked eleven questions and the design pass answered all eleven the same day; what is below is what that pass did not cover, plus the questions it asked back. The design's own list is from the design decision log of 2026-09-17, and none of it blocks code.

## Goals / Non-Goals

**Goals:** each question answered, one side changed to match, `docs/design-handover.adoc` emptied of what is closed.

**Non-Goals:** the motion and constants of a die added by the picker (`docs/TODO.adoc` 5.6, physics feel, another change); the photograph-on-tray crop (TODO "Tables and photos", another change — repeated in Q 4.2 only so nothing is lost); percent typography and typed refusal reasons (`v1-release`, localisation).

## Decisions

- **Contrast table.** `docs/architecture.adoc`'s "Contrast" rows for the accent and the filled-button label print 3.76:1 / 3.95:1, which are Modernist red's. The default accent's filled-button label on the light ground is 3.65:1 (`ModernistContrastTest.DEFAULT_BUTTON_ON_LIGHT`). The table states which accent it measures, with the default's figure; `docs/STATUS.adoc`'s "3.76:1" follows.
- **Decision 76 vs 84.** 84 is current: `PickRings` draws an 8 dp ring in `--color-bg` with a 4 dp ring in the theme's `primary`. 76's decision text gets "superseded by decision 84" where it describes the two inks.
- **`switched off`, not `disabled`.** On Android "disabled" is what a screen reader says of a control that cannot be operated; the set rows can be (tap to open, long-press to act). Recorded so nobody "fixes" it back.
- **Prototype edits decided by app decisions**: Settings' shake switch (`1y`) deleted (decision 66); the welcome loses "or tap the tray"; a board note that the tray tap stands in for a shake; the Opacity slider drawn ("75 % opaque: 25 % of the light goes through", glass to solid in steps of five per cent; decision 102); the fifth sample set, Halloween glow-in-the-dark resin with a `pumpkin` die whose jack-o'-lantern faces sit opposite blank ones (decision 111).
- **The d18 keeps its true shape** (one of the design's six): answered by decision 110 (the d18 stays a trapezohedron); closed.

## Risks / Trade-offs

- A re-import can silently drop the hand edits; each re-import is diffed against the list in `docs/design-handover.adoc`.
- Fixing the button contrast changes every filled button on every screen and every accent; `AccentRamp`'s clamp and `AccentRampTest` move with it.
- Uppercasing a kicker in the string changes what TalkBack says; a kicker is sometimes a name somebody typed.

## Open Questions

### 1. The design's own (decision log of 2026-09-17)

1. **Uppercase on a session-name kicker (`THORIN'S CAMPAIGN`)?** Compose has no text transform, so uppercase means uppercasing the string and changing what a screen reader says; there is one shared kicker and it does not. Options: keep mixed case (no cost); uppercase only fixed kickers, never typed names (a flag on the shared kicker); uppercase all (TalkBack reads capitals, names lose their case).
2. **Statistics is three axes on one screen — split, or keep the picker?** The prototype (`screen="stats"`): set and die segmented controls, a grid of four figures, a vertical face histogram with a dashed "expected if fair" line, a streak sentence, a table of every die, two buttons out. The app: a list of dice opened one at a time, filters as text buttons, the histogram one row per face (a d100 is a hundred bars on a 360 dp screen). Options: rebuild to the prototype (large); keep the app's and redraw the prototype; split into screens.
3. **History grouped by day, by saved roll, or by session as the app does?** Prototype: `Tue 12 Mar · 14 rolls`; app: a heading whenever the session changes, no count. A day is a fact about when; a session is a thing somebody named.
4. **Make-default on the set list rows as well as the detail screen?** Costs a row action and its TalkBack custom action.
5. **An oversized stamp clips at the edge of a narrow face (a long d4's, a d18's) — keep, or shrink to fit?** Shrinking changes `face-designer` rendering for both tray and designer.
6. **A filled button's label is 3.65:1 on its accent, wants 4.5:1.** Fill with the 700 step; darken the label; or outline the primary action. Today it clears 3:1 (large text) on every accent and both grounds, which is why it is an open question and not a release blocker. Affects `Save group`, the confirmation of a reset and every filled button.
7. **The divider is 2.41:1 on light and doubles as a control border, where 3:1 applies.** `--color-divider` is the text colour at 40 % (`Modernist.divider`); ~55 % would clear it. Or a separate border token for controls.
8. **A neutral tag has no dark-ground rule.** `.dz-dark` reflects each ramp about its middle step (`-100`↔`-900`, `-200`↔`-800`, `-700`↔`-300`, `-800`↔`-200`; neutrals `-200`↔`-800`, `-300`↔`-700`, `-400`↔`-600`, `-500` fixed), but `.tag-neutral` is `--color-neutral-100` filled and `-800` lettered, neither on the override list, so on a dark page it is a near-white chip with dark grey text. The app extends the reflection to the two missing steps (9.3:1 on paper, 11.4:1 on dark, measured in a test). `tag-accent` follows the page by construction (`core/model/AccentRamp`). Confirm the inference or say the other thing.
9. **Statistics and History filter with a row of accent words; the prototype uses a segmented control.** Rebuild as segmented controls, or redraw the prototype.
10. **The table picker is a list; `1u` is a grid of cards.** Deliberate: a row fits a 44 × 64 dp thumbnail and a name at a touch target worth pressing, but a card gives a picture about five times the area. Rebuild, or change `1u`.

### 2. The roll screen's top, after the second device session

The app has moved ahead of the prototype here (`openspec/specs/roll-screen/design.adoc`, "What is drawn over the table"):

| | The app | `dInfinityPhone.dc.html` |
| --- | --- | --- |
| The dice | a pull-down at the top: `Dice` head with count and chevron, opening onto the picker row | the picker strip, always out, at `order:{{ pickerOrder }}` |
| The set chooser | folded inside that pull-down | a dropdown off the strip's Set button (`setMenuOpen`) |
| The formula | a tab on the right edge under the menu button, field sliding in behind it; not on the table | a plate in the top left corner (`plateLeft` / `plateTop`) with the formula printed |
| The saved rolls | a pull-up on the bottom edge, parked by default | option `1c` says "behind a pull-up"; the phone file still draws the strip in the column |
| The empty-tray hint | none | a hint block bottom-left |
| The expected range | on the ready plate, the two waiting plates, and the result sheet's grip | not drawn |
| The tray's own shadow | none: wall and rim cast nothing, the dice cast | the fake bezel, `trayBorder: 6px solid {{ tbl.wall }}` |
| See the odds, Save as roll | at the foot of the result sheet | at the foot, as `Graph` and `Save` (only the wording differs) |
| After a throw | the formula tab folds into the shut `Dice` pull-down (decision 83) | nothing changes along the top |
| Double tap on the felt | every pull-down, pull-up and tab slides off; the next double tap brings them back (decision 83) | no gesture |

1. Is a pull-down right for the dice at all? Is the count on the head enough to know what is in the throw?
2. The formula moved from the left corner to the right, under the menu button; two menus off one edge is a shape the prototype does not draw.
3. `Graph` and `Save` against "See the odds" and "Save as roll" — one wording should give.
4. What should the shut formula tab look like? The app draws `Formula` and an inward chevron on a plate, mirroring `Dice`, both red when the formula does not read; flush tab, icon alone or narrower are all defensible.
5. Two pull-ups on one bottom edge: they may not both be up; parked they stack (result grip on the edge, saved rolls above). How tall the saved rolls' grip, and does `SAVED ROLLS` belong on it?
6. An empty tray now says nothing ("Type a formula, or open Dice at the top." removed at the session's request). Confirm the deliberate silence on a just-cleared tray.
7. A table with nothing over it: nothing says a control can be cleared by a double tap or how to get them back. A faint hint the first time?

### 3. The shake is the throw

1. What the ready plate says now: the app shows a kicker, the low-to-high range with `+` for an open chain, and `avg 10.5` (the counting plate's `Range` reused). Design it; one plate with the hint or two?
2. The same range line on the result sheet, under the breakdown; the poster sheet has no equivalent and has lost a button from that row.
3. The shake prompt banner (decision 84): an accent banner centred under the top controls, a drawn shaken phone and "Shake to re-throw 2 dice" at 20 sp in `--color-bg` on `--color-accent`, and for picked dice "Tap a ringed die again to put it back" on the ground under it; raised when a chain earns a throw, dice could not be read, a roll gives up or dice are picked, gone with the shake. Drawn by hand in the prototype (`rollState` `unread`, `picked`). Does it want a design of its own, and is the top of the tray the place?
4. The `THROW AGAIN` plate (decision 70): the app draws it on the earned plate's layout — an accent-700 kicker, a line of copy, the `STILL TO COME` range; the prototype draws it only by hand as `rollState` `unread`. Draw it properly, and should the waiting dice be marked on the tray, as the design marks last-pass dice?
5. The pick state (decisions 68, 76, 84): ring in the accent on a halo of the ground, "Shake to throw the 2 picked dice". Does the result sheet want to show which dice are picked?
6. The welcome registers no shake (decision 74); its copy says a shake rolls as the lesson for the tray. Nothing on the board has to change — recorded as answered.

### 4. The pass did not reach

1. The table picker list vs `1u`'s grid (same as 1.10).
2. How does a photograph sit on the tray — cropped at import (losing chosen pixels) or mapped at draw time (needs the tray's aspect, which changes with the phone)? Carried by the tables change; repeated here.
3. The picker row's brace form: a set's own dice (`skull-d6`) typable as `3{skull-d6}kh1`, offered after the standard dice, captioned with their id and writing the braces (decision 75). The prototype shows only the ten standard dice; a caption as long as `skull-d6` under a 26 dp silhouette is the part worth drawing.
4. The sprite has no paste and no mirror. Copy is `#ic-copy`, turn keeps its words (`Turn 3/4`); paste (a clipboard with its clip) and mirror (an axis with a shape either side) are drawn in the sprite's idiom (24 × 24, `stroke-width: 2`, round caps and joins) in `feature/designer`'s `DesignerIcons`, marked as unconfirmed. Adopt, replace, or say the controls do not belong.
5. Does "Save to set" want a glyph? The footer's actions are lettered (`.btn-primary`, `ModernistButton` takes a word); `#ic-download` would fit.
6. A die the picker adds falls onto the table (about 60 mm above the middle, a tenth of a second apart). The prototype's board is evenly spaced and still; it is out of date, and what is missing is motion and scatter. Note it on the board, or leave it.
7. The colour tag's hex: the prototype keeps it inline at the end of the swatch row; the app puts it on the line below because thirteen 48 dp targets already wrap.

### 5. Screens whose shape still differs

1. The Opacity slider: decided to draw; open is whether the Material menu's names belong as ticks on it.
2. The fifth sample set: decided to add; open is whether a set row or a set's dice grid says "glows" in words, or shows it.
3. Saved-roll statistics (`rollstats`): prototype has four figures, the totals chart, a verdict and a ranked Rolled / Mean / Expected / Δ table; the app has a roll list and a stack of sentences. Is the sentence form deliberate?
4. Sessions is missing the prototype's lower half: the inline "New session" field, the note that deleting moves rolls to Unfiled, and the "Import and export" block.
5. Dice set details: the prototype has a two-tier header (a 20 dp bar, then the name at 28 dp/800), provenance as a two-column ruled table, dice as a 4-up grid of rendered pictures, a footer of primary/secondary/ghost actions; the app merges the header, stacks provenance, lists the dice and scatters the actions. 28 dp is not on the type scale (25 and 32 either side) — which was meant?

### 6. Things the design system does not yet say

1. The neutral tag's dark ground (same as 1.8).
2. The system's dialog centres its card (`.dialog-backdrop`, `.dialog-actions` at `flex-end`); every sheet in the prototype overrides to `align-items: end`, `width: 100%`, `justify-content: flex-start`. The app follows the sheet (one shared `Sheet`). Make the export say the same.
3. Does a destructive action get a colour? The prototype draws Remove as `.btn-secondary` and fills the destructive confirm with `.btn-primary`, ghosting "Keep it", so the destructive action is the loudest button. With one red and no other colour, only weight and wording say "careful".
4. The slider has no design: hue, depth and brightness are Material sliders at Material's own 44 dp, circular thumb, rounded track, inside `ui/common`'s `ColourPicker` (Settings, face designer, saved-roll editor), in a system with no round anything. Waiting on Material for a 48 dp option, or draw our own.
5. Uppercase on kickers and column headings: tracking applied, case not (see 1.1).
6. The designer's canvas paper is white, a literal not a token: the die's real painted ground, or chrome that follows the theme?
7. `gap: 6px` in the face strip is off the 4/8/12 scale. Deliberate?
8. A settings row has no narrow state: the app puts the control under the text below 120 dp for the sentence (`docs/architecture.adoc`, "Settings"). Draw it so nobody invents a third answer.
