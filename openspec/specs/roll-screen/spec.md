# roll-screen Specification

## Purpose

The roll screen is the full-bleed table where a formula becomes dice waiting on the felt, a shake throws them, and the result is read, with every control kept off the felt until it is wanted. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: The board follows the formula
Whenever the formula reads and fits the table, the dice it asks for SHALL stand on the table as the board, updated as the formula is typed, picked or filled from a saved roll. Putting dice on the board MUST NOT throw them.

#### Scenario: Picker tap
- **WHEN** the player taps the d6 in the dice picker
- **THEN** a d6 is added to the formula and to the board, and nothing is thrown

### Requirement: New dice are dropped over one spot in a stream
Every die added to the board SHALL be released over the middle of the tray, within 1.5 mm of it, and fall under real physics. Several dice added at once SHALL be released in formula order 0.1 s apart; a handful too large to release in 4 s at that pace SHALL be released closer together so it does, never two on one step.

#### Scenario: Three dice added
- **WHEN** a saved roll of 3d6 is put on an empty table
- **THEN** the first d6 is released at once over the middle and the others 0.1 s and 0.2 s later

#### Scenario: Forty dice added
- **WHEN** 40d6 is typed
- **THEN** all forty are released within 4 s, one per step at most

### Requirement: How a board die is released
A board die SHALL be released 60 mm above the felt (above its own radius and below the lid), in a uniformly random orientation, drifting sideways at 40–150 mm/s in a random direction, falling at up to 150 mm/s, and spinning at 9–18 rad/s about a random axis.

#### Scenario: Drift spreads a stream
- **WHEN** several dice are released over the spot one after another
- **THEN** each drifts off in its own direction

### Requirement: Board dice never start inside another
A board die SHALL be lifted straight up over whatever is under the spot at its release. If that would put it through the lid, it SHALL instead be released over the least crowded point of the tray. Every die the player adds SHALL be released.

#### Scenario: Heap under the spot
- **WHEN** a die is released while earlier dice are piled under the spot
- **THEN** it starts above the pile, not inside it

### Requirement: A die waiting its turn is not drawn
A board die SHALL NOT be drawn before its release step and SHALL first appear at the release spot.

#### Scenario: Stream of five
- **WHEN** five dice are added at once
- **THEN** each appears over the spot only when it is released

### Requirement: Board dice interact physically
Dice already on the board SHALL be simulated with the new dice and may be knocked by them. A die still falling when the board changes SHALL keep its pose and speed; a die not yet released SHALL be released again over the spot.

#### Scenario: Tap while a die is falling
- **WHEN** the player taps another die in before the previous one has landed
- **THEN** the falling die carries on from where it was, at the speed it had

### Requirement: An untouched board die does not shiver
A board die that started at rest and moved less than 0.05 mm and turned less than 0.002 rad during a drop SHALL be drawn at exactly its starting pose throughout.

#### Scenario: Die dropped beside a resting die
- **WHEN** a new die lands near a resting die without touching it
- **THEN** the resting die is drawn without any movement

### Requirement: The board is not a roll
Board dice SHALL report poses only: no face is read, scored or recorded, and no correction is applied to a cocked or stacked board die. The board's randomness MUST NOT affect any throw, and a shake SHALL throw every die from its own spawn, not from its board pose.

#### Scenario: Cocked board die
- **WHEN** a board die lands cocked against a wall
- **THEN** it stays as it landed and nothing is read from it

#### Scenario: Board built between two throws
- **WHEN** the same throw is made with and without boards built before it
- **THEN** it comes to the same faces

### Requirement: Every board change is a new drop
Adding a die, removing a die or a capacity rescale SHALL re-simulate the board from the poses currently drawn. Dice SHALL be carried over by what each die is and its drawn size, not by formula position; a rescale SHALL drop every die afresh.

#### Scenario: Group removed
- **GIVEN** the board holds 2d6 and a d20
- **WHEN** the d6 group is removed from the formula
- **THEN** the d20 stays where it was and dice resting on removed dice may fall

### Requirement: Only the latest board is drawn
Only the result of the most recent board request SHALL be drawn; an older result SHALL be discarded. A throw, a new table or a cleared tray SHALL cancel any pending board so it never paints over a roll.

#### Scenario: Fast taps
- **WHEN** the player taps out 8d6 faster than boards are computed
- **THEN** only the board for the latest formula is played

### Requirement: A board that cannot be computed stands still
If a board drop cannot be computed, the app SHALL NOT crash: it SHALL log the failure and stand each moving die straight below where it was, square on the felt, or at the clearest point if a die already stands there.

#### Scenario: Physics unavailable for a board
- **WHEN** the board simulation fails to open
- **THEN** the dice are shown standing on the felt and the app keeps running

### Requirement: A throw replaces the board
A shake that throws SHALL remove the board, including any drop still playing, and throw the dice from their own spawn.

#### Scenario: Shake during a drop
- **GIVEN** board dice are still falling
- **WHEN** the player shakes
- **THEN** the drop stops and the throw starts at once

### Requirement: A board drop is not a roll state
While board dice are falling the screen SHALL stay in the Ready state and say the same as before and after; a shake SHALL never wait for a drop to finish.

#### Scenario: Ready plate during a drop
- **WHEN** a die is falling onto the board
- **THEN** the ready plate is shown unchanged

### Requirement: Controls over the table are plates
Every control drawn over the felt SHALL sit on an opaque plate in the page background colour, without radius or border, with a small shadow and hugging its content.

#### Scenario: Plate on a bright table
- **WHEN** a control is drawn over any table colour
- **THEN** it sits on an opaque plate

### Requirement: Accent never touches the felt
The accent colour SHALL only be drawn on a plate, on the result sheet, or on its own ground: the shake prompt SHALL be an opaque accent fill with on-primary text, and the pick ring SHALL be a 4 dp accent ring inside an 8 dp ring of the page background.

#### Scenario: Green accent on green felt
- **GIVEN** the player chose a green accent and a green table
- **WHEN** a die is picked
- **THEN** its accent ring is bordered by page background on both sides

### Requirement: Dice pull-down at the top
The top-left corner SHALL carry a Dice pull-down. Shut, it SHALL show the word Dice, the number of dice the formula asks for, and a chevron. Open, it SHALL show the picker row, which scrolls sideways, and the set chooser beneath it.

#### Scenario: Shut with 3d6 + 1d20
- **GIVEN** the formula is 3d6 + 1d20
- **WHEN** the dice pull-down is shut
- **THEN** its head reads Dice with a count of 4

### Requirement: Menu button at the top
The menu button SHALL sit at the end of the top row, opposite the dice pull-down.

#### Scenario: Roll screen opens
- **WHEN** the roll screen is shown
- **THEN** the menu button is at the end of the top row

### Requirement: Formula is a tab with a drawer
The formula SHALL NOT be printed on the felt. Under the menu button a tab SHALL show the word Formula and a chevron; pressing it SHALL slide a drawer in from the right edge holding the field (with a × that empties it), the error squiggle, the one-tap fix and the keyboard. Pressing the tab again or the keyboard's Done key SHALL close it.

#### Scenario: Open the formula
- **WHEN** the player presses the Formula tab
- **THEN** the drawer slides in from the right with the field and keyboard

#### Scenario: Empty the field
- **WHEN** the player taps the × in the field
- **THEN** the formula becomes empty, exactly as if deleted by hand

### Requirement: Formula tab marks an unreadable formula
When the formula does not read or asks for more dice than fit, the shut Formula tab SHALL be drawn red and its accessibility state SHALL say "Closed, and the formula does not read". What is wrong SHALL be said inside the drawer.

#### Scenario: Typo behind a shut tab
- **GIVEN** the formula is 3d6 +
- **WHEN** the formula drawer is shut
- **THEN** the tab is red and a screen reader hears that the formula does not read

### Requirement: Only one top menu open
The dice pull-down and the formula drawer SHALL never be open together; opening either SHALL shut the other. Which is open SHALL survive a rotation.

#### Scenario: Open formula while picker is open
- **GIVEN** the dice pull-down is open
- **WHEN** the player opens the formula drawer
- **THEN** the dice pull-down shuts

### Requirement: No plate on an empty tray
When the formula is empty, no plate SHALL be drawn over the felt.

#### Scenario: Empty formula
- **WHEN** the formula field is empty
- **THEN** only the top controls and the bottom pull-up grips are on screen

### Requirement: Ready plate says a shake rolls and what it is worth
In the Ready state a plate across the bottom SHALL say "Shake the phone to roll." and show the lowest and highest the formula can come to and its exact average. A formula too large for the exact distribution SHALL show its range without an average.

#### Scenario: 3d6 ready
- **GIVEN** the formula is 3d6
- **WHEN** the screen is Ready
- **THEN** the plate shows 3 to 18 and an average of 10.5

### Requirement: Expected range shown once
The expected range SHALL be on screen whenever a shake is the next thing to happen and in exactly one place: the ready plate before a throw, the counting plate while dice move, the waiting plates under STILL TO COME, and the result sheet's grip after landing.

#### Scenario: After landing
- **WHEN** a roll settles
- **THEN** the expected range appears in the result sheet's grip and nowhere else

### Requirement: Counting plate while dice are read
While a roll is in the air a plate SHALL show the kicker COUNTING, how many dice have been read of how many, the range the finished roll can still come to (low to high, including the constant offset, with a + on the top when an exploding chain is open) and a progress rule. A screen reader SHALL hear it as one sentence.

#### Scenario: Partway through reading
- **WHEN** 14 of 20 dice have been read
- **THEN** the plate shows 14 of 20 read and the remaining range

### Requirement: Another throw earned plate
When an exploding or rerolling chain has stopped one throw short, the plate SHALL show ANOTHER THROW EARNED, say how many dice were earned and that a shake throws them, and the tray's spoken description SHALL say the same.

#### Scenario: One six on an exploding 4d6
- **WHEN** a die of 4d6! rolls its highest face and the throw stops
- **THEN** the plate says a die earned a throw and to shake to throw it

### Requirement: Throw again plate
When a throw leaves dice that cannot be read (cocked or standing on another), they SHALL stay where they lie and the plate SHALL show THROW AGAIN, how many dice cannot be read, how many of the throw were read, and that a shake throws them again.

#### Scenario: One die cocked
- **WHEN** one of four dice comes to rest cocked
- **THEN** the plate says it cannot be read, that 3 of 4 were read, and to shake to throw it again

### Requirement: Could not settle plate
When a throw gives up on dice that never stopped, the plate SHALL show an alert icon, COULD NOT SETTLE, how many never stopped and how many were read, and a Cancel the roll button, which is the only button on any waiting plate. Cancel the roll SHALL put the roll away with no total and return to Ready.

#### Scenario: Cancel
- **GIVEN** the could-not-settle plate is shown
- **WHEN** the player presses Cancel the roll
- **THEN** the roll is discarded without a total and the screen is Ready

### Requirement: Waiting plates keep the live range
The three waiting plates SHALL show, under a STILL TO COME kicker, the range the roll can still come to, tightened by every die already read. That range SHALL persist until the roll finishes, is cancelled or a fresh throw starts.

#### Scenario: Chain waiting
- **WHEN** a chain is waiting for its earned throw
- **THEN** the plate shows STILL TO COME with the live range

### Requirement: Shake prompt over the tray
While the next shake is owed dice, an accent shake prompt SHALL be shown centred under the top controls saying what it will throw: "Shake to re-throw N dice", "Shake to throw the N earned dice" or "Shake to throw the N picked dice" with how to put a picked die back. It SHALL be a polite live region and stay until the shake.

#### Scenario: Two unread dice
- **WHEN** a throw leaves two dice unread
- **THEN** the prompt reads "Shake to re-throw 2 dice" and a screen reader announces it

### Requirement: A continued roll keeps what it read
When a waiting roll is continued, dice already read SHALL NOT be thrown again; only the remaining dice SHALL be thrown and their faces SHALL count for the dice they replace. Faces read before a throw gave up SHALL be kept.

#### Scenario: Stalled roll continued
- **GIVEN** a throw of 10 dice gave up on 2
- **WHEN** the player shakes
- **THEN** only those 2 are thrown and the 8 read faces still count

### Requirement: Result sheet arrives by itself
When a roll settles, the result sheet SHALL slide up from the bottom edge on its own, showing the total, the breakdown and the expected range.

#### Scenario: Roll lands
- **WHEN** the last die is read
- **THEN** the result sheet rises without any input

### Requirement: Result never leaves the screen
While a result is on screen the sheet SHALL NOT be dismissible. Pushed down, its grip SHALL stay on the bottom edge showing the handle, the total and the expected range. There SHALL be no close button.

#### Scenario: Push the result down
- **WHEN** the player drags the result sheet all the way down
- **THEN** the grip with the total stays visible on the bottom edge

### Requirement: Result sheet handle
A 48 dp tall handle the width of the sheet SHALL toggle the sheet between up and down on a tap. Its accessibility label SHALL say what a tap will do and its state which rest the sheet is in. A tap on the total SHALL NOT move the sheet.

#### Scenario: Tap the handle
- **GIVEN** the result sheet is up
- **WHEN** the player taps the handle
- **THEN** the sheet moves down and its state reads "Pushed down"

### Requirement: Pull-up drag and flick
The grip band SHALL take a drag, clamped between the two rests. On release a flick faster than 1.5 sheet travels per second SHALL settle in its direction; otherwise the nearer rest SHALL win. A sheet no taller than its grip SHALL stay up.

#### Scenario: Flick down from near the top
- **WHEN** the player flicks the sheet down quickly after moving it only slightly
- **THEN** the sheet settles down

### Requirement: Actions on the result
See the odds and Save as roll SHALL be offered at the foot of the result breakdown, and only once the dice have landed. See the odds SHALL open the outcome graph with the formula and the total; Save as roll SHALL open the saved-roll editor with the formula. Neither SHALL change the roll.

#### Scenario: Ready state
- **WHEN** the screen is Ready
- **THEN** neither See the odds nor Save as roll is offered on the roll screen

### Requirement: Subtotal not repeated
A group subtotal SHALL be drawn in the breakdown unless it equals the whole result of a single-group formula with nothing added.

#### Scenario: Formula 1d20
- **WHEN** 1d20 settles
- **THEN** the total is drawn once and no separate subtotal is printed

### Requirement: Rounding rescoring
When the formula divides, the result sheet SHALL offer Down, Nearest and Up rounding for that throw; choosing one SHALL rescore the result from the landed dice without moving any die.

#### Scenario: Round up
- **GIVEN** a settled roll of 3d6 / 2
- **WHEN** the player chooses Up
- **THEN** the total is recomputed rounding up and no die moves

### Requirement: Later-pass dice are not marked
When a roll needed further passes, the table SHALL show only the last pass's dice without any pass marking; earlier dice SHALL be listed in the result sheet.

#### Scenario: Chain of passes
- **WHEN** a roll settles after three passes
- **THEN** the tray shows the last pass's dice unmarked and the breakdown lists all of them

### Requirement: Six and nine are dotted
On dice on the felt, the numerals 6 and 9 (where ambiguous) SHALL carry a trailing dot, and the label SHALL be sized with the dot included. Numbers set upright in the result sheet SHALL NOT be dotted.

#### Scenario: d6 face
- **WHEN** a d6 shows its six face on the felt
- **THEN** it reads 6. with a trailing dot

### Requirement: Saved rolls pull-up
The saved rolls SHALL be a pull-up starting parked, showing a grip labelled SAVED ROLLS, and SHALL NOT rise by themselves. A tap on a saved roll SHALL fill the formula and wait for a shake.

#### Scenario: Open the strip
- **WHEN** the player pulls up the SAVED ROLLS grip
- **THEN** the strip of saved rolls comes out

### Requirement: Two pull-ups share the bottom edge
The result sheet and the saved rolls SHALL never both be up; opening either SHALL park the other, and a result that lands SHALL park the saved rolls. Parked grips SHALL stack, the result's on the edge and the saved rolls' above it. Putting a result away SHALL NOT reopen the saved rolls.

#### Scenario: Result lands while saved rolls are up
- **GIVEN** the saved rolls are up
- **WHEN** a roll settles
- **THEN** the saved rolls are parked and the result sheet rises

### Requirement: Plates sit above a parked sheet
The plates and grips above the bottom edge SHALL be lifted by the parked height of the sheets so they are not covered by a parked sheet; an up sheet SHALL cover them.

#### Scenario: Result parked
- **WHEN** the result sheet is pushed down
- **THEN** the saved rolls' grip and plates sit above its grip

### Requirement: Preparing the dice plate
While a dice or table material is being compiled, a plate SHALL stand in the middle of the tray naming what is prepared (the dice, the translucent dice, the glowing dice, the table), saying the shaders are being compiled once after an install or update, with a filling progress rule and "About N seconds left".

#### Scenario: First launch after install
- **WHEN** the opaque dice material compiles on first launch
- **THEN** the plate "Preparing the dice" with a bar and seconds left is shown until it finishes

### Requirement: Compile estimate errs slow
The bar SHALL estimate progress from the time this phone last took for the same material, SHALL stop at 95 % until the compile finishes, and the plate SHALL disappear when it does. The seconds SHALL be rounded up, and "Almost done" SHALL replace them once the estimate is spent.

#### Scenario: Slower than last time
- **WHEN** a compile takes longer than its estimate
- **THEN** the bar waits at 95 % and the text reads "Almost done"

### Requirement: Compile times remembered across updates
Each finished compile SHALL replace its material's remembered time, kept where an app update does not erase it. Unknown materials SHALL default to measured reference figures; unreadable entries SHALL fall back to defaults; times under 0.1 s or over two minutes SHALL NOT be learnt.

#### Scenario: After an update
- **WHEN** the app is updated and the material recompiles
- **THEN** the estimate uses the time this phone took before the update

### Requirement: No preparing plate without a compile
The preparing plate SHALL NOT appear when materials load from the cache, and SHALL never appear in power-saving mode.

#### Scenario: Normal start
- **WHEN** the roll screen opens with materials already cached
- **THEN** no preparing plate is shown

### Requirement: Preparing plate does not block
The preparing plate SHALL sit over the tray and under every control and take no touch. A screen reader SHALL hear its title and sentence once as a polite live region; the bar SHALL be a progress bar in whole per cent and SHALL NOT announce itself.

#### Scenario: Menu during compile
- **WHEN** the player taps the menu button while the plate is shown
- **THEN** the menu opens

### Requirement: A throw clears the top
A shake that throws SHALL shut any open top menu and fold the Formula tab into the shut Dice head, leaving the Dice head and the menu button. Opening the dice pull-down SHALL bring the tab back until the next throw. The folded head SHALL be announced as "Open the dice and the formula". A shake that throws nothing SHALL leave the top unchanged.

#### Scenario: Throw with formula drawer open
- **GIVEN** the formula drawer is open
- **WHEN** the player shakes and dice are thrown
- **THEN** the drawer shuts and the Formula tab is folded away

### Requirement: Double tap clears the table
A double tap on the tray SHALL slide every pull-down, pull-up and edge tab off screen, and the next double tap SHALL restore each exactly as it was. The waiting plate (dropped to the bottom edge), its announcement, pick rings and the debug overlay SHALL stay.

#### Scenario: Clear and restore
- **GIVEN** the dice pull-down is open and the result is parked
- **WHEN** the player double-taps the tray twice
- **THEN** the controls vanish after the first and return open and parked after the second

### Requirement: A throw restores cleared controls
A shake that throws while the table is cleared SHALL bring the controls back, with the top folded.

#### Scenario: Throw on a cleared table
- **GIVEN** the controls are cleared
- **WHEN** a shake throws dice
- **THEN** the controls return with the Formula tab folded

### Requirement: A double tap is never a pick
A single tap on the tray SHALL only act after the platform double-tap timeout (300 ms) has passed without a second tap.

#### Scenario: Double tap on a die
- **WHEN** the player double-taps on a settled die
- **THEN** the die is not picked and the controls are cleared

### Requirement: Accessibility action for clearing
The tray SHALL carry one custom accessibility action, "Hide the controls", which reads "Show the controls" while they are hidden. It SHALL NOT throw.

#### Scenario: TalkBack hides the controls
- **WHEN** a TalkBack user activates "Hide the controls"
- **THEN** the controls slide off and the action becomes "Show the controls"

### Requirement: Tray spoken description
The tray SHALL carry a spoken description of what is on it: empty, how many dice are ready or rolling, how many cannot be read or would not settle, the earned throw, or the total with any picked dice, and no action that throws.

#### Scenario: Ready
- **WHEN** a screen reader focuses the tray with 3 dice ready
- **THEN** it hears "Dice tray, 3 dice ready to throw"

### Requirement: Camera moves without changing the roll
Pinch and two-finger drag on the tray SHALL move the camera only and SHALL NOT change any roll state.

#### Scenario: Pinch while rolling
- **WHEN** the player pinches during a roll
- **THEN** the view zooms and the roll is unaffected

### Requirement: Typing is accepted in every state
The formula field SHALL accept edits in every state, including while dice are in the air. An edit during a roll SHALL abandon it: the dice finish tumbling on screen but their result SHALL be discarded and never shown.

#### Scenario: Edit mid-roll
- **GIVEN** dice are in the air
- **WHEN** the player changes the formula
- **THEN** no result sheet appears for that throw

### Requirement: What a shake does in each state
A shake SHALL throw nothing when the formula is empty, does not read or does not fit; SHALL throw the formula when Ready, or when Settled with no die picked up; and SHALL continue the roll when it waits on a shake.

#### Scenario: Shake on an invalid formula
- **GIVEN** the formula does not read
- **WHEN** the player shakes
- **THEN** nothing is thrown and the top controls are unchanged

### Requirement: Picker tap writes the formula
A tap on a die in the picker SHALL add one die to the formula: counting up an existing plain group of that die, or writing a new group in front of the first plain number. The edit SHALL behave exactly like typing, including revalidation and abandoning a throw in the air.

#### Scenario: Count up
- **GIVEN** the formula is 1d6
- **WHEN** the player taps the d6
- **THEN** the formula becomes 2d6

#### Scenario: New group before a constant
- **GIVEN** the formula is 3d6 - 4
- **WHEN** the player taps the d20
- **THEN** the formula becomes 3d6 + 1d20 - 4

### Requirement: Picker long press removes a die
A long press on a picker die SHALL remove one die from its group and remove the group when it was the last; with nothing to remove it SHALL do nothing. The remaining board dice SHALL stay where they stand.

#### Scenario: Remove the last
- **GIVEN** the formula is 3d6 + 1d20
- **WHEN** the player long-presses the d20
- **THEN** the formula becomes 3d6

### Requirement: Picker badges count plain top-level groups
A picker die SHALL show a count badge only for a group added at the top level with no modifiers; dice in brackets, subtracted dice and modified groups SHALL NOT be counted or changed by the picker.

#### Scenario: Keep-drop group
- **GIVEN** the formula is 4d6dl1
- **WHEN** the picker row is shown
- **THEN** the d6 shows no badge and a long press does not change the group

### Requirement: Picker edits leave the rest of the formula as written
Picker edits SHALL be spliced into the text, keeping modifiers, brackets, set references and a trailing label exactly as typed; only spacing around top-level plus and minus SHALL be normalised. A formula that does not parse SHALL show no badges and SHALL NOT be added to.

#### Scenario: Label kept
- **GIVEN** the formula is 2d6 [Fire]
- **WHEN** the player taps the d6
- **THEN** the formula becomes 3d6 [Fire]

### Requirement: Picker row content
The row SHALL offer every die the selected set defines: the standard dice first, then the set's own dice in file order, each drawn as its solid with its id. A set's own die SHALL be written braced, except one whose id plain notation names exactly; a set's own d100 SHALL be braced.

#### Scenario: Set's own die from the default set
- **WHEN** the player taps the default set's skull-d6
- **THEN** the formula gains 1{skull-d6}

### Requirement: Set chooser in the dice pull-down
When a second dice set is installed, a set chooser SHALL appear under the picker row. A die from a non-default set SHALL be written with the set's prefix; a die from the default set SHALL be written bare. Changing the chooser SHALL NOT alter the formula.

#### Scenario: Borrowed d20
- **GIVEN** the chooser is on the non-default set brass
- **WHEN** the player taps the d20
- **THEN** the formula gains brass:1d20

### Requirement: First-launch welcome
A new install SHALL show a welcome over the whole tray once, with four ways forward: put a d20 on the table (types 1d20 and dismisses), just show the tray, import saved rolls, and add a dice set. Importing or adding sets SHALL NOT dismiss it. It SHALL count installed dice sets, saved rolls and sessions. Its dismissal SHALL be remembered.

#### Scenario: Put a d20 on the table
- **WHEN** the player chooses "Put a d20 on the table"
- **THEN** the formula becomes 1d20, the welcome goes and nothing is thrown

#### Scenario: Second launch
- **GIVEN** the welcome has been dismissed
- **WHEN** the app is opened again
- **THEN** the welcome is not shown

### Requirement: Leaving the screen ends the visit
Leaving the roll screen SHALL release its roll and tray; a roll in the air when the player leaves SHALL NOT report a result or reach the history, and returning SHALL build the screen afresh.

#### Scenario: Back out mid-roll
- **WHEN** the player leaves the roll screen while dice are in the air
- **THEN** no result for that throw is recorded
