# dice-set-format Specification

## Purpose

Defines the dice-set package: a folder holding a `diceset.toml` and optional pictures that describes dice (and optionally tables), the fields and defaults of that file, the closed shape catalogue, the atlas layout, how faces are labelled, and the packages the app writes itself. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Package layout
A dice-set package SHALL be a folder whose only required file is `diceset.toml` at its root. Any other file in the folder SHALL be used only when `diceset.toml` references it, and files it does not reference SHALL be ignored. A package MAY carry an optional `README.md` and `LICENSE`.

#### Scenario: Minimal package
- **WHEN** a folder contains a valid `diceset.toml` and nothing else
- **THEN** it is a complete package

#### Scenario: Unreferenced file
- **WHEN** a package contains a picture that no field of `diceset.toml` names
- **THEN** the picture is ignored

### Requirement: Dice, tables or both
A package SHALL be able to define dice (`[[die]]` entries), table looks (`[[table]]` entries, whose fields are specified by the tables capability), or both, in the same `diceset.toml`.

#### Scenario: Table-only package
- **WHEN** a package defines one `[[table]]` and no `[[die]]`
- **THEN** it is a valid package that contributes a table and no dice

### Requirement: No privileged package
The built-in dice SHALL be described as a dice set in this same format and SHALL pass the same validator as any other package; no code path SHALL treat the built-in set's file format differently.

#### Scenario: Built-in set validated
- **WHEN** the app loads its bundled set
- **THEN** the bundled `diceset.toml` goes through the same validation as a downloaded one

### Requirement: Format version
`diceset.toml` MUST contain an integer `format`. The app SHALL read format `1` and SHALL refuse a package that declares any other value, including one newer than it knows.

#### Scenario: Current format
- **WHEN** a package declares `format = 1`
- **THEN** the format check passes

#### Scenario: Newer format
- **WHEN** a package declares `format = 2`
- **THEN** it is refused with a message naming the format the app reads

### Requirement: Set identity fields
`diceset.toml` MUST contain a `[set]` table with string fields `id`, `name` and `version`. `version` SHALL be treated as a semantic version for display and updates.

#### Scenario: Missing name
- **WHEN** the `[set]` table has no `name`
- **THEN** the package is refused with a missing-field error

### Requirement: Set id rule
`set.id` MUST be 3 to 40 characters of lower-case letters, digits and hyphens, starting and ending with a letter or digit. The id SHALL be the package's folder name when installed and the `setref` notation uses for it.

#### Scenario: Valid id
- **WHEN** `set.id = "brass-and-bone"`
- **THEN** the id is accepted

#### Scenario: Too short or malformed
- **WHEN** `set.id` is `"me"` or `"-brass"` or `"Brass"`
- **THEN** the package is refused with an error naming the id rule

#### Scenario: Id starting with a digit
- **WHEN** a set's id starts with a digit, such as `3dice`
- **THEN** the set installs and rolls from the picker
- **AND** a typed formula names it only inside braces, such as `{3dice:d6}`

### Requirement: Descriptive set fields
`set.author`, `set.license`, `set.description` and `set.homepage` SHALL be optional strings that the app only displays. Nothing in the app SHALL enforce or interpret a licence, and a package without one SHALL NOT be refused for it.

#### Scenario: No licence
- **WHEN** a package has no `license`
- **THEN** it installs, and nothing about its use is restricted by the app

### Requirement: Homepage is https only
`set.homepage` MUST start with `https://`; any other value SHALL be refused. The homepage SHALL be shown as text and opened only when the user explicitly taps it.

#### Scenario: Plain http homepage
- **WHEN** `homepage = "http://example.org"`
- **THEN** the package is refused with an error saying the homepage has to start with `https://`

### Requirement: Licence identifiers
`license` SHOULD be an SPDX identifier, with the `LicenseRef-` form for anything SPDX has no identifier for. The licence SHALL be shown on the set's details screen exactly as written.

#### Scenario: SPDX licence shown
- **WHEN** a package declares `license = "CC-BY-4.0"`
- **THEN** its details screen shows `CC-BY-4.0` as its licence

### Requirement: Die entry fields
Each `[[die]]` entry MUST have `id`, `shape` and `faces`, and MAY have `labels`, `read`, `texture` and any material key. An entry missing a required field SHALL refuse the package.

#### Scenario: Die without shape
- **WHEN** a `[[die]]` entry has no `shape`
- **THEN** the package is refused with a missing-field error for that die

### Requirement: Die id rule
`die.id` MUST be 1 to 40 characters of lower-case letters, digits and hyphens, starting and ending with a letter or digit, and MUST be unique within the set.

#### Scenario: Duplicate die id
- **WHEN** two `[[die]]` entries both have `id = "d6"`
- **THEN** the package is refused with a duplicate-id error

### Requirement: Standard die ids
The ids `d2`, `d4`, `d6`, `d8`, `d10`, `d10-tens`, `d12`, `d18`, `d20` and `df` SHALL be the standard ids that plain typed notation resolves. There SHALL be no `d100` die: `d100` and `d%` resolve to a `d10-tens` and `d10` pair.

#### Scenario: Plain notation resolves a standard id
- **WHEN** a set defines a die with `id = "d20"` and the formula `brass:2d20` is rolled
- **THEN** two of that set's `d20` dice are thrown

### Requirement: Set-specific dice
A die with any id other than a standard one SHALL be reachable through braced notation (`3{skull-d6}`, or `3{brass:skull-d6}` for a named set) and through the dice picker, which writes the braces.

#### Scenario: Custom die by braces
- **WHEN** a set `brass` defines `skull-d6` and the formula `3{brass:skull-d6}kh1` is rolled
- **THEN** three of that die are thrown and the highest is kept

### Requirement: Closed shape catalogue
`die.shape` MUST name one of exactly eight catalogue shapes: `coin` (2 faces), `elongated-square-bipyramid` (4), `cube` (6), `octahedron` (8), `pentagonal-trapezohedron` (10), `dodecahedron` (12), `enneagonal-trapezohedron` (18) and `icosahedron` (20). Any other name, including `mesh`, SHALL be refused as an unknown shape.

#### Scenario: Unknown shape
- **WHEN** `shape = "rhombic-triacontahedron"`
- **THEN** the package is refused with an error listing the catalogue's shapes

#### Scenario: Mesh is not supported
- **WHEN** `shape = "mesh"`
- **THEN** the package is refused with an unknown-shape error saying author-supplied meshes are not in this version

### Requirement: Any dice on catalogue shapes
A set SHALL be free to define any number of dice on catalogue shapes, with any face values and any artwork, within the field limits.

#### Scenario: Two dice on one shape
- **WHEN** a set defines both `d6` and `rune-d6` with `shape = "cube"`
- **THEN** both dice are available

### Requirement: Face values
`die.faces` MUST be a list of integers with exactly as many entries as the shape has faces, each in the range −9999 to 9999, given in the catalogue's face order. Duplicate values SHALL be allowed.

#### Scenario: Wrong face count
- **WHEN** a `cube` die lists five values
- **THEN** the package is refused with an error saying a cube needs 6 faces

#### Scenario: Value out of range
- **WHEN** a face value is 10000
- **THEN** the package is refused with an error giving the range −9999 to 9999

#### Scenario: Repeated values
- **WHEN** a `cube` die has `faces = [1, 2, 3, 1, 2, 3]`
- **THEN** the die is accepted

### Requirement: Face labels
`die.labels` SHALL be an optional list of strings, one per face, printed on faces that carry no artwork. When it is absent each face's label SHALL be its value as text, with a negative value written with the typographic minus U+2212. A `labels` list whose length differs from the face count SHALL refuse the package.

#### Scenario: Default labels
- **WHEN** a die has `faces = [-1, -1, 0, 0, 1, 1]` and no `labels`
- **THEN** its labels are `−1`, `−1`, `0`, `0`, `1`, `1` with U+2212 as the minus

#### Scenario: Label count mismatch
- **WHEN** a six-faced die has five labels
- **THEN** the package is refused

### Requirement: Label length
A label SHALL be at most 4 characters; a longer label SHALL be cut to its first 4 characters with a warning, and the package SHALL still install.

#### Scenario: Long label
- **WHEN** a label is `"crit!"`
- **THEN** it is printed as `crit` and the report carries a truncation warning

### Requirement: Dice are read face up
`die.read` SHALL default to `face-up`, which SHALL be its only accepted value: every die is read from the face on top. Any other value, including the retired `vertex-up`, SHALL refuse the package.

#### Scenario: Retired vertex-up
- **WHEN** a die declares `read = "vertex-up"`
- **THEN** the package is refused with an error saying reading the top corner went with the tetrahedron

### Requirement: Retired tetrahedron
`shape = "tetrahedron"` SHALL be refused, and the error SHALL tell the author to write `shape = "elongated-square-bipyramid"`, drop `read = "vertex-up"` and paint four long faces.

#### Scenario: Old d4 set
- **WHEN** a set file declares a die with `shape = "tetrahedron"`
- **THEN** the package is refused with the replacement instructions in the message

### Requirement: Die texture reference
`die.texture` SHALL be optional and, when given, MUST be a relative path inside the package folder to a `.png` or `.webp` atlas laid out in the shape's atlas grid.

#### Scenario: Texture in a subfolder
- **WHEN** a die declares `texture = "textures/d20.png"` and the file exists
- **THEN** the die uses that atlas

### Requirement: Material defaults and overrides
A `[defaults]` table MAY set any material key for every die in the set, and any `[[die]]` entry MAY override any of them for itself. The material keys SHALL be `color`, `number_color`, `roughness`, `metallic`, `size_mm`, `density`, `translucency`, `restitution`, `friction`, `edge_rounding`, `glow` and `glow_color`.

#### Scenario: Per-die colour override
- **WHEN** `[defaults]` sets `color = "#e8dcc0"` and one die sets `color = "#2b2b2b"`
- **THEN** that die is `#2b2b2b` and every other die is `#e8dcc0`

### Requirement: Material default values
A key set neither on the die nor in `[defaults]` SHALL take the app default: `color` `#e8dcc0`, `number_color` `#2b2b2b`, `roughness` 0.35, `metallic` 0, `size_mm` 16, `density` 1.2 g/cm³, `translucency` 0, `restitution` 0.55, `friction` 0.5, `edge_rounding` 0.03, `glow` 0, and `glow_color` equal to the die's `color`.

#### Scenario: Empty die entry
- **WHEN** a die sets no material keys and the set has no `[defaults]`
- **THEN** the die is 16 mm across, bone-coloured `#e8dcc0` with `#2b2b2b` numerals, and does not glow

### Requirement: Material ranges
Material numbers SHALL be held to these ranges: `roughness` and `metallic` 0–1, `size_mm` 8–40, `density` 0.5–8, `translucency` and `glow` 0–100 (per cent), `restitution` 0–0.8, `friction` 0.1–1.0, `edge_rounding` 0.015–0.06.

#### Scenario: Oversized die
- **WHEN** a die declares `size_mm = 60`
- **THEN** it is used as 40 mm

### Requirement: Colour values
`color`, `number_color` and `glow_color` MUST be strings of the form `#rrggbb` or `#aarrggbb`; a six-digit colour SHALL be opaque. Any other value SHALL refuse the package.

#### Scenario: Not a colour
- **WHEN** `color = "bone"`
- **THEN** the package is refused with an error saying the key has to be a colour like `#e8dcc0`

### Requirement: Translucency
`translucency` above 0 SHALL draw the die's body as resin that lets the table and dice behind it show through, tinted by the die's `color`, wholly at 100. Numerals and artwork SHALL stay fully opaque at every translucency.

#### Scenario: Glass die keeps legible numbers
- **WHEN** a die has `translucency = 100`
- **THEN** its body is clear and its numerals and artwork are drawn opaque

### Requirement: Edge rounding is physical
`edge_rounding` SHALL be a share of `size_mm` that sets how round the die's edges and corners are, both in the physics collision shape and in the rendered die, which SHALL use the same rounding. Every catalogue solid, the long d4's points included, SHALL get the rounding it asks for.

#### Scenario: Default rounding
- **WHEN** a 16 mm die gives no `edge_rounding`
- **THEN** its edges are rounded by 0.03 of its size, 0.48 mm, in both the solver and the renderer

### Requirement: Glow
`glow` SHALL make the die emit light of its own in `glow_color`, so faces turned from the lamps show the glow rather than going dark. Glow SHALL be a look only: the physics SHALL NOT read it, printed numerals and artwork SHALL NOT glow, it SHALL NOT light anything around the die, and it SHALL be independent of `translucency`.

#### Scenario: Black ink on a glowing die
- **WHEN** a die has `glow = 100` and black numerals
- **THEN** the body glows and the numerals stay black

### Requirement: Size is the circumscribed diameter
`size_mm` SHALL be the diameter of the sphere the die's corners lie on, whatever the shape, so dice of one `size_mm` are equally wide at their widest. Half of it SHALL be the bounding radius used by the table's capacity rule.

#### Scenario: Same width across shapes
- **WHEN** a d6, a d12 and a d20 all have `size_mm = 16`
- **THEN** each is 16 mm across its corners

### Requirement: Atlas grid
A die's atlas SHALL be a grid of square cells with ceil(√n) columns and as many rows as needed for the shape's n faces, face i in cell i reading left to right and top to bottom. The layout SHALL be defined by the app and SHALL NOT vary per package.

#### Scenario: d20 grid
- **WHEN** an atlas is drawn for an `icosahedron`
- **THEN** it is a 5×4 grid and face 7 is in column 2, row 1 (counting from 0)

#### Scenario: d6 grid
- **WHEN** an atlas is drawn for a `cube`
- **THEN** it is a 3×2 grid

### Requirement: Cell orientation
Up SHALL be `+z` in the tray, the physics and the renderer. A face's up direction SHALL be `+z` projected onto the face's plane, and for a face pointing straight up or down `+y` SHALL be used instead. A face's circumscribed circle SHALL fill its cell. This rule SHALL NOT change.

#### Scenario: Upright artwork
- **WHEN** an author draws a numeral upright in a cell
- **THEN** it appears with its top towards `+z` on that face of the die

### Requirement: Face order
Faces SHALL be numbered from the top of the shape's reference orientation downwards and anticlockwise around each ring starting from the `+x` side, face 0 being the one up when the die is unturned. This order SHALL be the order `faces` and `labels` are read in and the order atlas cells are filled, and SHALL NOT change.

#### Scenario: Face 0
- **WHEN** a die is in its reference orientation
- **THEN** the face up is face 0, the first entry of `faces` and the first atlas cell

### Requirement: The long d4
The `elongated-square-bipyramid` SHALL be a square prism with a short pyramid on each end. In units of the bounding radius it SHALL be 0.8 wide, its prism 1.4 long and each end 0.3, with its points on the bounding sphere so it is `size_mm` long (2.5:1 overall). It SHALL be read from the long face on top; its four long faces SHALL be its four values and cells, and its ends SHALL carry no value and no cell and be drawn in the die's colour.

#### Scenario: d4 values
- **WHEN** a d4 declares `faces = [1, 2, 3, 4]`
- **THEN** the four values belong to the four long faces and the ends carry nothing

### Requirement: d4 never rests on an end
A long d4 SHALL tip off an end onto a long face, and one found resting on an end anyway SHALL be treated as cocked and thrown again.

#### Scenario: Landing on a point
- **WHEN** a long d4 comes to rest on an end
- **THEN** it is re-thrown like any other cocked die

### Requirement: d4 atlas cells
The long d4's atlas cells SHALL hold each long face as a long rectangle stood upright in its square cell, the long side along the die.

#### Scenario: Drawing a d4 face
- **WHEN** an author draws a d4 atlas
- **THEN** each of the four cells holds an upright rectangle that maps to one long face

### Requirement: Bundled numbering
The bundled set SHALL number each die so opposite faces sum to one more than the face count (for values 1..n), with the pairing derived from the solid's geometry; the same pairing SHALL apply to other value lists (Fudge minus opposite plus, tens d10 `0` opposite `90`; long d4 1 opposite 4 and 2 opposite 3). Authors SHALL NOT be obliged to follow it.

#### Scenario: Bundled d6
- **WHEN** the bundled d6 is rolled and shows 2
- **THEN** the face resting on the table is 5

#### Scenario: Author's own order
- **WHEN** an author lists `faces = [1, 2, 3, 4, 5, 6]` in face order
- **THEN** the app prints them in that face order without re-pairing them

### Requirement: Weight shown in grams
A set's details screen SHALL show a Physical block giving each die's weight in grams, computed as `density` times the exact volume of the shape at its `size_mm`. A set whose dice differ SHALL show a range ("0.3–1.6 g") and a single figure only when both ends print the same.

#### Scenario: Built-in d6
- **WHEN** a 16 mm cube of density 1.2 is shown
- **THEN** its weight reads 0.9 g

### Requirement: Size shown as a percentage
The Physical block SHALL show size as a percentage of the 16 mm average die and translucency in per cent, each as a range when the dice differ.

#### Scenario: Larger set
- **WHEN** a set's dice are 24 mm
- **THEN** Size reads 150 %

### Requirement: Imported sets are read-only
The Physical values of a set installed from a package SHALL NOT be editable on the phone. Sets the phone wrote ("My dice" and named personal sets) SHALL carry −/+ steppers of 0.1 g, 5 % translucency and 5 % size, each applied to the live value so rapid taps accumulate.

#### Scenario: Imported set details
- **WHEN** the details screen of an installed package is shown
- **THEN** its Physical block has no steppers and says the values are declared in its `diceset.toml`

### Requirement: Personal set physical limits
A personal set's size stepper SHALL be clamped to 50–150 % of 16 mm. Its weight stepper SHALL move the set's `density`, measured against a d6 of the set's current size, and SHALL keep density within 0.5–8.

#### Scenario: Weight at the bound
- **WHEN** the weight stepper is pressed repeatedly upwards
- **THEN** it stops when the density reaches 8

### Requirement: Personal physical record
A personal set's weight, translucency and size SHALL be kept in a record of their own outside the package (`filesDir/mine-physical.txt` for "My dice", `filesDir/personal-sets/<id>/physical.txt` for a named set) and written into the package as its `[defaults]`, then read back through the validator.

#### Scenario: Stepper survives a redraw
- **WHEN** the size of "My dice" is raised and a new stroke is drawn
- **THEN** the rebuilt package still declares the raised size

### Requirement: My dice package
The app SHALL build a package with id `mine`, named "My dice", from the face designer's drafts, from table photographs and from its physical record. When it has no drawn dice and no photo tables it SHALL not exist as a package; with photos and no drawings it SHALL be a table-only package.

#### Scenario: Photos only
- **WHEN** a phone has a table photo and no drawings
- **THEN** `mine` is installed as a package with one table and no dice

### Requirement: Named personal sets
The app SHALL support any number of named personal sets whose id is derived from the user-given name and MUST pass the `set.id` rule. An id already used by the bundled set, `mine`, an installed package or another named set SHALL be refused, never merged.

#### Scenario: Colliding name
- **WHEN** a new set is named so its id comes to `mine`
- **THEN** it is refused and nothing is written

### Requirement: Named set records
Each named set SHALL keep its records under `filesDir/personal-sets/<id>/` (name, drafts, physical values) and its package in `dicesets/<id>/`. It SHALL start at the default weight, translucency and size, carry no photo tables, and stay on the set list when empty.

#### Scenario: Empty named set
- **WHEN** a named set has nothing drawn in it
- **THEN** it still appears on the set list

### Requirement: Removing personal sets
Removing a named personal set SHALL remove its records with its package. Removing "My dice" SHALL remove only its package.

#### Scenario: Removed named set stays gone
- **WHEN** a named set is removed
- **THEN** its records are deleted and the package is not rebuilt at the next reading

### Requirement: Per-die finish in app-written packages
A die in an app-written package whose material, colour or edges were chosen in the designer, or which was copied from a non-standard material, SHALL carry `color`, `number_color`, `roughness`, `metallic`, `translucency` and `edge_rounding` as its own keys over `[defaults]`, and SHALL keep its own translucency when the details screen moves the set's.

#### Scenario: Plastic stays plastic
- **WHEN** a die was set to Plastic in the designer and the set's translucency stepper is raised
- **THEN** that die stays opaque

### Requirement: App-written package layout
An app-written package SHALL use the ordinary layout: a `diceset.toml`, one `textures/<die-id>.png` per drawn die at 256 px per atlas cell with undrawn cells left transparent, and one `tables/<table-id>.webp` per photo table.

#### Scenario: Drawn d20
- **WHEN** "My dice" contains a drawn d20
- **THEN** the package holds `textures/d20.png` of 1280×1024 pixels

### Requirement: App-written packages are rebuilt from records
An app-written package SHALL be rebuilt from its records whenever any of them has changed, so a deleted drawing is a die gone at the next reading. It SHALL be swapped into place through a staging folder so a concurrent reader sees the previous complete package; folders beginning with a dot SHALL NOT be treated as packages.

#### Scenario: Deleted drawing
- **WHEN** the only drawing of a die is deleted and the set folder is read again
- **THEN** that die is no longer in the package

### Requirement: App-written packages are validated
An app-written package SHALL pass the validator before it is written to `dicesets/` and again before its zip is offered for sharing; one that does not validate SHALL NOT be written or offered.

#### Scenario: Validation before export
- **WHEN** "My dice" is exported
- **THEN** the package is validated before the share sheet opens

### Requirement: App-written packages are ordinary packages
An app-written package SHALL be listed, read back, validated, switched off and removed like any other package, and its dice SHALL resolve in notation like any other (`mine:d20`).

#### Scenario: Rolling My dice
- **WHEN** the formula `mine:d20` is rolled
- **THEN** the d20 from "My dice" is thrown

### Requirement: Export as an installable zip
Exporting an app-written package SHALL produce a zip of its folder, handed to another app through the share sheet, that the ordinary install path accepts. "My dice" SHALL export as `my-dice.zip` and a named set as `<id>.zip`.

#### Scenario: Round trip to another phone
- **WHEN** an exported `my-dice.zip` is installed from a file on another phone
- **THEN** it installs as a package with id `mine`

### Requirement: Unspecified licence in app-written packages
A package the app writes SHALL declare `license = "unspecified"` until a licence has been chosen, and nothing the app shares SHALL carry `unspecified`.

#### Scenario: Fresh drawing
- **WHEN** "My dice" is built before any licence is chosen
- **THEN** its `diceset.toml` says `license = "unspecified"`

### Requirement: Texture lookup is scoped to its package
A die's or table's texture path SHALL be resolved only inside the package that declared it, so two packages may use the same path without conflict. The bundled package's pictures SHALL be served from the app's own resources and matched before any installed folder.

#### Scenario: Same path in two packages
- **WHEN** two installed packages both ship `textures/d20.png`
- **THEN** each package's d20 is drawn with its own file

### Requirement: Atlas decoding and caching
A die's atlas SHALL be decoded off the main thread and kept per package and file version for as long as the renderer's engine lives. When the file's size or modification time changes it SHALL be decoded again; a file that will not decode SHALL be remembered as empty for that version.

#### Scenario: Redrawn and rolled again
- **WHEN** "My dice" is rewritten and the same die is rolled again
- **THEN** the die shows the new drawing

### Requirement: Atlas colour handling
Atlas pixels SHALL be applied with straight (not premultiplied) alpha as sRGB over the die's body colour, so an opaque pixel is drawn in its own colour, not tinted by the body.

#### Scenario: Yellow pip on black die
- **WHEN** an atlas has an opaque yellow pip and the die's colour is black
- **THEN** the pip is drawn yellow

### Requirement: Artwork failure never breaks a roll
A texture that is missing, outside its package, over a limit or undecodable SHALL produce report lines and the die SHALL be drawn as a die with no artwork. The path, size and dimensions SHALL each be checked, in that order, before any bytes reach an image decoder.

#### Scenario: Corrupt atlas
- **WHEN** an installed atlas becomes unreadable on disk
- **THEN** the die rolls showing its printed labels

### Requirement: Drawing or label per face
A face whose atlas cell holds any visible pixel SHALL carry the drawing on the body colour and no label; a face whose cell is wholly clear SHALL carry its printed label in `number_color`. A die with no texture SHALL print every face.

#### Scenario: Partly drawn atlas
- **WHEN** a d6 atlas draws a skull in cell 0 and leaves the rest clear
- **THEN** face 0 shows only the skull and faces 1–5 show their labels

### Requirement: What a printed face shows
A printed face SHALL show its label when the built-in font can draw it (digits, `+`, `−`, `×`, `%`, `.`), its value when it cannot, and nothing when the label is empty.

#### Scenario: Emoji label
- **WHEN** a face labelled `💀` with value 1 is printed
- **THEN** the face shows `1`

#### Scenario: Blank label
- **WHEN** a face's label is the empty string
- **THEN** the face is printed blank

### Requirement: Typographic minus only where the app chooses text
The app SHALL write negative values with U+2212 when it chooses the printed text (no `labels`, or the value fallback). A label the author wrote SHALL be printed exactly as written, hyphen included.

#### Scenario: Author's hyphen
- **WHEN** an author writes `labels` containing `"-1"`
- **THEN** the face is printed with the hyphen as written

### Requirement: Ambiguous numerals are dotted
A printed label SHALL be marked with a trailing dot when turning it upside down gives a different label the same die also carries. Labels that turn into themselves or into nothing readable SHALL NOT be marked, and numbers shown upright in the result sheet SHALL NOT be marked.

#### Scenario: d20 six and nine
- **WHEN** a d20 numbered 1–20 is printed
- **THEN** its 6 and 9 are printed as `6.` and `9.`

#### Scenario: d6 six
- **WHEN** a d6 numbered 1–6 is printed
- **THEN** its 6 is printed without a dot

### Requirement: Built-in font only
Printed labels SHALL use the app's one built-in font; a set SHALL NOT choose a font, and custom lettering SHALL be shipped as texture artwork.

#### Scenario: Custom lettering
- **WHEN** an author wants their own typeface
- **THEN** they draw it into the atlas, and the app's font is not used on those faces

### Requirement: Example set
The repository's `examples/` folder SHALL hold a valid package with one die on every catalogue shape and one fully transparent atlas per shape at 256 px per cell in the shape's grid, checked against the catalogue by a test.

#### Scenario: Catalogue changes
- **WHEN** the catalogue's grid for a shape no longer matches its example atlas
- **THEN** the test in the format module fails
