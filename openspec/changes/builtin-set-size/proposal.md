## Why

`size_mm` is the width across the corners, so the built-in 16 mm d6 is a 9.2 mm cube weighing **0.9 g**, against the 4.2 g the design quotes for a built-in d6 (a dice maker's 16 mm is the edge). Something near `size_mm = 28` gives shop-sized dice, and changes every built-in die's mass and how many fit a table — a decision, not a tweak. It is on `docs/STATUS.adoc`'s list of decisions pending.

## What Changes

- The owner decides the built-in set's `size_mm`: keep 16, move to about 28 (a 4.9 g acrylic d6), or something between (`design.md`, Open Questions).
- If it moves: the built-in set's `diceset.toml` (`dicesets/builtin`), probably the five sample sets (all at 16 today) and `examples/`, and whatever else the decision takes with it — the format default (16, a **BREAKING** change for every set that relies on it), the "average die" the Size percentage and the personal sets' 50–150 % stepper are measured against, and the design's Physical-block figures.
- No requirement changes until the decision is taken; the specification is then updated by the follow-up tasks in this change.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None yet. Depending on the decision: `dice-set-format` (default `size_mm`, Size percentage, personal set limits, Weight scenario 0.9 g), `roll-physics` (default 16 mm), `tables` (capacity figures), `dice-set-install` (sample sets' versions).

## Impact

- **Physics change** if the size moves: mass, inertia, contact sizes and settle times of every built-in die change, and the capacity rule counts larger footprints (at 28 mm a table holds about a third as many dice; the ~241-dice floor would fall to about 79, below the 100-body cap). The golden cases (`test-fixtures/.../golden/cases.tsv`) are re-recorded on the phone and on x86_64, the harness figures re-measured, and `tools/fairness.sh` re-run on the Pixel 10a (100,000 throws a shape) for a new `fairness/record.txt` before any release.
- Sound: an impact's pitch tracks die size, so every built-in die sounds lower.
- Sample sets: a size change to them is a new version of each (decision 107's replacement rule).
- Docs: `openspec/specs/dice-set-format/design.adoc` ("Size", "Weight, translucency and size, as a person sets them"), `docs/architecture.adoc` (a numbered decision), `docs/STATUS.adoc` (decisions pending).
- If the format default moves: a breaking change to the set format, so the version bump follows semver (before 1.0 the owner bumps the minor version, as for decision 109).

Source: docs/TODO.adoc, Step 4.4 Dice sets, "Decide the built-in set's size_mm"
Source: docs/STATUS.adoc, Decisions pending, "The built-in set's size_mm"
