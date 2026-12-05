## MODIFIED Requirements

### Requirement: Label truncation warned
A label longer than 4 characters SHALL be cut to 4 with a warning, and the package SHALL install. Characters SHALL be counted as a reader sees them, so an emoji or a letter with a combining accent counts as one, and a cut SHALL never split one.

#### Scenario: Five-character label
- **WHEN** a label is `"fives"`
- **THEN** the report warns it is cut short and the package installs

#### Scenario: Emoji label within the limit
- **WHEN** a label is three skulls, `"💀💀💀"`
- **THEN** it is kept whole and no warning is given

#### Scenario: Emoji label over the limit
- **WHEN** a label is five skulls
- **THEN** it is cut to four whole skulls with a warning
