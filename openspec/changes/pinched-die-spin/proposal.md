## Why

The last rolls that never settle are one die held at two single points — two neighbours, or a neighbour and a wall — spinning at 1–31 rad/s about the line through them while every other die has stopped. Friction cannot reach that spin and 0.02 angular damping takes minutes to stop it, so the pass runs out its twelve-second backstop. Real dice have drilling friction; Jolt's point contacts do not, and adding any is the owner's call because it changes every roll's tumble (decision 81).

## What Changes

- Present the owner with the two options measured side by side: a per-contact spin resistance (drilling friction) in the contact listener, or more angular damping on every die.
- Measure each against the four replays that give up today, the turns-after-landing figure, settle times, re-throws, and the give-up counts over 50,000 rolls a count.
- Adopt the owner's choice, re-record the goldens and re-run `FairnessTest`, and keep the four replays in `StuckRollTest` wanting them settled.
- Trace the hard-sideways-shake give-up (seed 9 of sixteen in `JoltBridgeTest`, bounded by `SHAKE_UNRESOLVED_ALLOWED = 1`) to see whether it is the same pinched spin; if the fix settles it, lower the bound to zero.
- Rewrite "Why a die could rock for ever" in `openspec/specs/roll-physics/design.adoc` with the outcome, and add a decision to `docs/architecture.adoc`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. "Each pass has a twelve-second backstop", "A roll that cannot finish says so" and "Nothing touches a die at rest" already hold; drilling friction acts on a die that is visibly turning, so it is physics while the die moves, not a correction at rest. No requirement states the angular damping or the contact model, so either option is recorded in the roll-physics design and the decisions log rather than in a delta.

## Impact

- Physics: either option changes every roll's tumble. Every golden case moves and is re-recorded on one device and run on the other; `FairnessTest` re-runs at 20,000 a shape; `fairness/record.txt` goes stale and `tools/fairness.sh` re-runs before the next release. Turns after landing (2.66 at 20d20, 2.10 at 60d20 after decision 81) must stay at or above the 1.00 floor and should not fall noticeably, as the tumble is approved by the owner.
- Code: `simulation/jolt` native contact listener (drilling friction) or the body settings (damping); native code is outside the coverage figure and its device results are reported separately; any plain-Kotlin constant gets a JVM test.
- Device runs on the Pixel 10a: the four replays, `tools/harness.sh -n 10000 -c 20` and `-c 60` at seeds 1–5, `JoltBridgeTest`'s sideways-shake case.
- Owner's judgement on the phone: does the tumble still look the same.

Source: docs/TODO.adoc, Step 5.5, "A die pinched at two points spins for ever."
Source: docs/STATUS.adoc, Known risks, "One throw in sixteen under a hard sideways shake can run out the twelve-second cap"
Source: findings (roll-physics + dice-fairness + die-rethrow), "pinched spin/drilling friction (5.5, replays …)", "backstop still hit by … sustained sideways shake 1/16"
