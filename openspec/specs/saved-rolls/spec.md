# saved-rolls Specification

## Purpose

Lets a player keep named formulas with a mark and a colour, organise them in groups per game or character, put them on the tray in one tap, and move them between phones and communities as collection files, links or git repositories. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Saved roll contents

A saved roll SHALL consist of a name, a formula, an optional mark (an emoji), an optional colour tag, the group it is in, its place in that group's list, and an optional table pin. Its formula SHALL be stored as the text the player wrote and SHALL never be rewritten by the app.

#### Scenario: Roll saved
- **WHEN** the player saves `Fireball` with formula `8d6 [Fire]` and the 🔥 mark in group `Thorin`
- **THEN** the saved-rolls list of `Thorin` shows `Fireball` with 🔥 and the formula `8d6 [Fire]`

### Requirement: Name defaults to the formula

A saved roll saved with a blank name SHALL be named by its formula.

#### Scenario: Blank name
- **WHEN** the player saves a roll with formula `1d20 + 5` and no name
- **THEN** the roll is called `1d20 + 5`

### Requirement: Only a valid formula can be saved

The editor SHALL validate the formula as it is typed, show any error under the field, and SHALL NOT allow saving while the formula is blank or does not parse and resolve against the installed dice sets.

#### Scenario: Invalid formula
- **WHEN** the formula field holds `3d6 +`
- **THEN** Save roll is unavailable and the error is shown under the field

### Requirement: Editor shows what a formula is worth

While the formula is valid, the editor SHALL show its exact mean to one decimal and its lowest and highest total (`mean 10.5 · 3 to 18`). A valid formula too large to graph exactly SHALL show no such line and SHALL still be savable.

#### Scenario: 3d6 odds
- **WHEN** the editor's formula is `3d6`
- **THEN** it shows `mean 10.5 · 3 to 18`

### Requirement: Saved rolls are re-validated when shown

A saved roll's formula SHALL be re-validated every time it is displayed. A roll whose formula no longer resolves — e.g. its dice set was uninstalled — SHALL be shown with a warning badge, kept unchanged, and still be usable to fill the formula field, where the error then appears.

#### Scenario: Uninstalled set
- **GIVEN** a saved roll `brass:1d20` and the set `brass` has been uninstalled
- **WHEN** the saved-rolls list is shown
- **THEN** the roll carries a warning badge and its formula is still `brass:1d20`

### Requirement: Named sets do not fall back

A saved roll naming a dice set with `setref:` SHALL NOT be rolled with dice from any other set; when that set is missing, putting the roll in the field SHALL show the missing-set error rather than substitute dice.

#### Scenario: Tapping a broken roll
- **GIVEN** a saved roll `brass:1d20` and `brass` is not installed
- **WHEN** the player taps it
- **THEN** the formula field holds `brass:1d20` and shows that no dice set `brass` is installed

### Requirement: Groups

Saved rolls SHALL live in groups, each with a name, an optional mark, an optional parent group and an optional table pin. The group `Unfiled` SHALL always exist and SHALL NOT be deletable.

#### Scenario: Unfiled cannot be deleted
- **WHEN** the player opens the group sheet on `Unfiled`
- **THEN** no Delete is offered

### Requirement: Groups nest one level

Groups SHALL nest at most one level deep: a group SHALL NOT be put inside a group that is itself inside another, and a group that contains groups SHALL NOT be put inside anything. The group sheet SHALL withhold the parent chooser, with its reason, for a group that has groups inside it.

#### Scenario: Group with children
- **WHEN** the player edits `D&D`, which contains `Thorin`
- **THEN** the sheet says it has groups inside it so it cannot go inside another

#### Scenario: Only top-level parents offered
- **WHEN** the player chooses where `Ezren` goes
- **THEN** only top-level groups other than `Ezren` itself are offered

### Requirement: Group names are unique

No two groups SHALL share a name, compared ignoring case. The group sheet SHALL say which group already has the typed name as it is typed (`“Thorin” already has that name. Pick another.`) and SHALL NOT save a blank or taken name.

#### Scenario: Case-insensitive clash
- **GIVEN** a group `Thorin` exists
- **WHEN** the player names a new group `thorin`
- **THEN** the sheet says `“Thorin” already has that name. Pick another.` and Save group is unavailable

### Requirement: Deleting a group keeps its rolls

Deleting a group SHALL NOT delete any roll: its rolls SHALL move to `Unfiled` and its child groups SHALL be lifted to the top level. Before deleting, the sheet SHALL say how many rolls will move.

#### Scenario: Delete a character group
- **GIVEN** group `Thorin` holds 2 rolls
- **WHEN** the player opens its sheet
- **THEN** it says `Deleting it moves 2 rolls to Unfiled. Nothing is deleted.`
- **AND** after Delete, both rolls are in `Unfiled`

### Requirement: Active group

Choosing a group in the saved-rolls group switcher SHALL list that group's rolls and SHALL store it as the active group, which the tray's saved-roll strip shows and which survives restarts.

#### Scenario: Switch group
- **WHEN** the player picks `Thorin` in the switcher
- **THEN** the list shows Thorin's rolls and the tray's strip shows them too

### Requirement: Loading is not empty

The saved-rolls list SHALL NOT claim a group is empty before its data has loaded; once loaded, a group with no rolls SHALL say `Nothing saved yet.` and offer to make one.

#### Scenario: Empty group
- **WHEN** the active group has no saved rolls and the list has loaded
- **THEN** it shows `Nothing saved yet.` and `New saved roll`

### Requirement: Using a saved roll from the list

Tapping a roll in the saved-rolls list SHALL count one use and open the tray with that formula in its field without throwing; long-pressing SHALL open the editor on that roll.

#### Scenario: Tap Fireball
- **WHEN** the player taps `Fireball` in the list
- **THEN** the tray shows `8d6 [Fire]` in the formula field and no dice are thrown until a shake

### Requirement: Saved-roll strip on the tray

The tray SHALL offer the active group's rolls as tiles behind a pull-up on its bottom edge. Tapping a tile SHALL fill the formula field and SHALL NOT throw; long-pressing SHALL open the editor. The throw that follows SHALL be recorded as that saved roll's unless the formula is edited first.

#### Scenario: Strip tap then shake
- **WHEN** the player taps the `Longsword` tile and then shakes
- **THEN** the throw is recorded as a throw of `Longsword`

#### Scenario: Edited after the tap
- **WHEN** the player taps the `Longsword` tile, changes the formula, then shakes
- **THEN** the throw is not attributed to `Longsword`

### Requirement: Strip invites the first save

The strip SHALL end with a tile for adding a roll, and when the active group is empty that tile (`Save a roll`) SHALL be the strip's only tile. A roll whose dice are missing SHALL be marked `dice missing` on its tile.

#### Scenario: Empty group strip
- **WHEN** the active group has no rolls
- **THEN** the strip shows only the `Save a roll` tile

### Requirement: The player's order

Rolls in a group SHALL appear in the order the player arranged them, with no pinning, favourites or recency sorting. Each row SHALL carry a grip; dragging it SHALL reorder the list live under the finger, the dragged row being the one under the pointer, and the order SHALL be stored once when the finger lifts.

#### Scenario: Drag to the top
- **WHEN** the player drags `Fireball` from third place to the top and lets go
- **THEN** `Fireball` is first in the list, also after reopening the app

#### Scenario: Use does not reorder
- **WHEN** the player taps the last roll ten times
- **THEN** it stays last

### Requirement: Edge scrolling while dragging

While a row is dragged within 64 dp of the list's top or bottom edge, the list SHALL scroll towards that edge at a speed rising from zero at the band's inner edge to 640 dp per second at the list's edge. A row picked up inside a band SHALL NOT start scrolling until the finger moves further towards the edge.

#### Scenario: Drag past the visible end
- **WHEN** the player holds a dragged row at the bottom edge of a long list
- **THEN** the list scrolls down and the row can be dropped below what was visible

### Requirement: Reordering without dragging

Each row's grip SHALL offer `Move up` and `Move down` as accessibility actions that move the roll by one place.

#### Scenario: TalkBack reorder
- **WHEN** a TalkBack user activates `Move up` on the second roll
- **THEN** it becomes the first

### Requirement: New rolls go to the bottom

A newly saved roll SHALL be placed at the bottom of its group's list; editing an existing roll SHALL keep its place.

#### Scenario: New roll
- **WHEN** the player saves a new roll in a group of five
- **THEN** it is sixth

### Requirement: Colour tags

A roll's colour tag SHALL be none (follow the accent), one of twelve — ink, grey, red, deep red, orange, amber, pine, teal, cobalt, violet, magenta, bone — or any colour chosen in the app's colour picker from a thirteenth swatch. The chosen colour's hex code SHALL be printed under the swatches. The tag SHALL be stored as the colour itself.

#### Scenario: Custom colour
- **WHEN** the player picks a colour in the picker and taps Use it
- **THEN** the roll's tag is that colour and its hex code is shown under the swatches

### Requirement: Colour tags stay legible

A colour tag SHALL be drawn through the same contrast clamp against the active theme as the accent, moving it towards the theme's text colour only until it is visible; a tag that is already legible SHALL be drawn exactly as chosen.

#### Scenario: Ink at night
- **WHEN** a roll tagged `ink` is shown in a dark theme
- **THEN** its icon is drawn lighter than ink so that it can be seen

### Requirement: Starting formula of a new roll

A new roll opened from the tray strip's add tile or the list's New SHALL start with the formula of the most recent throw, or blank when there is none. A new roll opened by `Save as roll` SHALL start with the formula it carries. An existing roll SHALL open with its own formula. The starting formula SHALL be validated like typed text.

#### Scenario: After a throw
- **WHEN** the player throws `4d6dl1` and then taps New
- **THEN** the editor opens with `4d6dl1` in the formula field

#### Scenario: Fresh install
- **WHEN** nothing has ever been thrown, or the history was cleared, and the player taps New
- **THEN** the formula field is empty

### Requirement: Editor actions

The editor SHALL offer Save roll, Roll now and, for an existing roll, Delete. Roll now SHALL open the tray with the formula without saving. Saving, deleting and leaving the editor SHALL return to the saved-rolls list, whichever screen opened it. Its New group SHALL open the group sheet and make the new group the roll's group.

#### Scenario: Roll without saving
- **WHEN** the player edits a formula and taps Roll now
- **THEN** the tray shows the edited formula and the saved roll is unchanged

### Requirement: Table pins

A roll MAY pin a table and a group MAY pin a table. A throw from a saved roll SHALL land on the roll's pinned table, otherwise its group's, otherwise the app's default table.

#### Scenario: Group pin
- **GIVEN** group `Thorin` pins the table `Tavern` and its roll `Longsword` pins none
- **WHEN** `Longsword` is rolled
- **THEN** the dice land on `Tavern`

### Requirement: Exporting a collection

The player SHALL be able to export one group with its subgroups, or everything, as a collection file handed to the Android share sheet. The file SHALL be named after its contents as a slug plus `.dinfinity.json` (`curse-of-strahd.dinfinity.json`), and SHALL be a copy in the app's cache shared through a one-use content grant, exposing nothing else the app holds.

#### Scenario: Export a group
- **WHEN** the player exports group `Curse of Strahd`
- **THEN** the share sheet offers `curse-of-strahd.dinfinity.json` with that group and its subgroups

### Requirement: Collection file format

A collection SHALL be one JSON object: `format` (the integer `1`), `name` (text), `groups` (list of `{id, name, icon?, parent}`) and `rolls` (list of `{group, name, icon?, formula}`). `parent` SHALL be a group id or `null`/absent for top level; each roll's `group` SHALL be one of the file's group ids. Unknown keys SHALL be ignored.

#### Scenario: Minimal collection
- **WHEN** a file holds `{"format":1,"name":"Thorin","groups":[{"id":"thorin","name":"Thorin","parent":null}],"rolls":[{"group":"thorin","name":"Longsword","formula":"1d20 + 7"}]}`
- **THEN** it imports one group with one roll

### Requirement: What an export carries

An export SHALL carry names, formulas, marks, groups and the order of rolls (as the file's own order), and SHALL NOT carry use counts, timestamps, seeds, colour tags or table pins. A subgroup exported without its parent SHALL be written at the top level.

#### Scenario: No usage data
- **WHEN** a much-used roll with a colour tag and a table pin is exported
- **THEN** its entry in the file holds only group, name, icon and formula

### Requirement: Collection ids are slugs

Ids in a collection SHALL be slugs: lower-case letters, digits, `-` and `_`, starting with a letter or digit, at most 64 characters. Exporting SHALL derive group ids from group names, numbering repeats (`thorin-2`), so exporting the same data twice gives the same file.

#### Scenario: Bad id
- **WHEN** a file's group has the id `Thorin`
- **THEN** the report says `"Thorin" is not an id: use lower-case letters, digits, "-" and "_"`

### Requirement: Import sources

A collection SHALL be importable from a file chosen in the system picker, offering every file type rather than only JSON, from a pasted `https` link to the file, or from a pasted link to a git repository (GitHub, GitLab, Codeberg/Gitea, or an `https` `.zip`/`.tar.gz`). All three SHALL be read by the same validator.

#### Scenario: File arrives as text/plain
- **WHEN** the player chooses a collection file that a mail app saved as `text/plain`
- **THEN** it can be picked and is read as a collection

### Requirement: Downloading a collection

A link SHALL be fetched over `https` only; a redirect leaving `https` SHALL be refused; at most 1 MiB of received bytes SHALL be accepted, counted as they arrive. A link that yields no collection SHALL say `No collection came back from that link.`, distinct from a file that is not a collection.

#### Scenario: Plain http
- **WHEN** the player pastes an `http://` link
- **THEN** nothing is fetched and the import says no collection came back from that link

### Requirement: Collections in a repository

A repository SHALL hold exactly one file named `*.dinfinity.json` (case-insensitive) at its root, seeing through one wrapping folder. None at the root but one deeper SHALL be refused naming where; several at the root SHALL be refused naming them all; none anywhere SHALL be refused saying what a collection is called.

#### Scenario: Two at the root
- **WHEN** a repository has `a.dinfinity.json` and `b.dinfinity.json` at its root
- **THEN** the import is refused naming both files

#### Scenario: Forge tarball wrapper
- **WHEN** a tarball holds `repo-abc123/thorin.dinfinity.json`
- **THEN** that file is imported

### Requirement: Repository archives are contained

A repository archive SHALL be unpacked by the hardened extractor dice sets use — refusing absolute paths, `..` in either slash direction, links and devices, and bounding entry count and expanded size — writing only `.json` files and expanding to at most 1 MiB in total. The archive and everything unpacked SHALL be deleted whether the import succeeds or not.

#### Scenario: Oversized repository
- **WHEN** a repository archive expands to more than 1 MiB
- **THEN** the import is refused and nothing from it is kept

### Requirement: Import never merges or deletes

An import SHALL add the collection's groups and rolls as new entries and SHALL NOT change or delete anything already saved. A collection with a group whose name already exists, ignoring case, SHALL be refused entirely, naming the clashing name as the file spells it.

#### Scenario: Name clash
- **GIVEN** a group `Thorin` exists
- **WHEN** the player imports a file with a group named `THORIN`
- **THEN** nothing is imported and the screen says `You already have a group called “THORIN”.`

### Requirement: Imported ids are new

An import SHALL give every imported group and roll a new id rather than reuse the file's ids, and SHALL keep the file's order of rolls within each group.

#### Scenario: Same slug twice
- **WHEN** two different collections both use group id `thorin` under different names
- **THEN** both import without colliding

### Requirement: Collection validation

Reading a collection SHALL check every field before anything is written: required fields present and of the right type, ids are slugs, group ids unique, group names unique ignoring case, every parent and every roll's group exists in the file, nesting at most one level, and every formula parses.

#### Scenario: Two-deep nesting
- **WHEN** a file nests a group inside a group that is itself inside another
- **THEN** the report says the group is two groups deep; groups nest one level

#### Scenario: Bad formula
- **WHEN** `rolls[3].formula` is `3d`
- **THEN** the report has a line at `rolls[3].formula` with the parser's message

### Requirement: Unknown format refused

A collection whose `format` is not `1` SHALL be refused, saying which format it claims and which this version reads.

#### Scenario: Newer file
- **WHEN** a file says `"format": 2`
- **THEN** the report says `this file says format 2; this version reads format 1`

### Requirement: Full error report

A collection that fails validation SHALL be refused entirely, and the report SHALL list every problem found, each with its location in the file (e.g. `rolls[3].formula`).

#### Scenario: Several faults
- **WHEN** a file has a missing roll name and an unknown group reference
- **THEN** both are listed, each with its path

### Requirement: Collection limits

A collection SHALL be refused, without being parsed, if larger than 1 MiB counted in UTF-8 bytes. It SHALL carry at most 500 rolls and 50 groups; names SHALL be at most 100 characters, icons 16 and formulas 500. An icon SHALL be text; collections SHALL carry no image files.

#### Scenario: Too many rolls
- **WHEN** a file holds 501 rolls
- **THEN** the report says `501 rolls; a collection may carry 500`

#### Scenario: Oversized file
- **WHEN** a file is 1,048,577 bytes
- **THEN** it is refused without being parsed

### Requirement: Empty collections refused

A collection with no groups and no rolls SHALL be refused.

#### Scenario: Nothing in it
- **WHEN** a file is `{"format":1,"name":"x","groups":[],"rolls":[]}`
- **THEN** the report says there is nothing in this collection

### Requirement: Unknown dice sets are flagged, not refused

A formula naming a dice set that is not installed SHALL NOT stop an import; the roll SHALL be imported as written and listed in the import result as using dice that are not installed.

#### Scenario: Missing set in import
- **WHEN** a collection's roll uses `brass:1d20` and `brass` is not installed
- **THEN** the import succeeds and the result lists that roll as using dice that are not installed

### Requirement: Import outcome

A successful import SHALL say the collection is in and how many groups and rolls were added, and SHALL offer to see the rolls. A file that cannot be opened SHALL say `That file could not be opened.`, distinct from a file that is not a collection.

#### Scenario: Imported
- **WHEN** a collection `Thorin, level 5 fighter` with 1 group and 2 rolls imports
- **THEN** the screen says `“Thorin, level 5 fighter” is in.` and `1 group and 2 rolls were added.`
