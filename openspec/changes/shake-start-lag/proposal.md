## Why

The owner still sees the start of a shake read as a lag on *some* throws — the dice are already fast when the shake reaches them (2026-10-21, `main` at #411, with the hand's toss; throws otherwise look right) — and has seen overlap and a chain throwing itself "only in the beginning" of a session. Nobody yet knows which lag it is or whether the two are one cause.

## What Changes

- Find which lag the owner sees: before the dice appear (the shake detector's 100 ms start threshold, the spawn impulse), or at the toss when the hand stops.
- Find whether it lines up with dropped steps (`LiveRoll.droppedSteps`; the frame clock takes at most `MAX_STEPS_PER_FRAME` = 4 steps a frame and drops the rest), a material compiling, or Filament, the face atlas and Jolt loading on the first throws of a session.
- Use the tools that already exist: the developer overlay's `dropped <roll> · visit <total>` line and the toss log (`adb shell setprop log.tag.dinfinity.toss DEBUG`).
- Write the finding into the design, and open a fix as its own change once the cause is known.

Nothing is decided: this is an investigation. The fix, and whether the 100 ms threshold or the spawn impulse move, are the owner's call once the cause is known.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. A fix that changes behaviour (a threshold, the spawn impulse, preloading before the first throw) is a change of its own with its own delta.

## Impact

- Code: none in this change, except perhaps extra lines in the toss log or the overlay if the existing ones cannot answer (those are debug tooling, tested like any other code).
- Docs: `openspec/specs/roll-physics/design.adoc` (the finding; and its statement that nothing shows dropped steps, which is stale: `DebugOverlay` shows them), `openspec/specs/shake-input/design.adoc` ("Shake input").
- Physics: none from the investigation. If the fix moves the start threshold or the spawn impulse, that change carries the golden re-record and `tools/fairness.sh` re-run.
- Device runs: cold starts and live throws on the Pixel 10a with developer tools on and the toss log enabled; the owner's eye on which lag it is.

Source: docs/TODO.adoc, Step 5.6 Feel, "The start of a shake read as a lag"
Source: docs/TODO.adoc, Step 5.6 Feel, "Is the first throw of a session different?"
Source: docs/STATUS.adoc, Blocked / waiting on, "Whether an exploding chain still looks wrong on the first throws after a cold start"
Source: docs/STATUS.adoc, Next, "the lag the owner still sees on some throws (5.6)"
