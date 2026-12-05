# dice-fairness Specification

## Purpose

Show that the simulated dice are fair by throwing every catalogue shape many times and counting, hold each shape to explicit statistical bars, and refuse to release a build whose physics has not passed that count. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Fairness is measured on the app's own simulation
The fairness check SHALL throw every catalogue shape headlessly through the same simulation a watched roll steps, with no renderer and no frame clock, one die per throw, on the reference device's table geometry. A fairness result SHALL therefore be a fairness result for the app.

#### Scenario: Every shape thrown
- **WHEN** the fairness check runs
- **THEN** it throws coin, long d4, cube, octahedron, d10, dodecahedron, d18 and icosahedron, and reports each

### Requirement: Two judgements of a histogram
Each shape's face counts SHALL be judged by a chi-squared test at p = 0.001 with one degree of freedom fewer than the shape has faces, and by a worst-face bound: no face's share MAY differ from its fair share by more than 1 percentage point. Failing either SHALL fail the run, except as the d18 exemption allows.

#### Scenario: Overall skew
- **WHEN** a shape's chi-squared exceeds its p = 0.001 critical value
- **THEN** the run fails for that shape

#### Scenario: One heavy face
- **WHEN** one face of a shape comes up 1.2 % more often than its share
- **THEN** the run fails for that shape even if chi-squared passes

### Requirement: Judging needs enough throws
The chi-squared test and the worst-face bound SHALL be applied only when a shape has at least 2,000 read throws. At any count, a shape with a face that never came up SHALL fail.

#### Scenario: Quick run
- **WHEN** the check runs with 200 throws a shape and every face appears
- **THEN** no shape fails on chi-squared or the worst-face bound

#### Scenario: Missing face
- **WHEN** a shape never shows one of its faces in a run of any size
- **THEN** the run fails

### Requirement: Default and release throw counts
The fairness check SHALL default to 200 throws a shape, which runs in the ordinary device suite. The count SHALL be settable per run; a release requires 100,000 throws a shape.

#### Scenario: Ordinary device suite
- **WHEN** the device test suite runs without a roll count
- **THEN** each shape is thrown 200 times

### Requirement: Give-ups are counted, not judged
A throw still moving at the twelve-second backstop SHALL be counted as a give-up: excluded from both judgements, and reported per shape with its seed so it can be replayed. A run SHALL fail on give-ups only when a shape has more than max(1, floor(throws × 0.0001)).

#### Scenario: One give-up in a quick run
- **WHEN** one coin throw of 200 gives up
- **THEN** the run does not fail on give-ups and the seed is printed

#### Scenario: Too many give-ups
- **WHEN** 12 throws of 100,000 give up for one shape
- **THEN** the run fails for that shape

### Requirement: The d18 is held to the worst-face bound only
The enneagonal trapezohedron (d18) SHALL be judged by the worst-face bound and not by chi-squared. The exemption SHALL be a named set of shapes, not a threshold rule, and the d18's chi-squared SHALL still be computed and printed on every run, marked as not judged on it.

#### Scenario: d18 chi-squared over its limit
- **WHEN** the d18's chi-squared exceeds its critical value but no face is more than 1 % off
- **THEN** the d18 passes and its chi-squared appears in the report marked "not judged on it"

#### Scenario: Another shape over its limit
- **WHEN** any shape other than the d18 exceeds its chi-squared critical value
- **THEN** the run fails

### Requirement: The d18 keeps its shape
The d18 SHALL remain an enneagonal trapezohedron; its geometry MUST NOT be changed or tuned to pass the chi-squared test.

#### Scenario: Catalogue d18
- **WHEN** a die of 18 faces is thrown
- **THEN** it is simulated as an enneagonal trapezohedron

### Requirement: The player is not warned about the d18
The app SHALL NOT show the player any warning about the d18's measured bias; the limitation is documented in the specification only.

#### Scenario: Rolling a d18
- **WHEN** the player rolls a d18
- **THEN** no fairness warning is shown

### Requirement: Fairness seeds are stirred and repeatable
Each throw of a fairness run SHALL be seeded from its throw number passed through SplitMix64, so that throws are independent and the same run with the same count repeats exactly.

#### Scenario: Re-running the release count
- **WHEN** the fairness check is run twice on the same physics with the same count
- **THEN** both runs give identical counts for every shape

### Requirement: Fairness report format
A run SHALL print one line per shape giving the read throws, chi-squared, its limit, the worst face's deviation, the per-face counts, give-ups against the give-ups allowed, and the give-up seeds, and SHALL log each line under a dedicated tag so a script can collect them.

#### Scenario: Collecting the report
- **WHEN** a fairness run finishes on a device
- **THEN** each shape's line is available in the log under the fairness tag

### Requirement: Fairness at a chosen edge rounding
The fairness check and the physics harness SHALL accept an edge-rounding share to throw every shape at instead of the default, and SHALL refuse any share outside what a set file may ask for (1.5 % to 6 % of the die's size).

#### Scenario: Rounding at the top of the range
- **WHEN** the check is run with edge rounding 0.06
- **THEN** every shape is thrown with edges rounded by 6 % of its size

#### Scenario: Rounding beyond the range
- **WHEN** the check or the harness is asked for edge rounding 0.08
- **THEN** it refuses to run

### Requirement: The release fairness run
Before a release, the fairness check SHALL be run on the reference device at 100,000 throws a shape with default edge rounding by `tools/fairness.sh`, which SHALL write `fairness/record.txt` with the physics fingerprint, the throw count, the verdict the check gave, the commit, the device, the date, the edge rounding and one line per shape. The record is committed in the release PR and not edited by hand.

#### Scenario: Running the release check
- **WHEN** `tools/fairness.sh` runs on the attached reference device
- **THEN** `fairness/record.txt` is written with the verdict, fingerprint and per-shape results

### Requirement: The release refuses unshown physics
The release workflow SHALL refuse a version tag unless `fairness/record.txt` records the fingerprint of the physics as it is at that tag, a verdict of pass, at least 100,000 throws a shape, the default edge rounding, and at least one shape.

#### Scenario: Physics changed after the run
- **WHEN** a physics source changes after the fairness record was written and a tag is pushed
- **THEN** the release fails because the fingerprint does not match

#### Scenario: Quick run committed
- **WHEN** the committed record was made with 20,000 throws a shape
- **THEN** the release fails

#### Scenario: Matching passing record
- **WHEN** the record matches the physics, passed, used 100,000 throws and default rounding
- **THEN** the fairness gate passes

### Requirement: What the physics fingerprint covers
The physics fingerprint SHALL change whenever anything that decides how a die lands changes: the simulation contract and physics bridge sources (including native code), the bridge's build file, the core model, the built-in dice set file, the project's `gradle.properties`, or the fairness check itself.

#### Scenario: Built-in set edited
- **WHEN** the built-in `diceset.toml` changes
- **THEN** the physics fingerprint changes and the existing record no longer satisfies the release gate
