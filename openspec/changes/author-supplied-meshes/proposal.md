## Why

Authors want dice the catalogue does not have. The format design already plans author-supplied convex meshes, with the rules a stranger's mesh must pass and the fairness preview it needs (`openspec/specs/dice-set-format/design.adoc`, "Shapes after v1"); v1 refuses `shape = "mesh"` as an unknown shape so that a later version can accept it without the format changing shape.

## What Changes

- `shape = "mesh"` is accepted, with `die.mesh` (a relative path to an OBJ in the package) and `die.face_map` (OBJ polygon index → entry in `faces`; coplanar polygons map to the same face).
- Wavefront OBJ, ASCII, vertices and faces only; normals and UVs optional and ignored except `vt` for texture mapping.
- The validator refuses a mesh over 2,000 vertices, 2,000 polygons or 512 KiB; one that is not convex (every vertex on or within 1 % of the bounding radius of the hull surface); one that is not closed (every edge shared by exactly two polygons); one with fewer than 2 distinct landing faces after the hull's faces are clustered by normal; and a `face_map` that does not cover every cluster exactly once.
- A mesh is scaled to `size_mm` by its longest axis with its centroid as the origin; the physics uses its convex hull, the renderer the source mesh.
- A **fairness preview**: on import the die is rolled 1,000 times headless and its face histogram shown, informational only. A perfectly legal mesh may still be a terrible die, and the geometry alone cannot say how unfair it is.
- The outcome graph, which assumes fair dice, says on screen that it assumes fairness it cannot verify whenever a mesh die is in the formula (`openspec/specs/outcome-graph/design.adoc`, "Physics vs. probability").
- Decided: the whole plan above (format design, "Shapes after v1"). Still the owner's (`design.md`): how a mesh die's texture and printed labels are laid out, the normal-clustering tolerance, where the preview is shown afterwards, and whether statistics say the same as the graph.
- After v1, and after `more-catalogue-solids` (this change replaces "Closed shape catalogue" with "Shape catalogue and meshes", written against the nine-shape catalogue that change makes; archive that one first). A new feature: minor version bump, not breaking.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `dice-set-format`: `mesh` joins the catalogue; mesh dice, their file format, scale, physics and rendering; the fairness preview on import.
- `dice-set-validation`: mesh limits, convexity, closure and landing faces; the face count of a mesh; hulls from a mesh's vertices at load.
- `outcome-graph`: the graph says it assumes a mesh die is fair.

## Impact

- Code: `dicesets/format` (OBJ reader, mesh checks, hull and clustering in pure Kotlin or a library, justified in the PR), `simulation/api` (a solid from a hull rather than a catalogue entry), `simulation/jolt` (convex-hull shape from vertices), `render/filament` (mesh from the source polygons), `dicesets/install` (the preview after validation, headless), `feature/sets` (showing the histogram), `feature/graph` (the note), the extension allowlist (already has `obj`).
- **Physics**: the solver gains hulls it has never been tuned on. The fingerprint moves, so `tools/fairness.sh` is re-run on the Pixel 10a for the catalogue (100,000 throws a shape), and golden cases re-recorded if they move; a mesh die itself is not in the release record — its fairness is what the preview shows.
- Security: an OBJ is a stranger's file like any other; it goes through the validator, is size-checked before reading, and nothing in it is followed (`mtllib`, paths).
- Performance: 1,000 headless throws at install time (seconds on the Pixel 10a; measured in this change), and a 2,000-polygon mesh drawn per die.
- Docs: `openspec/specs/dice-set-format/design.adoc` ("Shapes after v1" becomes "Author-supplied meshes"), `openspec/specs/dice-set-validation/design.adoc` (errors list), `openspec/specs/outcome-graph/design.adoc`, `docs/architecture.adoc` (numbered decisions), `README.adoc` feature list, `examples/` (a mesh die), `SECURITY.md`.

Source: docs/TODO.adoc, After v1, "Author-supplied convex meshes, with the fairness preview they need"
Source: openspec/specs/outcome-graph/design.adoc, "Physics vs. probability", "If author-supplied mesh shapes arrive later"
