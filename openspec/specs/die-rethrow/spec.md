# die-rethrow Specification

## Purpose

Let a player pick up dice from a finished roll with a finger and throw them again with a shake, as at a real table, while keeping every throw visible, simulated, counted and recorded so the feature can never become an invisible hand. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: The finger picks, the shake throws
A one-finger tap on the tray SHALL be used only to pick dice up or put them back; a tap MUST NOT start a roll or throw a die. Picked dice SHALL be thrown only by the player's next shake.

#### Scenario: Tap on a die
- **WHEN** the player taps a die under a total
- **THEN** the die is picked and nothing is thrown until the player shakes

#### Scenario: Tap on an empty tray
- **WHEN** the player taps the tray with no roll on it
- **THEN** no roll starts

### Requirement: Picking needs a total
Dice SHALL be pickable only once the roll has a total. While dice are in the air, while a throw waits for unread or unsettled dice to be thrown again, or with no roll on screen, a tap on a die SHALL do nothing.

#### Scenario: Roll waiting on a cocked die
- **WHEN** a throw has left a die cocked and the player taps another die
- **THEN** nothing is picked, and the next shake throws the cocked die

### Requirement: What counts as a tap
A tap SHALL be one finger going down and up within the touch slop, before a long press would fire, and confirmed only once the double-tap timeout has passed without a second tap. A double tap, a finger that wanders, a finger held down, and any gesture a second finger joins SHALL NOT pick.

#### Scenario: Double tap
- **WHEN** the player taps a die twice in quick succession
- **THEN** no die is picked and the double tap's own action happens instead

#### Scenario: Single tap
- **WHEN** the player taps a die once and lifts the finger
- **THEN** the pick shows after the double-tap timeout, about 300 ms later

### Requirement: Which die the finger is on
The die tapped SHALL be found by casting a ray from the camera through the touch point, as the picture was drawn (including zoom and lean), against a sphere around each die on the table at the scale it was thrown; the die nearest the camera wins. A tap that hits no die SHALL do nothing.

#### Scenario: Two dice in line
- **WHEN** the ray passes through two dice
- **THEN** the die nearer the camera is the one picked

#### Scenario: Bare floor
- **WHEN** the player taps the floor between dice
- **THEN** nothing is picked

### Requirement: Which dice may be thrown again
A die SHALL be pickable only if its group in the formula neither explodes (`!`) nor rerolls (`r n`). Every die of any other group SHALL be pickable, including dice a keep or drop modifier left out of the total. A die a chain added is never pickable.

#### Scenario: Exploding group
- **WHEN** the roll is `8d6!` and the player taps one of its dice
- **THEN** nothing is picked

#### Scenario: Dropped die
- **WHEN** the roll is `4d6dl1` and the player taps the dropped die
- **THEN** that die is picked

### Requirement: Only the newest throw of a die is pickable
A die that has already been thrown again SHALL lie struck through and SHALL NOT be pickable; only the most recent throw of that die can be picked again.

#### Scenario: Tapping the replaced die
- **WHEN** the player taps the earlier die of a pair where one replaced the other
- **THEN** nothing is picked

### Requirement: A second tap puts a die back
Tapping a picked die again SHALL un-pick it.

#### Scenario: Changing one's mind
- **WHEN** the player taps a ringed die
- **THEN** its ring disappears and the next shake will not throw it

### Requirement: Picks are bounded by clear floor
A pick SHALL be refused if the tray has no clear floor left to drop one more die into, counting the dice already picked, or if the tray would then hold more than 100 dice. A refused tap SHALL change nothing.

#### Scenario: Crowded tray
- **WHEN** the clear floor can take only the dice already picked and the player taps another
- **THEN** the tap is refused and the picked set is unchanged

### Requirement: Picking moves nothing
A picked die SHALL stay exactly where it lies. Picking SHALL draw a ring around the die and show a prompt over the tray, "Shake to throw the N picked dice" with "Tap a ringed die again to put it back" beneath, announced to screen readers as it changes; the tray's spoken description SHALL include the count. The prompt goes with the shake.

#### Scenario: Two dice picked
- **WHEN** the player has picked two dice
- **THEN** both stay in place with rings, and the prompt reads "Shake to throw the 2 picked dice"

### Requirement: The shake throws the picked dice only
A shake with dice picked SHALL throw those dice and only those. A shake with nothing picked SHALL throw the whole roll again as a new roll.

#### Scenario: Shake with one pick
- **WHEN** one die of `3d6` is picked and the player shakes
- **THEN** a single new d6 is thrown and the other two dice do not move

#### Scenario: Shake with no picks
- **WHEN** a roll has a total, nothing is picked, and the player shakes
- **THEN** the whole formula is rolled again

### Requirement: A throw by hand is an ordinary simulated throw
The new dice SHALL be simulated in a world of their own containing none of the settled dice, dropped into the clearest floor. Every die still on the table, the picked ones included, SHALL be drawn where it lies, avoided, and never moved. The throw SHALL be seeded from the roll's seed and the count of hand throws so the roll replays exactly. Its faces come from the simulation alone.

#### Scenario: Throwing a picked die
- **WHEN** the player throws a picked die
- **THEN** the new die lands beside the old one, which has not moved

### Requirement: Cocked dice of a throw by hand wait
A die thrown by hand that lands unreadable SHALL wait for a shake like any unread die, and the roll SHALL NOT be rescored until every die of that throw is read.

#### Scenario: Hand-thrown die lands cocked
- **WHEN** a picked die is thrown and lands cocked
- **THEN** the screen asks for a shake to re-throw it and shows no new total until it is read

### Requirement: The old face stays in the breakdown
The face a picked die showed SHALL stay in the breakdown, struck through and not counted, in front of the face that replaced it, and the replacement SHALL be marked as rerolled, the same way a reroll modifier shows. Each earlier face of a die is kept, oldest first.

#### Scenario: Die thrown three times
- **WHEN** a d6 shows 6, is thrown again to 6, and again to 4
- **THEN** the breakdown shows 6 and 6 struck through, then 4

### Requirement: The roll is rescored, not re-rolled
When the new dice are read, their faces SHALL replace the old ones and the whole roll SHALL be scored again from the beginning. Faces of dice that were not thrown again MUST NOT change.

#### Scenario: Keep-highest after a re-throw
- **WHEN** the dropped die of `4d6dl1` is thrown again and comes up high
- **THEN** keep and drop are recomputed from the current faces and the total updates

### Requirement: Every throw is counted in statistics
Every throw a die actually made SHALL be counted in statistics: the replaced faces stay counted, and a throw by hand counts only the dice thrown again, once more each.

#### Scenario: Four throws of one die
- **WHEN** a d6 lands 6, 6, 6 and 4 through three throws by hand
- **THEN** the d6's statistics include four readings from that roll

### Requirement: One history row per roll
A roll SHALL be written to history when it first lands; each throw by hand SHALL amend that same row with the new total and breakdown rather than add a new one.

#### Scenario: Re-throw after recording
- **WHEN** a roll is recorded and the player then throws one of its dice again
- **THEN** history still holds one row for the roll, with the new total

### Requirement: Re-throwing is not limited
The app SHALL NOT limit how many times a player throws a pickable die again; every such throw is visible in the breakdown and counted in statistics.

#### Scenario: Throwing until satisfied
- **WHEN** the player throws the same die five times
- **THEN** each throw is simulated, shown and counted
