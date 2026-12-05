## Why

A saved roll and a group each wear a mark, and three places say three different things about what that mark is: the prototype's editor (`1r`) offers an icon pack of named drawings, the app offers ten emoji, and a collection file's `icon` is checked for nothing but being text of at most 16 characters. The owner has not yet chosen between emoji and the icon pack, and the prototype's captions still describe favourites the app dropped.

## What Changes

- Record the owner's decision between the app's emoji marks and the design's icon pack, as a decision rather than an omission, in `openspec/specs/saved-rolls/design.adoc` and the key decisions log.
- Bring the collection reader in line with whichever answer is taken: today `CollectionLimits.MAX_ICON` (16) is the only check, while `openspec/specs/saved-rolls/design.adoc` says icons are "restricted to emoji or names from the built-in icon pack".
- If the icon pack is chosen: draw it in the app (the design's `ICON_LIST` is `sword`, `shield`, `flame`, `heart`, `zap`, `dices`, `timer`, `sparkles`), store names, decide what an emoji already stored or imported becomes.
- If emoji are kept: say so in the design and the prototype, and decide whether an imported icon that is not a single emoji is refused, kept or dropped.
- Fix the prototype's canvas captions that still mention favourites — the "Saved-roll tile style" heading over `1o`–`1p` ("favourites first, then by recent use"), `1p` ("favourites as display-size bands") and `1r` ("… colour tag, group, favourite.") — in the Claude Design project, then re-import `design/` whole (`design/README.adoc`, "Editing").

Decided: nothing yet — the choice of marks is the owner's. The caption fix is decided (the app has no favourites).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. Once the owner decides, the requirement on icons (`Saved roll contents`, `Collection limits` in `saved-rolls`) gets its delta in this change before any code.

## Impact

- `feature/saved` (`EditorScreen.kt` `ICONS`, `GroupSheet.kt` `GROUP_ICONS` — ten emoji each), `core/collection` (`CollectionLimits.MAX_ICON`, `CollectionReader`), possibly `ui/common` for drawn icons.
- `openspec/specs/saved-rolls/design.adoc` (the code's KDoc in `EditorScreen.kt` points at `openspec/specs/dice-notation/design.adoc` for this; the text is in `saved-rolls`' design).
- `design/dInfinity.dc.html` via a re-import from the Claude Design project; the hand edits listed in `docs/design-handover.adoc` must survive it.
- No physics change, no fairness re-run. No device run needed beyond the owner looking at the marks.

Source: docs/TODO.adoc, 4.3 Saved rolls, "Ten emoji as icons, or draw the design's icon pack?"
Source: docs/TODO.adoc, 4.3 Saved rolls, "The canvas captions for `1r`, `1o`, `1p` still mention favourites"
Source: findings (dice-notation/saved-rolls), "collection icons: design emoji/icon-pack names, reader only checks text <=16 chars"
