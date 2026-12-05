# shake-input Specification

## Purpose

Shake input turns the phone's motion into the throw: a shake is the only way to put dice in the air, it drives them while the hand moves, and the hand tosses them when it stops. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: A shake is the only way to throw
Starting a throw SHALL require a shake of the phone. The app MUST NOT offer any button, key, tap, accessibility action or other control that throws dice, and every other way in (typing, the dice picker, a saved roll, the first-launch welcome) SHALL stop at filling the formula and the board.

#### Scenario: Saved roll tapped
- **WHEN** the player taps a saved roll
- **THEN** its formula fills the field and no dice are thrown until the player shakes

#### Scenario: Screen reader user
- **WHEN** a TalkBack user explores the roll screen
- **THEN** no accessibility action on the screen throws dice

### Requirement: Shaking cannot be switched off
Settings SHALL NOT contain any option that disables shake input.

#### Scenario: Looking for a switch
- **WHEN** the player browses every Settings row
- **THEN** none turns shaking off

### Requirement: The editor key does not throw
The formula editor's keyboard action key SHALL be labelled Done and SHALL only close the editor.

#### Scenario: Done pressed
- **GIVEN** a valid formula is in the field
- **WHEN** the player presses the keyboard's Done key
- **THEN** the formula drawer closes and no dice are thrown

### Requirement: Tapping the tray does not roll
A one-finger tap on the tray MUST NOT throw dice in any state.

#### Scenario: Tap on a ready tray
- **GIVEN** the formula is ready to throw
- **WHEN** the player taps the tray
- **THEN** no dice are thrown

### Requirement: Shake detection thresholds
A shake SHALL begin when the phone's linear acceleration (gravity removed) stays above 6,000 mm/s² (about 0.6 g) for 100 ms, and SHALL end after 400 ms below 1,500 mm/s². A shake lasting more than 30 s SHALL be ended regardless.

#### Scenario: Phone picked up
- **WHEN** the phone is picked up or set down with acceleration that stays above 6,000 mm/s² for less than 100 ms
- **THEN** no shake begins

#### Scenario: Shake begins
- **WHEN** the acceleration stays above 6,000 mm/s² for 100 ms
- **THEN** a shake begins

#### Scenario: Shake ends
- **GIVEN** a shake is in progress
- **WHEN** the acceleration stays below 1,500 mm/s² for 400 ms
- **THEN** the shake ends

### Requirement: Sensors held only while the roll screen is resumed
The accelerometer and gyroscope SHALL be registered while the roll screen is resumed and released when it is paused or left.

#### Scenario: App sent to the background
- **WHEN** the roll screen is paused
- **THEN** the motion sensors are unregistered

### Requirement: No shake heard behind the first-launch welcome
While the first-launch welcome is shown, shake input SHALL NOT be registered, so no roll can start behind it. Once the welcome is dismissed the next shake SHALL throw.

#### Scenario: Shake during the welcome
- **GIVEN** the first-launch welcome is on screen and a formula has been filled
- **WHEN** the player shakes the phone
- **THEN** no dice are thrown

#### Scenario: Shake after the welcome
- **GIVEN** the welcome has just been dismissed with a valid formula on the board
- **WHEN** the player shakes the phone
- **THEN** the formula is thrown

### Requirement: Display kept on while the roll screen is in front
The roll screen SHALL keep the display from timing out for as long as it is on screen, without a wake lock or permission, and SHALL release that hold when it is left. No other screen SHALL hold the display on, and there SHALL be no setting for it.

#### Scenario: Long throw
- **WHEN** the player shakes and watches a roll for longer than the display timeout without touching the screen
- **THEN** the display stays on

#### Scenario: Leaving the screen
- **WHEN** the player navigates away from the roll screen
- **THEN** the system display timeout applies again

### Requirement: Roll screen keeps its shape but follows a half turn
While the roll screen is shown, it SHALL refuse a quarter-turn rotation (portrait to landscape or back) and SHALL allow a half-turn rotation, so the reported display rotation stays truthful for the shake.

#### Scenario: Phone turned upside down
- **WHEN** the player turns the phone through a half turn on the roll screen
- **THEN** the screen rotates to follow it

#### Scenario: Phone turned sideways
- **WHEN** the player turns a portrait phone a quarter turn on the roll screen
- **THEN** the screen stays in portrait

### Requirement: Back gesture edges claimed while shaking
While a shake is in progress the roll screen SHALL exclude a band down the middle of each side edge from the system back gesture, and SHALL give the edges back when the shake ends or the screen is paused or left.

#### Scenario: Grip during a shake
- **WHEN** the player's hand covers both side edges during a shake
- **THEN** the back gesture is not triggered

#### Scenario: After the shake
- **WHEN** the shake ends
- **THEN** the back gesture works on both edges again

### Requirement: Dice spawn when the shake begins
A shake that throws SHALL spawn the dice as soon as the shake is confirmed, and the dice SHALL tumble in the tray in sight under the phone's motion while it is shaken.

#### Scenario: Shake starts a throw
- **GIVEN** the formula is ready
- **WHEN** a shake begins
- **THEN** the dice appear in the tray at once and respond to the motion

### Requirement: Spawn throw
Each die SHALL leave its spawn with up to 1,100 mm/s of sideways speed and 60–120 rad/s of spin from 60 mm above the floor. The sideways speed SHALL taper with the number of dice, from full at one die to a quarter of it at 100 dice.

#### Scenario: Crowded tray
- **WHEN** 100 dice are thrown
- **THEN** each is thrown sideways at no more than a quarter of the single-die speed

### Requirement: The hand's motion is applied inverse
While the hand drives the dice, the phone's acceleration, expressed in the tray's frame, SHALL be applied to the dice inverted and added to gravity. The tray itself SHALL NOT move in the simulation.

#### Scenario: Sideways yank
- **WHEN** the phone is yanked to the right
- **THEN** the dice are thrown towards the left wall of the tray

### Requirement: Sensor vectors follow the display rotation
Every accelerometer and gyroscope vector SHALL be mapped from the device frame into the tray's frame using the current display rotation before it is used or recorded.

#### Scenario: Shaking along the screen's short side
- **GIVEN** the phone is held in portrait
- **WHEN** the player shakes it left and right
- **THEN** the dice move across the tray's short side, the same way the hand moved

### Requirement: The tray stays level
The virtual table's gravity SHALL always point straight down; the gyroscope MUST NOT tilt it. The phone's direction SHALL still be recorded with every sample.

#### Scenario: Vigorous shake
- **WHEN** the phone is rotated hard during a shake
- **THEN** gravity in the tray still points straight down after the shake

### Requirement: Wrist swing removed
The centripetal pull of the wrist's swing SHALL be estimated from each shake and subtracted from the acceleration before it drives the dice or is recorded. A shake that only carries the phone SHALL pass unchanged, and shake detection SHALL use the uncorrected motion.

#### Scenario: Swung shake
- **WHEN** the player swings the phone about the wrist in any direction
- **THEN** the dice do not drift towards the top of the tray on average

### Requirement: Acceleration clamped
An acceleration above 40,000 mm/s² (about four gravities) SHALL be clamped to that magnitude before it drives the dice.

#### Scenario: Phone knocked
- **WHEN** a sample reports 80,000 mm/s²
- **THEN** the dice are driven as if by 40,000 mm/s² in that direction

### Requirement: Samples quantised and indexed by step
Each recorded sample SHALL be quantised (acceleration to 1 mm/s², direction components to 1/4096) and indexed by simulation step at 120 steps a second, so a record replays exactly after being stored and read back.

#### Scenario: Round trip
- **WHEN** a shake record is written down and read back
- **THEN** replaying it drives the same steps with the same values

### Requirement: A live sample drives the next step
A sample arriving during a roll SHALL be applied to the next step the simulation takes and SHALL be recorded at that step, whatever its own timestamp, so the dice answer the hand immediately and the record replays the same roll.

#### Scenario: Paced roll
- **GIVEN** the roll is being shown slowed down
- **WHEN** a new sample arrives
- **THEN** it drives the very next step

### Requirement: Force held between readings
A step without its own sample SHALL keep the last sample's force for up to 0.1 s; after that the hand's force SHALL fall to zero.

#### Scenario: Shake stops
- **WHEN** samples stop arriving
- **THEN** the hand's force stops driving the dice within 0.1 s

### Requirement: A roll cannot end while the hand drives it
A roll SHALL NOT be read or declared over while the hand is still driving the dice, however still they look.

#### Scenario: Dice still at the top of a swing
- **WHEN** the dice are momentarily still while the phone is still being shaken before the let-go
- **THEN** the roll does not end

### Requirement: The hand lets go once
The hand SHALL let go of a throw once, eight steps (a fifteenth of a second) after its last hard moment — over 6,000 mm/s² and at least a quarter of the recent peak — and never before the shake has lasted 0.3 s. If the hand has paused between strokes, it SHALL wait one and a half times its longest pause, up to 0.3 s.

#### Scenario: Shake stops
- **GIVEN** a shake has lasted more than 0.3 s
- **WHEN** the hand's last hard stroke ends
- **THEN** the dice are tossed about a fifteenth of a second later

#### Scenario: Slow shake
- **GIVEN** a slow shake that pauses about 0.1 s between strokes
- **WHEN** one of those pauses occurs mid-shake
- **THEN** the dice are not let go during it

### Requirement: Nothing drives a throw after the let-go
After the hand lets go, the hand's motion SHALL NOT drive or toss the dice of that throw again, the roll SHALL stop counting as driven, and the settle rule SHALL NOT wait on the end of the shake.

#### Scenario: Shaking on after the toss
- **GIVEN** the hand has let go
- **WHEN** the player shakes again while the dice are still moving
- **THEN** the dice are not driven or tossed again by that motion

### Requirement: Toss direction and speed come from the last stroke
The toss SHALL take its direction and speed from the hand's last stroke in the final 0.35 s before it went quiet. The dice SHALL leave at 1.5 times the hand's speed, held to 600–1,600 mm/s and tapered for a crowded tray. A shake with no direction along the floor SHALL take one from the seed.

#### Scenario: Gentle stroke
- **WHEN** the last stroke is slow
- **THEN** the dice are tossed at no less than 600 mm/s before the crowding taper

### Requirement: Each die tossed from where it lies
Each die SHALL keep its pose and be given an upward speed that would lift it 15–60 mm, a heading within about 17° of the stroke, a speed within 15 % of the toss speed and a fresh spin of 60–120 rad/s. A die already sliding SHALL be tossed the way it is going, at its own speed if faster.

#### Scenario: Die sliding against the stroke
- **WHEN** a die is sliding when the hand lets go
- **THEN** it is tossed onward in its own direction rather than reversed

### Requirement: Dice leave the hand one after another
The dice of a toss SHALL each be released on their own step, all within 0.1 s of the let-go.

#### Scenario: Four dice
- **WHEN** the hand lets go of four dice
- **THEN** they are released on different steps within a tenth of a second

### Requirement: Never tossed into a wall
For a die within 30 mm of a wall, the part of its toss aimed at that wall SHALL be turned back.

#### Scenario: Heap against a wall
- **WHEN** dice lie against the wall the stroke was heading for
- **THEN** they are tossed away from that wall

### Requirement: Slow motion eases in after the let-go
When the hand lets go, the slowed pace for watching SHALL be eased in over 0.3 s of the roll rather than applied in one frame.

#### Scenario: Toss on a watched tray
- **WHEN** the hand lets go
- **THEN** the dice slow to the watched pace gradually over 0.3 s of simulated time

### Requirement: The toss is a function of the record
The let-go step and every toss SHALL be derived only from the recorded samples and the seed, so a live roll and its replay toss on the same step the same way. A throw recorded without a toss SHALL replay as it always did.

#### Scenario: Replay
- **WHEN** a shake-thrown roll is replayed from its record
- **THEN** the hand lets go on the same step and every die is tossed identically

### Requirement: A shake in the air starts no throw
A shake that begins while dice are in the air SHALL NOT spawn dice or replace the roll in progress; its samples SHALL be numbered on from the running roll's clock.

#### Scenario: Second shake mid-roll
- **GIVEN** dice are still moving
- **WHEN** the player starts another shake
- **THEN** no new dice are spawned and the roll in progress continues

### Requirement: A shake continues a roll that waits on it
When a roll is waiting on a shake — dice that could not be read, dice that never stopped, a chain that earned a throw, or dice the player picked up — the next shake SHALL throw exactly those dice. Unread or unsettled dice SHALL be thrown before a chain's earned dice.

#### Scenario: Unread dice and an earned die
- **GIVEN** a throw left one die unread and a die in it exploded
- **WHEN** the player shakes
- **THEN** only the unread die is thrown, and the earned die waits for the shake after

### Requirement: Samples after rest are dropped
A sample arriving after the dice have come to rest SHALL be dropped and SHALL NOT touch any die.

#### Scenario: Shake after landing
- **WHEN** a sample arrives after all dice of the roll are at rest
- **THEN** no die moves and the sample is not in the record

### Requirement: The roll returns the shake that drove it
A finished roll SHALL hand back, with its outcome, a throw specification that includes the samples that actually drove it, in step order, one per step, without dropped samples, so that it alone replays the roll.

#### Scenario: Replay from the returned specification
- **WHEN** the returned throw specification is simulated again
- **THEN** it comes to the same faces

### Requirement: Shake record stays with the live roll
The shake record SHALL NOT be stored in the history or exported. A throw abandoned before it lands SHALL keep no record.

#### Scenario: History entry
- **WHEN** a roll is written to the history
- **THEN** the entry holds no seed and no shake record

### Requirement: Record and hand capped at twelve seconds
The shake record SHALL hold at most 1,440 samples (twelve seconds at 120 steps a second). Shaking SHALL NOT hold a roll open past the twelve-second cap.

#### Scenario: Thirty-second shake
- **WHEN** the player keeps shaking for thirty seconds
- **THEN** the roll ends at the twelve-second cap and its record holds no more than 1,440 samples

### Requirement: Tumbling is measured, never steered
The number of turns a die makes after first touching the table SHALL be measured as a diagnostic reading only; it MUST NOT influence the simulation, and the same seed SHALL come to the same faces whether or not it is measured.

#### Scenario: Measured and unmeasured
- **WHEN** the same throw is simulated with and without tumble counting
- **THEN** both come to the same faces
