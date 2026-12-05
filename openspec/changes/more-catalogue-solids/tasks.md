## 1. Decide

- [ ] 1.1 Owner answers whether `d30` is a standard die id (and so in the built-in set) and which solid comes next (`design.md`) — verified by the answers recorded in `design.md` and a numbered decision in `docs/architecture.adoc`; a standard `d30` adds a `dice-notation` delta to this change, validated with `openspec validate more-catalogue-solids --strict`

## 2. The solid

- [ ] 2.1 Add `rhombic-triacontahedron` to `DieShape` and `ShapeAtlas` (6×5 grid) and its exact volume to `DieVolume` — verified by JVM tests in `core/model` (grid, volume against `4√(5+2√5)·a³`, circumradius through the five-fold vertices)
- [ ] 2.2 Add its faces, face order, cell up and opposite pairs to `SolidFaces` in `simulation/api` — verified by JVM tests: 30 faces, every face's normal unique, opposite faces paired, face 0 up in the reference orientation, the face-order and cell-orientation rules hold
- [ ] 2.3 Validator: the shape accepted with 30 values, refused with 29 — verified by JVM tests in `dicesets/format`
- [ ] 2.4 `examples/`: a d30 die and a blank 6×5 atlas at 256 px a cell, `examples/README.md` updated — verified by the example-set test in the format module
- [ ] 2.5 Linters, JVM and Robolectric suites; coverage must not fall (every new branch for the d30 has its test) — verified by `./gradlew check` and CI's coverage comparison

## 3. Physics, rendering and the designer

- [ ] 3.1 The hull and rounding in `simulation/jolt`, the mesh and numerals in `render/filament`, the canvas outline in `designer` (`FaceOutline`) and the base-die chooser — verified by `./gradlew :simulation:jolt:connectedDebugAndroidTest :render:filament:connectedDebugAndroidTest :designer:connectedDebugAndroidTest` on the emulator, then the Pixel 10a, all passing
- [ ] 3.2 Add golden cases for the d30 and re-record any the fingerprint's files move, as in `docs/build-setup.adoc` ("Re-recording the golden cases") — verified by `GoldenCasesTest` and `GoldenDeterminismTest` passing on the phone and on x86_64
- [ ] 3.3 `tools/harness.sh -s rhombic-triacontahedron` (10,000 rolls of 20 dice) on the Pixel 10a: no die read while standing on another, give-ups within the fairness rule's allowance, settle and re-throw figures recorded — verified by the run's output
- [ ] 3.4 `tools/fairness.sh` on the Pixel 10a, 100,000 throws a shape for all nine shapes; the d30 passes chi-squared at p = 0.001 and the worst-face bound; commit the new `fairness/record.txt` — verified by `./gradlew verifyFairnessRecord` accepting it
- [ ] 3.5 Owner's verdict on the phone: `{d30}` (or `2d30` if standard) on green felt and oak — does it read as a d30, are its numerals legible at arm's length, does it roll for a believable time? — verified by the owner's answer, recorded in the PR

## 4. Documentation

- [ ] 4.1 Update `openspec/specs/dice-set-format/design.adoc` ("Shape catalogue" table, "Shapes after v1"), `openspec/specs/dice-fairness/design.adoc`, `README.adoc`'s feature list and the prototype's base-die chooser in `design/` — verified by review in the PR

## Workflow follow-up

- Update `docs/STATUS.adoc` (the catalogue has nine shapes; new fairness record in "Last device runs").
- Archive the change in the PR that finishes it, before `author-supplied-meshes`, which modifies the same requirement.
