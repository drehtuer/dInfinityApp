## Why

v1's shape catalogue is closed at eight solids. More catalogue solids are planned for after v1, and the rhombic triacontahedron (a d30) is the obvious first one (`openspec/specs/dice-set-format/design.adoc`, "Shapes after v1"): the catalogue is easy, one more entry per solid, and a face-transitive solid is fair by symmetry like every die already in it.

## What Changes

- The catalogue gains `rhombic-triacontahedron` (30 rhombic faces): a set may define any die on it, with its atlas in the catalogue's grid rule (ceil(√30) = 6 columns, 5 rows), its face order and cell orientation by the existing rules, scaled by `size_mm` across its corners like every shape.
- The solid is added where every catalogue solid lives: `core/model` (`DieShape`, `ShapeAtlas`, `DieVolume`'s exact volume), `simulation/api` (`SolidFaces`: faces, order, cell up), the physics hull and rounding, the renderer's mesh and numerals (`LabelRoom` on a rhombus), the face designer's canvas outline (`FaceOutline`), and `examples/` (a die and a blank atlas).
- After v1 (a new feature, so a minor version bump; not breaking: every existing set still validates).
- Decided: the shape and its name (the format design). Still the owner's (`design.md`): whether `d30` becomes a standard die id that plain notation resolves and the built-in set carries, and which solid comes next.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `dice-set-format`: the closed catalogue has nine shapes, the ninth `rhombic-triacontahedron`.

## Impact

- **Physics change**: a new hull in the solver, and the physics' fingerprint moves with the catalogue's files, so `fairness/record.txt` goes stale for every shape. `tools/fairness.sh` is re-run on the Pixel 10a (100,000 throws a shape, now nine shapes, about 24 minutes), the d30 held to chi-squared at p = 0.001 (29 degrees of freedom) and the 1-point worst-face bound; golden cases added for the d30 and re-recorded if the fingerprint's files move existing ones.
- Harness: `tools/harness.sh -s rhombic-triacontahedron` for settle and re-throw figures; a 30-faced die is nearly round, so long rolls and cocking on another die are the risks.
- Rendering: numerals on a rhombus (a narrow cell), and the "Preparing the dice" plate unchanged.
- Docs: `openspec/specs/dice-set-format/design.adoc` ("Shape catalogue", "Shapes after v1"), `openspec/specs/dice-fairness/design.adoc`, `docs/architecture.adoc` (a numbered decision), `README.adoc` feature list, `design/` (the catalogue's shapes in the designer's base-die chooser).
- Device runs: `simulation:jolt`, `render:filament` and `designer` device suites; fairness; the owner's eye on a d30 on the tray.

Source: docs/TODO.adoc, After v1, "More catalogue solids, rhombic-triacontahedron (d30) first"
