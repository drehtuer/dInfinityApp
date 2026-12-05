# roll-physics Specification

## Purpose

Decide every roll by a deterministic rigid-body simulation of dice in a fixed tray, read each die's number from the face that comes to rest pointing up, and never let anything but that simulation decide or alter a result. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: The physics result is the roll
Every die value in every mode SHALL be the face the simulated die came to rest on. No random number generator, lookup or shortcut outside the simulation MAY decide, bias or replace a die's value, including for dice added by explosions, rerolls or re-throws.

#### Scenario: Exploding die
- **WHEN** a die of `8d6!` shows a six and earns another die
- **THEN** the added die's value is the face its own simulated throw comes to rest on
- **AND** no code path picks a number for it

#### Scenario: Power-saving mode
- **WHEN** a roll is made in power-saving mode
- **THEN** its faces come from the same simulation, stepped without a renderer

### Requirement: Rendering and feedback are passive observers
Drawing a roll and playing its impacts SHALL be read-only views of the simulation. Turning the renderer or the impact feedback on or off MUST NOT change the steps taken, their order, or any face read.

#### Scenario: Renderer off
- **WHEN** the same throw is simulated once with a renderer attached and once without
- **THEN** both produce the same faces after the same number of steps

### Requirement: Shared coordinate system
The tray, the solver and the renderer SHALL share one right-handed coordinate system: +z is up, the tray's long side runs along +x and its short side along +y, and the origin is the middle of the floor. On screen +x points up and +y points left. Distances above the physics bridge are in millimetres. "Up" for face reading, face order and texture orientation is +z.

#### Scenario: Die drawn as it landed
- **WHEN** the renderer draws a die from the transform the simulation reports
- **THEN** the face drawn on top is the face the simulation reads as up, with no axis flipped in between

### Requirement: Fixed tray geometry
The tray SHALL be a fixed rectangular box whose floor matches the visible screen area. Its collision geometry MUST NOT change between tables; only textures, colours, material and sound profile are exchangeable. Collision walls SHALL reach an invisible ceiling above the drawn rim, and the rounded corners SHALL be flat-faced fillets (six wedges per quarter) exactly where the tray mesh draws them.

#### Scenario: Swapping tables
- **WHEN** the player chooses a different table look
- **THEN** the collision box, walls, ceiling and corner fillets are unchanged

#### Scenario: Die thrown high
- **WHEN** a die rises above the drawn rim of the tray
- **THEN** it still collides with the walls and cannot leave the tray

### Requirement: The tray stays horizontal
The phone's orientation SHALL NOT tilt the tray. Gravity in the tray is straight down (−z) except for the per-step drive a shake applies while a hand is throwing the dice.

#### Scenario: Phone held tilted
- **WHEN** the phone is held tilted while dice settle after the hand has let go
- **THEN** gravity in the tray stays straight down and the dice do not slide towards the low side

### Requirement: Capacity is decided before any body exists
Whether a roll fits on the table, and the scale its dice are shrunk to, SHALL be decided before any physics body is created. A roll whose dice would have to shrink below the minimum scale, or that needs more than 100 dice in the tray, SHALL be refused with no simulation started.

#### Scenario: Too many dice
- **WHEN** a formula asks for more dice than the table can hold
- **THEN** the roll is refused and no physics body is created

#### Scenario: Many dice that fit
- **WHEN** a formula asks for many dice that fit only when shrunk within the minimum scale
- **THEN** the dice are thrown at the reduced scale

### Requirement: Dice are convex catalogue solids
Every die SHALL be simulated as a convex rigid body of one of the eight catalogue shapes. A dice set MAY change a die's size, material, face values and artwork but MUST NOT change its geometry.

#### Scenario: Set with custom d20
- **WHEN** an installed set defines a d20 with its own size and artwork
- **THEN** the body simulated is the catalogue icosahedron at that size

### Requirement: Mass and default material
A die's mass SHALL be uniform density over its hull volume, with the inertia tensor taken from the hull. The defaults SHALL be a 16 mm size, density 1.2 g/cm³, restitution 0.55 and friction 0.5. A set MAY set these per die; values outside the allowed ranges (size 8–40 mm, density 0.5–8, restitution 0–0.8, friction 0.1–1.0) SHALL be clamped, and non-finite values fall back to the default.

#### Scenario: Set asks for out-of-range restitution
- **WHEN** a set gives a die restitution 1.5
- **THEN** the die is simulated with restitution 0.8

#### Scenario: Die with no material values
- **WHEN** a die gives no material values
- **THEN** it is simulated at 16 mm, density 1.2, restitution 0.55 and friction 0.5

### Requirement: Contact combination
For a contact between two bodies the restitution used SHALL be the larger of the two and the friction the geometric mean of the two. Restitution SHALL NOT be applied to contacts closing slower than 10 mm/s.

#### Scenario: Die on a bouncy table
- **WHEN** a die with restitution 0.55 lands on a table with restitution 0.2
- **THEN** the contact uses restitution 0.55

### Requirement: Tray friction exceeds dice-on-dice friction
The default table SHALL have friction 0.6 and restitution 0.2, so that with default dice the floor and walls grip more than one die grips another and a pile spreads rather than stacks.

#### Scenario: Default table and dice
- **WHEN** default dice are thrown on the default table
- **THEN** die-on-floor friction is higher than die-on-die friction

### Requirement: Rounded edges
Every die SHALL collide with rounded edges and corners whose radius is a share of the die's nominal size: 3 % by default, and what the set asks for between 1.5 % and 6 % otherwise, clamped to that range. The radius SHALL be taken from the nominal size, not the size the capacity rule shrank the die to. The renderer SHALL draw the same rounding.

#### Scenario: Default rounding
- **WHEN** a 16 mm die with no rounding set is thrown
- **THEN** its edges are rounded by 0.48 mm

#### Scenario: Shrunk die
- **WHEN** a die is thrown at half scale by the capacity rule
- **THEN** its rounding radius in millimetres is the same as at full scale

### Requirement: Fixed timestep
The world SHALL only ever be advanced by fixed steps of 1/120 s. Every time threshold of a roll SHALL be counted in whole steps, not accumulated seconds.

#### Scenario: Slow device
- **WHEN** a frame takes longer than usual
- **THEN** the world is advanced by whole 1/120 s steps and never by the frame's measured duration

### Requirement: Rolls are seeded and replayable
Every roll SHALL be seeded, and the seed together with every input that drove it (the shake as it arrived, step by step) SHALL be recorded with the throw so that it replays exactly. Rolls the app starts SHALL be seeded from a cryptographically secure source.

#### Scenario: Replay
- **WHEN** a throw is replayed from its recorded seed and shake samples
- **THEN** every die comes to rest on the same face after the same number of steps

### Requirement: Seeds are stirred
Every random stream used in a roll SHALL be derived from the seed through a SplitMix64 finaliser, so that seeds differing only in low bits give independent streams. The extra throws of a roll (a chain's added die, a pass of unread dice, a throw by hand) SHALL each have a seed derived for its own purpose from the roll's seed and its count.

#### Scenario: Consecutive seeds
- **WHEN** throws are seeded 0, 1, 2 and so on
- **THEN** their starting orientations are as independent as unrelated random seeds

#### Scenario: Explosion and re-throw in one roll
- **WHEN** a roll needs both its first added die and its first pass of unread dice
- **THEN** the two throws get different seeds

### Requirement: Cross-device determinism
Given the same seed and inputs, the simulation SHALL produce the same steps and faces on every device and in every mode. No wall-clock time MAY take part in any simulation decision, the engine SHALL run in its cross-platform deterministic configuration on a single thread, and everything computed before the engine (spawn orientations, spins, hull vertices, the face-reading threshold) SHALL use strict, platform-independent maths.

#### Scenario: Two devices
- **WHEN** the same throw is simulated on the emulator and on the phone
- **THEN** both report identical faces, steps to rest and re-throws

### Requirement: Golden cases
A fixed list of recorded (seed, formula, input) cases SHALL reproduce exactly. A JVM check on every CI build SHALL assert a digest of everything handed to the engine (resolved dice, scale, starting placements, hulls, per-step gravity); a device check SHALL assert the same digest and the engine's results (faces, steps to rest, corrections, re-throws). Any difference fails; re-recording is a deliberate, reviewed change.

#### Scenario: Physics change moves a roll
- **WHEN** a change alters the face or step count of a golden case
- **THEN** the golden check fails until the cases are deliberately re-recorded

### Requirement: Watched rolls are paced
A roll shown on screen and not driven by a hand SHALL be presented at 0.4 seconds of simulated time per second of real time. Pacing SHALL only decide when steps are taken; the seed, steps, their order and the faces MUST be identical at any pace. Sound, haptics and the result follow the simulated steps.

#### Scenario: Watching a single die
- **WHEN** `1d20` is thrown and settles after about 0.8 s of simulated time
- **THEN** it is shown over about two seconds of real time and lands on the same face it would unpaced

### Requirement: Pacing ends after three simulated seconds
Once a pass has run for 3 s of simulated time (360 steps), it SHALL be shown at real speed for the rest of the pass.

#### Scenario: A roll that will not land
- **WHEN** a pass is still running after 360 steps
- **THEN** each further frame is worth its full real time

### Requirement: A big roll's tail is quickened
For a roll of at least 10 dice the pace SHALL follow the share of dice still unread: 0.4 while a quarter or more are unread, real speed once a tenth or fewer are, and linear in between. The pace MUST NOT exceed real speed. Rolls of fewer than 10 dice are paced at 0.4 to their last die.

#### Scenario: Few dice left moving
- **WHEN** 100 dice are thrown and 8 are still unread
- **THEN** the roll is shown at real speed

#### Scenario: Small roll
- **WHEN** `3d6` is thrown and one die is still moving
- **THEN** the roll is still shown at 0.4

### Requirement: Pace eases in after the hand lets go
When a hand stops driving a roll, the pace SHALL ease from real speed down to its target over 36 steps along a smoothstep curve, rather than switching in one frame.

#### Scenario: Release
- **WHEN** the shake ends and the dice fly on unaided
- **THEN** the presentation slows gradually over the next 36 steps with no abrupt change

### Requirement: Driven rolls are never paced
While a hand is throwing the dice, every frame SHALL be worth its full real time. The test for "driven" SHALL be the same one that keeps a roll from ending while it is shaken.

#### Scenario: Shaking the phone
- **WHEN** the player is shaking the phone with dice in the tray
- **THEN** the dice respond at real speed

### Requirement: Only watched rolls are paced
Pacing SHALL be applied only where a frame's real time becomes simulated time. A roll with no frame clock (power-saving mode, headless runs) SHALL never be paced.

#### Scenario: Power-saving roll
- **WHEN** a roll is made in power-saving mode
- **THEN** it is stepped as fast as possible with no pace applied

### Requirement: Frame time is cut into whole steps
Each frame's elapsed time SHALL be accumulated and cut into whole fixed steps, with the remainder carried to the next frame and used only as the interpolation between the last two states for drawing.

#### Scenario: Frame shorter than a step
- **WHEN** a frame is worth less than 1/120 s of simulated time
- **THEN** no step is taken and the time is carried to the next frame

### Requirement: Late frames are not paid in full
At most 4 steps SHALL be taken for one frame; time owed beyond that SHALL be dropped and counted. Dropping time MUST NOT change the steps, their order or the faces, only when they are shown.

#### Scenario: A long stall
- **WHEN** a frame is worth ten steps of simulated time
- **THEN** four steps are taken, the rest are counted as dropped, and the roll reaches the same faces later

### Requirement: Watching cannot change a roll
A roll in progress SHALL hand observers only read-only state. Nothing on the rendering side MAY step the roll, reach into it or ask for another attempt.

#### Scenario: Renderer reads a frame
- **WHEN** the renderer is given a roll's current dice
- **THEN** it can only draw them and has no way to affect the simulation

### Requirement: When a die is at rest
A die SHALL be at rest once its linear speed has stayed below 10 mm/s and its angular speed below 0.05 rad/s for 30 consecutive steps (250 ms of simulated time). Any step above either threshold resets the count.

#### Scenario: Die slows and stops
- **WHEN** a die stays below both thresholds for 30 steps
- **THEN** it is at rest

#### Scenario: Die twitches
- **WHEN** a die exceeds 0.05 rad/s on step 20 of its still count
- **THEN** its count starts again from zero

### Requirement: When a throw is finished
A throw SHALL finish only when every die in it is at rest and no hand is still shaking it. No die SHALL ever be declared at rest or read because time ran out.

#### Scenario: Dice still while the phone shakes
- **WHEN** all dice are momentarily still but the player is still shaking
- **THEN** the throw does not finish

### Requirement: Reading a face
A die at rest SHALL be read as the face whose outward normal, rotated into the world, has the largest dot product with up, provided that product is at least cos(15°). Otherwise the die is cocked and has no reading.

#### Scenario: Die flat on the floor
- **WHEN** a die rests with one face within 15° of up
- **THEN** that face is its reading

#### Scenario: Die leaning on another
- **WHEN** a die rests with no face within 15° of up
- **THEN** it is cocked and not read

### Requirement: One face geometry for solver, renderer and reader
Face normals, the solver's hull and the renderer's mesh SHALL all be computed from the same closed-form shape geometry. Faces SHALL be numbered from the top of the reference orientation down and anticlockwise around each ring, the same order a set file's `faces` list and texture atlas use.

#### Scenario: Face index to value
- **WHEN** a die is read as face index 3
- **THEN** the value is the fourth entry of the set's `faces` list for that die and the drawn face showing it is on top

### Requirement: Special shapes
The d4 SHALL be the long d4, read from the long face on top; one resting on a pointed end is cocked. A coin (d2) landing on its edge is cocked. A d100 SHALL be two d10s rolled together, one flagged as the tens die, with 0 and 0 reading as 100.

#### Scenario: d100 double zero
- **WHEN** both dice of a d100 show 0
- **THEN** the d100 reads 100

#### Scenario: Coin on its rim
- **WHEN** a coin comes to rest standing on its edge
- **THEN** it is cocked and not read

### Requirement: Nothing touches a die at rest
Once a die has come to rest, the app MUST NOT apply an impulse to it, tilt the tray under it, snap it to a face, or move it in any way. No correction of any kind (bias, nudge, separation or placement) SHALL be applied to a die during a roll; a roll reports zero corrections by construction.

#### Scenario: Cocked die after settling
- **WHEN** a die comes to rest cocked against another die
- **THEN** it stays exactly where it lies until a player's shake throws it again

#### Scenario: Correction count
- **WHEN** any roll finishes
- **THEN** its reported corrections and post-rest corrections are zero

### Requirement: Stacking is avoided by prevention only
Stacked and cocked dice SHALL be made rare only by how a throw is set up and conducted before dice rest: dice-on-dice friction below dice-on-floor friction, shrinking dice to keep free floor, spread and height-staggered spawn positions, and enough throw energy. No mechanism MAY act on dice after they rest.

#### Scenario: Many dice thrown
- **WHEN** a large roll is thrown
- **THEN** the dice start spread out and staggered in height so they do not fall onto each other

### Requirement: Counting a throw
When a throw finishes, every die at rest showing a readable face SHALL be read, and that reading SHALL be its value for the rest of the roll. A die standing on another die SHALL NOT be read even if its face is readable.

#### Scenario: Die on top of another
- **WHEN** a die comes to rest on top of another die with a face straight up
- **THEN** it is left unread

### Requirement: A throw with unread dice stops and asks for a shake
If a finished throw leaves dice unread, the throw SHALL stop: read dice stay read, unread dice lie exactly where they fell, and the app MUST NOT throw them again by itself. The screen SHALL say how many dice need another throw and that a shake throws them, on a plate, in a prompt over the tray announced to screen readers ("Shake to re-throw N dice"), and in the tray's spoken description, until the shake.

#### Scenario: Two dice cocked
- **WHEN** a throw of 20 dice ends with two cocked
- **THEN** no die moves, and the screen shows "Shake to re-throw 2 dice"

### Requirement: The next shake throws only the unread dice
The shake after a throw that left dice unread SHALL throw those dice and only those, in a new world containing no other dice. The dice the last pass read SHALL be lifted off the table at that moment and keep their faces in the result. Dice of earlier chain rounds already down stay where they are, are drawn, and are avoided by the new throw. Dice that still cannot be read wait for the following shake.

#### Scenario: Re-throwing a cocked die
- **WHEN** the player shakes with one die unread out of 20
- **THEN** only that die is thrown, the 19 read dice leave the picture with their faces kept, and the new reading completes the roll

### Requirement: Where unread dice are thrown from
With no other dice down, unread dice SHALL be thrown from the spawn grid like a first throw. Into a tray holding a chain's earlier dice they SHALL be dropped into the clearest floor. Each pass's placement SHALL be drawn from a seed derived from the throw's seed and the pass number, so the roll replays exactly, re-throws included.

#### Scenario: Re-throw inside an exploding roll
- **WHEN** an added die of `8d6!` lands cocked and the player shakes
- **THEN** it is dropped into the clearest floor among the dice still down

### Requirement: Reported resting places
A throw SHALL report where dice came to rest only for dice still on the table. A pass that leaves dice unread reports no resting places, and dice lifted by a re-throw are neither drawn back nor treated as occupying floor by any later throw of the roll.

#### Scenario: Chain after a re-throw
- **WHEN** a re-throw lifted read dice and a chain then earns another die
- **THEN** the new die is placed and drawn without regard to the lifted dice

### Requirement: Read dice stay until a re-throw lifts them
Reading a die SHALL NOT remove it from the tray. A roll that settles on its first throw SHALL leave every die where it landed; a roll that needed another shake shows the dice of its last pass with the total.

#### Scenario: Clean roll
- **WHEN** every die of a throw is read on the first pass
- **THEN** all dice remain visible where they landed, beside the total

### Requirement: Unread dice before a chain
A throw SHALL be scored, and an explosion or reroll SHALL earn its next die, only once every die of that throw has been read. Unread dice and a chain's next die are never owed at the same time. A chain's added die that lands cocked waits for a shake as the chain's die.

#### Scenario: Cocked die in an exploding group
- **WHEN** a throw of `4d6!` shows a six and leaves another die cocked
- **THEN** the next shake throws the cocked die, and the explosion's die is thrown only after that

### Requirement: A roll is recorded once
A roll SHALL be written to history once, when its last die is read, with one total and its re-thrown dice counted. Statistics SHALL count for each die only the face it was read on; a cocked landing is not counted as a face.

#### Scenario: Roll with re-throws
- **WHEN** a roll needs two re-throw passes before every die is read
- **THEN** one history entry is written with its re-throw count

### Requirement: Abandoning a waiting roll
A roll waiting for a shake SHALL be abandoned with nothing recorded if the player types a new formula or leaves the screen.

#### Scenario: Leaving mid-roll
- **WHEN** the player leaves the roll screen while dice are waiting to be re-thrown
- **THEN** no history entry or statistic is written for that roll

### Requirement: Each pass has a twelve-second backstop
Each throw of a roll (the first, every re-throw, every added die) SHALL have its own backstop of 12 s of simulated time (1,440 steps). Time spent waiting for a shake SHALL NOT count. A die still moving at the backstop MUST NOT be read or force-settled.

#### Scenario: Waiting for a shake
- **WHEN** a roll waits a minute for the player to shake its unread dice
- **THEN** the next pass still has its full 1,440 steps

### Requirement: A roll that cannot finish says so
When a pass on screen reaches the backstop, dice at rest showing a face SHALL be read, and the screen SHALL say how many dice never settled, show that the roll has no total yet, and offer to throw those dice and only those with a shake, or to cancel the roll.

#### Scenario: One die never stops
- **WHEN** one die of 20 is still spinning after 1,440 steps
- **THEN** 19 dice are read, the screen says one die never stopped, and the next shake throws only that die

### Requirement: Headless rolls fail rather than answer
A headless run (harness, tests) SHALL follow each pass that leaves dice unread at once with the throw of those dice, with no shake, using the same passes and seeds the screen would make. A headless roll whose pass reaches the backstop, or that is still incomplete after 16 passes, SHALL give up and report no faces rather than an answer.

#### Scenario: Headless give-up
- **WHEN** a harness roll's dice are still moving after 1,440 steps
- **THEN** the run reports that roll as given up, with no outcome

### Requirement: Why a die was left unread
Every die a pass leaves unread SHALL carry one reason, decided when the pass is counted, as the first that applies: on another die; still moving; cocked against a die; cocked against a wall; cocked on the floor. The reason is a reading only and MUST NOT influence the simulation. Re-throw reasons are counted when the die is actually thrown again.

#### Scenario: Die wedged between a die and a wall
- **WHEN** a die at rest with no readable face touches both another die and a wall
- **THEN** its reason is "cocked against a die"

### Requirement: Board dice are not dice of a roll
Dice waiting on the board before a throw SHALL NOT be read, counted or corrected; a board die that lands cocked or on another stays that way until the shake throws everything.

#### Scenario: Board die lands cocked
- **WHEN** a die dropped onto the board before a throw lands cocked
- **THEN** it stays cocked and nothing is reported about it

### Requirement: Added dice are throws of their own
Each die an explosion or reroll adds SHALL be a real simulated throw of that die, made by the player's next shake once the previous throw is fully read, in a world that contains only the added dice. Its seed SHALL be derived from the roll's seed and the added throw's count.

#### Scenario: Exploding six
- **WHEN** a d6 of `8d6!` shows six
- **THEN** the screen asks for a shake to throw the earned die, and that throw's world contains no settled dice

### Requirement: Added dice are dropped into clear floor
An added die SHALL be dropped low and gently with spin, not hurled, at the point of the tray furthest from every die still down, choosing among equally clear points the one nearest the middle. The point SHALL be chosen from a fixed grid so the same tray always gives the same point.

#### Scenario: One die already down
- **WHEN** an added die is thrown into a tray with one die resting in a corner
- **THEN** it is dropped at the clearest point, nearest the middle among ties

### Requirement: Settled dice are drawn where they lie
During an added throw, a re-throw or a throw by hand, every die still on the table SHALL be drawn exactly where the simulation left it and never moved; it has no body in the new world.

#### Scenario: Watching an added die
- **WHEN** an earned die is thrown beside the dice already down
- **THEN** those dice stay drawn in place and the new die cannot push them

### Requirement: A chain stops when the tray is full
A chain of explosions or rerolls SHALL stop when no clear floor is left for another die or the tray would hold more than 100 dice. The die that would have exploded or been rerolled SHALL be marked in the breakdown; a reroll with nowhere to land does not happen and the die stands as it fell.

#### Scenario: Out of floor
- **WHEN** an exploding die shows its maximum but the tray has no clear floor left
- **THEN** no further die is thrown and the breakdown marks the tray as full

### Requirement: Power-saving rolls are the same rolls
In power-saving mode every throw, including added dice and re-throws, SHALL run the same loop over the same world with the same seeds and reach the same faces as on screen; only the drawing is absent.

#### Scenario: Same seed, both modes
- **WHEN** one throw is simulated drawn and in power-saving mode
- **THEN** both reach the same faces
