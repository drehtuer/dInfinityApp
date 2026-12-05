## MODIFIED Requirements

### Requirement: Label length
A label SHALL be at most 4 characters, counted as a reader sees them (an emoji or an accented letter is one); a longer label SHALL be cut to its first 4 characters with a warning, never splitting one, and the package SHALL still install.

#### Scenario: Long label
- **WHEN** a label is `"crit!"`
- **THEN** it is printed as `crit` and the report carries a truncation warning

#### Scenario: Emoji label
- **WHEN** a label is `"💀💀"`
- **THEN** it is kept whole, two characters long
