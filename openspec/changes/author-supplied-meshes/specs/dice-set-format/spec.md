## ADDED Requirements

### Requirement: Mesh dice
A die with `shape = "mesh"` MUST give `mesh`, a file reference inside the package ending in `.obj`, and `face_map`, mapping each OBJ polygon index to an entry in `faces`. Coplanar polygons MUST map to the same entry.

#### Scenario: A mesh die
- **WHEN** a die declares `shape = "mesh"`, `mesh = "meshes/crystal.obj"`, a `face_map` covering every polygon and one `faces` value per landing face
- **THEN** the die is accepted and thrown as that solid

### Requirement: Mesh file format
A mesh file SHALL be Wavefront OBJ in ASCII, read for its vertices (`v`) and polygons (`f`) only; normals SHALL be ignored, and texture coordinates (`vt`) SHALL be read only to map the die's texture. Any other statement SHALL be ignored, and nothing in the file SHALL be executed or fetched.

#### Scenario: Material library reference
- **WHEN** a mesh file has an `mtllib` line naming another file
- **THEN** the line is ignored and no other file is read

### Requirement: Mesh scale and origin
A mesh die SHALL be scaled so its longest axis is its `size_mm`, with its centroid as the origin, and its bounding radius for the capacity rule SHALL be measured from that origin.

#### Scenario: A long mesh
- **WHEN** a mesh is 3 units long and 1 unit wide and its die has `size_mm = 24`
- **THEN** the die is 24 mm long and 8 mm wide on the table

### Requirement: Mesh physics and rendering
The physics SHALL collide a mesh die as the convex hull of its vertices, computed by the app, with uniform density over that hull; the renderer SHALL draw the source mesh. The die SHALL be read, like every die, from the face on top.

#### Scenario: Faceted source mesh
- **WHEN** a mesh's polygons are slightly uneven but within the convexity tolerance
- **THEN** the die collides as its hull and is drawn as the author's polygons

### Requirement: Fairness preview on import
Installing a set with a mesh die SHALL throw that die 1,000 times headlessly through the app's own simulation and show its face histogram with the install result. The preview SHALL be informational only and SHALL NOT refuse or warn on its own account.

#### Scenario: A flat die
- **WHEN** a set's mesh die is so flat that it lands on two faces almost every time
- **THEN** the set installs and its preview shows nearly all throws on those two faces

### Requirement: Shape catalogue and meshes
`die.shape` MUST name one of exactly nine catalogue shapes — `coin` (2 faces), `elongated-square-bipyramid` (4), `cube` (6), `octahedron` (8), `pentagonal-trapezohedron` (10), `dodecahedron` (12), `enneagonal-trapezohedron` (18), `icosahedron` (20) and `rhombic-triacontahedron` (30) — or `mesh` for an author-supplied convex mesh. Any other name SHALL be refused as an unknown shape.

#### Scenario: Unknown shape
- **WHEN** `shape = "disdyakis-triacontahedron"`
- **THEN** the package is refused with an error listing the catalogue's shapes and `mesh`

#### Scenario: Mesh is supported
- **WHEN** `shape = "mesh"` with a valid `mesh` and `face_map`
- **THEN** the package is accepted

## REMOVED Requirements

### Requirement: Closed shape catalogue
**Reason**: The catalogue is no longer closed to meshes: `shape = "mesh"` is accepted under the mesh rules, so the requirement that refused it is replaced.
**Migration**: Replaced by "Shape catalogue and meshes", which keeps the catalogue's nine shapes (with `rhombic-triacontahedron` from `more-catalogue-solids`) and adds `mesh`. Sets on catalogue shapes are unaffected.
