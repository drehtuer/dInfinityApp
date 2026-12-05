## Why

What a tilted phone should mean for the dice was deferred rather than answered. Today the table is horizontal whatever the phone does — gravity in the tray is straight down, and the phone's direction is only recorded with every sample — but `docs/TODO.adoc` still lists the question as open with three options. It needs a decision, so the specification stops carrying an open question behind a settled-looking requirement.

## What Changes

- Put the three options to the owner (`design.md`): gravity always straight down (today); anchored to the phone's `TYPE_GRAVITY` sensor; or a clamped tilt.
- Record the choice as a numbered decision in `docs/architecture.adoc`.
- If the owner keeps gravity straight down: close the question in `openspec/specs/shake-input/design.adoc` ("deferred rather than answered") and `openspec/specs/roll-physics/design.adoc`; no behaviour changes.
- If the owner chooses a tilt: a follow-up delta modifies `shake-input` "The tray stays level" and `roll-physics` "The tray stays horizontal" — a physics change with goldens and a fairness re-run.

Nothing is decided yet; the choice is the owner's.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None now. A tilt, if chosen, would modify `shake-input` ("The tray stays level") and `roll-physics` ("The tray stays horizontal").

## Impact

- Keeping gravity straight down: docs only (`openspec/specs/shake-input/design.adoc`, `openspec/specs/roll-physics/design.adoc`, `docs/architecture.adoc`). No physics change, no fairness re-run.
- Choosing a tilt: `input/shake` (`GravityTracker` or a `TYPE_GRAVITY` listener), `simulation/jolt` (`ShakeDriver`'s per-step gravity), the golden digest (per-step gravity), goldens re-recorded and `tools/fairness.sh` re-run on the Pixel 10a; and the rule that nothing touches a die at rest constrains it (see `design.md`).
- Device runs: for a tilt, `ExtremeInputTest` and the harness on the phone, and the owner's verdict with a hand.

Source: docs/TODO.adoc, Step 5.3 Capacity and corner cases, "Decide what a tilted phone means (deferred)"
Source: findings, roll-physics, "tilted phone (design says table horizontal, TODO deferred decide)"
