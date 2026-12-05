# dice-set-validation Specification

## Purpose

Defines how every dice-set package is checked before and after it is installed — the errors that refuse it, the warnings it installs with, the limits it is held to — and how installed packages are kept isolated from each other and from the app, since a package is data written by a stranger. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: One validator for every source
Every package SHALL pass the same validator whatever its origin: a URL install, a file picked on the phone, a package the app writes itself (face designer, photo tables), the sample sets the app installs and the bundled set. No code path SHALL install, load or share a package without it.

#### Scenario: App's own export
- **WHEN** "My dice" is about to be shared
- **THEN** it is validated exactly as a downloaded package would be

### Requirement: All or nothing
A package with any error SHALL be rejected entirely. There SHALL be no partially installed state, and a rejected install SHALL leave any package already installed under that id untouched.

#### Scenario: One bad die
- **WHEN** a package defines nine valid dice and one with an unknown shape
- **THEN** none of it is installed

### Requirement: Complete report
Validation SHALL report every error and warning it finds, not only the first. Each line SHALL carry its severity, the file and, where known, the line number, written as `file:line: severity: text`.

#### Scenario: Several mistakes
- **WHEN** a set file has a bad set id on line 4 and a wrong face count on line 14
- **THEN** the report lists both, as `diceset.toml:4: error: …` and `diceset.toml:14: error: …`

### Requirement: Set file present and bounded
A package MUST have `diceset.toml` at its root, and the file MUST be at most 1 MiB; a missing or larger file SHALL refuse the package before it is parsed.

#### Scenario: Oversized set file
- **WHEN** `diceset.toml` is 2 MiB
- **THEN** the package is refused with a file-too-large error and the file is not parsed

### Requirement: TOML syntax
`diceset.toml` SHALL be parsed as TOML 1.0; any syntax error SHALL refuse the package and be reported with its line.

#### Scenario: Unclosed string
- **WHEN** the set file has an unterminated string on line 7
- **THEN** the package is refused with a syntax error at line 7

### Requirement: Fields read by name only
Every field SHALL be read by name and checked individually into plain data; the validator SHALL NOT use reflection or polymorphic deserialization, SHALL NOT substitute a default for a value that failed to read, and nothing in a package SHALL ever be executed.

#### Scenario: Script in a package
- **WHEN** a package contains a shell script
- **THEN** the script is never run

### Requirement: Missing and wrong-typed fields
A missing required field, or a field whose value is of the wrong kind (a string where a number is expected, for example), SHALL refuse the package.

#### Scenario: Faces as strings
- **WHEN** a die declares `faces = ["1", "2"]`
- **THEN** the package is refused with a wrong-type error for `faces`

### Requirement: Unknown keys
A key the app does not know, at the top level, in `[set]`, `[defaults]`, a `[[die]]` or a `[[table]]`, SHALL be ignored with a warning so the format can grow.

#### Scenario: Future field
- **WHEN** a die carries `sparkle = true`
- **THEN** the package installs and the report warns that `sparkle` is not known

### Requirement: Identifier errors
A set, die or table id that breaks its slug rule, or a die or table id used twice in one package, SHALL refuse the package.

#### Scenario: Two tables with one id
- **WHEN** two `[[table]]` entries share `id = "felt"`
- **THEN** the package is refused with a duplicate-id error

### Requirement: Shape and face errors
An unknown shape (`mesh` and `tetrahedron` included), a `faces` list whose length is not the shape's face count, a `labels` list whose length is not the face count, and a face value outside −9999..9999 SHALL each refuse the package.

#### Scenario: d12 with eleven faces
- **WHEN** a `dodecahedron` die lists 11 values
- **THEN** the package is refused with a face-count error

### Requirement: Unknown named presets
A `read`, `sound`, `light` or `color_mode` value that names something the app does not have SHALL refuse the package.

#### Scenario: Unknown sound
- **WHEN** a table declares `sound = "marble-bowl"` and the app has no such sound
- **THEN** the package is refused

### Requirement: File references stay inside the package
A file reference MUST be a non-empty relative path inside the package: one starting with `/` or `\`, carrying a drive letter, containing a `..` segment or an empty segment (with either slash as a separator) SHALL refuse the package. A picture reference MUST end in `.png` or `.webp`.

#### Scenario: Path traversal
- **WHEN** a die declares `texture = "../../etc/passwd.png"`
- **THEN** the package is refused with an error saying the path points outside the package

#### Scenario: Windows-style traversal
- **WHEN** a die declares `texture = "..\\..\\x.png"`
- **THEN** the package is refused

#### Scenario: Wrong extension
- **WHEN** a die declares `texture = "textures/d6.jpg"`
- **THEN** the package is refused with an error listing `png` and `webp`

### Requirement: Referenced file present
A file reference that names a file not in the package SHALL refuse the package.

#### Scenario: Missing atlas
- **WHEN** a die names `textures/d20.png` and no such file exists
- **THEN** the package is refused with an error naming the missing file

### Requirement: Texture byte limits
A single texture file MUST be at most 4 MiB and all textures referenced by one package together MUST be at most 24 MiB; the size SHALL be checked before the file is read, and exceeding either limit SHALL refuse the package.

#### Scenario: Many medium textures
- **WHEN** a package references nine 3 MiB textures
- **THEN** it is refused because its textures come to more than 24 MiB together

### Requirement: Texture dimensions from the header
A texture's width and height SHALL be read from its PNG `IHDR` or WebP header before any image decoder sees the bytes, and a texture wider or taller than 2048 pixels SHALL refuse the package without being decoded.

#### Scenario: Decompression bomb
- **WHEN** a PNG's header claims 30000×30000 pixels
- **THEN** the package is refused with a texture-too-large error and the image is never decoded

### Requirement: Texture kind matches its name
A texture whose bytes do not form a readable header of the kind its extension claims SHALL refuse the package.

#### Scenario: Renamed file
- **WHEN** `d6.png` contains HTML
- **THEN** the package is refused with an error saying it is not a png the app can read

### Requirement: Non-finite numbers refused
Any numeric physics or material value that is not finite (NaN or infinity) SHALL refuse the package.

#### Scenario: NaN density
- **WHEN** a die declares `density = nan`
- **THEN** the package is refused with an error saying the value is not a number the physics can use

### Requirement: Out-of-range numbers clamped
A finite numeric value outside its range — a material value, a table's tiling (1 to 32 repeats) or tile size — SHALL be brought to the nearest bound with a warning, and the package SHALL install.

#### Scenario: Bouncy die
- **WHEN** a die declares `restitution = 0.95`
- **THEN** the package installs with the die at 0.8 and a warning saying so

### Requirement: Malformed colours refused
A colour value that is not `#rrggbb` or `#aarrggbb` SHALL refuse the package.

#### Scenario: Short colour
- **WHEN** `number_color = "#fff"`
- **THEN** the package is refused

### Requirement: Homepage scheme
A `homepage` that does not start with `https://` SHALL refuse the package.

#### Scenario: javascript link
- **WHEN** `homepage = "javascript:alert(1)"`
- **THEN** the package is refused

### Requirement: Missing standard dice warned
A package that defines at least one die but lacks some of the standard ids (`d2`, `d4`, `d6`, `d8`, `d10`, `d10-tens`, `d12`, `d18`, `d20`, `df`) SHALL install with a warning naming the missing ones, saying notation will use the bundled set for those.

#### Scenario: No d12
- **WHEN** a set defines every standard die but `d12`
- **THEN** it installs with a warning that it has no `d12`

### Requirement: Label truncation warned
A label longer than 4 characters SHALL be cut to 4 with a warning, and the package SHALL install.

#### Scenario: Five-character label
- **WHEN** a label is `"fives"`
- **THEN** the report warns it is cut short and the package installs

### Requirement: Non-square atlas cells warned
A texture whose dimensions do not divide into square cells of its shape's atlas grid SHALL install with a warning.

#### Scenario: Wrong grid
- **WHEN** a d20 atlas is 1024×1024
- **THEN** the package installs with a warning that it does not divide into 5×4 square cells

### Requirement: Decode failures at load time
A texture that passes the header check but cannot be decoded SHALL be reported as an error line when it is first decoded at load time; the die SHALL fall back to its printed labels and the package SHALL otherwise keep working. This SHALL NOT refuse an install.

#### Scenario: Truncated PNG
- **WHEN** an installed atlas has a valid header and truncated pixel data
- **THEN** the die is printed with its labels and the rest of the set rolls normally

### Requirement: Empty atlas cells warned
An atlas that leaves one or more of a die's face cells wholly clear SHALL produce a warning naming those cells when it is decoded; those faces SHALL be printed. This SHALL NOT refuse an install.

#### Scenario: Half-drawn die
- **WHEN** an atlas draws three of a cube's six cells
- **THEN** a warning says three cells are empty and those faces show their labels

### Requirement: Containment at read time
Every file a package references SHALL be resolved against the package's own folder, and a file whose canonical path leaves that folder (through a symbolic link, for example) SHALL be treated as absent.

#### Scenario: Symlink in a package folder
- **WHEN** `textures/d6.png` in an installed folder is a link to a file elsewhere
- **THEN** the file is not read and the reference is reported as missing

### Requirement: Revalidated on every read
Installed packages SHALL be read off the disk and validated again every time the dice-set folder is read, not remembered from the install. A package that no longer validates SHALL be marked as broken with its report and SHALL keep its folder so an update can replace it.

#### Scenario: Stricter app version
- **WHEN** an app update makes an installed package fail validation
- **THEN** the package is shown as "Will not load" with its report and its folder is kept

### Requirement: Broken sets do not stop the app
A package that fails to load SHALL be disabled with a reason, and the app SHALL continue with the bundled set and every other working package.

#### Scenario: Corrupted storage
- **WHEN** one installed package's `diceset.toml` is corrupted
- **THEN** the app starts and every other set still rolls

### Requirement: Fallback for unusable sets
Plain notation (no set named) SHALL fall back per die to the bundled set for a die no usable set provides, and the breakdown SHALL say which set each die came from. Notation that names an unusable or missing set SHALL be a parse error naming that set.

#### Scenario: Named set broken
- **WHEN** the formula `brass:d20` is entered and `brass` will not load
- **THEN** the formula is refused with an error naming `brass`

### Requirement: Default set
One installed set SHALL be selectable as the set plain notation reaches for first; a die it does not define SHALL fall back to the bundled set per die. A set that is switched off or will not load SHALL NOT be offered, and one that becomes unusable SHALL be skipped without the setting being rewritten.

#### Scenario: Default set switched off
- **WHEN** the default set is switched off and `d20` is rolled
- **THEN** the bundled d20 is thrown and the default-set setting is unchanged

### Requirement: What notation resolves against
The dice catalogue notation resolves against SHALL be the bundled set plus every installed package that is switched on and validates, rebuilt each time the dice-set folder is read.

#### Scenario: Newly installed set
- **WHEN** a set `steel` finishes installing
- **THEN** `steel:3d6` resolves without restarting the app

### Requirement: Folder read at start
The dice-set folder SHALL be read once when the app process starts, independent of whether the dice-set screen is opened.

#### Scenario: First formula after launch
- **WHEN** the app is launched and `steel:d6` is typed straight away
- **THEN** it resolves against the installed `steel` set

### Requirement: Folder name must match set id
An installed folder whose `diceset.toml` gives an id other than the folder's name SHALL be treated as broken with an error naming both.

#### Scenario: Renamed folder
- **WHEN** folder `dicesets/brass/` holds a set whose id is `bone`
- **THEN** it is shown as will-not-load with an error saying the folder is `brass` but the set calls itself `bone`

### Requirement: Hidden folders are not packages
A folder in `dicesets/` whose name begins with a dot SHALL NOT be read as a package.

#### Scenario: Staging folder
- **WHEN** `dicesets/.mine.writing/` exists while "My dice" is being rebuilt
- **THEN** it is not listed as a set

### Requirement: Picked files copied bounded
A file picked through the system picker SHALL be copied into the app's cache under the same 64 MiB cap as a download, stopping once that cap is exceeded regardless of the size the provider reports, and the copy SHALL be deleted however the install ends.

#### Scenario: Endless provider
- **WHEN** a content provider streams without end
- **THEN** the copy stops just past 64 MiB and the install is refused

### Requirement: Report shown in place of the dice
A package that does not validate SHALL show its validation report, every line with `file:line`, on its details screen in place of the dice grid, with a note that the folder is kept so an update can replace it.

#### Scenario: Opening a broken set
- **WHEN** the details screen of a broken package is opened
- **THEN** the validation report is shown where its dice would be

### Requirement: Only https links opened
A set's recorded source and homepage SHALL be offered as a tappable link only when it is an `https` URL, checked when the link is opened; a source that is a file name SHALL be shown as plain text.

#### Scenario: Set installed from a file
- **WHEN** a set's details are shown and its source is `brass.zip`
- **THEN** the source is not tappable

### Requirement: Switched off and broken are distinct
The set list SHALL show a switched-off set and a set that will not load with different labels.

#### Scenario: Two unusable sets
- **WHEN** one set is switched off and another fails validation
- **THEN** one row is tagged "switched off" and the other "Will not load"

### Requirement: Enabled state
Whether a set is switched on SHALL be stored in the database, a package with no record SHALL be enabled, and switching a set off SHALL keep its folder, its install record and its statistics.

#### Scenario: Reversible switch-off
- **WHEN** a set is switched off and then on again
- **THEN** its dice and its statistics are as they were

### Requirement: Removal
Removing a set SHALL delete only the folder that is a direct child of `dicesets/` whose name matches the id exactly, and SHALL keep the statistics recorded for its dice.

#### Scenario: Crafted id
- **WHEN** a remove is requested for the id `../files`
- **THEN** nothing outside `dicesets/` is deleted

### Requirement: Bundled set always available
The bundled set SHALL NOT be switchable off or removable.

#### Scenario: Bundled row
- **WHEN** the set list is shown
- **THEN** the bundled set offers no switch-off or remove action

### Requirement: Values re-clamped at load
Physics and rendering SHALL NOT trust set data directly: every material and physics value SHALL be clamped again when a die is loaded, and the collision hull SHALL be computed by the app from the catalogue shape.

#### Scenario: Hand-edited installed file
- **WHEN** an installed set's values are edited on disk outside their ranges
- **THEN** the dice are thrown with values inside the ranges
