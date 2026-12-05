# app-settings Specification

## Purpose

Lets the player choose how the app looks and behaves — theme, accent colour, table view, haptics and sound, division rounding, power saving and developer tools — keeps those choices across launches, and gives every screen the same way to every other through the menu. Rationale and detail: [docs/architecture.adoc](../../../docs/architecture.adoc), "Settings, and the screens with no presenter", "Navigation" and "One safe area, applied once".

## Requirements

### Requirement: Settings screen contents
The Settings screen SHALL show, in this order: Appearance, Table view, Accent colour, Haptics and sound (two switches), Division, Power saving, About, and Developer tools. It SHALL scroll when it does not fit and SHALL carry the menu button beside its title.

#### Scenario: Opening Settings
- **WHEN** the player chooses Settings in the menu
- **THEN** the screen shows the eight blocks in the stated order, with the menu button beside the title

### Requirement: Setting row layout
Each single setting SHALL be one row: its name and explanatory sentence on the left, its control on the right, centred against the text. When placing the control beside the text would leave the text column narrower than 120 dp, the control SHALL move under the text at the left edge and the row SHALL grow. The accent grid and About SHALL be blocks under their heading instead.

#### Scenario: Phone width
- **WHEN** Settings is shown at the width of a phone in portrait
- **THEN** each row's control sits to the right of its name and sentence

#### Scenario: Narrow pane
- **WHEN** Settings is shown in a split-screen pane too narrow for 120 dp of text beside a control
- **THEN** that control is placed under its text rather than squeezed

### Requirement: Boolean setting rows
A setting that is on or off SHALL be drawn with an Off / On read-out, Off first, and the whole row SHALL be the toggle: a tap anywhere on it flips the setting. A screen reader SHALL announce it as a switch with the setting's name and its state in one stop.

#### Scenario: Tapping the sentence of a switch row
- **WHEN** the player taps the explanatory sentence of the Power saving row
- **THEN** power saving flips

#### Scenario: Switch row with TalkBack
- **WHEN** TalkBack focuses a switch row
- **THEN** it announces the setting's name, that it is a switch, and whether it is on

### Requirement: Setting rows read as one
A setting's name and explanatory sentence SHALL be read by a screen reader as a single stop.

#### Scenario: Appearance row with TalkBack
- **WHEN** TalkBack focuses the Appearance row's text
- **THEN** it reads "Appearance" and its sentence as one announcement

### Requirement: Appearance
Appearance SHALL offer exactly three choices: System, Light and Dark, with System as the default. System SHALL follow the phone's dark-theme setting; Light and Dark SHALL force their palette. The choice SHALL apply immediately to every screen.

#### Scenario: Default on a new install
- **WHEN** the app is installed and opened for the first time
- **THEN** Appearance is System and the app follows the phone's theme

#### Scenario: Forcing dark
- **WHEN** the player chooses Dark while the phone is in light mode
- **THEN** every screen redraws in the dark palette at once

### Requirement: Accent presets
The accent SHALL offer six presets, in this order: Light blue `#38A8DC` (the default), Modernist red `#EC3013`, Magenta `#C2186F`, Cobalt `#1D5FD4`, Pine `#0F7A50` and Amber `#C07000`, followed by a seventh swatch for a colour of the player's own, laid out four swatches across. Each swatch SHALL be announced by its name as a radio button with its selected state.

#### Scenario: New install
- **WHEN** the app is opened for the first time
- **THEN** the accent is Light blue and its swatch is marked selected

#### Scenario: Choosing a preset
- **WHEN** the player taps the Pine swatch
- **THEN** the accent becomes Pine on every screen at once

### Requirement: Custom accent colour
The seventh swatch SHALL open the app's own colour picker, a sheet with a colour patch and three sliders for hue, depth and brightness. Confirming a colour SHALL make it the accent. The custom swatch SHALL be empty until a custom colour has been chosen and SHALL then show that colour.

#### Scenario: Picking an own colour
- **WHEN** the player opens the custom swatch, sets a colour on the sliders and confirms
- **THEN** that colour becomes the accent and the custom swatch shows it as selected

#### Scenario: No custom colour yet
- **WHEN** only presets have ever been chosen
- **THEN** the custom swatch is drawn empty

### Requirement: Accent legibility clamp
The accent painted on screen SHALL be the chosen colour pushed toward black on the light ground or toward white on the dark ground, in ten equal steps, stopping at the first step that reaches 3:1 against that ground, or the pole itself if none does. A colour that already reaches 3:1 SHALL be painted unchanged. Presets and custom colours SHALL go through the same clamp.

#### Scenario: Light blue on paper
- **WHEN** Light blue (2.41:1 on the light ground) is the accent in the light theme
- **THEN** the painted accent is a deeper blue reaching at least 3:1 against the light ground

#### Scenario: A colour that already passes
- **WHEN** an accent already reaches 3:1 against the current ground
- **THEN** it is painted as chosen

### Requirement: Accent shows the chosen colour
The swatches and the hex code above the grid, written `#RRGGBB` in upper case, SHALL show the colour the player chose, not the clamped colour that is painted. The section's sentence SHALL say that a colour too pale to read is deepened and that the accent does not change the app icon.

#### Scenario: A clamped custom colour
- **WHEN** the player picks a pale custom colour that the clamp deepens
- **THEN** the swatch and the hex code show the pale colour that was picked

### Requirement: Accent does not change the app icon
The launcher icon SHALL keep its own blue whatever accent is chosen.

#### Scenario: Changing the accent
- **WHEN** the player chooses Magenta as the accent
- **THEN** the app icon is unchanged

### Requirement: Retired accent choices are carried over
A stored accent from the earlier palette SHALL be read as the nearest surviving preset: `coral` as Modernist red, `sky` as Light blue, `moss` as Pine and `violet` as Cobalt, and the next write SHALL store the survivor. The stored ids `vermilion` and `amber` SHALL keep meaning Modernist red and Amber. Any other unreadable accent SHALL fall back to Light blue.

#### Scenario: Upgrading with a retired accent
- **WHEN** an install that had chosen `moss` is updated and opened
- **THEN** the accent is Pine

#### Scenario: Garbage in storage
- **WHEN** the stored accent is not a known preset id or a valid `custom:` colour
- **THEN** the accent is Light blue

### Requirement: Table view
Table view SHALL offer Straight down and Angled, with Straight down as the default. Angled SHALL lean the camera so the top and left walls are in view. The choice SHALL take effect the next time the roll screen opens and SHALL stay fixed for that visit, including across a rotation.

#### Scenario: Changing the view
- **WHEN** the player chooses Angled and then opens the roll screen
- **THEN** the tray is drawn from the leaning camera

#### Scenario: Default on a new install
- **WHEN** the roll screen opens on a new install
- **THEN** the camera looks straight down

### Requirement: Haptics switch
"Feel the dice land" SHALL be on by default. While on, a die's real impacts SHALL produce a haptic tick, from the next time the roll screen opens. The ticks SHALL be sent as touch feedback, so the phone's own touch-feedback setting can still silence them.

#### Scenario: Turning haptics off
- **WHEN** the player turns "Feel the dice land" off and opens the roll screen
- **THEN** dice landing produce no vibration

#### Scenario: System touch feedback off
- **WHEN** haptics are on in the app but touch feedback is off in the phone's settings
- **THEN** the phone does not vibrate

### Requirement: Sound switch
"Hear the dice land" SHALL be on by default. While on, a die's real impacts SHALL make the table's impact sound, from the next time the roll screen opens.

#### Scenario: Turning sound off
- **WHEN** the player turns "Hear the dice land" off and opens the roll screen
- **THEN** dice landing make no sound

### Requirement: Feedback switches share one section
Haptics and sound SHALL be one section, "Haptics and sound", with one explanatory sentence above both switches. With both off, a roll SHALL record no impacts.

#### Scenario: Both off
- **WHEN** both switches are off and a roll is thrown
- **THEN** the roll produces neither ticks nor sound

### Requirement: Division rounding
Division SHALL offer Down, Nearest and Up, with Down as the default. The choice SHALL decide how division rounds on throws made from the next time the roll screen opens and on every outcome graph opened afterwards. The per-throw override on the result sheet SHALL NOT change this setting.

#### Scenario: Choosing Nearest
- **WHEN** the player chooses Nearest, opens the roll screen and a throw divides 7 by 2
- **THEN** that part of the total is 4

#### Scenario: Re-rounding one throw
- **WHEN** the player re-rounds a throw on the result sheet
- **THEN** the Division setting is unchanged

### Requirement: Power saving switch
Power saving SHALL be off by default and SHALL only change when the player changes it — never automatically. While on, the roll screen opened next SHALL simulate the roll without drawing the dice.

#### Scenario: Turning power saving on
- **WHEN** the player turns Power saving on and then opens the roll screen
- **THEN** rolls produce results without the tray being drawn

#### Scenario: Low battery
- **WHEN** the battery runs low
- **THEN** power saving does not turn itself on

### Requirement: Roll-screen settings apply at the next visit
Power saving, haptics, sound, division rounding, table view and the debug overlay SHALL be read when the roll screen opens and SHALL NOT change during that visit; a change made elsewhere SHALL take effect the next time the roll screen opens.

#### Scenario: Setting changed mid-visit
- **WHEN** a roll-screen setting changes while a roll screen visit is still on the back stack
- **THEN** that visit keeps the value it opened with until the roll screen is opened again

### Requirement: Developer tools switch
Developer tools SHALL be off on every install. Turning it on SHALL add the Developer screen to the menu at once and SHALL draw the debug overlay on the roll screen from its next visit. It SHALL change nothing else: the history SHALL still offer no replay and show no seed.

#### Scenario: Turning developer tools on
- **WHEN** the player turns Developer tools on and opens the menu
- **THEN** the App section lists Developer

#### Scenario: Off by default
- **WHEN** the menu is opened on a new install
- **THEN** it has no Developer row

### Requirement: No shake switch
Settings SHALL offer no switch that turns shaking off. A stored value of the former shake setting SHALL be ignored and left in place.

#### Scenario: Upgrade from an install with shaking turned off
- **WHEN** an install that stored shake-to-roll as off is updated
- **THEN** the settings load and a shake still starts a roll

### Requirement: About
The About block SHALL state the licence (GPL-2.0-or-later) and that nothing is uploaded, show the version of the installed package, and offer "Source code and issues", which opens the project repository in a browser and is the app's only outward link.

#### Scenario: Version shown
- **WHEN** the player opens Settings
- **THEN** About shows "Version" followed by the installed package's version

#### Scenario: Repository link
- **WHEN** the player taps "Source code and issues"
- **THEN** the repository opens in a browser

### Requirement: Settings persist
Every setting SHALL be stored on the phone and restored on the next launch, and a change SHALL reach every screen that reads it without a restart. A change SHALL write all settings in one transaction, so no setting is half-applied.

#### Scenario: Restart
- **WHEN** the player chooses Dark and Cobalt, closes the app and reopens it
- **THEN** the app opens dark with the Cobalt accent

### Requirement: Unreadable settings fall back to defaults
If the settings file cannot be read, the app SHALL start with the defaults rather than crash, and the next change SHALL rewrite it. A stored value this version does not recognise SHALL fall back to that setting's default. A failed write SHALL be reported, not silently dropped.

#### Scenario: Corrupt settings file
- **WHEN** reading the settings file fails with an I/O error
- **THEN** the app opens with default settings

#### Scenario: Unknown stored value
- **WHEN** the stored table view is a value this version does not know
- **THEN** the table view is Straight down

### Requirement: First-launch screen shown once
The first-launch welcome SHALL be shown until the player has been past it once, and SHALL then not be shown again on that install.

#### Scenario: Second launch
- **WHEN** the player dismissed the welcome and opens the app again
- **THEN** the roll screen opens without the welcome

### Requirement: Display stays on at the tray
While the roll screen is in front, the display SHALL be kept from timing out; on every other screen the system's display timeout SHALL apply.

#### Scenario: Waiting at the tray
- **WHEN** the roll screen is open and untouched for longer than the phone's screen timeout
- **THEN** the display stays on

#### Scenario: Another screen
- **WHEN** Settings is open and untouched for longer than the screen timeout
- **THEN** the display turns off as usual

### Requirement: Roll is home
The app SHALL open on the roll screen.

#### Scenario: Launch
- **WHEN** the app is launched
- **THEN** the roll screen is shown

### Requirement: Menu button on every screen
Every screen except the saved-roll editor SHALL carry the menu button in its top corner, so any screen is two presses from any other.

#### Scenario: From Statistics to Tables
- **WHEN** the player is on Statistics and wants Tables
- **THEN** the menu button and then the Table row take them there

### Requirement: Menu contents
The menu SHALL show the app's name, the active session's name when more than one session exists, and four sections with a name and a one-line description per row: Play (Roll, Outcome graph, Saved rolls), Look back (Statistics, History, Sessions, Saved-roll statistics), Customise (Dice sets, Table, Face designer) and App (Settings, Developer when enabled, Notation), then a note that the app works offline.

#### Scenario: Ordinary install
- **WHEN** the menu is opened with developer tools off and one session
- **THEN** it lists twelve screens in four sections, without a session line

#### Scenario: Several sessions
- **WHEN** a second session exists and is active
- **THEN** the menu header names the active session

### Requirement: Screens not in the menu
The menu itself, the saved-roll editor, the collection import screen and a dice set's details screen SHALL NOT be menu rows; they SHALL be reached from the screen they belong to.

#### Scenario: Looking for the editor in the menu
- **WHEN** the player opens the menu
- **THEN** no row opens the saved-roll editor, the import screen or a set's details

### Requirement: Choosing a menu row
Choosing a row SHALL open that screen and remove the menu from the back stack, so system back returns to the screen the menu was opened from. Choosing the screen already beneath the menu SHALL NOT stack a second copy of it.

#### Scenario: Back after choosing a row
- **WHEN** the player opens the menu from the roll screen, chooses History and presses back
- **THEN** the roll screen is shown

#### Scenario: Choosing the current screen
- **WHEN** the player on Settings opens the menu and chooses Settings
- **THEN** one Settings screen is on the back stack

### Requirement: Leaving from the roll screen takes two presses
On the roll screen, the first system back SHALL show "Back again to leave dInfinity" for 2.6 s and leave nothing; a second press within 2 s of the first SHALL close the app. A press after the 2 s window SHALL arm again instead of leaving. The app SHALL show no closing screen.

#### Scenario: Two quick presses
- **WHEN** the player presses back twice within two seconds on the roll screen
- **THEN** the app closes

#### Scenario: Second press too late
- **WHEN** the second press comes more than two seconds after the first
- **THEN** the app stays open and the message is shown again

### Requirement: The chevron climbs
A chevron in a screen's header SHALL go up to the screen it hangs off, never back along the path taken: Saved rolls for the saved-roll editor, whichever way the editor was opened. Saving or deleting in the editor SHALL climb the same way. The saved-roll editor SHALL be the screen that draws this chevron.

#### Scenario: Editor opened from the tray
- **WHEN** the player opens a saved roll in the editor from the tray's strip and presses the chevron
- **THEN** the Saved rolls screen is shown, with the roll screen beneath it

### Requirement: Screens open without arguments
Every screen SHALL be reachable without arguments: a bare outcome graph SHALL show no formula, a bare face designer SHALL open on its usual die, a bare set details screen SHALL show the bundled set, and a bare editor SHALL start a new roll. A formula carried to the graph, the tray or the editor SHALL arrive intact, including `+` and `/`.

#### Scenario: Graph from the menu
- **WHEN** the player opens Outcome graph from the menu
- **THEN** the graph shows no formula and says where one comes from

#### Scenario: Formula with a plus
- **WHEN** a formula `3d6 + 4` is sent to the outcome graph
- **THEN** the graph is for `3d6 + 4`

### Requirement: Safe area
Every screen except the roll screen SHALL be drawn inside the area the status bar, gesture bar and display cutout leave free. The roll screen SHALL draw its table to the edges of the glass and keep its controls inside that area.

#### Scenario: Settings on a phone with a tall status bar
- **WHEN** Settings is shown on a phone whose status bar is 58 dp tall
- **THEN** its title and menu button are drawn below the status bar

#### Scenario: The tray
- **WHEN** the roll screen is shown
- **THEN** the table fills the whole display and the menu button sits clear of the status bar

### Requirement: Notation screen examples
The Notation screen SHALL list everything the formula field understands, and tapping an example SHALL open the roll screen with that formula in the field without rolling it. Every example on it SHALL be a formula the app accepts.

#### Scenario: Trying an example
- **WHEN** the player taps an example on the Notation screen
- **THEN** the roll screen opens with that example's formula in the field and nothing thrown
