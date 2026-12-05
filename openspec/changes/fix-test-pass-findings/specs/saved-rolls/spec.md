## MODIFIED Requirements

### Requirement: Editor shows what a formula is worth

While the formula is valid, the editor SHALL show its exact mean to one decimal and its lowest and highest total (`mean 10.5 · 3 to 18`), with division rounded as chosen in Settings. A valid formula too large to graph exactly SHALL show no such line and SHALL still be savable.

#### Scenario: 3d6 odds
- **WHEN** the editor's formula is `3d6`
- **THEN** it shows `mean 10.5 · 3 to 18`

#### Scenario: Division follows Settings
- **GIVEN** Division is set to Up in Settings
- **WHEN** the editor's formula is `1d6 / 2`
- **THEN** it shows `mean 2.0 · 1 to 3`

### Requirement: Saved rolls are re-validated when shown

A saved roll's formula SHALL be re-validated every time it is displayed. A roll whose formula no longer resolves — e.g. its dice set was uninstalled — SHALL be shown with a warning badge, kept unchanged, and still be usable to fill the formula field, where the error then appears. The warning SHALL NOT say the roll falls back to other dice.

#### Scenario: Uninstalled set
- **GIVEN** a saved roll `brass:1d20` and the set `brass` has been uninstalled
- **WHEN** the saved-rolls list is shown
- **THEN** the roll carries a warning badge and its formula is still `brass:1d20`

#### Scenario: Warning promises no fallback
- **GIVEN** a saved roll `brass:1d20` and `brass` is not installed
- **WHEN** its warning is read
- **THEN** it says the dice are not installed and does not say the roll falls back to built-in dice

### Requirement: Unknown dice sets are flagged, not refused

A formula naming a dice set that is not installed SHALL NOT stop an import; the roll SHALL be imported as written and listed in the import result as using dice that are not installed. Neither the import result nor the reader's warning SHALL say such a roll falls back to the built-in dice; they SHALL say it cannot be rolled until that set is installed.

#### Scenario: Missing set in import
- **WHEN** a collection's roll uses `brass:1d20` and `brass` is not installed
- **THEN** the import succeeds and the result lists that roll as using dice that are not installed

#### Scenario: No fallback promised
- **WHEN** a collection's roll uses `brass:1d20` and `brass` is not installed
- **THEN** the import result says the roll cannot be rolled until `brass` is installed, and nowhere says it falls back to the built-in dice
