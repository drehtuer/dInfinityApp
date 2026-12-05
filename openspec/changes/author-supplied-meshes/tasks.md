## 1. Decide

- [ ] 1.1 Owner answers the open questions in `design.md` (texture and labels on a mesh die, the clustering tolerance, where the preview lives, statistics) — verified by the answers recorded in `design.md`, numbered decisions in `docs/architecture.adoc`, and any further delta (`statistics`) added and validated with `openspec validate author-supplied-meshes --strict`
- [ ] 1.2 Confirm `more-catalogue-solids` is archived first, and check that "Shape catalogue and meshes" still lists exactly the catalogue that change left — verified by `openspec validate author-supplied-meshes --strict` after the check

## 2. Reading and checking a mesh

- [ ] 2.1 OBJ reader in `dicesets/format`: `v`, `f` and `vt` only, every other statement ignored, nothing followed; size checked before reading, vertex and polygon counts while reading — verified by JVM tests: a valid cube OBJ, 512 KiB + 1 byte, 2,001 vertices, 2,001 polygons, an `mtllib` line, a malformed line
- [ ] 2.2 Closure, convexity (1 % of the bounding radius), clustering by normal, at least 2 landing faces, `face_map` coverage — verified by JVM tests: an open mesh, a dented mesh, a thin lens whose hull clusters into 2 landing faces (accepted), a mesh that clusters into fewer than 2 (refused), a `face_map` missing a cluster, mapping one cluster twice, and fuzz tests over random point clouds' hulls
- [ ] 2.3 Validator: `shape = "mesh"` accepted with `mesh` and `face_map`, `faces` length equal to the landing faces, the checks rerun at every reading — verified by JVM tests in `dicesets/format` and a revalidation test with a mesh edited on disk
- [ ] 2.4 Linters, JVM and Robolectric suites; coverage must not fall (every refusal has its test) — verified by `./gradlew check` and CI's coverage comparison

## 3. Throwing and drawing a mesh die

- [ ] 3.1 `simulation/api` and `simulation/jolt`: a solid from a hull (scaled by the longest axis, centroid origin, uniform density), read from the face on top — verified by JVM tests of the solid and `./gradlew :simulation:jolt:connectedDebugAndroidTest` on the emulator, then the Pixel 10a
- [ ] 3.2 `render/filament`: the source mesh drawn with its texture and labels as decided — verified by `./gradlew :render:filament:connectedDebugAndroidTest` on the Pixel 10a
- [ ] 3.3 Re-record golden cases if the fingerprint's files moved them, and re-run `tools/fairness.sh` for the catalogue (100,000 throws a shape) — verified by `./gradlew verifyFairnessRecord` accepting the new `fairness/record.txt`

## 4. The fairness preview and the graph's note

- [ ] 4.1 The preview: 1,000 headless throws after validation, give-ups counted, the histogram shown with the install result (and where else decided) — verified by JVM tests of the histogram and a device test in `dicesets/install` timing it on the Pixel 10a, the time recorded in the PR
- [ ] 4.2 The graph's note for a formula with a mesh die, and its TalkBack text — verified by Robolectric tests in `feature/graph`
- [ ] 4.3 Owner's verdict on the phone: install an example mesh set (a fair crystal d8 and a deliberately flat die); does the preview make the flat one's unfairness obvious, do both roll and read believably, and does the graph's note read as a fair warning rather than an error? — verified by the owner's answer, recorded in the PR

## 5. Documentation

- [ ] 5.1 Rewrite "Shapes after v1" in `openspec/specs/dice-set-format/design.adoc` as the mesh section, update `openspec/specs/dice-set-validation/design.adoc`'s errors list, `openspec/specs/outcome-graph/design.adoc` ("Physics vs. probability"), `README.adoc`, `SECURITY.md`, and add a mesh die to `examples/` — verified by review in the PR and the example-set test

## Workflow follow-up

- Update `docs/STATUS.adoc` (mesh dice accepted; the new fairness record in "Last device runs").
- Archive the change in the PR that finishes it, after `more-catalogue-solids`.
