# accessibility Specification

## Purpose

Makes every screen usable with TalkBack and without telling colours apart: nothing is said by a colour alone, nothing that is drawn is silent, touch targets and contrast are measured, and every word a screen says is a string resource. Rationale and detail: [docs/architecture.adoc](../../../docs/architecture.adoc), "Accessibility" and "Text a person reads".

## Requirements

### Requirement: No meaning by colour alone
Wherever the interface uses colour to say something — a tint, the accent, a struck-through or highlighted value — it SHALL say the same thing through a second channel a screen reader receives: words in the element's spoken label, the chart's description, or a semantics state such as selected or heading.

#### Scenario: A coloured mark is also spoken
- **WHEN** any screen marks an item with the accent or another meaningful colour
- **THEN** TalkBack announces what that colour means for the item, in words or as a semantics state

### Requirement: Result sheet announces each die's standing
The result sheet SHALL announce each landed die as one of three states — kept, highest face, or dropped — in words (for example "18, highest face" or "1, dropped"), and the tint a die is painted with and the words it is announced with SHALL come from the same decision, so a die cannot be painted as one state and announced as another.

#### Scenario: A natural maximum on the result sheet
- **WHEN** a die lands on its highest face and the result sheet shows it in the accent
- **THEN** TalkBack reads that die as "`<value>`, highest face"

#### Scenario: A dropped die on the result sheet
- **WHEN** a keep/drop formula drops a die and the sheet strikes it through
- **THEN** TalkBack reads that die as "`<value>`, dropped"

### Requirement: Outcome graph is described, not read bar by bar
The outcome graph SHALL carry a description stating how many totals the distribution has, their range, the likeliest total, and which total is marked; it SHALL NOT announce every bar. When a rolled total is marked in the accent, a line of text under the chart SHALL also name that total.

#### Scenario: Graph opened after a roll
- **WHEN** the outcome graph is opened for a formula with a rolled total marked
- **THEN** the chart's description gives the count of totals, the range, the likeliest total and the marked total
- **AND** a visible line under the chart names the rolled total

#### Scenario: Large distribution
- **WHEN** the graph shows a formula with a hundred possible totals
- **THEN** TalkBack reads one description, not one announcement per bar

### Requirement: Face histogram compares each face with a fair die
The statistics face histogram SHALL expose one spoken row per face, stating the face by the die's own label, how many times it came up, its observed share, and the share a fair die would give (for example "Face 2 came up 3 times, 75.0 %; a fair die, 50.0 %"). A blank face SHALL be called "blank".

#### Scenario: Reading the histogram
- **WHEN** TalkBack moves through the histogram of a die
- **THEN** each face is announced with its count, its share and the fair share

#### Scenario: A blank face
- **WHEN** a die has a face with no label
- **THEN** that face's row is announced as face "blank"

### Requirement: Saved-roll chart is described
The saved-roll statistics chart SHALL describe how many totals it covers, their range, and how many totals ran ahead of the exact distribution, instead of relying on the error colour that distinguishes the distribution from the observed bars.

#### Scenario: Saved-roll chart with observations
- **WHEN** a saved roll's chart is shown with observed totals against the exact distribution
- **THEN** its spoken description states the number of totals, the range, and how many ran ahead of the distribution

### Requirement: History says natural maximums and drops in words
A history entry whose total includes a natural maximum SHALL be announced with words saying so (for example "20, with a natural maximum"), and a dropped die's line SHALL say that it is dropped.

#### Scenario: History entry with a natural maximum
- **WHEN** a history entry's breakdown holds a die on its highest face
- **THEN** the entry is announced as "`<total>`, with a natural maximum"

### Requirement: Chosen options are marked selected
A chosen cut, order, table row, segmented-control option or accent swatch, shown in the accent or bold or by a heavier edge, SHALL carry the selected state in the semantics tree.

#### Scenario: Choosing a filter
- **WHEN** a player chooses one option of a row of cuts or orders
- **THEN** TalkBack reports that option as selected and the others as not selected

### Requirement: Menu sections are headings
Each section name of the menu SHALL be marked as a heading in the semantics tree, so a screen reader can jump through the menu by section.

#### Scenario: Navigating the menu by heading
- **WHEN** a TalkBack user navigates the menu by headings
- **THEN** focus moves from one section name to the next

### Requirement: Links state their action
A set's source address that can be opened SHALL carry the click label "Open in a browser" in addition to being printed in the accent.

#### Scenario: Set details with an openable source
- **WHEN** TalkBack focuses an openable source on a set's details screen
- **THEN** it announces the action as "Open in a browser"

### Requirement: The tray describes what is on it
The dice tray, which is a drawn surface, SHALL carry a description saying how many dice are on it and what they came to. It SHALL NOT list the individual faces, which the result sheet announces die by die. While dice are picked for the next shake, the description SHALL say how many are picked and that a shake throws them.

#### Scenario: Tray after a roll
- **WHEN** dice have landed and TalkBack focuses the tray
- **THEN** it hears the number of dice and the total, not each face

#### Scenario: Tray with picked dice
- **WHEN** a player has picked two dice for the next shake
- **THEN** the tray's description says two dice are picked and that a shake throws them

### Requirement: Tray accessibility actions
The tray SHALL offer exactly one custom accessibility action, "Hide the controls" or "Show the controls" according to the current state, standing in for the double tap that clears the table. It SHALL NOT offer any action that throws dice.

#### Scenario: Hiding the controls with TalkBack
- **WHEN** a TalkBack user invokes "Hide the controls" on the tray
- **THEN** the controls are cleared off the table as a double tap would clear them
- **AND** the action is then offered as "Show the controls"

#### Scenario: No throw action
- **WHEN** a TalkBack user opens the tray's action list
- **THEN** no action throws or re-throws dice

### Requirement: Drawn charts and progress are described
The face histogram, the outcome graph and the download progress bar SHALL each carry a spoken description of what they show; the download bar SHALL say how far the download has got, not only that it is downloading.

#### Scenario: A download in progress
- **WHEN** TalkBack focuses the progress bar of a running install
- **THEN** it announces how far the download has progressed

### Requirement: Single-glyph controls are labelled
Every control drawn as a single glyph or picture — the menu button, the export mark, a group's "…", the back arrow out of a die, and every tool of the face designer — SHALL have a spoken label from a string resource and a touch target of at least 48 dp.

#### Scenario: The menu button
- **WHEN** TalkBack focuses the three-bar button in a screen's top corner
- **THEN** it announces "Menu"

#### Scenario: A face designer tool
- **WHEN** TalkBack focuses a designer tool drawn as a glyph
- **THEN** it announces the tool's name

### Requirement: One-fact rows are one announcement
A row that states one fact made of several visual parts — a menu row's name and line, a setting's name and sentence, a designer strip face's thumbnail and label — SHALL be merged into a single announcement.

#### Scenario: A face on the designer's strip
- **WHEN** TalkBack focuses a face thumbnail labelled "crit" on the designer's strip
- **THEN** it announces "Face crit" as one stop, not a picture followed by a word

### Requirement: Designer tools report their kind and state
A two-state designer tool SHALL report its state in the semantics: a nib SHALL be reported as selected when chosen, and the guide SHALL be a checkbox. A tool that only performs an action SHALL be a button with no selection state.

#### Scenario: The guide toggle
- **WHEN** TalkBack focuses the guide tool
- **THEN** it is announced as a checkbox with its checked state

#### Scenario: An action tool
- **WHEN** TalkBack focuses a tool that performs a one-off action
- **THEN** it is announced as a button and not as an unselected option

### Requirement: Rolling requires shaking the phone
A shake SHALL be the only way to start a roll. There SHALL be no button, key, accessibility action, tap or setting that throws dice or turns shaking off. This is a decided limitation (decision 66): a person who cannot shake the phone cannot start a roll.

#### Scenario: TalkBack user on the roll screen
- **WHEN** a TalkBack user explores the roll screen
- **THEN** they can hear the tray, the result and what a roll is waiting for, and can type a formula
- **AND** no control or action starts a roll

#### Scenario: A tap on the table
- **WHEN** a player taps the table
- **THEN** no roll starts

### Requirement: Picking a die is a sighted gesture
Picking a die for the next shake, by tapping it under a total, SHALL have no accessibility action of its own; what a screen reader receives is the count of picked dice in the tray's description and in the shake prompt.

#### Scenario: Picked count is spoken
- **WHEN** a sighted player picks a die while TalkBack is on
- **THEN** the shake prompt announces the new picked count

### Requirement: Shake prompt is a live region
When a roll is waiting on a shake — earned dice from a chain, dice that could not be read, dice that never stopped, or picked dice — the shake prompt over the tray SHALL be a polite live region, announced when it appears and again whenever its count changes, and it SHALL stay until the shake that answers it.

#### Scenario: Cocked dice after a throw
- **WHEN** a throw leaves two dice that could not be read
- **THEN** TalkBack announces "Shake to re-throw 2 dice" without the user moving focus to it

#### Scenario: Count changes
- **WHEN** the number of dice the next shake will throw changes while the prompt is shown
- **THEN** the prompt is announced again with the new count

### Requirement: Touch targets are at least 48 dp
Every pressable control SHALL have a touch target of at least 48 dp in both dimensions (Android's figure and WCAG 2.2 success criterion 2.5.8). The one recorded exception SHALL be the colour picker's three sliders, which are 44 dp tall because Material fixes a slider's height; their target spans the sheet's width.

#### Scenario: A one-character control
- **WHEN** a control whose label is a single character is laid out
- **THEN** its touch target is at least 48 dp by 48 dp

#### Scenario: Colour picker slider
- **WHEN** the colour picker sheet is open
- **THEN** each of its three sliders is 44 dp tall and as wide as the sheet

### Requirement: Contrast bars
Colours SHALL be measured with WCAG 2.2 arithmetic, not judged by eye. Body text SHALL reach 4.5:1 against its ground; large text and a control's own boundary SHALL reach 3:1, except for the documented shortfalls.

#### Scenario: Body text on both themes
- **WHEN** body text is drawn on the background or a surface, light or dark
- **THEN** its contrast ratio is at least 4.5:1

### Requirement: Measured palette ratios
The palette SHALL give these measured ratios: text on background 14.86:1 in light and dark; text on surface 13.70:1 light and 12.60:1 dark; accent body copy (the deep accent step) on the light background 6.41:1.

#### Scenario: Palette check
- **WHEN** the palette's text and surface colours are measured
- **THEN** each pair meets the ratio stated for it

### Requirement: Any accent is legible
Whatever accent the player chooses, preset or custom, the accent as painted SHALL reach at least 3:1 against the ground it is drawn on, in both themes; the pressed step SHALL reach 4.5:1 against its ground; and the two ends of the accent ramp SHALL reach 4.5:1 against each other.

#### Scenario: A pale custom accent
- **WHEN** a player picks a very pale yellow as the accent and the light theme is on
- **THEN** the accent painted on screen has at least 3:1 contrast with the light background

#### Scenario: Filled accent tag
- **WHEN** a filled accent tag is drawn with any accent
- **THEN** its pale fill and deep text differ by at least 4.5:1

### Requirement: Documented contrast shortfalls
Two pairs SHALL be recorded as short of their bar and SHALL NOT get worse: a filled button's label on its accent is under 4.5:1 (3.65:1 for the default accent on the light ground) but at least 3:1 for every preset on both grounds; the divider, at 40 % of the text colour, is 2.41:1 on the light ground (3.51:1 on dark) and doubles as a control border.

#### Scenario: A filled button
- **WHEN** a filled button is drawn in any preset accent
- **THEN** its label reaches at least 3:1 against the fill on both grounds

#### Scenario: Palette edit
- **WHEN** a palette change would lower either recorded ratio
- **THEN** the contrast tests fail

### Requirement: Every word a person reads is a string resource
Every caption, heading, button label, content description, state description, menu row, refusal sentence the app writes, and count-with-noun SHALL come from a string resource of the module that shows it. The documented exceptions — the notation reference, the dice-set install and atlas-decoding messages, and the app's download and file-reading messages — are English in code and exempted by name.

#### Scenario: A new caption
- **WHEN** a screen shows a caption, label or spoken description
- **THEN** its words come from a `strings.xml` resource

#### Scenario: Exempted messages
- **WHEN** a notation reference line or a set-install refusal is shown
- **THEN** its English text may come from code, from one of the files exempted by name

### Requirement: Counts use plurals
A count followed by a noun SHALL be a plurals resource, never a string with the number spliced in.

#### Scenario: One and many
- **WHEN** a message names one die and then three dice
- **THEN** the singular and plural forms come from the same plurals resource

### Requirement: What is not translatable text
Test tags, error messages that reach only crash reports, file keys, file names, MIME types, URLs, navigation routes, dice notation, glyphs without words, and number formats SHALL stay in code. A glyph that carries meaning SHALL have a spoken label that is a string resource. Numbers SHALL be formatted with the device locale's decimal separator.

#### Scenario: Dice notation
- **WHEN** a formula such as "d20" is shown
- **THEN** it is not translated

#### Scenario: A meaningful glyph
- **WHEN** a mark such as "★" carries meaning
- **THEN** its spoken label is a string resource

### Requirement: Hard-coded text fails the build
The build's check task SHALL fail when Kotlin source passes a string literal containing words to `Text(`, `text =`, `contentDescription =`, `stateDescription =`, `placeholder =`, `label =`, `supportingText =` or `title =`, outside the files exempted by name.

#### Scenario: A literal caption
- **WHEN** a screen is written with `Text("Roll")`
- **THEN** the check fails

### Requirement: English only ships
The app SHALL ship English and only English: every `strings.xml` SHALL declare English as its locale, and the APK SHALL contain only English resources, without the translations its libraries carry.

#### Scenario: Phone set to another language
- **WHEN** the phone's language is German
- **THEN** the app is shown in English

#### Scenario: APK contents
- **WHEN** the release APK is inspected
- **THEN** it contains no language resources other than English
