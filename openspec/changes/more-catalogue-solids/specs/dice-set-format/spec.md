## MODIFIED Requirements

### Requirement: Closed shape catalogue
`die.shape` MUST name one of exactly nine catalogue shapes: `coin` (2 faces), `elongated-square-bipyramid` (4), `cube` (6), `octahedron` (8), `pentagonal-trapezohedron` (10), `dodecahedron` (12), `enneagonal-trapezohedron` (18), `icosahedron` (20) and `rhombic-triacontahedron` (30). Any other name, including `mesh`, SHALL be refused as an unknown shape.

#### Scenario: Unknown shape
- **WHEN** `shape = "disdyakis-triacontahedron"`
- **THEN** the package is refused with an error listing the catalogue's shapes

#### Scenario: Mesh is not supported
- **WHEN** `shape = "mesh"`
- **THEN** the package is refused with an unknown-shape error saying author-supplied meshes are not in this version

#### Scenario: A d30
- **WHEN** a die declares `shape = "rhombic-triacontahedron"` with 30 face values
- **THEN** the package is accepted, and the die's atlas is a 6×5 grid of square cells
