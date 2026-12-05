## ADDED Requirements

### Requirement: Per-die glow in app-written packages
A die in an app-written package that glows SHALL carry `glow` and `glow_color` as its own keys over `[defaults]`, and SHALL keep its glow whatever the set's details screen moves.

#### Scenario: Glow survives the steppers
- **WHEN** a glowing designer die is in "My dice" and the set's translucency stepper is moved
- **THEN** that die still declares its own `glow` and `glow_color`
