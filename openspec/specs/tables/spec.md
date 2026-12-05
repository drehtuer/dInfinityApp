# tables Specification

## Purpose

Define the dice tray the dice land in: its fixed geometry, how many dice it holds, the exchangeable looks a package or a photo supplies, how a table is chosen for a throw, and how the picker shows each look. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Fixed tray shape
The tray SHALL be a rectangular box with a flat floor, four vertical walls and rounded inner corners. No package or setting SHALL be able to supply or alter the tray's mesh; a table look has no mesh field.

#### Scenario: Package tries to ship a mesh
- **WHEN** a `[[table]]` entry contains a `mesh` key
- **THEN** the key is ignored with an unknown-key warning and the standard box is used

### Requirement: Tray size follows the screen's aspect only
The tray's long side SHALL be 240 mm on every device. Its short side SHALL be 240 mm times the screen's short-to-long aspect ratio clamped to 0.40 to 0.75. The physical size of the screen SHALL NOT affect the tray.

#### Scenario: Pixel 10a
- **WHEN** the roll screen opens on a 20:9 screen
- **THEN** the tray is 240 mm by 108 mm

#### Scenario: Very narrow screen
- **WHEN** the screen's aspect ratio is below 0.40
- **THEN** the short side is 96 mm

#### Scenario: Same aspect, different phone size
- **WHEN** a 6.3-inch and a 6.9-inch phone with the same aspect ratio open the tray
- **THEN** both get the same table and the same capacity

### Requirement: Dice cannot leave the tray
The walls SHALL be drawn 60 mm high, while the collision walls SHALL extend to a ceiling 200 mm above the floor, so no shake can throw a die out of the tray.

#### Scenario: Violent shake
- **WHEN** the phone is shaken as hard as possible
- **THEN** every die stays inside the tray

### Requirement: Rounded corners
Each inner corner SHALL be a 12 mm radius fillet made of six flat segments per quarter, identical in the drawn mesh and the collision shape, and running the full collision height so there is no ledge a die can rest on above the floor.

#### Scenario: Die in a corner
- **WHEN** a die is driven into a corner
- **THEN** it does not wedge, and it rests only where the drawn tray shows floor

### Requirement: Orientation of the tray
The tray SHALL be portrait on a portrait phone and landscape on a landscape phone. Once open, the roll screen SHALL keep the shape it opened in, refusing a quarter turn while allowing a half turn.

#### Scenario: Quarter turn
- **WHEN** the phone is turned a quarter turn while the roll screen is open
- **THEN** the tray keeps its shape and capacity

#### Scenario: Half turn
- **WHEN** the phone is turned upside down while the roll screen is open
- **THEN** the screen follows the rotation and the table, capacity and camera stay the same

### Requirement: Capacity check before any die is created
Before any physics body is created, a roll SHALL be checked against the table: each die's footprint is pi times (size_mm / 2) squared, the required area is the sum over all dice including those a first explosion could add, and the scale is min(1, sqrt(0.30 x floor area / required area)).

#### Scenario: 8d6 fits full size
- **WHEN** 8d6 of 16 mm dice are rolled on a 240 x 108 mm tray
- **THEN** the dice are spawned at scale 1.0

#### Scenario: 60d6 shrinks
- **WHEN** 60d6 of 16 mm dice are rolled on a 240 x 108 mm tray
- **THEN** all dice are spawned at a scale of about 0.80

### Requirement: Dice shrink no further than 40 %
A roll whose capacity scale would fall below 0.40 SHALL be refused, and no die SHALL be spawned.

#### Scenario: Floor too small
- **WHEN** the dice would need a scale below 0.40 to cover at most 30 % of the floor
- **THEN** the roll is refused before any die is created

### Requirement: Hundred-dice cap
A roll of more than 100 dice SHALL be refused, whatever scale the floor rule would allow.

#### Scenario: 101d6
- **WHEN** the player rolls 101d6
- **THEN** the roll is refused with "101 dice don't fit on the table; up to 100 do"

#### Scenario: 100d6
- **WHEN** the player rolls 100d6 on a 240 x 108 mm tray
- **THEN** the roll is made with every die at a scale of about 0.62

### Requirement: Refusal names what fits
A refused roll SHALL show a message of the form "N dice don't fit on the table; up to M do", where M is the largest count of the same dice that would fit (never above 100), and SHALL offer to open the outcome graph instead.

#### Scenario: 500d6
- **WHEN** the player rolls 500d6
- **THEN** the message says up to 100 do and offers the outcome graph

### Requirement: Explosions stop at capacity
When an exploding chain would add a die beyond the table's room (no clear patch of floor to drop it on, or already 100 bodies), the chain SHALL stop there and the result breakdown SHALL say so. The roll SHALL NOT be refused and no die SHALL be dropped onto other dice to continue the chain.

#### Scenario: Chain hits the cap
- **WHEN** an exploding roll reaches 100 dice in the tray and another explosion is due
- **THEN** no further die is added and the breakdown states the chain was stopped

### Requirement: Table looks come from packages
A table look SHALL be declared as a `[[table]]` entry in a package's `diceset.toml`, with a required `id` (a slug of 1 to 40 characters, unique within the package) and a required `name`. A package MAY contain only tables.

#### Scenario: Table pack
- **WHEN** a valid package declares two `[[table]]` entries and no dice
- **THEN** it installs and both looks appear in the table picker

#### Scenario: Bad id
- **WHEN** a `[[table]]` id is not a valid slug
- **THEN** that table is rejected with a bad-slug error

### Requirement: Table picture keys
A look MAY name, for the floor and for the walls (the rim continuing the walls), a colour picture (`*_texture`), a normal map in OpenGL convention (`*_normal`) and a roughness map read from the red channel (`*_roughness`). Each SHALL be a PNG or WebP inside the package of at most 2048 x 2048 pixels and pass the same path, size and header checks as a die atlas, at install and when read.

#### Scenario: Oversized texture
- **WHEN** a table's `floor_texture` is 4096 x 4096 pixels
- **THEN** validation reports the texture as too large and the package is not installed as valid

### Requirement: Pictures only from the look's own package
A table's pictures SHALL be looked up only inside the package the look was read from. A look created without a package SHALL have no pictures. A `packageId` key written in a file SHALL be ignored with a warning.

#### Scenario: Path into another package
- **WHEN** a table names a texture path that resolves outside its own package
- **THEN** the path is refused by validation and no other package's file is read

### Requirement: Bundled pictures come from the app itself
The bundled package's table pictures SHALL be read from the app's own resources, from the files it was validated from on launch; an installed folder calling itself `builtin` SHALL never be used for them.

#### Scenario: Impostor folder
- **WHEN** a folder named `builtin` exists among installed packages on disk
- **THEN** the built-in tables still draw from the app's bundled pictures

### Requirement: Tiling
`floor_tiling` and `wall_tiling` SHALL be two integers giving repeats across the short and long side, default [1, 1], each clamped to 1 to 32 with a warning. `floor_tile_mm` and `wall_tile_mm`, clamped to 10 to 1000 mm with a warning, SHALL replace the matching tiling when given.

#### Scenario: Tiling of one number
- **WHEN** `floor_tiling = [3]` is written
- **THEN** validation reports a wrong-type error and [1, 1] is used

#### Scenario: Tile size out of range
- **WHEN** `floor_tile_mm = 5` is written
- **THEN** it counts as 10 mm and a clamped warning is reported

### Requirement: Real-size tiling
With `*_tile_mm`, one copy of the pictures SHALL cover that many millimetres square, measured from the floor's corner, independent of screen shape. Without it, the floor SHALL be cut into whole repeats per side. Wall pictures SHALL run continuously round the tray from the top edge down, and the rim SHALL continue the wall's picture.

#### Scenario: Felt on two phones
- **WHEN** green felt is drawn on a tall phone and on a squat phone
- **THEN** the felt's weave is the same size on both

#### Scenario: Oak rim
- **WHEN** a look draws its walls from oak
- **THEN** the rim on top of the walls is oak too

### Requirement: Colour mode
`color_mode` SHALL be `multiply` (default) or `average`; any other value SHALL be refused. With `multiply` the surface SHALL be `*_color` times the picture and a roughness map SHALL replace `roughness`. With `average` the picture SHALL be scaled per channel, up to 16 times, to average out on screen at `*_color`, and a roughness map SHALL be shifted, clamped to 0 to 1, to average out at `roughness`.

#### Scenario: Unknown colour mode
- **WHEN** `color_mode = "screen"` is written
- **THEN** validation reports an unknown-preset error naming the allowed values

#### Scenario: Grey felt dyed green
- **WHEN** a grey felt picture is used with `color_mode = "average"` and `floor_color = "#1f5e3a"`
- **THEN** the floor averages out at `#1f5e3a` on screen

### Requirement: Floors draw as their colour
A floor in `average` mode, and any floor drawn in its colour alone, SHALL be displayed as its `floor_color` with the lamps' sheen already accounted for. A colour darker than any surface of that roughness can show SHALL be lifted by the least grey that reaches it, keeping its hue. Walls drawn in colour alone SHALL use `wall_color` as written.

#### Scenario: Built-in floors straight down
- **WHEN** the built-in green felt, black felt and oak are drawn straight down
- **THEN** green felt is within ten levels per channel of its `floor_color`, black felt and oak within twenty, and oak stays a warm brown

### Requirement: Missing pictures fall back to colour
A picture that a look names but which cannot be found or decoded SHALL be drawn as the look's flat colour, and the tray SHALL still be drawn.

#### Scenario: Package removed
- **WHEN** the package a textured look comes from is removed while the look is in use
- **THEN** the tray is drawn with the look's flat colours

### Requirement: Physics values are clamped
`friction` SHALL be clamped to 0.2 to 1.0, `restitution` to 0.0 to 0.6, and `roughness` and `metallic` to 0 to 1, each with a warning, at validation and again at load. A non-finite value SHALL be refused. Defaults: roughness 0.9, metallic 0, friction 0.6, restitution 0.2.

#### Scenario: Frictionless table
- **WHEN** a table writes `friction = 0.0`
- **THEN** it counts as 0.2 and a clamped warning is reported

### Requirement: Table and die physics combine
For a die touching the table, restitution SHALL be the larger of the die's and the table's, and friction the geometric mean of the two.

#### Scenario: Bouncy die on felt
- **WHEN** a die with restitution 0.55 lands on felt with restitution 0.2
- **THEN** the contact uses restitution 0.55

### Requirement: Sound and light are named presets
`sound` SHALL be one of `felt`, `wood`, `glass`, `stone`, `plastic` (default `felt`) and `light` one of `neutral`, `warm`, `cool`, `dim` (default `neutral`); any other name SHALL be refused. A package SHALL NOT be able to supply audio files or lighting environment maps.

#### Scenario: Unknown sound
- **WHEN** `sound = "metal"` is written
- **THEN** validation reports an unknown-preset error listing the five sounds

### Requirement: One lighting for every look
The tray SHALL be lit by the same built-in studio lighting whatever look is selected; a look's `light` preset is validated and kept but SHALL NOT change the lighting.

#### Scenario: Dim preset
- **WHEN** the built-in `plain` table, whose preset is `dim`, is selected
- **THEN** the tray is lit the same as on every other table

### Requirement: Table sound covers the table only
A table's `sound` SHALL be used for dice striking the floor and walls; dice striking each other SHALL use the `plastic` preset whatever the table.

#### Scenario: Dice collide on oak
- **WHEN** two dice collide on the oak table
- **THEN** their collision sounds as plastic while floor impacts sound as wood

### Requirement: Unknown keys are warnings
An unknown key in a `[[table]]` entry SHALL be reported as a warning and ignored; the look SHALL still be read.

#### Scenario: Future key
- **WHEN** a table entry contains a key this version does not know
- **THEN** the table installs with a warning naming the key

### Requirement: Glossy tables show no dice reflection
However low a look's `roughness`, its floor SHALL reflect only the room, never the dice.

#### Scenario: Dark glass
- **WHEN** dice roll on the dark-glass table
- **THEN** the floor shows the room's window and lamps sharply and no reflection of the dice

### Requirement: Built-in tables
The bundled package SHALL ship `felt-green`, `felt-black`, `oak`, `dark-glass` and `plain`. The felts SHALL be drawn from a needle-felt picture laid 80 mm a copy with oak walls laid 300 mm a copy; `oak` SHALL be oak boards at 300 mm for floor and walls; `dark-glass` (roughness 0.1) and `plain` (neutral grey) SHALL be flat colours.

#### Scenario: First launch
- **WHEN** the table picker is opened on a fresh install
- **THEN** it lists Green felt, Black felt, Oak, Dark glass and Plain

### Requirement: Use a photo
The table picker SHALL offer *Use a photo*, which takes an image from the system picker (images only) and adds it as a table in the personal package `mine`; the new table SHALL then be listed, selectable, pinnable and exported with that package like any other.

#### Scenario: Photo added
- **WHEN** the player picks a photo and confirms a name
- **THEN** a new table drawn from that photo appears in the picker

### Requirement: Photo size and format
A photo SHALL be scaled to at most 2048 pixels on its longest side, keeping its aspect ratio and never upscaled, and encoded as lossy WebP at quality 80. If the encoding exceeds 4 MiB the long side SHALL be halved repeatedly, down to 256 pixels, until it fits.

#### Scenario: 4080 x 3072 photo
- **WHEN** a 4080 x 3072 photo is chosen
- **THEN** it is stored as a 2048 x 1542 WebP

#### Scenario: Not a picture
- **WHEN** the chosen file's header is not a decodable image
- **THEN** the photo is refused and nothing is stored

### Requirement: Photo decoding is bounded
A photo SHALL first be inspected by reading its header only, then decoded with power-of-two subsampling so that no more than about four times the target pixels are held. An image SHALL never be decoded at full size.

#### Scenario: Huge claimed dimensions
- **WHEN** a file claims to be 30,000 pixels square
- **THEN** its size is learnt from the header without allocating its pixels, and it is decoded subsampled

### Requirement: Photo goes through the validator
After a photo is written, the whole personal package SHALL be validated like a downloaded package. If it is rejected, the photo SHALL be removed again, the package SHALL be left as it was, and the validator's report SHALL be shown.

#### Scenario: Rejected package
- **WHEN** the rebuilt personal package fails validation
- **THEN** the photo is taken back out and the validator's messages are shown

### Requirement: At most six photos
The personal package SHALL hold at most six photo tables. Adding a seventh SHALL be refused rather than removing an existing one.

#### Scenario: Seventh photo
- **WHEN** six photo tables exist and the player tries to add another
- **THEN** the picker says the limit is reached and no table is added

### Requirement: Photo table look
A photo table SHALL use the photo once over the whole floor ([1, 1] tiling, stretched to the floor), a white floor tint so the photo shows as taken, the `plain` table's grey walls, `sound = "felt"`, `light = "neutral"` and the default physics values.

#### Scenario: Photo rolls like the default table
- **WHEN** a roll is made on a photo table
- **THEN** its friction and restitution are 0.6 and 0.2

### Requirement: Photo table id and name
A photo table's name SHALL be the player's, trimmed and at most 40 characters, suggested from the file name. Its id SHALL be `photo-` plus the slugged name, cut to 40 characters, numbered (`photo-oak-2`) when taken, and `photo` when the name has no slug characters.

#### Scenario: Suggested name
- **WHEN** the player picks `oak_table-02.jpg`
- **THEN** the suggested name is "Oak table 02"

#### Scenario: Name already used
- **WHEN** a photo named "Oak" is added and `photo-oak` exists
- **THEN** the new table's id is `photo-oak-2`

### Requirement: Removing a photo table
A photo table's row SHALL offer *Remove*; no other table row SHALL, since other looks are removed with their package.

#### Scenario: Remove a photo
- **WHEN** the player removes a photo table
- **THEN** it disappears from the picker and from the personal package

### Requirement: Tables are global
Every look from every installed package SHALL be available in the table picker whatever dice are rolled. A dice set SHALL NOT bring its own table or override the chosen one.

#### Scenario: Mixed dice
- **WHEN** dice from two different sets are rolled together
- **THEN** they land on the one selected table

### Requirement: Table picker
The Table screen SHALL list every installed look with the chosen one marked, naming the supplying package beside a look only when more than one package supplies tables. A choice SHALL be saved with the settings and used for the tray the next time it is built.

#### Scenario: Choose black felt
- **WHEN** the player chooses Black felt and opens the tray
- **THEN** the tray is drawn on black felt

### Requirement: Cold launch shows the chosen table
On a cold launch the tray MAY first be drawn on the bundled table and SHALL be redrawn on the chosen table as soon as the settings are read, before any die is put down.

#### Scenario: Shake right after launch
- **WHEN** the player throws immediately after a cold launch
- **THEN** the dice land on the chosen table

### Requirement: Uninstalled table choice
If the chosen look's package is no longer installed, the tray and the picker SHALL use the bundled package's first look, and the saved choice SHALL be kept unchanged.

#### Scenario: Package reinstalled
- **WHEN** the chosen table's package is removed and later reinstalled
- **THEN** the tray uses the bundled table meanwhile and the original choice again once reinstalled

### Requirement: Pinned tables
A saved roll and a saved-roll group MAY each pin a table. A throw from a saved roll SHALL land on the roll's pin, else its group's pin, else the app's chosen table. "Default" in either SHALL mean follow the next level up.

#### Scenario: Roll pin beats group pin
- **WHEN** a saved roll pinned to oak, in a group pinned to black felt, is thrown
- **THEN** the dice land on oak

#### Scenario: Group pin
- **WHEN** a saved roll set to Default, in a group pinned to black felt, is thrown
- **THEN** the dice land on black felt

### Requirement: The pin travels with the attribution
The pin SHALL apply only while the throw is attributed to the saved roll: editing the formula SHALL drop it and return to the app's table, a throw started by filling the formula from the saved-rolls list SHALL carry no pin, and the scene SHALL be rebuilt only when the table actually changes.

#### Scenario: Formula edited
- **WHEN** the player taps a saved roll pinned to black felt and then edits its formula
- **THEN** the tray returns to the app's chosen table

#### Scenario: Keystroke without change
- **WHEN** a keystroke changes neither the pin nor the table
- **THEN** the tray scene is not rebuilt

### Requirement: Power-saving uses the table's physics and sound
In power-saving mode the look SHALL NOT be drawn, but the selected table's friction, restitution and sound SHALL still be used, so the roll is identical to normal mode for the same throw.

#### Scenario: Same seed both modes
- **WHEN** the same throw is made with and without power-saving mode on the same table
- **THEN** the results are identical and impacts sound like that table

### Requirement: Table thumbnails
Each picker row SHALL show a picture of its look drawn by the tray renderer: a tray of the thumbnail's own proportions, seen in the angled view from close in at a corner regardless of the Table view setting, with the bundled d20 (or another package's) standing on its highest face. Thumbnails SHALL involve no physics.

#### Scenario: Oak thumbnail
- **WHEN** the oak row comes on screen
- **THEN** it shows oak floor, two oak walls and the corner between them, with a d20 showing its highest value

#### Scenario: No d20 installed
- **WHEN** no installed package has a twenty-sided die
- **THEN** the thumbnail shows the tray alone

### Requirement: Swatch fallback
Until its thumbnail arrives, and for good where thumbnails cannot be drawn (the engine or material fails, the read-back frame is all one colour, or power-saving mode), a row SHALL show a swatch of `floor_color` inside `wall_color` at exactly the thumbnail's size.

#### Scenario: Blank read-back
- **WHEN** the driver returns a frame of a single colour
- **THEN** the frame is discarded and the row keeps its swatch

#### Scenario: Power-saving mode
- **WHEN** the picker is opened in power-saving mode
- **THEN** every row shows its swatch and no 3D engine is created

### Requirement: Thumbnail cost
Thumbnails SHALL be drawn only for rows on screen, one at a time on the rendering thread, and kept in a cache of at most sixteen, least recently used first out, that outlives a visit to the screen. A cached thumbnail SHALL be keyed by the table's id and its content, so a different look under a reused id is drawn afresh.

#### Scenario: Thirty looks installed
- **WHEN** the picker opens with thirty looks and six rows visible
- **THEN** only the six visible thumbnails are drawn until the player scrolls
