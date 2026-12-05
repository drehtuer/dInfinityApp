## MODIFIED Requirements

### Requirement: Result sheet arrives by itself
When a roll settles, the result sheet SHALL slide up from the bottom edge on its own, showing the total, the breakdown and the expected range. On a rendered tray it SHALL NOT rise sooner than `min(2400, 950 + (n − 1) × 85)` ms after the throw's first die appeared, where n is the number of dice the throw spawned; in power-saving mode it SHALL NOT wait.

#### Scenario: Roll lands
- **WHEN** the last die is read
- **THEN** the result sheet rises without any input

#### Scenario: A quick single die
- **GIVEN** a rendered tray
- **WHEN** `1d4` is thrown and its die is read 700 ms after it appeared
- **THEN** the result sheet rises 950 ms after the die appeared

#### Scenario: Power-saving throw
- **WHEN** a roll finishes in power-saving mode
- **THEN** the result sheet rises at once
