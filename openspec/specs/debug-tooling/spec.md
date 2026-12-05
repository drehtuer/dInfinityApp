# debug-tooling Specification

## Purpose

Debug tooling gives whoever is debugging the physics an overlay on the tray, a replay of the last throw and a log of anomalies, without changing anything a player sees. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: One developer toggle, off on every install
All debug tooling SHALL sit behind one setting, "Developer tools" in Settings, which SHALL be off on every new install. With it off the app MUST behave exactly as without the tooling: no diagnostic snapshot built, no overlay drawn and no Developer entry in the menu.

#### Scenario: Fresh install
- **WHEN** the app is installed and opened for the first time
- **THEN** Developer tools is off, no overlay is drawn and the menu lists no Developer screen

#### Scenario: Toggle on
- **WHEN** the player turns Developer tools on
- **THEN** the menu lists the Developer screen
- **AND** the next roll screen opened draws the overlay

### Requirement: Seeds never reach player screens
The tooling SHALL be a separate surface. The history MUST still offer no replay and show no seed whether or not Developer tools is on, and nothing the tooling does SHALL be written to the history, statistics or exports.

#### Scenario: History with the toggle on
- **GIVEN** Developer tools is on
- **WHEN** the player opens the history
- **THEN** no seed and no replay action is shown

### Requirement: Overlay over the tray
With Developer tools on, the roll screen SHALL draw a panel over the tray while it is open. The overlay SHALL be read when the roll screen opens and not watched, and SHALL NOT be drawn in power-saving mode.

#### Scenario: Toggle changed with the roll screen open
- **GIVEN** the roll screen is open without the overlay
- **WHEN** Developer tools is turned on
- **THEN** the overlay appears only the next time the roll screen is opened

#### Scenario: Power-saving mode
- **GIVEN** Developer tools and power-saving mode are both on
- **WHEN** the roll screen opens
- **THEN** no overlay is drawn

### Requirement: Overlay cannot change the roll
The overlay MUST be read-only with respect to the simulation: a roll SHALL come to the same faces, on the same steps, whether diagnostics are taken on every step or never. With the toggle off no diagnostic snapshot SHALL be built.

#### Scenario: Snapshot every step
- **GIVEN** the same throw is simulated once with a diagnostic snapshot on every step and once with none
- **WHEN** both finish
- **THEN** they come to the same faces on the same steps

### Requirement: Overlay frame rate
The overlay SHALL show frames per second and the 99th-percentile frame time in milliseconds over the last 120 consecutive frames the tray drew, measured from display vsync timestamps, or "no frames yet" before two consecutive frames exist. Gaps after a frame that asked for no successor SHALL NOT count. The reading SHALL update every 30 frames.

#### Scenario: Tray idle
- **WHEN** the tray stops asking for frames because nothing is moving and later resumes
- **THEN** the idle gap is not counted as a slow frame

#### Scenario: Screen just opened
- **WHEN** fewer than two consecutive frames have been drawn
- **THEN** the frame-rate line reads "no frames yet"

### Requirement: Overlay roll counters
The overlay SHALL show the steps the current roll's frames were too late to simulate and the total dropped since the roll screen opened; the step the roll is on and how many dice are at rest out of how many; and how many dice are waiting for a shake (at rest, unreadable) and how many contacts were recorded.

#### Scenario: Dice cocked after a throw
- **WHEN** a throw leaves two dice at rest that cannot be read
- **THEN** the overlay counts two dice waiting for a shake

### Requirement: Overlay plan of the tray
The overlay SHALL draw a top-down plan of the tray with one footprint per die at its thrown collision size, filled in proportion to its rest timer, coloured differently for a die standing on another, and marked where dice recently hit something. The plan SHALL have the rendered picture's left and right, not a mirror of it.

#### Scenario: Die standing on another
- **WHEN** a die comes to rest on top of another die
- **THEN** its footprint on the plan is drawn in the stacked colour

#### Scenario: Orientation matches the picture
- **WHEN** a die lies near the left wall of the rendered tray
- **THEN** its footprint is near the left side of the plan

### Requirement: Overlay flags anomalies as bugs
Only when a forced settle or a post-rest correction has occurred, the overlay SHALL show a line in the error colour naming both counts and marking them as a bug.

#### Scenario: No anomalies
- **WHEN** a roll has no forced settles and no post-rest corrections
- **THEN** no anomaly line is drawn

#### Scenario: Forced settle
- **WHEN** a roll had a forced settle
- **THEN** a line in the error colour reports "BUG" with the forced-settle and post-rest counts

### Requirement: Developer screen replays the last throw
The Developer screen, reachable from the menu only while the toggle is on, SHALL offer "Replay the last roll", which re-runs the last throw made this app run — its dice, table, scale, seed and shake record — headlessly through the same simulator a power-saving roll uses, and reports whether it came to the same faces.

#### Scenario: Deterministic replay
- **WHEN** the developer replays the last roll and it comes to the same faces
- **THEN** the screen says "Same faces. Determinism holds on this device."

#### Scenario: Divergent replay
- **WHEN** the replay comes to different faces
- **THEN** the screen says the faces differ and that this is a release blocker

### Requirement: Replay the same dice under another seed
The Developer screen SHALL offer "Replay those dice from that seed", which runs the last throw with the seed typed into the screen's seed field in place of its own. The screen SHALL state that a seed on its own describes no throw.

#### Scenario: Typed seed
- **WHEN** the developer types a seed and replays from it
- **THEN** the last throw's dice, table, scale and shake are run under that seed and the seed, faces and step count are shown

### Requirement: Replay uses the throw as actually run
A replay SHALL use the throw specification the roll actually ran, including the shake record written back into it. Replays SHALL NOT be written to the history, statistics or anywhere else.

#### Scenario: Nothing thrown yet
- **WHEN** the Developer screen is opened before any throw this run
- **THEN** it says "Nothing has been thrown yet this run." and the replay actions are disabled

### Requirement: Anomaly log contents
The Developer screen SHALL show a log of forced settles and post-rest corrections, each with the seed and counters of the throw that produced it, with no rate, average or chart. The empty log SHALL read "No anomalies. This is what a working build looks like."

#### Scenario: Empty log
- **WHEN** no anomaly has occurred this run
- **THEN** the log reads "No anomalies. This is what a working build looks like."

### Requirement: Anomaly log is in memory and bounded
The anomaly log SHALL be kept in memory only, SHALL hold the most recent 50 entries, and SHALL be lost when the app process ends. It SHALL NOT be stored in the database. It SHALL be filled whether or not Developer tools is on.

#### Scenario: Anomaly before the toggle is on
- **GIVEN** Developer tools is off
- **WHEN** a forced settle occurs and the developer then turns the toggle on and opens the Developer screen
- **THEN** the anomaly is listed

#### Scenario: More than fifty anomalies
- **WHEN** a 51st anomaly is logged
- **THEN** the oldest entry is dropped

### Requirement: Anomaly log is shared as plain text from its own screen
The anomaly log SHALL be shareable as plain text only from the Developer screen, and SHALL NOT be included in the statistics export. The Developer screen SHALL also offer to clear the log.

#### Scenario: Share the log
- **WHEN** the developer chooses "Share the log"
- **THEN** the log entries are handed to the system share sheet as plain text

#### Scenario: Statistics export
- **WHEN** the player exports statistics
- **THEN** the export contains no anomaly entries and no seeds
