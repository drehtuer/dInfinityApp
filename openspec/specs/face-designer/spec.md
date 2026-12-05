# face-designer Specification

## Purpose

Defines the face designer, where a player picks a die, sets what it is made of and draws its faces with a finger, then throws, saves or exports the result as an ordinary dice-set package — including the drawing tools, the draft files, the Solid view, personal sets, the licence gate and quick mode. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Three steps
The designer SHALL be three steps in order — Shape, Material, Faces — with a step bar under the title that shows the current step and goes to any step, and a footer with Back and Next. The Faces step's footer SHALL offer Roll it and Save to set. The phone's Back SHALL leave the designer from any step.

#### Scenario: Walking the steps
- **WHEN** the player presses Next on the Shape step
- **THEN** the Material step is shown, and Back returns to Shape

### Requirement: Changes kept across steps
Every change to a die SHALL be written into its draft as it is made and again when a step is left, so nothing is lost moving between steps or views.

#### Scenario: Colour then faces
- **WHEN** the player chooses a colour on the Material step and goes to Faces
- **THEN** the faces are drawn on that colour and the choice is in the draft

### Requirement: Opening step
Opened from the menu the designer SHALL start on the Shape step; opened through "Doodle this die" or the way back from a test throw it SHALL start on the Faces step for that die.

#### Scenario: From the menu
- **WHEN** the face designer is opened from the menu
- **THEN** the Shape step is shown

### Requirement: Choosing a base die
The Shape step SHALL offer every catalogue shape and every die of every installed set except personal sets, with the chosen die turning above. The designer SHALL take the die's face values and labels from it; the player draws only what faces look like.

#### Scenario: Drawing on a set's own die
- **WHEN** the player chooses `skull-d6` from an installed set
- **THEN** the canvas has that die's six faces with its values and labels

### Requirement: One drawing per die
Each die SHALL have its own draft, saved when its canvas is left and restored when it is chosen again, so changing the base die SHALL NOT discard a drawing and SHALL NOT ask for confirmation. The pen, its colour and whether the guide is shown SHALL stay as they were.

#### Scenario: Switching dice and back
- **WHEN** the player draws on the d6, switches to the d20 and back
- **THEN** the d6 drawing is still there

### Requirement: Face canvas
The Faces step SHALL show one face at a time as a large square canvas masked to that face's own polygon (triangle, square, pentagon, or the d10's and d18's own kites), with the long d4's face as an upright rectangle. Swiping left or right or tapping the face strip SHALL change face.

#### Scenario: d20 face
- **WHEN** a d20 is being drawn
- **THEN** the canvas shows a triangular mask and ink outside it is not part of the face

### Requirement: Screen layout
On the Faces step the app bar, step bar, face strip and footer SHALL stay fixed while the canvas and tool rows scroll. Tool, clipboard and colour rows SHALL wrap rather than scroll sideways; only the face strip SHALL scroll sideways, and the whole-die buttons SHALL sit outside it.

#### Scenario: Short phone
- **WHEN** the canvas and tools do not fit on the screen
- **THEN** the body scrolls and the face strip and footer stay visible

### Requirement: Face strip
The face strip SHALL show each face as a 52 × 52 dp thumbnail of its drawing on the die's paper with the face's label under it, without the guide.

#### Scenario: Undrawn face
- **WHEN** a face has no marks
- **THEN** its thumbnail is blank paper with its label underneath

### Requirement: Drawing tools
The designer SHALL offer a pen in three widths, an eraser, a fill bucket, a stamp, twelve preset colours and a colour picker, undo and redo per face, Clear face, copy and paste with turn and mirror, Fill all with numbers and, where it applies, Fill all with eyes.

#### Scenario: Tool row
- **WHEN** the Faces step is open
- **THEN** the pens, eraser, bucket and stamp are offered as options and undo, redo, copy and paste as actions

### Requirement: Vector marks
Every mark SHALL be stored as vectors in fractions of the canvas, so drawings survive rotation and can be re-rendered at export resolution.

#### Scenario: Screen rotation
- **WHEN** the phone is rotated while drawing
- **THEN** the drawing is unchanged

### Requirement: Undo and redo
Undo and redo SHALL be per face, unlimited within the session, placed in the app bar with "face n of m" under the title, and shown only on the Faces step. Actions with nothing to do SHALL be disabled.

#### Scenario: Undo on another face
- **WHEN** a stroke is made on face 1 and the player moves to face 2
- **THEN** undo on face 2 does not remove the stroke on face 1

### Requirement: Accessible controls
Every designer control SHALL have a spoken label and a touch target of at least 48 dp. The guide switch SHALL be labelled with the word "Guide".

#### Scenario: Screen reader on the tool row
- **WHEN** TalkBack focuses the eraser
- **THEN** it announces the eraser by name

### Requirement: Fill bucket region
A bucket tap SHALL add a fill of the smallest closed stroke the tap is inside, or of the whole face when it is inside none. A stroke SHALL count as closed when its ends are within 0.08 of the canvas of each other; eraser strokes and existing fills SHALL NOT bound a fill.

#### Scenario: Eye of a skull
- **WHEN** the player taps inside a closed eye drawn inside a closed skull outline
- **THEN** only the eye is filled

#### Scenario: Bare paper
- **WHEN** the player taps where no closed stroke surrounds the tap
- **THEN** the whole face is filled

### Requirement: Fills sit under ink
Fills SHALL be kept behind every stroke, a later fill over an earlier one. A fill SHALL be one mark: one undo step and one against the mark limit, stored in the draft with its region and colour.

#### Scenario: Filling behind an outline
- **WHEN** a region is filled after its outline was drawn
- **THEN** the outline stays visible on top of the fill

### Requirement: Stamp
The stamp SHALL place text from the built-in font where the finger taps, in the pen's ink, at Small, Medium or Large (0.6, 1 and 1.4 times the die's own printed number size), clipped by the face mask. A stamp SHALL be one mark however many outlines it has, with holes kept open, and SHALL NOT be movable once placed.

#### Scenario: Stamping 10
- **WHEN** the player stamps `10` at Medium
- **THEN** it appears at the size the tray prints numbers on that die and is removed by one undo

### Requirement: Stamp text
The stamp SHALL start loaded with the current face's own number and follow the face until the player edits the text. It SHALL accept only `0`–`9`, `+`, `−`, `×`, `%` and `.`, and text with any other character SHALL be refused before it can be stamped.

#### Scenario: Word in the stamp
- **WHEN** the player types `crit`
- **THEN** the stamp says it cannot be stamped and nothing is placed

### Requirement: Fill all with numbers
Fill all with numbers SHALL put each face's own printed number on it in the pen's ink, at the size and position the tray prints it and with the tray's trailing-dot rule. A d10's face of value 10 SHALL read `0`. A blank label SHALL stay blank and a label the font cannot draw SHALL be filled with the face's value.

#### Scenario: d20 numbered
- **WHEN** Fill all with numbers is pressed on a blank d20
- **THEN** every face carries its number and the 6 and 9 carry a trailing dot

### Requirement: Fill all with numbers is per face
Fill all with numbers SHALL leave a face that already has a stamp untouched, SHALL place the number over any drawing on an unstamped face, and SHALL be one undo step on each face it changed.

#### Scenario: Pressed twice
- **WHEN** Fill all with numbers is pressed a second time
- **THEN** nothing changes

### Requirement: Fill all with eyes
Fill all with eyes SHALL be shown only for a cube whose faces are exactly 1 to 6, and SHALL lay the standard pip pattern on every face in the pen's ink, on a 3 × 3 grid at 96, 160 and 224 of a 320-unit face with pips of radius 24. Each face's pips SHALL be one mark.

#### Scenario: Not a d6
- **WHEN** a d20 or a Fudge die is being drawn
- **THEN** no Fill all with eyes button is shown

### Requirement: Pips and numerals exclusive
Filling a face with pips SHALL remove its stamped numerals and filling it with numbers SHALL remove its pips, in the same undo step. Either fill SHALL leave a face that already has what it would place untouched and be one undo step per face.

#### Scenario: Eyes after numbers
- **WHEN** a d6 filled with numbers is filled with eyes
- **THEN** every face shows pips and no numeral, and one undo on a face brings its numeral back

### Requirement: Clear face
Clear face SHALL be offered for every die and SHALL remove every mark on the current face as one undoable step, leaving other faces unchanged; it SHALL be disabled on a blank face. There SHALL be no action that clears every face at once.

#### Scenario: Clearing and undoing
- **WHEN** Clear face is pressed on a drawn face and then undo
- **THEN** the face is blank, then restored exactly

### Requirement: Guide
The guide SHALL show the face's number under the drawing exactly as Fill all with numbers would place it, or a dot at that place when the face's label is blank, in black or white (whichever contrasts more with the paper) at a third of full strength. It SHALL be switchable off.

#### Scenario: Guide on a dark die
- **WHEN** the die's colour is near-black and the guide is on
- **THEN** the guide numeral is drawn in faint white

### Requirement: Copy and paste
Copy SHALL take the current face's marks without its undo history. Paste SHALL add them on top of the target face's marks as one undo step, and a paste that would take the face past the mark limit SHALL be refused whole. The clipboard SHALL persist across faces and dice.

#### Scenario: Border on every face
- **WHEN** a border drawn on face 1 is copied and pasted on face 2 which has a numeral
- **THEN** face 2 shows the border and its numeral

### Requirement: Paste turn and mirror
Paste SHALL offer one left-right mirror and turns by the face's own symmetry: thirds for a triangle, quarters for a square and for the d2's disc, fifths for a pentagon, halves for the d4's rectangle. For the d10 and d18 kites the turn SHALL be disabled. The mirror SHALL apply before the turn, and marks falling outside the face SHALL be clipped.

#### Scenario: Kite die
- **WHEN** a d10 is being drawn
- **THEN** the paste turn control is disabled and the mirror is available

### Requirement: Colour picker
Past the twelve preset colours a swatch of the pen's colour SHALL open the app's shared colour picker on that colour, with hue, saturation and brightness controls. The pen's swatch and hex value SHALL be shown, and the chosen colour SHALL be stored with each mark.

#### Scenario: Custom ink
- **WHEN** the player picks a colour in the picker and draws
- **THEN** the stroke is stored and exported in that colour

### Requirement: Opaque ink
Ink SHALL always be fully opaque, and the designer SHALL NOT restrict ink colours by contrast; white SHALL be one of the twelve presets.

#### Scenario: White ink
- **WHEN** the player chooses white
- **THEN** strokes are drawn in opaque white

### Requirement: Draft files
Each die's marks SHALL be saved to one draft file per die under the app's own files after every stroke, undo and clear, without blocking drawing, and restored after process death. The undo history SHALL NOT be saved.

#### Scenario: App killed while drawing
- **WHEN** the app is killed after a stroke and reopened
- **THEN** the stroke is on the canvas and undo has nothing to undo

### Requirement: Drafts follow installed dice
A draft SHALL name its die by id. A draft whose die is not installed SHALL NOT be offered or built into a package and SHALL be kept on disk; a cell the die no longer has SHALL be dropped and the rest kept. A draft file that cannot be read SHALL open as a blank canvas.

#### Scenario: Set reinstalled
- **WHEN** the set defining a drawn die is removed and later installed again
- **THEN** the drawing reappears

### Requirement: Draft compatibility
Draft format 2 SHALL be written. Format-1 drafts SHALL still be read, with marks on a d10 or d18 carried onto that die's own kite (scaled 1.31× on a d10 and 1.33× on a d18) so they land where the tray showed them. Unknown kinds of mark SHALL be dropped without losing the rest of the drawing.

#### Scenario: Old d10 draft
- **WHEN** a format-1 d10 draft is opened
- **THEN** its drawing appears where the tray showed it and the next save writes format 2

### Requirement: Finish in the draft
A die's chosen material, colour and edges SHALL be saved in its draft as roughness, metallic, translucency and edge rounding (all four or none) and optional body and number colours. A finish without colours SHALL read as the built-in bone, and read values SHALL be clamped to the set-file ranges.

#### Scenario: Out-of-range draft
- **WHEN** a draft file is edited to an edge rounding of 0.2
- **THEN** it is read as 0.06

### Requirement: Solid view
The Shape and Material steps SHALL show the die turning, and the Faces step SHALL offer a Solid tab beside the flat face editor. The current face, die, orientation and pen SHALL survive switching tab and step.

#### Scenario: Switching to Solid
- **WHEN** the player is on face 7 and opens the Solid tab
- **THEN** face 7 is highlighted on the turning die

### Requirement: Solid matches the tray
The Solid view's polyhedron SHALL be generated from the same solid the physics and renderer use, so face i is the same polygon there as on the tray, and SHALL draw the die's edge rounding. Its size on screen SHALL stay constant as it turns.

#### Scenario: Rounding visible
- **WHEN** the Edges slider is moved
- **THEN** the turning die's edges and corners change before any throw

### Requirement: Solid view content
The Solid view SHALL draw each face on the die's body colour whatever the app theme, with its fills, numerals, pips and pen strokes (eraser in the body colour) in the order they were made, foreshortened as the face is.

#### Scenario: Drawn strokes on the solid
- **WHEN** a face has pen strokes
- **THEN** the strokes appear on that face of the turning die

### Requirement: Solid view interaction
The whole Solid stage SHALL be one drag surface with nothing selectable. With Spin ticked the die SHALL turn once every sixteen seconds; a drag SHALL untick Spin. Spin and drags SHALL rotate the die about the screen's axes, with no limit on how far it can be turned over. The selected face SHALL be outlined (4 dp) and tinted (16 %) in the accent.

#### Scenario: Drag stops the spin
- **WHEN** the player drags the spinning die
- **THEN** the die follows the finger and Spin is unticked

### Requirement: Material menu
The Material step SHALL offer Plastic (roughness 0.35, metallic 0, translucency 0 %), Pearl (0.35, 0, 25 %), Resin (0.15, 0, 60 %), Glass (0.05, 0, 100 %), Metal (0.60, 1, 0 %) and Stone (0.80, 0, 0 %). Choosing one SHALL keep the colour and rounding. A die matching none SHALL show Custom until a name is chosen.

#### Scenario: Choosing Glass
- **WHEN** Glass is chosen on a red die
- **THEN** the die is red, clear and polished with its rounding unchanged

### Requirement: No glow in the designer
The designer SHALL NOT offer a glow control; a die copied from a glowing set SHALL be shown as Custom and saved without its glow.

#### Scenario: Copying a Halloween die
- **WHEN** a glowing die is chosen as base and saved
- **THEN** the saved die does not glow

### Requirement: Body colour
The Material step SHALL set the die's opaque body colour from the twelve presets or the shared colour picker. The canvas, strip and Solid view SHALL draw faces on it, and undrawn faces SHALL be printed near-black on a light body and white on a dark one.

#### Scenario: Black die
- **WHEN** the body colour is black
- **THEN** undrawn faces are printed in white

### Requirement: Opacity slider
An Opacity slider SHALL run from 0 % to 100 % in steps of 5 %, being 100 % minus `translucency`, and the Material menu SHALL follow it. It SHALL show and announce "N % opaque: M % of the light goes through".

#### Scenario: Plastic at 75 %
- **WHEN** a Plastic die's opacity is set to 75 %
- **THEN** the menu shows Pearl

### Requirement: Edges slider
An Edges slider SHALL run from 1.5 % to 6 % of the die's size in steps of 0.5 %, and SHALL show and announce "Rounded by X % of its size: Y mm" for that die. A value from a set outside the steps SHALL be shown where it is and snapped to a step when moved.

#### Scenario: Maximum rounding on a 16 mm die
- **WHEN** the slider is at its top on a 16 mm die
- **THEN** it reads "Rounded by 6.0 % of its size: 0.96 mm"

### Requirement: Material swatch
A swatch beside the Material menu SHALL hint at the material (body colour over a chequer, with a glint for metal and polish) and SHALL be silent to screen readers; the menu SHALL announce "Material: `<name>`".

#### Scenario: TalkBack on the menu
- **WHEN** TalkBack focuses the menu set to Glass
- **THEN** it announces "Material: Glass"

### Requirement: Finish in the package
A die whose material, colour or edges were chosen SHALL be written with `color`, `number_color`, `roughness`, `metallic`, `translucency` and `edge_rounding` as its own keys, all six. A die copied from a non-standard material SHALL carry that material; a standard die SHALL carry none. A die with a chosen finish and no drawing SHALL be included with printed numbers.

#### Scenario: Material without drawing
- **WHEN** a d8 is set to Metal and nothing is drawn on it
- **THEN** "My dice" contains a metal d8 with printed numbers

### Requirement: Roll it
Roll it SHALL save the current drawing, rebuild the personal package and open the tray with the die named in that set (`mine:1d20`), without throwing it. If the save fails the tray SHALL open with the die's plain notation. Roll it SHALL use the die currently on the canvas and SHALL be absent for a die notation cannot name.

#### Scenario: Throwing a drawing
- **WHEN** Roll it is pressed while drawing a d20
- **THEN** the tray opens with `mine:1d20` in the formula and the next throw shows the current drawing

### Requirement: Way back from the tray
A tray opened by Roll it SHALL show a banner over the table naming the die being tested; tapping it SHALL return to the designer on that die without adding another tray and designer to the back stack.

#### Scenario: Back to the designer
- **WHEN** the player taps the banner after a test throw
- **THEN** the designer opens on the Faces step of the tested die

### Requirement: Save to set sheet
Save to set SHALL open a sheet listing only "My dice" and the named personal sets, never an imported set, and a New set… choice. Saving SHALL write the current drawing to disk first, then rebuild and re-read the chosen set's package.

#### Scenario: Save into My dice
- **WHEN** the player saves into "My dice"
- **THEN** the sheet says "Saved to My dice." and `mine` includes the drawing

### Requirement: Save outcomes
The sheet SHALL stay open on one of three answers: the set it was saved to; nothing drawn yet; or could not be written, in which case nothing SHALL have changed.

#### Scenario: Blank canvas
- **WHEN** Save is pressed with nothing drawn
- **THEN** the sheet says there is nothing drawn to save yet

### Requirement: Naming a new set
New set… SHALL take a name of at most 40 characters and show the id it comes to as it is typed: accents dropped, lower case, each run of other characters one hyphen, none at either end, at most 40 characters. A name whose id is under 3 characters SHALL be refused with that id and the rule.

#### Scenario: Name to id
- **WHEN** the player types "Brass & Bone"
- **THEN** the sheet says the id will be `brass-bone`

#### Scenario: Too short
- **WHEN** the player names a set "Me"
- **THEN** it is refused saying the name comes to `me`

### Requirement: New set collisions
A new set whose id is already used by the bundled set, "My dice", an installed package or another personal set SHALL be refused naming the id, keeping the name in the field.

#### Scenario: Name taken
- **WHEN** the new set's id comes to `steel` and `steel` is installed
- **THEN** the sheet says there is already a set with the id `steel` on this phone

### Requirement: Creating a new set
A new set SHALL be created only after every check, the validator included, has passed; it SHALL start at the default weight, translucency and size and be immediately on the set list, in the picker and in notation. It SHALL be created even with nothing drawn and stay selected in the sheet.

#### Scenario: Empty new set
- **WHEN** a new set is named with nothing drawn
- **THEN** the set exists and the sheet says nothing is drawn yet

### Requirement: Named sets hold copies
Saving into a named set SHALL copy the current drawing into that set's own drafts. Later drawing SHALL change "My dice" but not the named set until it is saved into again.

#### Scenario: Drawing after saving
- **WHEN** a drawing saved into `brass-bone` is changed
- **THEN** `brass-bone` keeps the saved version and "My dice" has the new one

### Requirement: Exported atlases
Atlases SHALL be painted at 256 px per cell in the catalogue's grid (a d20 1280×1024, a d6 768×512), cells nobody drew on SHALL be left transparent, and each cell SHALL be painted with the turn and size that put the drawing on the die as the Solid view shows it.

#### Scenario: One face drawn
- **WHEN** only face 0 of a d6 is drawn
- **THEN** the atlas is 768×512 with only cell 0 non-transparent

### Requirement: Rasterising marks
Marks SHALL be rasterised anti-aliased from the vectors and clipped to the face outline; eraser strokes SHALL clear to transparent in the atlas.

#### Scenario: Erasing on a black die
- **WHEN** a stroke is erased and the die is black
- **THEN** the erased area shows the black body, not white

### Requirement: Reproducible export
The exported zip's entries SHALL be in name order with a fixed timestamp, so an unchanged package exports to identical bytes.

#### Scenario: Exporting twice
- **WHEN** "My dice" is exported twice without changes
- **THEN** both zips are byte-identical

### Requirement: Atlas failure is contained
If an atlas cannot be painted, that die SHALL be included without artwork and print its labels; the other dice SHALL be unaffected.

#### Scenario: Out of memory for one atlas
- **WHEN** painting one die's atlas fails
- **THEN** the package is still built with that die printing numbers

### Requirement: Personal package rebuilt lazily
"My dice" and named sets SHALL be rebuilt when the dice-set folder is read and only when one of their records has changed since the last build.

#### Scenario: No changes
- **WHEN** the dice-set folder is read twice without any drawing changing
- **THEN** the package is not rebuilt the second time

### Requirement: Licence gate
A personal set's export SHALL be disabled until a licence is chosen from CC0 1.0 (public domain) `CC0-1.0`, CC BY 4.0 `CC-BY-4.0`, CC BY-SA 4.0 `CC-BY-SA-4.0`, MIT `MIT`, GPL-2.0-or-later `GPL-2.0-or-later` and All rights reserved `LicenseRef-All-Rights-Reserved`. Licence names SHALL NOT be translated.

#### Scenario: Export before licence
- **WHEN** the "My dice" details screen is opened with no licence chosen
- **THEN** Export is disabled

### Requirement: Licence persisted
The chosen licence SHALL be written into the installed package as well as the exported zip, and SHALL survive later rebuilds.

#### Scenario: Drawing after export
- **WHEN** a licence is chosen, the set exported and a new stroke drawn
- **THEN** the details screen still shows the chosen licence

### Requirement: No author written
The designer SHALL NOT write an `author` into a package it builds.

#### Scenario: Exported set file
- **WHEN** an exported `diceset.toml` is read
- **THEN** it has no `author` field

### Requirement: Validated before sharing
A personal set's package SHALL pass the validator before its zip is offered to the share sheet.

#### Scenario: Export
- **WHEN** Export is pressed
- **THEN** the package is validated before the share sheet opens

### Requirement: Doodle this die
Long-pressing a die in a roll's result breakdown, dropped dice and set-specific dice included, SHALL offer a one-line "Doodle this die" menu; choosing it SHALL open the designer on that die's Faces step with its draft. Screen readers SHALL be told what the long press does.

#### Scenario: Long-press a d6 result
- **WHEN** the player long-presses a d6 in the breakdown and chooses Doodle this die
- **THEN** the designer opens on that d6's faces

### Requirement: Quick mode changes nothing
Opening the designer through Doodle this die SHALL NOT save anything or change the current roll.

#### Scenario: Back without drawing
- **WHEN** the designer opened by Doodle this die is left without drawing
- **THEN** the formula and result on the tray are unchanged

### Requirement: Opening die
The designer SHALL open on the die it was asked for, and on the default set's d6 when no die was named or the named die is no longer installed.

#### Scenario: Die from a removed set
- **WHEN** Doodle this die is chosen for a die whose set has since been removed
- **THEN** the designer opens on the d6

### Requirement: Mark limit
A face SHALL hold at most 200 marks (strokes, fills, stamps and a face of pips each count once). The designer SHALL warn when 20 or fewer marks remain and refuse further marks at the limit.

#### Scenario: Nearly full face
- **WHEN** a face reaches 180 marks
- **THEN** a warning says the face is nearly full

### Requirement: Draft limit
At most 50 drafts SHALL be kept per device; drawing on a 51st die SHALL drop the draft untouched for longest, never the one being drawn. An empty drawing SHALL NOT be kept as a draft.

#### Scenario: Fifty-first die
- **WHEN** 50 drafts exist and the player draws on a new die
- **THEN** the least recently touched draft is removed and the new one kept

### Requirement: On-device only
Nothing the designer makes SHALL leave the phone unless the user shares an exported zip, and nothing SHALL be shareable until a licence has been chosen.

#### Scenario: Drawing without sharing
- **WHEN** the player draws and saves without exporting
- **THEN** no data leaves the device
