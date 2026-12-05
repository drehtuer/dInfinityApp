## ADDED Requirements

### Requirement: Mesh limits
A mesh file MUST be at most 512 KiB, checked before it is read, and MUST have at most 2,000 vertices and at most 2,000 polygons; exceeding any limit SHALL refuse the package.

#### Scenario: Too many polygons
- **WHEN** a mesh file has 2,500 polygons
- **THEN** the package is refused with an error giving the 2,000-polygon limit

### Requirement: Mesh must be convex
Every vertex of a mesh MUST lie on or within 1 % of the mesh's bounding radius of the surface of its convex hull; a mesh with any vertex further inside SHALL be refused as not convex.

#### Scenario: A dented die
- **WHEN** a mesh has a face pushed in by a fifth of its radius
- **THEN** the package is refused with an error saying the mesh is not convex

### Requirement: Mesh must be closed
Every edge of a mesh MUST be shared by exactly two polygons; a mesh with an open or over-shared edge SHALL be refused.

#### Scenario: Missing polygon
- **WHEN** a mesh lacks one polygon, leaving a hole
- **THEN** the package is refused with an error saying the mesh is not closed

### Requirement: Mesh landing faces
The hull's faces SHALL be clustered by normal into landing faces. A mesh with fewer than 2 landing faces SHALL be refused, and `face_map` MUST map every landing face's polygons to exactly one entry of `faces`, every entry used; a map that does not SHALL refuse the package.

#### Scenario: Two clusters in one entry
- **WHEN** `face_map` gives polygons of two different landing faces the same entry
- **THEN** the package is refused with an error naming the polygons

## MODIFIED Requirements

### Requirement: Shape and face errors
An unknown shape (`tetrahedron` included), a `faces` list whose length is not the shape's face count (for a mesh, its number of landing faces), a `labels` list whose length is not the face count, and a face value outside −9999..9999 SHALL each refuse the package.

#### Scenario: d12 with eleven faces
- **WHEN** a `dodecahedron` die lists 11 values
- **THEN** the package is refused with a face-count error

### Requirement: Values re-clamped at load
Physics and rendering SHALL NOT trust set data directly: every material and physics value SHALL be clamped again when a die is loaded, and the collision hull SHALL be computed by the app, from the catalogue shape or from a mesh's vertices after the mesh checks have passed again.

#### Scenario: Hand-edited installed file
- **WHEN** an installed set's values are edited on disk outside their ranges
- **THEN** the dice are thrown with values inside the ranges

#### Scenario: Mesh edited after install
- **WHEN** an installed mesh file is edited on disk into a non-convex shape
- **THEN** the set is marked broken at the next reading and the die is not thrown
