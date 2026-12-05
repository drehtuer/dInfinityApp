## Context

The catalogue is defined in code: the atlas grid in `core/model` (`ShapeAtlas.kt`), each solid's faces, order and cell "up" in `simulation/api` (`SolidFaces.kt`), its exact volume in `DieVolume`, and the hull and rounding the solver collides. The format design says v1 does not accept a new solid and names `rhombic-triacontahedron` as the obvious first one after v1; every catalogue solid is a fair die whose behaviour is known and tested, and the physics, the atlas layout and the statistics lean on that (`openspec/specs/dice-set-format/design.adoc`, "Shapes after v1").

## Goals / Non-Goals

**Goals:**

- A d30 that rolls, reads, prints, draws in the designer and is shown fair, like every catalogue die.

**Non-Goals:**

- Author-supplied meshes (change `author-supplied-meshes`).
- A d30 in the sample sets (each would be a new version; a later choice).

## Decisions

- **Rhombic triacontahedron.** Face-transitive (30 congruent golden rhombi), so every face has the same basin and the die is fair by symmetry, unlike the d18's narrow basins (decision 110). It is the shape commercial d30s use.
- **Existing rules, no exceptions.** Size across the corners (its corners lie on two spheres: the 12 five-fold and 20 three-fold vertices are at different radii, so `size_mm` is the diameter through the outer, five-fold ones, and the capacity rule's bounding radius is half of it), face order from the top down and anticlockwise from `+x`, cell up from `+z`, opposite faces summing to 31 in the bundled numbering. The long d4 needed exceptions (decision 109); the d30 does not.
- **Volume exact on the JVM.** `DieVolume` gets the d30's constant derived from the solid itself, as it does for every shape (the textbook `4√(5+2√5)` times the edge cubed is the check), so the Physical block's grams stay the mass of the thrown body.

## Risks / Trade-offs

- [A 30-faced die is nearly round and rolls long, so settle times and the twelve-second backstop may bite] → harness run before the shape ships; a give-up count over the fairness rule's max(1, floor(throws × 0.0001)) blocks it.
- [A rhombus cell is narrow along one diagonal; numerals print small] → `LabelRoom` sizes to the face, and the owner judges legibility at arm's length.
- [The fingerprint moves, so the release record must be re-made for all shapes] → accepted; the fairness run is part of the change.

## Open Questions

- **Is `d30` a standard die id?** (a) Yes: plain `2d30` resolves, the built-in set carries a d30 numbered 1–30, the picker shows it; costs a built-in atlas and font check, the outcome graph and statistics gain a standard die, and `dice-notation`'s standard-id list changes. (b) No: a d30 is a set-specific die reached by braces (`{d30}` in a set that defines it) until a set ships one.
- **Which solid next?** The format design names only the d30. Candidates and costs: a d24 (deltoidal icositetrahedron, face-transitive) or a d16/d14 (bipyramids or trapezohedra, which already have a code path) — each one more catalogue entry, one more fairness line and about three more minutes of `tools/fairness.sh`.
