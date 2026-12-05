## MODIFIED Requirements

### Requirement: Dice spawn when the shake begins
A shake that throws SHALL spawn the first die as soon as the shake is confirmed and each further die 85 ms of simulated time after the one before it, rounded to whole 1/120 s steps. Every spawned die SHALL tumble in the tray in sight under the phone's motion while it is shaken.

#### Scenario: Shake starts a throw
- **GIVEN** the formula is ready
- **WHEN** a shake begins
- **THEN** the first die appears in the tray at once and responds to the motion

#### Scenario: Four dice arrive one after another
- **GIVEN** the formula is `4d6`
- **WHEN** a shake begins
- **THEN** the four dice appear one at a time, each 10 steps after the one before it
