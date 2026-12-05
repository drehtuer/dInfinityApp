## MODIFIED Requirements

### Requirement: Translucent dice refract
A die with `translucency` above zero SHALL be drawn with refraction of index 1.5 and thickness 0.7 of its drawn size. At the glass end (the designer's Glass: translucency 100, roughness 0.05) the opaque scene behind it (felt, its own shadow, opaque dice) and the die's own far side SHALL be visible through it, displaced by that lens and softened by the larger of its `roughness` and 0.6 x (1 - translucency).

#### Scenario: Glass die over coloured floors
- **WHEN** a near-white glass d20 is drawn over a red floor and then a blue floor
- **THEN** at least 30 % of its body pixels take each floor's hue in turn

#### Scenario: Glass die shows its far side
- **WHEN** a clear glass d6 rests on a face under the top-down camera
- **THEN** the edges of its far faces are visible, softened, through its top face

## ADDED Requirements

### Requirement: Resin scatters light inside
A die drawn as resin (the designer's Resin: translucency 60, roughness 0.15) SHALL scatter the light inside it: neither the felt's pattern nor the die's own far side SHALL be visible through it, at most a blurred shade of their colour, and its body SHALL look lit from within, its side turned from the key light brighter than an opaque die's of the same colour.

#### Scenario: Resin die over a patterned floor
- **WHEN** a pale resin d20 is drawn over oak boards
- **THEN** no board edge is visible through its body, which shows at most a blurred shade of the oak's colour

#### Scenario: Resin lit from within
- **WHEN** a resin d20 and an opaque d20 of the same colour are drawn side by side
- **THEN** the resin die's side turned from the key light is brighter than the opaque die's

### Requirement: Translucent dice cast lighter shadows
Every die SHALL still cast a shadow, and a translucent die's SHALL be lighter than an opaque die's of the same shape, in proportion to the share of light it lets through, so a glass die's shadow is lighter than a resin die's and a resin die's lighter than an opaque die's. An opaque die's shadow SHALL be drawn as before.

#### Scenario: Three d20s on green felt
- **WHEN** an opaque, a resin and a glass d20 of one colour stand side by side on green felt
- **THEN** the felt in the glass die's shadow is brighter than in the resin die's, and the resin die's brighter than in the opaque die's

#### Scenario: Opaque dice only
- **WHEN** only opaque dice are thrown
- **THEN** their shadows read back the same as before this change
