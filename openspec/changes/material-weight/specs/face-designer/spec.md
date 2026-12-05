## ADDED Requirements

### Requirement: Materials bring their weight
Choosing a material on the Material step SHALL also set the die's density: Plastic and Resin 1.2, Glass 2.5, Stone 2.7 and Metal 7.8 g/cm³. The die SHALL be thrown at that density, so its mass is the density times its shape's volume at its size.

#### Scenario: Metal die
- **WHEN** a 16 mm d6 is set to Metal and thrown with *Roll it*
- **THEN** it is simulated at a density of 7.8 g/cm³, six and a half times the mass of the same die in Plastic

### Requirement: Weight stays changeable
After a material has set a die's density, the player SHALL still be able to change that die's weight, within the set-file range of 0.5 to 8 g/cm³, without changing its surface, colour or edges.

#### Scenario: Lighter metal
- **WHEN** a Metal die's weight is lowered
- **THEN** it is thrown at the lowered density and still looks like metal

### Requirement: Weight kept from a copied die
A die chosen as base SHALL come over with the density its set gives it, and SHALL keep it when saved until a material or the weight is changed.

#### Scenario: Copying a steel die
- **WHEN** the `steel` set's d20 is chosen as base and saved into "My dice"
- **THEN** the saved d20 has a density of 7.8 g/cm³

### Requirement: Weight in the draft
A die's density SHALL be saved in its draft with the rest of its finish and restored with it, clamped to the set-file range when read. A draft without a density SHALL give the die no weight of its own, so it weighs what its set gives it.

#### Scenario: Draft written before weights
- **WHEN** a draft saved by an earlier version, with no density, is opened
- **THEN** the die weighs what its set's defaults say, as before

### Requirement: Weight in the package
A die with a weight of its own SHALL be written into an app-written package with `density` as its own key.

#### Scenario: Metal die in My dice
- **WHEN** a d8 set to Metal is saved and "My dice" is rebuilt
- **THEN** its `[[die]]` entry declares `density = 7.8` and the package passes the validator
