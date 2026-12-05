## 1. The decision

- [ ] 1.1 Put the two options (design.md, Open Questions 1 and 2) to the owner and record the answer with a number in `docs/architecture.adoc`'s key decisions log — verified by owner's verdict
- [ ] 1.2 Write the answer into `openspec/specs/saved-rolls/design.adoc` (the data model's `icon` and "Import" paragraph) and point `EditorScreen.kt`'s KDoc at that file instead of `openspec/specs/dice-notation/design.adoc` — verified by review of the diff
- [ ] 1.3 Add the `saved-rolls` delta for `Saved roll contents` and `Collection limits` saying what an icon may be and what an import does with one that is not, then drop `skip_specs` from `.openspec.yaml` — verified by `OPENSPEC_TELEMETRY=0 openspec validate saved-roll-icons --strict`

## 2. The reader and the pickers

- [ ] 2.1 Make `core/collection`'s `CollectionReader` enforce the decided rule beyond `CollectionLimits.MAX_ICON` (16 characters), with a located problem (`rolls[3].icon`) — verified by JVM tests in `core/collection` for an accepted mark, a rejected one and a multi-code-point emoji (flag, skin tone), keeping function and branch coverage up
- [ ] 2.2 If the icon pack is chosen: draw it in the system's idiom, store names, map emoji already stored and in exported files, and replace `ICONS` / `GROUP_ICONS` — verified by Robolectric tests of the editor and group sheet pickers and a JVM test of the mapping
- [ ] 2.3 If emoji stay: keep `ICONS` / `GROUP_ICONS` and say in `saved-rolls/design.adoc` why there is no pack — verified by review
- [ ] 2.4 Run ktlint, detekt and Android Lint — verified by `./gradlew ktlintCheck detekt lint` clean

## 3. The prototype

- [ ] 3.1 In the Claude Design project, take "favourites" out of the "Saved-roll tile style" heading over `1o`–`1p` ("favourites first, then by recent use"), `1p` ("favourites as display-size bands") and `1r` ("… colour tag, group, favourite."), and remove the hidden favourite checkbox in the editor — verified by `grep -i favourite design/` finding nothing after the re-import
- [ ] 3.2 If the decision changes the marks, redraw `1r`'s icon row in the same pass — verified by owner's verdict on the canvas
- [ ] 3.3 Re-import `design/` whole and check the hand edits in `docs/design-handover.adoc` survived; keep `design/README.adoc`'s map and the docs' links true — verified by review of the re-import diff

## Workflow follow-up

- Update `docs/STATUS.adoc` (decision taken, what changed).
- Archive the change in the pull request that finishes it.
