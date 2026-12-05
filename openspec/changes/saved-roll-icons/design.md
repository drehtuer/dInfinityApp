## Context

A saved roll and a saved-roll group each carry an optional mark. Today:

| Where | What it says |
| --- | --- |
| Prototype `1r` (`design/dInfinityPhone.dc.html`) | an icon pack, `ICON_LIST = sword, shield, flame, heart, zap, dices, timer, sparkles`, picked by name |
| App, roll editor (`EditorScreen.kt`, `ICONS`) | ten emoji: ⚔️ 🏹 🔥 🛡️ ✨ 💀 🗡️ 💥 🎲 🧪 |
| App, group sheet (`GroupSheet.kt`, `GROUP_ICONS`) | ten emoji: 🎲 🐉 🏰 🗺️ ⚔️ 🧙 🌲 🚀 📕 ⭐ |
| `openspec/specs/saved-rolls/design.adoc` | an icon is "from icon pack or emoji"; collections restrict icons "to emoji or names from the built-in icon pack" |
| `core/collection` reader | an icon is any text of at most `CollectionLimits.MAX_ICON` = 16 characters |
| `saved-rolls` spec, "Collection limits" | icons at most 16; an icon SHALL be text; no image files |

The code's KDoc calls emoji "a better answer than a set of drawings nobody has made", but the TODO records it as a decision the owner has not taken, not an omission.

## Goals / Non-Goals

**Goals:** one answer, written in the design and the prototype, and a reader that enforces what the design says.

**Non-Goals:** images in collections (refused by the spec either way); colour tags (closed, `docs/design-handover.adoc`, "One that has been closed").

## Decisions

- The caption fix is not a choice: the app has no favourites, so `1o`–`1p`'s heading, `1p` and `1r` lose the word in the Claude Design project and `design/` is re-imported whole, keeping the hand edits `docs/design-handover.adoc` lists.
- Whatever is chosen gets a number in `docs/architecture.adoc`'s key decisions log.

## Risks / Trade-offs

- Changing what the reader accepts can refuse a collection that imports today. Refusing is the validator's way; dropping a bad icon and importing the roll is gentler. Either is a spec change in `saved-rolls`.
- Emoji draw differently on each phone and version; the icon pack is a set of drawings to make and keep in the system's idiom (24 × 24 box, `stroke-width: 2`, round caps).

## Open Questions

1. **Emoji or the design's icon pack?**
   - *Keep emoji* — costs a design edit (`1r` shows emoji), a line in `saved-rolls/design.adoc`, and a reader rule for "is this one emoji" (grapheme-cluster check; an emoji may be several code points, which is why 16 characters was chosen).
   - *Draw the icon pack* — costs eight or more drawings in `ui/common`, a stored name instead of a character, a migration or mapping for emoji already saved and in exported collections, and a reader that accepts only known names.
   - *Both* (as the design text says today) — costs both readers' rules and a picker with two kinds of mark.
2. **What happens to an imported icon the rule does not accept?** Refuse the collection (consistent with the validator), or import the roll without its mark and list it as a warning.
