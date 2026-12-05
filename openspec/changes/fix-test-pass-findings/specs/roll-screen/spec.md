## MODIFIED Requirements

### Requirement: Typing is accepted in every state
The formula field SHALL accept edits in every state, including while dice are in the air or while a shake is owed earned dice. An edit during a roll SHALL abandon it: the dice finish tumbling on screen but their result SHALL be discarded and never shown, and any earned throw still owed SHALL be dropped, so the next shake throws the formula now in the field.

#### Scenario: Edit mid-roll
- **GIVEN** dice are in the air
- **WHEN** the player changes the formula
- **THEN** no result sheet appears for that throw

#### Scenario: Typing over an earned throw
- **GIVEN** `1d6!` landed on a six and a shake is owed the earned die
- **WHEN** the player types `2d20` and shakes
- **THEN** two d20s are thrown, not the earned d6, and the roll ends in a result for `2d20`
