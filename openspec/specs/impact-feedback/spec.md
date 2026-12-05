# impact-feedback Specification

## Purpose

Impact feedback makes a roll read as dice by giving back a haptic tick and a table-specific sound each time a die really hits something. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Impacts are a reading, never an input
An impact SHALL record the step, the die, what it struck, how hard and the die's size at the throw's scale. Impacts MUST NOT influence the simulation: the same throw SHALL come to the same faces whether or not impacts are recorded, felt or heard.

#### Scenario: Same seed with and without feedback
- **GIVEN** the same throw is simulated once with haptics and sound on and once with both off
- **WHEN** both rolls finish
- **THEN** they come to the same faces on the same steps

### Requirement: Only a real hit is an impact
A change in a die's speed between two steps SHALL count as an impact only by the part gravity cannot explain, with an allowance of twice the step's gravity (about 163 mm/s under ordinary gravity). A die sliding on the felt and a die at rest MUST NOT produce impacts.

#### Scenario: Die sliding
- **WHEN** a die slides across the felt and slows by friction alone
- **THEN** no impact is reported for it

#### Scenario: Die at rest
- **WHEN** a die is at rest
- **THEN** no impact is reported for it

#### Scenario: Die lands
- **WHEN** a die falls onto the floor and loses speed by more than the allowance
- **THEN** an impact against the floor is reported

### Requirement: A shake raises the bar
The allowance SHALL be measured against the gravity of the step including the hand's acceleration, so that under a hard shake only real slams are reported (about 830 mm/s under a four-gravity shake).

#### Scenario: Dice under a hard shake
- **GIVEN** the phone is shaken at about four gravities
- **WHEN** a die changes speed by less than about 830 mm/s in a step
- **THEN** no impact is reported for it

### Requirement: What a die struck
Each impact SHALL name what the die struck: a wall, the floor, or another die. Another die SHALL be named when the die touches nothing the tray owns and has just lost speed.

#### Scenario: Two dice collide in the air
- **WHEN** a die touching no wall or floor loses speed beyond the allowance
- **THEN** the impact is reported as against another die

### Requirement: One landing is one event
After reporting an impact, a die SHALL report no further impact for the next six simulation steps.

#### Scenario: Bouncing contact
- **WHEN** a die is in contact on several consecutive steps after hitting the floor
- **THEN** only one impact is reported for those six steps

### Requirement: Bounded impact record
A roll SHALL record at most 4,096 impacts; further impacts in that roll are not recorded.

#### Scenario: Runaway roll
- **WHEN** a roll produces more than 4,096 impacts
- **THEN** the record stops at 4,096

### Requirement: Nothing recorded when both outputs are off
When both haptics and sound are off, a roll SHALL record no impacts at all.

#### Scenario: Both switched off
- **GIVEN** haptics and sound are both off
- **WHEN** a roll runs
- **THEN** no impacts are recorded

### Requirement: Haptics and sound settings
Settings SHALL offer two independent switches, "Feel the dice land" for haptics and "Hear the dice land" for sound, both on by default. They SHALL be read when the roll screen opens.

#### Scenario: Fresh install
- **WHEN** the app is opened for the first time
- **THEN** both haptics and sound are on

#### Scenario: Only sound off
- **GIVEN** sound is off and haptics are on
- **WHEN** a die lands
- **THEN** a tick is felt and no sound is played

### Requirement: Watched tray plays impacts as they happen
On a rendered tray each frame SHALL hand over the impacts produced by the steps it just took, and they SHALL be played at once.

#### Scenario: Die lands on screen
- **WHEN** a die hits the floor on a rendered tray
- **THEN** its tick and sound play in the frame that drew the hit

### Requirement: Power-saving mode plays impacts after the throw
In power-saving mode the whole impact list SHALL be played once the dice have stopped, spread across about one second, through the same playback rules as a rendered tray.

#### Scenario: Power-saving throw lands
- **GIVEN** power-saving mode is on and sound is on
- **WHEN** the throw finishes
- **THEN** its impacts play spread across about one second

### Requirement: Thinning to the hardest impact
Playback SHALL allow at most one cue per 45 ms; where several impacts fall in that window, the hardest SHALL be the one played.

#### Scenario: A hundred dice land together
- **WHEN** many impacts occur within 45 ms
- **THEN** one cue is played for them, the hardest

### Requirement: A haptic tick, never a buzz
Each haptic cue SHALL be a single short vibration lasting from 8 ms for the faintest impact worth feeling to 22 ms for the hardest, with amplitude rising on the same curve.

#### Scenario: Hard landing
- **WHEN** a die lands very hard
- **THEN** the tick lasts about 22 ms at full amplitude

#### Scenario: Faint landing
- **WHEN** a die lands at the faintest strength worth feeling
- **THEN** the tick lasts about 8 ms at low amplitude

### Requirement: The system haptic setting governs
Haptic cues SHALL be issued as touch feedback, so the phone's own haptic-feedback switch suppresses them without the app checking it.

#### Scenario: System haptics off
- **GIVEN** the phone's touch haptic feedback is turned off
- **WHEN** a die lands with the app's haptics on
- **THEN** no vibration is felt

### Requirement: Haptics degrade rather than fail
On a phone with no vibrator every tick SHALL be a no-op; on a phone without amplitude control the system's standard tick effect SHALL be used instead.

#### Scenario: No vibrator
- **WHEN** a die lands on a device without a vibrator
- **THEN** nothing is felt and the roll carries on normally

### Requirement: Vibrate permission is install-time only
The app SHALL declare the vibrate permission, which is granted at install, and SHALL NOT ask the player for any permission at runtime for haptics.

#### Scenario: First haptic tick
- **WHEN** the first die lands on a new install
- **THEN** no permission prompt is shown

### Requirement: Five table sound presets
Impact sounds SHALL come from five presets a table can name — felt, wood, glass, stone and plastic. Tables SHALL NOT ship audio files.

#### Scenario: Table names glass
- **GIVEN** the selected table names the glass sound
- **WHEN** a die hits the floor
- **THEN** the glass impact sound plays

### Requirement: Sounds are generated, not decoded
The preset sounds SHALL be synthesised in the app as 16-bit mono PCM and played without any audio decoder. The same preset SHALL sound the same on every launch and every phone.

#### Scenario: Two phones
- **WHEN** the same impact is played on two different phones
- **THEN** the same samples are produced

### Requirement: Preset character
Each preset SHALL be a short burst of ringing and noise defined by a base frequency, a decay time, a noise share and an inharmonic second partial. Felt SHALL be mostly noise and die away fastest; glass SHALL be mostly ring and last about four times as long.

#### Scenario: Felt against glass
- **WHEN** the felt and glass impact sounds are compared
- **THEN** felt is noisy and short and glass rings and lasts longer

### Requirement: Pitch tracks die size and impact strength
An impact's pitch SHALL rise in inverse proportion to the die's size at its thrown scale, and rise a little with the strength of the hit; volume SHALL rise with strength. The pitch SHALL be clamped to one octave either way.

#### Scenario: Small die against large die
- **WHEN** a die shrunk by the capacity rule and a 25 mm d20 hit the floor equally hard
- **THEN** the shrunk die sounds higher

### Requirement: Dice hitting dice sound like plastic
An impact of a die against another die SHALL use the plastic preset whatever the table; every other impact SHALL use the table's preset.

#### Scenario: Die strikes die on a wood table
- **GIVEN** the table names the wood sound
- **WHEN** two dice collide
- **THEN** the plastic sound plays

### Requirement: Limited voices
Each sound SHALL have a pool of three voices, played round-robin; a new impact beyond three SHALL cut the oldest sound short.

#### Scenario: Four quick impacts
- **WHEN** four impacts on the table's sound are cued in quick succession
- **THEN** the first sound is cut off to play the fourth

### Requirement: No audio device is not a crash
When the audio device cannot provide a track, impact sounds SHALL be silently skipped and the roll SHALL continue.

#### Scenario: Audio unavailable
- **WHEN** the audio system refuses to create a track
- **THEN** the roll completes without impact sounds and without an error
