## 1. Decide

- [ ] 1.1 Show the owner the same three photos (portrait 4:3, landscape 16:9, square) under each option on the Pixel 10a, from a local build — verified by the owner's recorded verdict on Open Questions 1–3, written into design.md and a key decision in `docs/architecture.adoc`
- [ ] 1.2 If the player chooses per photo: draw the control in `design/` (`1u`) first and update `design/README.adoc`'s map — verified by the prototype opening with the control in place
- [ ] 1.3 Write the `tables` delta ("Photo table look", and "Photo size and format" if cropping at import) and, for a key, the `dice-set-format` delta; remove `skip_specs` from `.openspec.yaml` — verified by `openspec validate photo-table-fit --strict`

## 2. Build the fit

- [ ] 2.1 Work out the floor's texture coordinates for the chosen fit from the photo's and the tray's aspects, as a pure function with JVM tests at tray aspects 0.40 and 0.75 and photo aspects 0.56, 0.75, 1 and 1.78, so function and branch coverage cover every case — verified by `./gradlew :render:filament:testDebugUnitTest`
- [ ] 2.2 Draw the tray and the picker's thumbnail with it; for a key, read and validate it in `TableLookReader` and write it in `PhotoTable`/`DiceSetToml`, with JVM tests — verified by `./gradlew testDebugUnitTest`
- [ ] 2.3 A device test: a photo with a drawn circle shows a circle, not an ellipse, on the tray — verified by `./gradlew :render:filament:connectedDebugAndroidTest` on the Pixel 10a, with `TableThumbnailDeviceTest` passing
- [ ] 2.4 Owner's verdict on the phone: a photo table of the owner's own picture looks as taken, in the tray and in its 44 × 64 dp thumbnail — verified by the owner's recorded verdict

## 3. Documents

- [ ] 3.1 Update `openspec/specs/tables/design.adoc` ("What a photo table is, as a look") and close the question in `docs/design-handover.adoc` — verified by `tools/build-docs.sh`

## Workflow follow-up

- Update `docs/STATUS.adoc` (decision taken).
- Archive the change in the pull request that finishes it.
