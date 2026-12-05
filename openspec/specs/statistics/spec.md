# statistics Specification

## Purpose

Keeps the player's own record of how their dice behave — every roll in a history, and per-die face counts, natural highs and lows, averages and streaks — cut by dice set, session and saved roll, exportable and resettable, and never leaving the phone unless the player hands a copy on. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Every completed roll is recorded

Every roll whose dice have all been read SHALL be written once to the history together with its formula, total, breakdown, time, session, and the saved roll and group it came from, and SHALL update the per-die statistics in the same transaction. A roll abandoned before its dice were read SHALL NOT be recorded.

#### Scenario: Roll lands
- **WHEN** `3d6` lands on 4, 2 and 6
- **THEN** one history entry with total 12 appears and each d6's face counts go up by one

#### Scenario: App closed mid-tumble
- **WHEN** the app is closed while the dice are still moving
- **THEN** nothing is recorded for that roll

### Requirement: Per-die record

For each die, keyed by its dice set and die id, the app SHALL keep the number of throws, a count per face value, the lowest-face and highest-face counts, the mean and spread, the current and longest runs of highest and of lowest faces, and when it was last rolled.

#### Scenario: Natural 20 counted
- **WHEN** a d20 lands on 20
- **THEN** its highest-face count and its highest-face run each go up by one

### Requirement: Counts are by face value

Faces SHALL be counted by their value, so a die with repeated values has one bar per distinct value and its lowest and highest are its smallest and largest values.

#### Scenario: Relabelled d6
- **WHEN** a d6 labelled `1,2,3,1,2,3` is thrown
- **THEN** its record has values 1, 2 and 3, with 1 as lowest and 3 as highest

### Requirement: Dropped dice still count

A die removed by keep or drop SHALL still be counted in its die's statistics, and SHALL be flagged as dropped in the history and in its face's dropped count.

#### Scenario: Disadvantage
- **WHEN** `2d20kl1` lands on 3 and 17
- **THEN** both faces are counted for the d20 and 17 is marked dropped

### Requirement: Re-thrown dice are counted on the face read

A die that came to rest unreadable and was thrown again by the next shake SHALL be counted once, on the face it was finally read on, and the roll SHALL be recorded once, when its last die is read.

#### Scenario: Cocked die
- **WHEN** a d6 lands cocked, is thrown again and reads 4
- **THEN** the d6 gains one throw, on 4, and the history gains one roll

### Requirement: A die thrown again by hand

When the player picks up dice of a landed roll and throws them again, every new throw SHALL be counted for those dice, and the same history entry SHALL be amended with the new total and the breakdown showing the replaced faces struck through, keeping its time, session and saved roll. If that entry no longer exists, the new throws SHALL still be counted.

#### Scenario: Three re-throws
- **WHEN** a d6 shows 6, is thrown by hand three more times and ends on 4
- **THEN** the d6 has four throws recorded and the history shows one roll whose breakdown has 6, 6, 6 struck through before 4

### Requirement: Active session

Every roll SHALL be filed under the active session, read at the moment the roll is recorded. A roll whose active session no longer exists SHALL be filed under the first session.

#### Scenario: Session deleted elsewhere
- **GIVEN** the active session was deleted
- **WHEN** a roll is recorded
- **THEN** it is filed under `First rolls`

### Requirement: Sessions

The Sessions screen SHALL let the player create, rename, activate and delete sessions, each listed with its number of rolls and how many had a natural high. A newly created session SHALL become active. Renaming SHALL keep its rolls. The first session, `First rolls`, SHALL always exist and SHALL NOT be deletable.

#### Scenario: New session
- **WHEN** the player creates `Tuesday campaign`
- **THEN** it becomes the active session and new rolls are filed under it

#### Scenario: First session
- **WHEN** the player views `First rolls`
- **THEN** no Delete is offered

### Requirement: Deleting a session keeps its rolls

Deleting a session SHALL move its rolls to the first session rather than delete them; if it was the active session, the first session SHALL become active.

#### Scenario: Delete the active session
- **WHEN** the player deletes the active session `Tuesday campaign`
- **THEN** its rolls appear under `First rolls` and new rolls go there

### Requirement: Active session in the menu

The menu's header SHALL name the active session only when more than one session exists.

#### Scenario: One session
- **WHEN** only `First rolls` exists
- **THEN** the menu header names no session

#### Scenario: Two sessions
- **WHEN** `Tuesday campaign` is active and two sessions exist
- **THEN** the menu header names `Tuesday campaign`

### Requirement: Statistics list

The statistics screen SHALL list every die ever thrown, ordered by most recently used by default, with alternative orders most thrown and highest average and no direction toggle. A die with no average SHALL sort last under highest average.

#### Scenario: Default order
- **WHEN** the player opens Statistics right after rolling a d8
- **THEN** the d8 is first

### Requirement: Filter by dice set

The statistics list SHALL be filterable to one dice set or all sets. A set filter that matches nothing SHALL say `No dice from that set have been thrown yet.`; a statistics screen with nothing ever thrown SHALL say `Nothing thrown yet.`

#### Scenario: Set filter
- **WHEN** the player chooses the set `brass`
- **THEN** only brass dice are listed

### Requirement: Roll-up across sets

The statistics screen SHALL offer one row per die kind summed across all sets (`All my d20s`), exclusive with the set filter. Throws, sums and means SHALL be pooled; pooled rows SHALL claim no streaks; the pool's fair line SHALL weight each die's expected faces by how often it was thrown.

#### Scenario: Two sets' d20s
- **WHEN** brass and builtin d20s were each thrown and the player turns on the roll-up
- **THEN** one d20 row shows the throws of both together and no streaks

### Requirement: One die opened

Opening a die SHALL show tiles for its natural highs, natural lows, average and total throws, and a face histogram against a line for the fair frequency. Every value the die can show SHALL have a bar, a never-rolled value a bar of zero.

#### Scenario: Never rolled 20
- **WHEN** a d20 that has never shown 20 is opened
- **THEN** the histogram has a zero-height bar for 20

### Requirement: Faces named as printed

Histogram bars and the natural-high and natural-low tiles SHALL name faces by the label the installed die prints for that value (a dF's bars read `−`, `0`, `+`), looked up when drawn. A blank face SHALL be spoken as `blank`. A value printed two ways, a value of an uninstalled set's die, or one pooled sets print differently SHALL read as its number.

#### Scenario: Fudge histogram
- **WHEN** the built-in dF's record is opened
- **THEN** its bars are labelled `−`, `0` and `+`

### Requirement: Uninstalled dice keep their record

The record of a die whose set has been uninstalled SHALL still be shown, marked not installed, with its values taken from what came up and a note that the fair line is a guess; the same SHALL apply to a roll-up containing such a die.

#### Scenario: Set removed
- **WHEN** a set is uninstalled and its d6's record is opened
- **THEN** the counts are shown with a note that the fair line is guessed from what has come up

### Requirement: Statistics per session

The statistics screen SHALL be cuttable to one session, together with a set filter or roll-up, showing only throws made in that session; a session's rows SHALL show no streaks. The chooser SHALL appear only when two or more sessions exist. An empty session SHALL be reported as a filter that found nothing.

#### Scenario: Brass d20 this campaign
- **WHEN** the player chooses session `Tuesday campaign` and set `brass`
- **THEN** only brass dice thrown in that session are counted

### Requirement: Saved-roll attribution

A throw SHALL be attributed to the saved roll whose formula was put in the field, and its group, only if the formula was not changed before the throw; typing or tapping dice onto it SHALL drop the attribution. A formula typed by hand SHALL never be attributed.

#### Scenario: Same formula typed
- **WHEN** the player types `8d6` by hand while a saved roll `Fireball` is `8d6`
- **THEN** the throw does not count as Fireball's

### Requirement: Saved-roll statistics

The saved-roll statistics screen SHALL list the active group's saved rolls; opening one SHALL show its throws, mean rolled against the exact expected mean, the observed range against the possible range, and a chart of each total's observed share against its exact probability over every reachable total. A roll never thrown SHALL say `Never rolled`.

#### Scenario: Fireball compared
- **WHEN** the player opens `Fireball` after 30 throws
- **THEN** the screen shows 30 throws, the rolled and expected means, and bars against the exact `8d6` distribution

### Requirement: No verdict on too little evidence

The saved-roll screen SHALL judge the rolled mean by its distance from the expected mean in standard errors (σ/√n): below 20 throws it SHALL say there are too few to judge; at two or more standard errors it SHALL say it is worth a look, not a verdict.

#### Scenario: Few throws
- **WHEN** a saved roll has 12 throws
- **THEN** the screen says there are too few throws to say anything about the average yet

#### Scenario: Large drift
- **WHEN** a saved roll's mean after 400 throws is 2.5 standard errors from expectation
- **THEN** the screen says the average is worth a look, not a verdict

### Requirement: Observed-only saved roll statistics

When a saved roll's formula no longer has an exact distribution, its observed bars SHALL still be shown without expected marks, with the specific reason: the formula no longer parses, its dice set is not installed, or it is too large to compute exactly.

#### Scenario: Set uninstalled
- **WHEN** `brass:1d20` has throws and `brass` is uninstalled
- **THEN** its bars are shown and the screen says no dice set `brass` is installed

### Requirement: History list

The history SHALL list past rolls newest first, showing the 200 most recent that match the filter, each with its formula, time and total; a total containing a natural maximum SHALL be highlighted and announced as such. It SHALL update by itself when a roll lands and SHALL say `No rolls yet.` only when nothing has ever been recorded.

#### Scenario: Roll lands while open
- **WHEN** the history is open and a roll is recorded
- **THEN** it appears at the top without a refresh

### Requirement: History breakdown

Tapping a history entry SHALL open its breakdown — each group's dice and subtotal, dropped and replaced dice marked, the set fallen back to where one was, the formula's added numbers, and any physics corrections — as it was recorded; only one breakdown SHALL be open at a time and it SHALL stay open when new rolls arrive.

#### Scenario: Open a breakdown
- **WHEN** the player taps a `3d6 + 4` entry
- **THEN** it shows the three dice, their subtotal and `+ 4`, adding up to the total

#### Scenario: Old roll without adjustments
- **WHEN** a roll recorded before added numbers were stored is opened
- **THEN** it shows its dice and no invented adjustment rows

### Requirement: Past rolls are records

The history SHALL offer no replay of a past roll and SHALL NOT show a roll's seed on any screen, with or without the developer toggle.

#### Scenario: Developer toggle on
- **WHEN** the developer toggle is on and a history entry is opened
- **THEN** no seed and no replay action are shown

### Requirement: History filters

The history SHALL be filterable to everything, one session or one saved roll, never two at once; the chooser SHALL appear only when there is something to choose. Session headings SHALL appear only when the listed rolls span more than one session. A filter matching nothing SHALL say `Nothing matches that yet.` and offer `Show everything`. Changing the filter SHALL close any open breakdown.

#### Scenario: Quiet session
- **WHEN** the player filters to a session with no rolls
- **THEN** the screen says `Nothing matches that yet.`, not that nothing was ever rolled

### Requirement: History export

The history SHALL export as JSON or CSV through the share sheet, carrying every roll the current filter matches rather than only the listed page. JSON SHALL keep each roll's breakdown and added numbers; CSV SHALL be one RFC 4180 row per roll with columns `when, session, formula, total, natural_max, kept, dropped`. Times SHALL be ISO-8601 in UTC; the file SHALL be named after the filter.

#### Scenario: CSV with a comma
- **WHEN** a roll filed under the session `Tuesday, the good one` is exported as CSV
- **THEN** the session name stays one quoted column

#### Scenario: Filtered export
- **WHEN** the history is filtered to a session with 900 rolls and exported
- **THEN** the file holds all 900

### Requirement: Statistics export

The statistics SHALL export as CSV, one row per face with columns `set, die, sides, face, count, dropped`, or as JSON adding per-die throws, mean, standard deviation, longest highest and lowest runs and last rolled time. Both SHALL write face values, not labels, SHALL honour a set filter, SHALL never write rolled-up rows, and SHALL cover all sessions whatever is on screen.

#### Scenario: Roll-up on screen
- **WHEN** the roll-up is shown and the player exports
- **THEN** the file holds one entry per real die with its set

### Requirement: Exports are snapshots without seeds

An export SHALL be read once when requested and SHALL NOT contain any roll seed, shake recording or anomaly record.

#### Scenario: No seed in JSON
- **WHEN** the history is exported as JSON
- **THEN** no entry carries a seed

### Requirement: Resets

The statistics screen SHALL offer forgetting one die's record and forgetting everything; the history SHALL offer forgetting the filtered session's or saved roll's rolls, only with that filter on. Each SHALL require confirmation stating what is forgotten. Forgetting a die SHALL leave the history; forgetting history rows SHALL leave die records; forgetting everything SHALL clear both.

#### Scenario: Forget a session's rolls
- **WHEN** the player forgets the rolls of `Tuesday campaign` and confirms
- **THEN** its history entries are gone, the session stays, and the die statistics are unchanged

#### Scenario: Everything filter
- **WHEN** the history shows everything
- **THEN** no Forget is offered there

### Requirement: History cap

The history SHALL keep at most 50,000 rolls, pruning the oldest; per-die records SHALL never be pruned.

#### Scenario: Rolling past the cap
- **WHEN** the 50,001st roll is recorded
- **THEN** the oldest roll leaves the history and the die counts keep it

### Requirement: Records survive change

Uninstalling a dice set SHALL keep its dice's records and history. A history breakdown SHALL be shown as it was recorded, never re-resolved against today's sets. Upgrading the app SHALL migrate stored statistics without discarding them.

#### Scenario: Set uninstalled
- **WHEN** a set is uninstalled
- **THEN** past rolls with its dice still show their faces and labels

### Requirement: Statistics stay on the phone

The app SHALL NOT upload statistics or history anywhere and SHALL have no analytics. App data SHALL be excluded from cloud backup and MAY travel only in a device-to-device transfer; anything else leaves only through the player's own export.

#### Scenario: Cloud backup
- **WHEN** Android performs a cloud backup
- **THEN** no history, statistics or settings are included
