# dice-notation Specification

## Purpose

Defines the dice formula language a player types, picks or saves (`3d6 + 1d20 - 4`): what is accepted, the limits it is held to, how a formula resolves against the installed dice sets, how a throw is scored, and what the screen says about it before, during and after the dice land. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Formula grammar

The app SHALL accept exactly the formulas of this grammar: `formula := expr label?`; `expr := term (("+"|"-") term)*`; `term := factor (("*"|"/") factor)*`; `factor := "-"? atom`; `atom := dice | integer | "(" expr ")"`; `dice := (setref ":")? count? "d" sides modifier* | count? braced modifier*`; `sides := integer | "%" | "F"`; `integer := [0-9]+`. Anything else SHALL be refused with a parse error.

#### Scenario: Common formulas parse
- **WHEN** the player types `d20`, `3d6`, `3d6 + 1d20 - 4`, `2 * (1d8 + 3)` or `4d6dl1`
- **THEN** each is accepted as a formula

#### Scenario: Multiplication binds tighter than addition
- **WHEN** the formula `2 + 3 * 4` is evaluated
- **THEN** the total is 14

#### Scenario: Leftover text is refused
- **WHEN** the player types `3d6 7`
- **THEN** a parse error says that `7` is left over at the end of the formula

### Requirement: Whitespace between tokens

Whitespace SHALL be ignored between tokens and SHALL NOT be allowed inside a token; dice written with spaces inside them SHALL be a parse error.

#### Scenario: Spaced operators are fine
- **WHEN** the player types `3d6+1d20` or `3d6 + 1d20`
- **THEN** both parse to the same formula

#### Scenario: Spaced dice are refused with a fix
- **WHEN** the player types `3 d 6`
- **THEN** a parse error says dice are written without spaces in them
- **AND** `3d6` is offered as a one-tap suggestion

### Requirement: Case sensitivity

The letters `d`, `F`, `kh`, `kl`, `dh`, `dl` and `min` SHALL be accepted in either case. The reroll modifier `r`, a set id and a braced id SHALL be matched in lower case only.

#### Scenario: Upper-case dice and keep
- **WHEN** the player types `4D6KH3`
- **THEN** it means the same as `4d6kh3`

#### Scenario: Upper-case reroll is refused
- **WHEN** the player types `4D6R1`
- **THEN** the formula is a parse error, while `4d6r1` rerolls

#### Scenario: Upper-case braced id is refused
- **WHEN** the player types `{Skull-d6}`
- **THEN** a parse error points at the `S` and says a die id is lower-case letters, digits and `-`

### Requirement: Dice count default

A dice group without a count SHALL roll one die. A count SHALL be between 1 and 1,000; any other count SHALL be a parse error naming the range.

#### Scenario: Omitted count
- **WHEN** the player types `d20`
- **THEN** one d20 is rolled

#### Scenario: Zero dice
- **WHEN** the player types `0d6`
- **THEN** a parse error says a group rolls between 1 and 1000 dice, not 0

### Requirement: Sides of a die

A numeric `sides` SHALL be between 1 and 1,000,000, otherwise a parse error. `%` and `100` SHALL mean the percentile pair; `F` SHALL mean the Fudge die `df`; any other number `N` SHALL mean the die with id `dN`.

#### Scenario: Zero sides
- **WHEN** the player types `1d0`
- **THEN** a parse error says a die has between 1 and 1000000 sides, not 0

#### Scenario: Setref without a die
- **WHEN** the player types `brass:`
- **THEN** a parse error says `brass:` has to be followed by a die, for example `brass:1d20`

### Requirement: Numeric literal limit

Every number written in a formula — a constant, a count, sides, or a modifier's argument — SHALL be at most 1,000,000,000; a larger one SHALL be a parse error quoting that maximum.

#### Scenario: Oversized constant
- **WHEN** the player types `1d6 + 99999999999`
- **THEN** a parse error says the number is larger than the largest number a formula may contain (1000000000)

### Requirement: Dice from a named set

A `setref:` prefix (`[a-z][a-z0-9_-]*`) SHALL take the group's dice from the installed dice set with that id, with no fallback to any other set. A setref naming a set that is not installed, or one that lacks the die, SHALL be an error. A set whose id starts with a digit SHALL only be nameable inside braces.

#### Scenario: Named set
- **WHEN** the player types `brass:1d20` and the set `brass` is installed
- **THEN** the d20 comes from `brass`

#### Scenario: Unknown set
- **WHEN** the player types `nosuch:1d20`
- **THEN** an error says no dice set `nosuch` is installed

#### Scenario: Set id starting with a digit
- **WHEN** the player types `3dice:1d6`
- **THEN** it is not read as a setref, while `{3dice:d6}` names the `d6` of set `3dice`

### Requirement: A set's own dice by braced id

A die SHALL be nameable by its own id inside braces: `{die}` or `{set:die}`, each id `[a-z0-9][a-z0-9-]*`. A braced id SHALL mean the die with exactly that id; a count and modifiers SHALL apply as for any group. `{die}` SHALL resolve like plain notation; `{set:die}` SHALL resolve with no fallback.

#### Scenario: Keep the highest of a custom die
- **WHEN** the player types `3{skull-d6}kh1`
- **THEN** three of the die `skull-d6` are rolled from the default set (falling back per die to the built-in set) and the highest is kept

#### Scenario: Custom die from a named set
- **WHEN** the player types `3{brass:skull-d6}kh1`
- **THEN** the dice come from `brass` only

#### Scenario: Braced d100 is the real die
- **WHEN** the player types `{d100}`
- **THEN** the set's own hundred-face die is used, never the percentile pair

### Requirement: Braced id errors

Braced notation SHALL refuse with a specific error: empty braces `{}`; a `{` with no `}`; a character that cannot be in an id (pointing at that character); a set placed outside the braces (`brass:3{skull-d6}`, telling where to put it); more than one set inside the braces; and an id longer than 40 characters.

#### Scenario: Empty braces
- **WHEN** the player types `3{}`
- **THEN** an error says the braces are empty and gives `{skull-d6}` as an example

#### Scenario: Set outside the braces
- **WHEN** the player types `brass:3{skull-d6}`
- **THEN** an error says a braced die names its set inside the braces, for example `3{brass:skull-d6}`

#### Scenario: Unclosed brace
- **WHEN** the player types `{skull-d6`
- **THEN** an error points at the `{` and says it has no matching `}`

### Requirement: Braced ids are checked without the installed sets

Whether braced text is shaped like an id SHALL be decided while the formula is typed without consulting any dice set; whether a set has that die SHALL be decided when the formula is resolved, reporting a missing die as for any other die.

#### Scenario: Unknown custom die
- **GIVEN** the default set is the built-in set and it has no die `skull-d6`
- **WHEN** the player types `{skull-d6}`
- **THEN** the error under the group reads `no skull-d6 in set "builtin"`

### Requirement: Modifiers

A dice group SHALL accept these modifiers: `khN` keep highest N, `klN` keep lowest N, `dhN` drop highest N, `dlN` drop lowest N, `!` explode on the highest face, `rN` reroll once on a value of N or less, `minN` count each die as at least N. A modifier that needs a number and has none SHALL be a parse error.

#### Scenario: Advantage
- **WHEN** the player rolls `2d20kh1`
- **THEN** two d20 are thrown and only the higher counts

#### Scenario: Missing modifier number
- **WHEN** the player types `2d20kh`
- **THEN** an error says `kh` has to be followed by a number, e.g. `kh1`

### Requirement: Modifier combination rules

A group SHALL carry each modifier at most once and SHALL keep or drop at most once (one of `kh`, `kl`, `dh`, `dl`). A keep or drop count SHALL be between 1 and the group's dice count. Violations SHALL be refused while the formula is still text.

#### Scenario: Repeated modifier
- **WHEN** the player types `4d6dl1dl1`
- **THEN** an error says the group already has that modifier

#### Scenario: Keep and drop together
- **WHEN** the player types `4d6kh1dl1`
- **THEN** an error says a group keeps or drops dice once, not twice

#### Scenario: Keeping more than rolled
- **WHEN** the player types `2d20kh3`
- **THEN** an error says this keeps 3 of 2 dice

### Requirement: Order modifiers apply in

Modifiers SHALL take effect in the fixed order `rN`, then `!`, then `minN`, then keep/drop, whatever order they were written in.

#### Scenario: Written order does not matter
- **WHEN** `4d6r1dl1` and `4d6dl1r1` are rolled with the same dice
- **THEN** both give the same total

### Requirement: Reroll once

With `rN`, a die showing N or less SHALL be thrown once more and the replacement SHALL stand however low it is. Both dice SHALL stay in the breakdown, the first struck through. A reroll the tray has no room for SHALL NOT happen; the die stands as it fell and is marked in the breakdown.

#### Scenario: Replacement stands
- **WHEN** `1d6r2` first lands on 1 and the reroll lands on 2
- **THEN** the die counts 2, and the 1 is shown struck through beside it

### Requirement: Exploding dice

With `!`, a die showing its highest face SHALL earn another throw of the same die, which joins that die's chain and can itself explode. A chain SHALL stop after 20 extra throws or when the tray has no clear floor left. A die whose every face is its highest SHALL be refused with `!` before any throw.

#### Scenario: Chain per die
- **WHEN** `2d6!kh1` is rolled
- **THEN** the better of the two chains is kept

#### Scenario: Endless explosion refused
- **WHEN** `!` is put on a die whose every face is its highest
- **THEN** an error says `!` would never stop

### Requirement: Earned throws need a shake

Dice earned by `!` or `rN` SHALL NOT be thrown by the app: the screen SHALL say how many a shake is owed and the next shake SHALL throw all dice owed at that moment together, into the same tray, without moving the dice already down. No button SHALL throw them and no option SHALL cut a chain short. Keep/drop alone SHALL earn no throw.

#### Scenario: Three sixes in one shake
- **WHEN** `8d6!` lands with three sixes
- **THEN** the screen says three dice were earned and the next shake throws the three together

#### Scenario: Advantage owes nothing
- **WHEN** `2d20kh1` lands
- **THEN** no further shake is asked for

### Requirement: No pickup in chained groups

A die of a group carrying `rN` or `!` SHALL NOT be pickable for throwing again by hand.

#### Scenario: Exploding group
- **WHEN** the player tries to pick up a die of an `8d6!` result
- **THEN** the die is not picked up

### Requirement: Minimum per die

With `minN`, a die below N SHALL count as N; the breakdown SHALL still show the face it landed on.

#### Scenario: Clamped die
- **WHEN** `4d6min2` lands a 1
- **THEN** that die contributes 2 and the breakdown shows the face 1

### Requirement: Keep and drop rank whole chains

Keep and drop SHALL rank whole chains by what each came to together, and a percentile pair SHALL count as one unit.

#### Scenario: Percentile advantage
- **WHEN** `2d%kh1` is rolled
- **THEN** the better of the two 1–100 results is kept

### Requirement: Trailing label

A formula MAY end in one label `[text]`. It SHALL NOT affect the total, SHALL be trimmed, SHALL be at most 60 characters, and SHALL be shown with the breakdown. A `[` without `]` and a longer label SHALL be parse errors.

#### Scenario: Label ignored for maths
- **WHEN** `1d6 + 1d4 [Fire]` is rolled
- **THEN** the total is the two dice and the label `Fire` is shown with the result

#### Scenario: Unclosed label
- **WHEN** the player types `1d6 [Fire`
- **THEN** an error points at the `[` and says it has no matching `]`

### Requirement: Dice per formula limit

A formula SHALL put at most 1,000 dice on the table counting each percentile group as two dice per count; more SHALL be a parse error stating the number reached.

#### Scenario: Too many dice
- **WHEN** the player types `600d6 + 600d6`
- **THEN** an error says a formula rolls at most 1000 dice; this one reaches 1200

#### Scenario: Percentile counts double
- **WHEN** the player types `501d%`
- **THEN** the formula is refused as over the limit

### Requirement: Parenthesis nesting limit

Parentheses SHALL nest at most 8 deep; deeper nesting, a `(` without `)` and a `)` without `(` SHALL each be a parse error.

#### Scenario: Too deep
- **WHEN** the player types nine nested `(`
- **THEN** an error says brackets are nested more than 8 deep

#### Scenario: Unmatched close
- **WHEN** the player types `3d6)`
- **THEN** an error says this `)` has no matching `(`

### Requirement: Result fits in 64 bits

A formula whose result could exceed half the 64-bit signed range at any step, counting every explosion to its depth limit, SHALL be refused before any throw.

#### Scenario: Overflowing product
- **WHEN** the player types `1000000000 * 1000000000 * 1000000000`
- **THEN** an error says this can produce a number too large for the app to add up

### Requirement: Division by zero refused

A division whose divisor can be zero SHALL be refused before any throw, pointing at the divisor.

#### Scenario: Fudge divisor
- **WHEN** the player types `1d6 / 1dF`
- **THEN** an error says this divides by something that can be zero

#### Scenario: Non-zero divisor
- **WHEN** the player types `1d6 / 1d4`
- **THEN** the formula is accepted

### Requirement: Everything decidable is settled before the throw

A formula SHALL be fully validated — parse, dice resolution, keep/drop counts, endless explosions, zero divisors and 64-bit bounds — before any die is thrown, so that a roll never fails part-way.

#### Scenario: Missing die caught early
- **WHEN** the player types `1d7` and no set has a d7
- **THEN** the error appears under the field and no shake can throw it

### Requirement: Default set with per-die fallback

Dice without a setref SHALL come from the default dice set, falling back per die to the built-in set when the default lacks that die. If the default set is not installed, switched off or invalid, the built-in set SHALL stand in for it entirely, while the setting is left unchanged.

#### Scenario: Default set lacks a d12
- **WHEN** the default set has no d12 and `1d20 + 1d12` is rolled
- **THEN** the d20 comes from the default set and the d12 from the built-in set

#### Scenario: Default switched off
- **WHEN** the default set is switched off and `1d20` is rolled
- **THEN** the d20 comes from the built-in set and the default-set setting still names the switched-off set

### Requirement: Breakdown names the set

The breakdown SHALL name the set each group's dice came from and SHALL say when they fell back from the set asked for.

#### Scenario: Fallback shown
- **WHEN** the d12 of `1d20 + 1d12` came from the built-in set because the default set has none
- **THEN** the breakdown says the requested set lacked it and names the set used

### Requirement: Unknown die error and suggestion

A die no searched set defines SHALL be an error `no dN in set "<set>"` under that group. Where the die is `dN`, the nearest `dN` the searched sets have SHALL be offered as a one-tap suggestion, ties going to the larger die; a braced `{dN}` SHALL be offered braced; a non-numeric braced id SHALL get no suggestion.

#### Scenario: d7
- **WHEN** the player types `3d6 + 1d7 - 4` with standard dice installed
- **THEN** the error reads `no d7 in set "builtin"` and `3d6 + 1d8 - 4` is offered

#### Scenario: No honest nearest
- **WHEN** the player types `{skull-d7}` and no set has it
- **THEN** no suggestion is offered

### Requirement: One physics throw per roll

All dice of all groups SHALL go into one physics throw and every die SHALL be attributed back to its group. Scoring SHALL wait until every die of the throw has a readable face; a die resting cocked or on another SHALL wait for the player's next shake to be thrown again.

#### Scenario: Mixed groups share a throw
- **WHEN** `3d6 + 1d20` is rolled
- **THEN** four dice are thrown together and the breakdown attributes three to `3d6` and one to `1d20`

### Requirement: Table capacity refusal

A formula whose dice exceed what the current table holds (at most 100), counting dice a first explosion could add, SHALL NOT be thrown: the screen SHALL say how many dice would fit, e.g. `500 dice don't fit on the table; up to 72 do`. Such a formula SHALL still parse and graph.

#### Scenario: 500d6
- **WHEN** the player shakes with `500d6` in the field
- **THEN** nothing is thrown and the screen says how many dice fit
- **AND** the outcome graph for `500d6` still works

### Requirement: Result presentation

A roll result SHALL show the total large, then each group's subtotal and its individual dice — dropped dice struck through — then the formula's plain constants each on its own row in written order. Constant rows SHALL appear only for top-level sums; a formula whose top level is a product or quotient SHALL show none.

#### Scenario: Itemised constants
- **WHEN** `3d6 + 4 - 1` lands
- **THEN** the result lists the 3d6 subtotal and rows `+ 4` and `- 1` that add up to the total

#### Scenario: Multiplied constant not itemised
- **WHEN** `(2d6 + 3) * 2` lands
- **THEN** no `+ 3` row is shown

### Requirement: Chain end notes

A group whose chain was cut SHALL carry a note, at most once per kind per group and in fixed order: `Exploding stopped at 20 dice.` at the depth limit, and `The tray had no room for another die.` when an explosion or reroll found no room.

#### Scenario: Depth limit reached
- **WHEN** an `8d6!` chain reaches 20 explosions
- **THEN** the group's breakdown says `Exploding stopped at 20 dice.` once

### Requirement: Expected range and average before the throw

Before a throw, and again in the result, the app SHALL show the lowest and highest total the formula can produce and its exact mean. A formula too large to graph exactly SHALL keep its range and show no average.

#### Scenario: 3d6
- **WHEN** `3d6` is ready to throw
- **THEN** the screen shows 3 to 18 and an average of 10.5

### Requirement: Live range while dice land

While a throw is landing the screen SHALL show how many dice have been read of the total and the lowest and highest total the finished roll can still reach. Both ends SHALL be attainable totals; subtraction SHALL invert a group's range.

#### Scenario: Subtracted die
- **WHEN** `20 - 1d6` is still landing
- **THEN** the range reads 14 to 19

### Requirement: Exploding ceiling marked with a plus

For a formula that can explode, the ceiling SHALL be every die at its highest and every throw they earn at its lowest, written with a trailing `+`. A reroll alone SHALL NOT add the `+`.

#### Scenario: Exploding 3d6
- **WHEN** `3d6!` is ready to throw
- **THEN** the range reads `3 to 21+`

#### Scenario: Reroll has a true ceiling
- **WHEN** `1d6r3` is ready to throw
- **THEN** the ceiling is 6 with no `+`

### Requirement: Division rounding

Division SHALL round according to the rounding setting, default Down (floor, so `7/2 = 3` and `-7/2 = -4`). Nearest SHALL round `.5` up and anything below down; Up SHALL be the ceiling.

#### Scenario: Default rounding
- **WHEN** `7/2` is evaluated with the default setting
- **THEN** the total is 3

#### Scenario: Nearest
- **WHEN** `7/2` is evaluated with Nearest
- **THEN** the total is 4

### Requirement: Per-throw rounding override

The result sheet SHALL offer Down, Nearest and Up for the throw shown; choosing one SHALL recompute the total from the same dice without moving, re-reading or re-recording them. The override SHALL NOT be remembered for the next roll.

#### Scenario: Re-rounded result
- **WHEN** `1d6 / 2` landed a 5 under Down and the player picks Up
- **THEN** the total changes from 2 to 3 and the die still shows 5
- **AND** the next roll uses the setting again

### Requirement: Percentile dice

`d%` SHALL be an alias for `d100` in typed formulas, saved rolls and imported collections. Both SHALL resolve to a tens die (00–90) and a units d10 (0–9) from the same set, scored tens plus units with `00` and `0` reading 100. The set's `d10-tens` SHALL be used if present, otherwise its d10 read as tens. A real 100-face die SHALL never be chosen implicitly.

#### Scenario: Double zero
- **WHEN** a `d%` roll shows tens `00` and units `0`
- **THEN** the result is 100

#### Scenario: Tens die stand-in
- **WHEN** the set has no `d10-tens` and `d100` is rolled
- **THEN** two of the set's d10 are thrown, one read as tens

### Requirement: Coin die

`d2` SHALL be an ordinary die id: the set's `d2` (a coin) if it has one, otherwise — without a setref — the built-in set's coin. With a setref a missing `d2` SHALL be an error. No other die SHALL ever stand in for a coin.

#### Scenario: Named set without a coin
- **WHEN** the player types `brass:1d2` and `brass` has no `d2`
- **THEN** an error says there is no d2 in set `brass`

### Requirement: Fudge dice and their signed total

`dF` SHALL resolve to the die `df`, worth −1, 0 or +1. When every die of a roll is a Fudge die, the total SHALL be displayed with its sign — `+2`, `−1` (U+2212), `0` — and so SHALL a group subtotal of only Fudge dice. A mixed roll SHALL be displayed as a plain number. Exports SHALL write plain numbers.

#### Scenario: Four Fudge dice
- **WHEN** `4dF` totals 2
- **THEN** the result reads `+2`

#### Scenario: Mixed roll
- **WHEN** `1dF + 1d6` totals 5
- **THEN** the result reads `5`

### Requirement: Inline error display

A formula error SHALL be shown under the field as the formula printed again with a wavy underline under the offending characters, followed by the message; the field itself SHALL NOT be marked. An error at the end of the formula SHALL be blamed on the last character that exists.

#### Scenario: Error rendered
- **WHEN** the player types `3d6 + 1d7 - 4` and no set has a d7
- **THEN** `3d6 + 1d7 - 4` is printed under the field with `1d7` underlined and the message after it

#### Scenario: Unfinished formula
- **WHEN** the player types `3d6 +`
- **THEN** an error says the formula ends where a value was expected

### Requirement: One error at a time

Parsing SHALL report only the first error of a formula.

#### Scenario: Two mistakes
- **WHEN** the player types `1d7 + (`
- **THEN** exactly one error is shown

### Requirement: Empty formula

An empty formula, or one that is only whitespace, SHALL NOT be rollable; where an error is shown for it, it SHALL read `type a formula, for example 3d6 + 2`.

#### Scenario: Blank
- **WHEN** the formula field is empty
- **THEN** there is nothing to throw

### Requirement: Clearing a formula field

Every formula field — the tray's drawer, the saved-roll editor and the outcome graph — SHALL show a clear button (×) at its end while it holds text and none while empty. Tapping it SHALL empty the field, keep the cursor and keyboard there, and behave exactly as deleting the last character; it SHALL throw nothing and change nothing saved. To a screen reader it SHALL be one button, `Clear the formula`, with a 48 dp target.

#### Scenario: Clear the tray's formula
- **WHEN** the player taps × in the tray's field
- **THEN** the field is empty, the keyboard stays up, and the waiting dice leave the board

#### Scenario: Empty field
- **WHEN** a formula field is empty
- **THEN** no × is shown

### Requirement: Notation reference screen

The app SHALL offer a Notation screen (Menu → Notation) listing every construct of the notation — basics, keeping and dropping, changing what a die scores, labels and borrowing dice — with its meaning and an example, plus the notation's limits. Tapping an example SHALL put it in the tray's formula field. Every example SHALL be accepted against the built-in set.

#### Scenario: Tap an example
- **WHEN** the player taps the example `2d20kh1` on the Notation screen
- **THEN** the tray opens with `2d20kh1` in its formula field

#### Scenario: Limits listed
- **WHEN** the player opens the Notation screen
- **THEN** it lists dice per formula 1000, explosions in a row 20, brackets 8, label characters 60 and braced-id characters 40
