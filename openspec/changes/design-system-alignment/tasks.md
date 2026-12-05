## 1. What is already decided

- [ ] 1.1 Correct `docs/architecture.adoc`'s "Contrast" table to name the accent it measures and print the default accent's figures (filled-button label 3.65:1 on light, per `ModernistContrastTest.DEFAULT_BUTTON_ON_LIGHT`), and `docs/STATUS.adoc`'s "3.76:1" with it — verified by `ModernistContrastTest` and `AccentColorTest` passing unchanged and review
- [ ] 1.2 Mark decision 76's decision text as superseded by decision 84 for the ring's colour (accent on a halo of the ground), and check `roll-screen` / `die-rethrow` specs and design say accent — verified by `grep -n "two inks" docs openspec` finding only the superseded note
- [ ] 1.3 Repoint `ModernistContrastTest`'s comments ("written down in `docs/TODO.adoc`") at `docs/architecture.adoc` ("Contrast") — verified by `./gradlew :app:testDebugUnitTest --tests '*ModernistContrastTest*'` and ktlint clean
- [ ] 1.4 Write into `docs/architecture.adoc` (Accessibility or a decision) that set rows say `switched off`, not `disabled`, and why — verified by review

## 2. Prototype edits from app decisions

- [ ] 2.1 In the Claude Design project: delete the shake switch from Settings (`1y`, decision 66); take "or tap the tray" off the welcome; add a board note that the tray tap is a browser's substitute for a shake; draw the designer's Opacity slider in `dzSteps` between Colour and Edges in the Edges slider's idiom (decision 102); add the fifth, glowing Halloween set to `1s` (decision 111) — verified by owner's verdict on the canvas
- [ ] 2.2 Re-import `design/` whole and diff it against the hand edits listed in `docs/design-handover.adoc` (the Fudge label, the `earned`/`stuck`/`unread`/`picked` plates, the removed `Again` / `Roll again`, the banner) — verified by review of the re-import diff
- [ ] 2.3 Keep `design/README.adoc`'s map, `README.adoc`'s link and each capability's links to its screens true — verified by the Antora build of the docs passing with no broken xref

## 3. Contrast

- [ ] 3.1 Owner decides Open Question 1.6 (filled-button label: 700-step fill, darker label, or outlined primary) and 1.7 (divider ~55 % or a control-border token) — verified by owner's verdict
- [ ] 3.2 Apply it in `core/model` (`Modernist`, `AccentRamp`) and `ui/common` (`ModernistButton`), turn `ModernistContrastTest`'s ratchets into passing assertions at 4.5:1 and 3:1, and add the `accessibility` delta if the bars become requirements — verified by `ModernistContrastTest`, `AccentRampTest` and `AccentColorTest` green, Robolectric screenshots of a filled button in both themes, and the owner's look on the Pixel 10a in light and dark
- [ ] 3.3 Update the "Contrast" table with the new figures — verified by review against the tests' output

## 4. The design's own and the screens that differ

- [ ] 4.1 Take Open Questions 1.1–1.5 and 1.8–1.10 to the owner and designer and record each answer in the design project and the matching `design.adoc` (`statistics`, `saved-rolls`, `tables`, `face-designer`, `dice-set-install`) — verified by owner's verdict per question
- [ ] 4.2 Take Open Questions 5.1–5.5 (opacity ticks, "glows", saved-roll statistics, Sessions' lower half, set details and its 28 dp) to the owner and designer — verified by owner's verdict per question
- [ ] 4.3 For each answer that changes the app: add the capability delta to this change, build it, test it — verified by Robolectric tests of the changed screen, JVM tests of any extracted decision, coverage not lower than `main`
- [ ] 4.4 For each answer that changes the prototype: edit in the design project and re-import as in 2.2 — verified by review of the re-import diff

## 5. The roll screen and the throw states

- [ ] 5.1 Take Open Questions 2.1–2.7 (pull-down, formula tab, wording, shut tab, two pull-ups, empty tray, cleared table) and 3.1–3.5 (ready plate, result range line, shake banner, `THROW AGAIN` plate and waiting-dice marking, pick state on the sheet) to the owner and designer; record 3.6 as answered — verified by owner's verdict per question
- [ ] 5.2 Draw the agreed shapes in the design project (the `THROW AGAIN` plate properly, not only by hand as `rollState` `unread`) and re-import — verified by review of the re-import diff
- [ ] 5.3 Where the app changes (e.g. marking waiting dice, a first-time hint on a cleared table, wording), add `roll-screen` deltas and build — verified by `RollMachine` JVM tests, Robolectric tests of the plates, and the owner's look on the Pixel 10a; nothing may touch a die at rest

## 6. The pass did not reach, and the design system

- [ ] 6.1 Take Open Questions 4.1–4.7 (picker grid, photo crop — with the tables change — brace form caption, paste and mirror glyphs in `DesignerIcons`, a glyph for "Save to set", the falling picker die on the board, the hex's place) to the owner and designer — verified by owner's verdict per question
- [ ] 6.2 Take Open Questions 6.2–6.8 (sheet over dialog in the export, destructive colour, slider design, uppercase, canvas paper, `gap: 6px`, the narrow settings row) to the designer and record the system's answers in the design project — verified by owner's verdict per question
- [ ] 6.3 Apply app-side answers (`ui/common` `Sheet`, `ColourPicker` sliders, kicker, `DesignerIcons`) with their tests — verified by Robolectric tests and ktlint, detekt and Android Lint clean (`./gradlew ktlintCheck detekt lint`)
- [ ] 6.4 Remove every closed item from `docs/design-handover.adoc` as it closes — verified by review

## Workflow follow-up

- Update `docs/STATUS.adoc` (Decisions pending: the filled-button contrast line) as answers land.
- Archive the change in the pull request that finishes it.
