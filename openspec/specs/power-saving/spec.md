# power-saving Specification

## Purpose

Power-saving mode rolls the same physics without drawing anything, so a player can get the identical result for less battery. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Player-controlled setting, off by default
Power-saving mode SHALL be a setting in Settings that the player turns on or off, and it SHALL be off on a new install. The app MUST NOT switch it automatically, neither on a low battery nor when the system's battery saver is active.

#### Scenario: Fresh install
- **WHEN** the app is installed and opened for the first time
- **THEN** power-saving mode is off and the tray is rendered

#### Scenario: Battery saver turns on
- **GIVEN** power-saving mode is off
- **WHEN** the system's battery saver activates or the battery runs low
- **THEN** power-saving mode stays off and the tray keeps rendering

### Requirement: Read once when the roll screen opens
The mode SHALL be read when the roll screen opens and SHALL NOT be watched while the screen is open. Changing the setting SHALL take effect the next time the roll screen is opened; a roll in progress MUST NOT gain or lose its renderer.

#### Scenario: Setting changed while the roll screen is open
- **GIVEN** the roll screen is open with the tray rendered
- **WHEN** power-saving mode is turned on
- **THEN** the open roll screen keeps rendering
- **AND** the next time the roll screen is opened it opens in power-saving mode

### Requirement: No rendering engine anywhere in the app
While power-saving mode is on, the app SHALL NOT create a 3D rendering engine on any screen. The table picker SHALL show each table's colour swatch in place of a rendered thumbnail.

#### Scenario: Opening the table picker
- **GIVEN** power-saving mode is on
- **WHEN** the player opens the table picker
- **THEN** each table is shown as its swatch and no rendering engine is created

### Requirement: No drawing surface on the roll screen
In power-saving mode the roll screen SHALL put no drawing surface on screen where the tray would be, rather than a surface nothing draws to.

#### Scenario: Roll screen opens in power-saving mode
- **WHEN** the roll screen opens with power-saving mode on
- **THEN** no rendering surface exists on the screen

### Requirement: The panel says what the mode is
In place of the tray, the roll screen SHALL show a grey panel filling the tray's space, titled "Power-saving mode" over the sentence "Same physics, no rendering. The result is identical to what the tray would show." A screen reader SHALL read the panel as one notice.

#### Scenario: Panel shown
- **WHEN** the roll screen opens with power-saving mode on
- **THEN** the panel with the title and the sentence fills the space where the tray would be

#### Scenario: Screen reader
- **WHEN** a screen reader reaches the panel
- **THEN** it reads the title and the sentence as a single item

### Requirement: Same roll as the rendered tray
A power-saving roll SHALL run the same simulation as a rendered roll: the same fixed timestep, the same seed, the same settle rules and the same steps. Given the same throw it MUST come to the same faces and the same total the rendered tray would have shown.

#### Scenario: Same throw in both modes
- **GIVEN** a throw with a given set of dice, table, scale, seed and shake record
- **WHEN** it is simulated in power-saving mode and on a rendered tray
- **THEN** both come to the same faces and the same total

### Requirement: Unpaced and fast
A power-saving roll SHALL be simulated off the main thread as fast as the processor allows, without slowing the simulation for watching. A typical roll SHALL finish in well under 100 ms of wall time.

#### Scenario: Typical roll
- **WHEN** the player throws a typical formula in power-saving mode
- **THEN** the result arrives without the slowed-down landing a watched tray shows

### Requirement: A shake still throws
In power-saving mode a shake SHALL remain the only way to throw. The shake SHALL be recorded and fed to the simulation, and the resulting record SHALL be the one that replays the roll.

#### Scenario: Shake in power-saving mode
- **GIVEN** power-saving mode is on and the formula is ready
- **WHEN** the player shakes the phone
- **THEN** the formula is thrown and the result appears on the result sheet

### Requirement: Waiting rolls are continued by a shake
When a power-saving throw leaves dice unread, gives up on dice that never stopped, or a chain earns another throw, the screen SHALL show the same plate and shake prompt as a rendered tray, and the next shake SHALL throw those dice and continue the roll.

#### Scenario: Dice left unread
- **GIVEN** power-saving mode is on and a throw left two dice that cannot be read
- **WHEN** the player shakes the phone
- **THEN** only those two dice are thrown again and the roll continues to its total

### Requirement: Result shown as in the rendered mode
The result of a power-saving roll SHALL arrive in the same settled state and on the same result sheet as a rendered roll, with the total, the breakdown and the expected range.

#### Scenario: Roll lands
- **WHEN** a power-saving roll finishes
- **THEN** the result sheet rises with the total and the breakdown

### Requirement: Impacts played back after the throw
Haptics and sound SHALL stay available in power-saving mode. The impacts the dice actually made SHALL be played once the throw has landed, spread across about one second, using the same impact list and the same rules as a rendered tray.

#### Scenario: Throw lands with sound on
- **GIVEN** power-saving mode is on and sound is on
- **WHEN** a throw lands
- **THEN** its impact sounds play over about one second after the result is known

### Requirement: A roll walked away from never lands
Leaving the roll screen in power-saving mode SHALL abandon a roll in progress: it MUST NOT report an outcome and MUST NOT be written to the history.

#### Scenario: Player leaves mid-roll
- **GIVEN** a power-saving roll is being simulated
- **WHEN** the player leaves the roll screen before it finishes
- **THEN** no result is recorded in the history

### Requirement: Tray-only interactions are absent
In power-saving mode pinch and pan SHALL move nothing, a double tap SHALL NOT clear the controls, and the "Preparing the dice" plate SHALL never be shown.

#### Scenario: Double tap in power-saving mode
- **GIVEN** power-saving mode is on
- **WHEN** the player double-taps where the tray would be
- **THEN** the controls stay where they are
