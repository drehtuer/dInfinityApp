# tray-rendering Specification

## Purpose

Draw the dice tray and the dice on it in 3D during a roll and at rest: how the scene is lit, coloured, shaded, framed and kept on screen, and how fast it is drawn. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Lit by a key light and a room
The tray SHALL be lit by one shadow-casting key light from one side, plus a photographed room that supplies image-based light, reflections and a dimmer fill from the other side. No surface the camera can see, the inner walls and die faces turned away from the key included, SHALL render as black because of its orientation.

#### Scenario: A face turned away from the key
- **WHEN** a die lies with a face tilted away from the key light and towards the camera
- **THEN** that face is lit by the room and the fill and its printed number stays readable

#### Scenario: Inner walls
- **WHEN** the empty tray is drawn
- **THEN** the walls facing away from the key light show their colour, darker than the floor but not black

### Requirement: Reflections agree with the shadows
The room SHALL be oriented so that its brightest opening (the window) stands behind the key light, so the highlight a polished die reflects lies on the same side as the light its shadow implies, and the room's bright half SHALL be overhead.

#### Scenario: Highlight and shadow
- **WHEN** a polished die rests on the felt
- **THEN** its reflected highlight is on the side of the die facing the key light, opposite its shadow

### Requirement: Room fallback
If the bundled room panorama is missing, unreadable or malformed, the tray SHALL be lit by a generated sky-over-floor gradient instead, and rendering SHALL continue without error.

#### Scenario: Panorama cannot be decoded
- **WHEN** the panorama file does not decode
- **THEN** the tray is drawn lit by the gradient room and the app does not crash

### Requirement: Room preparation is cached per version
The prepared room environment SHALL be kept on disk after the first launch of an app version and reused on later launches; anything wrong with the cached copy SHALL cause it to be rebuilt from the panorama. On the reference device, building the room SHALL take under one second on the first launch of a version and under half a second on later launches.

#### Scenario: Second launch
- **WHEN** the app launches a second time on the same version
- **THEN** the room is read from the cache rather than rebuilt and is ready in under half a second on the reference device

#### Scenario: Corrupted cache
- **WHEN** the cached room has the wrong length or a mismatching checksum
- **THEN** the room is rebuilt from the panorama and the tray is lit normally

### Requirement: Colours are shown as written
Colours below 0.8 of white SHALL be displayed at the level they are lit to, without hue shift or film-style contrast. A table, felt or dice-set colour SHALL NOT be tinted by the room, which is neutral grey on average.

#### Scenario: Green felt
- **WHEN** the built-in green felt (`#1f5e3a`) is drawn straight down
- **THEN** each channel of the felt in the displayed frame is within ten levels of `#1f5e3a`

### Requirement: Exposure
The exposure SHALL place a white floor facing up at 0.95 of white. Only a pure white face turned towards both the key light and the window SHALL reach white; table colours, felt and the built-in set's bone colour SHALL stay below white.

#### Scenario: White floor
- **WHEN** a pure white floor facing up is drawn under the key, room and fill
- **THEN** it is displayed at 0.95 of white, not clipped

### Requirement: Highlights roll off instead of clipping
Light brighter than 0.8 of white SHALL be compressed smoothly towards white with the hue of the brightest channel kept, rather than cut at white. A polished metal face at the key light's mirror angle SHALL be drawn with none of its pixels at full 255 white.

#### Scenario: Metal highlight
- **WHEN** a polished metal die face is turned to the key light's mirror angle on the reference device
- **THEN** the highlight shows a graded cream-to-white patch with no pixel at 255

#### Scenario: Software backend
- **WHEN** the device's graphics backend cannot run the post pass (such as an emulator's software backend)
- **THEN** the tray is drawn straight to the screen without the highlight roll-off

### Requirement: Multisampled edges without temporal blending
Die silhouettes and tray edges SHALL be anti-aliased with 4x multisampling. Neither FXAA nor any temporal anti-aliasing SHALL be used, so a settled die is never seen to shimmer.

#### Scenario: Settled die
- **WHEN** all dice have come to rest and frames continue to be drawn
- **THEN** the pixels of a settled die do not change between frames

### Requirement: Only the dice cast shadows
Every die SHALL cast a shadow onto the tray and the other dice, whatever the dice count. The floor, walls and rim SHALL NOT cast shadows, and every surface SHALL receive shadows.

#### Scenario: Empty tray has no wall shadow
- **WHEN** the empty tray is drawn
- **THEN** the felt in strips 3 to 50 mm out from every wall is at least 0.9 of the brightness of the felt in the middle

#### Scenario: Many dice
- **WHEN** a roll of 100 dice is drawn
- **THEN** every die casts a shadow

### Requirement: Shadow quality
Die shadows SHALL be hard-edged percentage-closer shadows of uniform firmness from base to tip, with a shadow map that covers only the tray's neighbourhood at a resolution better than half a millimetre per texel.

#### Scenario: Shadow edge
- **WHEN** a die stands on the felt
- **THEN** its shadow edge is softened by about a millimetre and touches the die without a visible gap

### Requirement: No ambient occlusion
The tray SHALL be drawn without screen-space ambient occlusion and without screen-space contact shadows, so no dark band appears along the join of floor and wall.

#### Scenario: Floor-wall join
- **WHEN** the empty tray is drawn
- **THEN** the felt next to the walls is not darkened by an occlusion band

### Requirement: Dice are lacquered
Every die SHALL be drawn with a clear coat of roughness 0.4 over its body, scaled down in proportion to the die's metallic share so a fully metal die has none. Tray surfaces SHALL be drawn with no clear coat.

#### Scenario: Metal die
- **WHEN** a die with `metallic = 1` is drawn
- **THEN** its shine comes from the metal alone with no lacquer layer

### Requirement: Faces do not blink
A die face turning through the key light's mirror angle SHALL brighten and fade gradually. At no tilt SHALL more than 1 % of a face be blown out to white.

#### Scenario: Tumbling d6
- **WHEN** a d6, or a dark d6, is turned through the mirror angle half a degree at a time
- **THEN** at every tilt at most 1 % of the facing face is pure white

### Requirement: Tray mesh
The tray mesh SHALL be generated from the tray geometry alone and model only the inside: the floor, the inner walls up to the 60 mm rim, and a 6 mm band across the top of the rim, with rounded corners of six segments per quarter. The near wall's inner face SHALL be culled so the camera sees over it.

#### Scenario: Leaning camera
- **WHEN** the camera is in the angled view
- **THEN** the top and left walls are visible and the near wall does not block the floor

### Requirement: Camera frames the whole tray
By default the camera SHALL frame the whole tray with a margin, during a roll and after the dice have settled alike, and SHALL never close in on the dice by itself. The camera distance SHALL be solved so every tray corner is inside the view.

#### Scenario: Dice settle
- **WHEN** the dice come to rest
- **THEN** the camera does not move or zoom

### Requirement: Table view setting
The Settings option Table view SHALL offer straight down (0 degrees, the default) and angled (22 degrees off straight down, standing off the near end), both with a 40 degree field of view and perspective dice that cast shadows. The value SHALL be read when the roll screen opens; a change takes effect on the next visit.

#### Scenario: New install
- **WHEN** the roll screen opens on a fresh install
- **THEN** the camera looks straight down over the middle of the table

#### Scenario: Changed mid-roll
- **WHEN** Table view is changed while dice are in the air
- **THEN** the current visit keeps its camera until the roll screen is opened again

### Requirement: Pinch to zoom and two-finger pan
Two fingers SHALL zoom between the whole tray and 4x, anchored at the point the fingers gather on, and pan with the table following the fingers. Pan room SHALL be nil at the whole tray and grow with zoom until, at 4x, any point of the floor including its corners can reach the middle of the screen; the view SHALL never leave the table.

#### Scenario: Pinch into a corner
- **WHEN** the player pinches in over a corner of the tray
- **THEN** that corner stays under the fingers while the view zooms

#### Scenario: Fling at full zoom
- **WHEN** the player flings the view hard at 4x zoom
- **THEN** the view stops with the screen centre no further out than the floor's edge

### Requirement: View resets on a new throw only
A new throw SHALL return the camera to the whole tray. A rotation SHALL keep the zoom and pan the player had. One finger SHALL NOT move the camera.

#### Scenario: Throw after zooming
- **WHEN** the player has zoomed in and then throws
- **THEN** the camera returns to the whole tray for the new roll

### Requirement: Die picking matches the shown camera
A one-finger tap on a die SHALL select that die using the camera the screen is actually showing, including its lean and zoom, rather than starting a roll.

#### Scenario: Angled view pick
- **WHEN** the view is angled and the player taps a die near the far wall
- **THEN** the tapped die is picked, not its neighbour

### Requirement: The table is drawn without dice
The tray SHALL be drawn as soon as the roll screen opens, before anything is thrown. Putting a result away SHALL remove the dice and leave the table drawn; only leaving the tray removes the table.

#### Scenario: Result put away
- **WHEN** the player dismisses a settled result
- **THEN** the dice disappear and the empty tray stays on screen

### Requirement: Still pictures always reach the screen
When the table is set or changed, when a drawing surface becomes available, and when the last die stops, the renderer SHALL draw at least one frame, retrying until one is actually drawn, and SHALL NOT keep drawing continuously while nothing moves.

#### Scenario: Last die stops
- **WHEN** the last moving die comes to rest
- **THEN** the screen shows the final resting positions without further interaction

### Requirement: Surface changes do not restart a roll
A resize, rotation or return from the background SHALL rebuild the picture of the roll in progress on the new surface from the same throw, without restarting or re-seeding it. A roll SHALL keep stepping while there is no surface to draw on.

#### Scenario: Rotation mid-roll
- **WHEN** the screen surface is replaced while dice are in the air
- **THEN** the same dice continue from where they were on the new surface

### Requirement: Interrupted rolls finish
A roll SHALL continue to completion while the app is in the background because of a call, the home button or the lock screen, and its dice SHALL land while the app is away. An activity that is recreated SHALL drop the roll in progress.

#### Scenario: Locked mid-roll
- **WHEN** the phone is locked while dice are rolling and unlocked after they would have settled
- **THEN** the dice are shown at rest with the roll read and reported

### Requirement: The tray gives up its surface when stopped
The tray SHALL hold its drawing surface only while the roll screen is started, release it when the screen stops (including at the lock screen) and take it again on return. A sheet opened over the tray SHALL NOT blank it.

#### Scenario: Sheet over the tray
- **WHEN** a sheet is opened over the roll screen
- **THEN** the tray stays drawn behind it

### Requirement: Engine and materials outlive surfaces and visits
The rendering engine, its compiled materials and the room SHALL be kept for the life of the application process, across rotations, resizes and visits to other screens, so returning to the tray does not show a black tray while materials recompile.

#### Scenario: Back from the menu
- **WHEN** the player leaves the roll screen for the menu and comes back
- **THEN** the tray is drawn without recompiling any material

### Requirement: Materials compile once per version
Each dice or table material SHALL be compiled only for the graphics backend in use, cached on disk and reused until the app is installed or updated. The translucent, glow and textured-table materials SHALL be compiled only the first time one is needed. A damaged cache entry SHALL fall back to compiling.

#### Scenario: Cold start with cache
- **WHEN** the app starts cold on a version that has run before
- **THEN** no material is compiled

#### Scenario: Plain table only
- **WHEN** a phone only ever rolls opaque dice on a flat-colour table
- **THEN** the textured-table and translucent materials are never compiled

### Requirement: Preparing the dice plate
While a material is compiling, the roll screen SHALL show a plate over the tray naming what is being prepared (the dice, the translucent dice, the glowing dice or the table), one sentence of why, a progress bar and the time left. It SHALL take no touches and leave the controls usable, and SHALL NOT appear when nothing is compiled or in power-saving mode.

#### Scenario: First launch after update
- **WHEN** the first launch after an update compiles the opaque material
- **THEN** the plate shows until the compile ends and then disappears

#### Scenario: Cached start
- **WHEN** all needed materials are already cached
- **THEN** no plate is shown

### Requirement: Compile progress estimate
The bar SHALL be elapsed time against this phone's last compile time for the same material, capped at 95 % until the compile ends; seconds left SHALL round up and read "Almost done" once the estimate runs out. Without a measurement the estimate SHALL be 2.4 s opaque, 2 s translucent, 2 s table. Times outside 0.1 s to 2 minutes SHALL NOT be learnt.

#### Scenario: Slower than estimated
- **WHEN** a compile runs past its estimate
- **THEN** the bar holds at 95 % and the text reads "Almost done" until it finishes

#### Scenario: Garbled timing file
- **WHEN** the stored timing file has an unreadable line
- **THEN** that material's estimate falls back to its default and the other lines are still used

### Requirement: Artwork is composited over the body
A die face's artwork SHALL be laid over the body colour by its own alpha: opaque artwork pixels SHALL show the artwork's colour regardless of body colour, and clear pixels SHALL show the body with its printed label.

#### Scenario: Red art on a black die
- **WHEN** a black die wears a fully opaque red atlas cell
- **THEN** that face is drawn the same red as a red die

### Requirement: Colour space handling
Colours written in a package and artwork and table colour pictures SHALL be treated as sRGB and converted to linear light before lighting; alpha SHALL be used as coverage unchanged. Normal and roughness maps SHALL be treated as linear data.

#### Scenario: Painted red ink
- **WHEN** a face is painted with ink `#C01010`
- **THEN** the tray shows the same red the author drew, not a paler one

### Requirement: Artwork uploaded once per package
A package's die atlases and table pictures SHALL be decoded and uploaded once per package and engine, shared by every die and table that uses them, and released with the engine, not re-uploaded on rotation or per throw.

#### Scenario: Rotation with artwork
- **WHEN** the screen rotates repeatedly during a session with painted dice
- **THEN** graphics memory used for artwork does not grow

### Requirement: Printed face labels
Every face whose atlas cell the artwork leaves clear SHALL print its label once, centred, in the set's `number_color`. A face the artwork draws on SHALL NOT be printed. A coin's rim and a long d4's bare ends SHALL carry no cell and be drawn in the die's colour.

#### Scenario: Partly painted die
- **WHEN** a d6's artwork covers faces 1 and 6 only
- **THEN** faces 2 to 5 show printed numbers and faces 1 and 6 show only the artwork

### Requirement: Label size fits the face
A printed label SHALL be the largest box of its own proportions that fits inside its face's polygon, scaled by one fraction common to all dice, and SHALL be centred within the face rather than against an edge.

#### Scenario: d18 kite face
- **WHEN** a d18 is drawn
- **THEN** every printed number lies entirely inside its kite-shaped face

### Requirement: Numbers stay crisp and unmirrored
Printed numbers SHALL be drawn in Archivo from a distance field so their edges stay crisp at every zoom, and every printed number and artwork SHALL appear the right way round, never mirrored in either direction.

#### Scenario: Face square to the camera
- **WHEN** a face is turned square to the camera with its texture-up aligned to the screen's up
- **THEN** its number reads upright and not reflected

### Requirement: Drawn faces are the read faces
Each die mesh SHALL come from the same shape the physics uses, with face i of the drawn die being face i of the simulated die, so the face shown on top is the face read.

#### Scenario: Reading a d20
- **WHEN** a d20 settles showing 17 on top
- **THEN** the result reads 17 for that die

### Requirement: Rounded edges match the physics
Every die SHALL be drawn with edges and corners rounded by the same radius the physics collides it with, following the die's `edge_rounding`. Flat faces SHALL stay on their planes so a die resting on a face is drawn on the felt, neither sunk into it nor floating.

#### Scenario: d6 on its face
- **WHEN** a d6 rests on a face
- **THEN** its drawn bottom face lies exactly on the floor

#### Scenario: Very round die
- **WHEN** a die has `edge_rounding` of 6 %
- **THEN** it is drawn rounded by 6 % of its size, matching its collision shape

### Requirement: Printing on rounded dice
Rounding SHALL NOT move what is printed on a face's flat part; labels SHALL be sized against the sharp face. Artwork that reaches a face's edge SHALL continue round the bend as paint would, and nothing outside the face's polygon SHALL be sampled.

#### Scenario: Edge-to-edge art
- **WHEN** a face's artwork runs to its edges
- **THEN** it continues over the rounded edge without picking up a neighbouring cell

### Requirement: Smooth glints on edges
Rounded edges SHALL catch the light as soft, continuous highlights, without broken or dashed white lines along an edge.

#### Scenario: Dark resin d12
- **WHEN** a dark translucent d12 is drawn under the key light
- **THEN** its edges show unbroken highlights rather than dotted white lines

### Requirement: Translucent dice refract
A die with `translucency` above zero SHALL be drawn as resin: the opaque scene behind it (felt, its own shadow, opaque dice) SHALL be visible through it, displaced as by a lens of refractive index 1.5 and thickness 0.7 of the die's drawn size, and blurred by the larger of its `roughness` and 0.6 x (1 - translucency).

#### Scenario: Glass die over coloured floors
- **WHEN** a near-white glass d20 is drawn over a red floor and then a blue floor
- **THEN** at least 30 % of its body pixels take each floor's hue in turn

### Requirement: Translucent light share and tint
A translucent die SHALL let through 1 - (1 - translucency)^2 of the light (0.6 lets 84 % through), and SHALL tint what is seen through it once, by its body colour moved towards that colour's square root by the share let through.

#### Scenario: Amber die on green felt
- **WHEN** a glassy amber die rests on green felt
- **THEN** the felt shows through it as olive, not black

### Requirement: Printing on translucent dice stays opaque
On a translucent die, printed labels and artwork SHALL be drawn fully opaque at the author's roughness, and the die SHALL keep its clear coat over the whole surface.

#### Scenario: Clear die with numbers
- **WHEN** a fully clear die is drawn
- **THEN** its numbers are solid and readable and the felt does not show through them

### Requirement: Glowing dice emit light
A die with `glow` above zero SHALL add its glow colour (`glow_color`, else `color`) times `glow` times 0.6 of white in screen units, independent of lighting and exposure, so its shaded side shows the glow colour. Printed ink and artwork SHALL NOT glow.

#### Scenario: Green-glowing grey d20
- **WHEN** a grey d20 glowing green is drawn
- **THEN** at least 60 % of its body pixels, lit and shaded side alike, are greener than the same die not glowing

#### Scenario: Black ink on a glowing die
- **WHEN** a glowing die has black printed faces
- **THEN** the ink stays black

### Requirement: Glow halo
Glowing dice SHALL be surrounded by a soft screen-space halo made from the glow alone, hidden where a wall or another die is in front. Nothing else SHALL bloom, and the halo SHALL NOT light the floor or other dice.

#### Scenario: One glowing die on dark felt
- **WHEN** a glowing die is drawn on a dark floor with the post pass
- **THEN** the felt round it is greener than round the same die not glowing, and at least 80 % of the felt is unchanged

### Requirement: Effects cost nothing when unused
Refraction and the glow halo SHALL add rendering work only on frames where a translucent or glowing die is in view.

#### Scenario: Opaque dice only
- **WHEN** only opaque, non-glowing dice are thrown
- **THEN** no extra scene copy or glow pass is drawn

### Requirement: Smooth motion at any refresh rate
Each frame SHALL draw dice at positions interpolated between the last two physics states for the moment shown, linearly for position and along the shortest rotation for orientation, so motion is smooth at any display refresh rate.

#### Scenario: 120 Hz display
- **WHEN** a roll is watched on a 120 Hz display
- **THEN** each displayed frame shows a distinct interpolated pose without stutter

### Requirement: Textured table surfaces do not shimmer
Table pictures SHALL be drawn with full mipmaps, trilinear filtering and 8x anisotropic filtering, repeating, so floor and wall textures do not crawl as the camera moves.

#### Scenario: Panning over felt
- **WHEN** the player pans over the felt at an angle
- **THEN** the felt's weave does not flicker or crawl

### Requirement: Frame-rate targets
On the reference device (Pixel 10a) a roll of 20 dice SHALL be drawn at a sustained 60 fps with a 99th-percentile frame under 16.6 ms, and a roll at the 100-dice capacity limit SHALL be drawn at no less than 30 fps.

#### Scenario: 20d20
- **WHEN** 20d20 is rolled on the reference device and measured by the rendered harness
- **THEN** the frame rate holds 60 fps with p99 frame time under 16.6 ms

#### Scenario: 100d6
- **WHEN** 100d6 is rolled on the reference device
- **THEN** the frame rate stays at or above 30 fps

### Requirement: No renderer in power-saving mode
In power-saving mode the app SHALL create no 3D rendering engine and draw no tray, dice or thumbnails.

#### Scenario: Roll in power-saving mode
- **WHEN** a roll is made with power-saving mode on
- **THEN** no 3D engine is started and no material compile plate appears
