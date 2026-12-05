# outcome-graph Specification

## Purpose

Shows a player, before or after a throw, the exact probability distribution of a formula's total — its shape, the odds of reaching a number, and its mean, spread and extremes — so the odds of `3d6`, `1d20` or `2d20kh1` can be read at a glance. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Exact distribution

The graph SHALL show the exact discrete distribution of the formula's total, computed from the same resolved dice a roll of that formula would use, and SHALL NOT use a normal or any other approximation.

#### Scenario: Single d20 is flat
- **WHEN** the graph is opened on `1d20`
- **THEN** every total from 1 to 20 has probability 5.0 %

#### Scenario: 2d6 is triangular
- **WHEN** the graph is opened on `2d6`
- **THEN** 7 has probability 16.7 % and 2 and 12 each 2.8 %

### Requirement: Probabilities are normalised

The probabilities of all totals of a graphed formula SHALL sum to 1 within 1e-12.

#### Scenario: Sum of a large formula
- **WHEN** `20d6` is graphed
- **THEN** the probabilities of its totals sum to 1 within 1e-12

### Requirement: Face values come from the dice set

Each die's distribution SHALL be taken from the face values its dice set defines, with repeated values weighted by how many faces carry them.

#### Scenario: Relabelled d6
- **WHEN** a set's d6 is labelled `1,2,1,2,1,2` and `1d6` from that set is graphed
- **THEN** 1 and 2 each have probability 50.0 %

### Requirement: Modifiers in the distribution

The distribution SHALL account for keep and drop, rerolls, minimums, percentile pairs, Fudge dice and arithmetic exactly as a roll scores them.

#### Scenario: Advantage
- **WHEN** `2d20kh1` is graphed
- **THEN** 20 has probability 39/400 and 1 has probability 1/400

### Requirement: Exploding chains truncated at depth 20

An exploding group SHALL be followed to a depth of 20 extra throws, the same limit a roll keeps, and the distribution SHALL be cut there. The truncated probability SHALL be computed but is not shown.

#### Scenario: Exploding d6
- **WHEN** `1d6!` is graphed
- **THEN** the chart has a highest total, and the probability cut off beyond it is below 1e-15

### Requirement: The graph does not depend on the table

A formula SHALL be graphable whether or not its dice fit on the table; the table's refusal SHALL NOT affect the graph, and the graph's limits SHALL NOT affect whether a formula can be rolled.

#### Scenario: 500d6
- **WHEN** `500d6`, which the tray refuses, is graphed
- **THEN** its distribution is shown

### Requirement: Graph limits

A distribution SHALL NOT exceed 1,000,000 distinct totals, and no single computation step SHALL exceed 200,000,000 multiply-adds. A formula past either limit SHALL show a note saying it cannot be worked out exactly instead of a chart, and no approximation.

#### Scenario: Huge face values
- **WHEN** a formula reaches more than 1,000,000 different totals
- **THEN** the graph says the formula reaches that many different totals, more than the graph computes exactly
- **AND** no bars are drawn

#### Scenario: 1000d20 is fine
- **WHEN** `1000d20` is graphed
- **THEN** its distribution is shown

### Requirement: Unrepresentable tails are dropped

Totals whose probability is too small for a double-precision number to hold SHALL be omitted from the chart rather than drawn.

#### Scenario: All sixes on 500d6
- **WHEN** `500d6` is graphed
- **THEN** the total 3000, with probability 6⁻⁵⁰⁰, has no bar

### Requirement: Exact-value bars

In its default mode the chart SHALL show `P(total = k)` as one bar per reachable total, scaled so the tallest bar fills the chart height.

#### Scenario: 3d6 bars
- **WHEN** `3d6` is graphed
- **THEN** sixteen bars from 3 to 18 are drawn, the tallest at 10 and 11

### Requirement: Bars are gathered past 110

When a distribution has more than 110 totals, neighbouring totals SHALL be gathered into equal buckets so at most 110 bars are drawn, each bar's exact probability being the sum of its totals and its at-least probability that of its lowest total.

#### Scenario: 100d6
- **WHEN** `100d6`, with 501 totals, is graphed
- **THEN** at most 110 bars are drawn and their probabilities still sum to 1

### Requirement: At-least mode

The graph SHALL offer a toggle between `P(total = k)` and `P(total ≥ k)`; switching SHALL redraw the same distribution without recomputing it and SHALL keep the selected bar.

#### Scenario: Hitting AC 15
- **WHEN** `1d20 + 5` is graphed and the player switches to `P(total ≥ k)` and taps 15
- **THEN** the chance of at least 15 reads 55.0 %

### Requirement: Tapping a bar

Tapping a bar SHALL show that total's exact numbers as `k: exactly x · at least y`. Changing the formula SHALL clear the selected bar.

#### Scenario: Tap 10 on 3d6
- **WHEN** the player taps the bar for 10 on `3d6`
- **THEN** the screen reads `10: exactly 12.5 % · at least 62.5 %`

#### Scenario: Retype clears the pick
- **WHEN** a bar is selected and the player edits the formula
- **THEN** no bar is selected on the new chart

### Requirement: Mean and spread marked

The chart SHALL mark the mean with a dashed line, noted as `mean x · dashed`, and SHALL distinguish the bars within one standard deviation of the mean.

#### Scenario: 3d6 mean
- **WHEN** `3d6` is graphed
- **THEN** a dashed line is drawn at 10.5 and the note reads `mean 10.5 · dashed`

### Requirement: Summary statistics

Beside the chart the graph SHALL show the mean, the standard deviation, the range from lowest to highest total, the chance of the lowest total, the chance of the highest total, and the number of dice the formula throws.

#### Scenario: 1d20 summary
- **WHEN** `1d20` is graphed
- **THEN** it shows mean 10.5, standard deviation 5.8, range 1 to 20, chance of 1 5.0 %, chance of 20 5.0 % and dice 1

### Requirement: Number formatting

Probabilities SHALL be shown as percentages to one decimal place (`12.5 %`); a possible total whose probability rounds below 0.1 % SHALL read `< 0.1 %`, and only an impossible total SHALL read `0 %`. Means and standard deviations SHALL be shown to one decimal place.

#### Scenario: Rare total
- **WHEN** a total with probability 0.0001 is shown
- **THEN** it reads `< 0.1 %`, not `0.0 %`

### Requirement: Formula field on the graph

The graph SHALL have an editable formula field validated like the tray's. A formula that does not parse or resolve SHALL show its error under the field and no chart; an empty field SHALL show a note explaining how to get a formula.

#### Scenario: Invalid formula
- **WHEN** the graph's formula is `1d7` and no set has a d7
- **THEN** the error appears under the field and no chart is drawn

#### Scenario: Empty field
- **WHEN** the graph has no formula
- **THEN** it says `Type a formula on the roll screen and come back, or open this from a roll.`

### Requirement: Title and label

The screen title SHALL always be `Outcome graph`. A formula's trailing `[label]` SHALL NOT change the distribution and is not displayed on the graph.

#### Scenario: Labelled formula
- **WHEN** `8d6 [Fire]` is graphed
- **THEN** the title reads `Outcome graph` and the distribution is that of `8d6`

### Requirement: Roll this and Save as roll

Under a drawn chart the graph SHALL offer `Roll this`, which opens the tray with the field's current formula, and `Save as roll`, which opens the saved-roll editor with it. Neither SHALL be offered when no chart is drawn.

#### Scenario: Edited formula carried
- **WHEN** the graph was opened on `3d6`, the player changes it to `4d6dl1` and taps Roll this
- **THEN** the tray holds `4d6dl1`

#### Scenario: Invalid formula offers nothing
- **WHEN** the formula does not parse
- **THEN** neither Roll this nor Save as roll is shown

### Requirement: Opened from a result

The result sheet SHALL offer `See the odds` once the dice have landed, opening the graph on the field's formula with the rolled total. The graph SHALL mark that total and say `Your roll: k — exactly x · at least y` while its formula equals the rolled one, ignoring whitespace, letter case and the label.

#### Scenario: Rolled total marked
- **WHEN** `3d6` landed on 14 and the player taps See the odds
- **THEN** the bar for 14 is marked and the screen reads `Your roll: 14 — exactly 6.9 % · at least 16.2 %`

#### Scenario: Mark dropped on a different formula
- **WHEN** the player then changes the formula to `3d8`
- **THEN** no rolled total is marked

### Requirement: Division rounding in the graph

Division in a graphed formula SHALL use one rounding fixed before any throw; the result sheet's per-throw rounding override SHALL never apply to the graph.

#### Scenario: Override does not reach the graph
- **WHEN** a result of `1d6 / 2` was re-rounded Up and the player opens See the odds
- **THEN** the graph's distribution is unchanged by that override

### Requirement: Expected range and average elsewhere

The exact mean shown on the tray before a throw, in the result sheet and in the saved-roll editor SHALL come from this distribution. A formula past the graph limits SHALL still show its lowest and highest total and SHALL show no average.

#### Scenario: Too large to average
- **WHEN** a formula past the graph limits is ready to throw
- **THEN** the tray shows its range and no average

### Requirement: Fair dice assumed

The distribution SHALL assume every face of every die is equally likely.

#### Scenario: Custom-painted d20
- **WHEN** a dice set's decorated d20 with standard values is graphed
- **THEN** its distribution is identical to the built-in d20's

### Requirement: Chart readable by a screen reader

The chart SHALL be described to a screen reader by its number of totals, their range, the likeliest total, and any selected or rolled total.

#### Scenario: TalkBack on 3d6
- **WHEN** TalkBack focuses the `3d6` chart
- **THEN** it says there are 16 totals running from 3 to 18 and names the likeliest
