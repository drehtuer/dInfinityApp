## Context

Every die today is one of the catalogue solids, each a fair die by symmetry whose behaviour is known and tested; the physics, the atlas layout and the statistics lean on that. The format design wrote the mesh plan down in v1 so the format would not have to change shape later: OBJ, the limits, convex within 1 % of the bounding radius, closed, at least 2 landing faces after clustering the hull's faces by normal, `face_map` covering every cluster once, scaled by the longest axis with the centroid as origin, hull for the physics and source mesh for rendering, and a 1,000-throw fairness preview on import. Arbitrary hulls bring convexity checks, degenerate geometry, unfair dice and a fairness UI — a whole feature, not a field. The outcome graph notes it would then have to assume a fairness it cannot verify, and say so.

## Goals / Non-Goals

**Goals:**

- A stranger's convex mesh rolls, reads and draws like a catalogue die, and nothing about it can hurt the app.
- Whoever installs it can see how fair it is before trusting it.

**Non-Goals:**

- Non-convex dice (the solver's convex hull is the die; a dent is refused, not filled).
- Holding mesh dice to the release fairness record (each is the author's; the preview is its record).
- Author-supplied materials (change `author-supplied-materials`).

## Decisions

- **The plan as written.** Every number above is the format design's, carried over unchanged.
- **Checks in the validator, before anything is thrown.** Limits first (file size before reading, then counts while reading), then closure, convexity, clustering and `face_map`. The hull is computed by the app; nothing from the file is passed to the solver unchecked, and the checks run again at every reading as for every package.
- **The preview runs the app's own simulation** (`dice-fairness`, "Fairness is measured on the app's own simulation"), headless, one die per throw, seeds stirred as the fairness check's, so it is a fairness result for this app. It is shown with the install result and refuses nothing.
- **The graph's note is per formula**: only a formula containing a mesh die carries it, so catalogue dice keep their plain graph.

## Risks / Trade-offs

- [Degenerate hulls: slivers, near-coplanar faces, tiny landing faces] → the 1 % tolerance and the clustering reject or merge them; fuzz tests with random point clouds.
- [The solver's behaviour on unusual hulls (very flat, very long) is untested: give-ups, cocking] → the preview counts give-ups as the fairness check does and shows them; a die that gives up often is visible as such.
- [1,000 throws at install time cost seconds] → measured on the Pixel 10a; if too slow, run fewer at install and the rest in the background, which is a decision for the owner.
- [A mesh can be drawn to look like a fair die and be loaded] → the preview is exactly what shows it; the graph's note says its numbers assume fairness.

## Open Questions

- **Texture and labels on a mesh die.** The plan reads `vt` "for texture mapping", so a mesh die's artwork follows the author's UVs rather than the catalogue's grid. (a) UVs only: the author paints the texture freely; printed labels need a placement per landing face, from the hull face's polygon via `LabelRoom`. (b) A generated grid of one cell per landing face, as the catalogue: the designer could draw on a mesh die; UVs ignored. (c) UVs when given, the grid otherwise.
- **The clustering tolerance.** How far apart two hull normals may be and still be one landing face: tight (a degree) keeps faceted faces separate and refuses them as unmapped; loose (several degrees) merges a slightly curved face but can merge two real faces.
- **Where the preview lives after install.** (a) Only in the install result: simplest. (b) Also on the set's details screen, stored with the set: costs storage and a re-run rule when the physics changes.
- **Statistics.** Should `statistics` say the same as the graph for a mesh die's expected figures? A delta there if yes.
- **Does the d18's exemption logic extend?** A mesh die is never judged, only shown; confirm that nothing in `dice-fairness` should change.
