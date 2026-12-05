## ADDED Requirements

### Requirement: Glow control
The Material step SHALL offer a Glow control that sets the die's glow from 0 % to 100 % and its glow colour, within the set-file ranges. Glow SHALL be independent of the material, opacity, body colour and edges: choosing any of them SHALL keep the glow.

#### Scenario: Glowing resin
- **WHEN** a d20 is set to Resin and its glow raised to 70 %
- **THEN** the die is Resin with a 70 % glow, and choosing Glass afterwards keeps the 70 % glow

### Requirement: Glow kept from a copied die
A die chosen as base from a set whose die glows SHALL come over with that glow and glow colour, and SHALL keep them when saved.

#### Scenario: Copying a Halloween die
- **WHEN** the Halloween set's d20 is chosen as base and saved into "My dice"
- **THEN** the saved d20 glows at the Halloween die's glow in its glow colour

### Requirement: Glow in the draft
A die's glow and glow colour SHALL be saved in its draft with the rest of its finish and restored with it. A draft without them SHALL read as no glow, and read values SHALL be clamped to the set-file ranges.

#### Scenario: Draft written before the control
- **WHEN** a draft saved by an earlier version, with no glow, is opened
- **THEN** the die does not glow and its drawing and finish are unchanged

### Requirement: Glow in the package
A die with a glow above 0 SHALL be written into an app-written package with `glow` and `glow_color` as its own keys; a die without glow SHALL carry neither.

#### Scenario: Glowing die exported
- **WHEN** a d6 with a 40 % green glow is exported
- **THEN** its `[[die]]` entry declares `glow = 40` and its green `glow_color`, and the package passes the validator

## REMOVED Requirements

### Requirement: No glow in the designer
**Reason**: The Material step gains a Glow control (decision 111), so a die copied from a glowing set no longer loses its glow.
**Migration**: Replaced by "Glow control", "Glow kept from a copied die", "Glow in the draft" and "Glow in the package". Drafts saved without glow read as no glow.
