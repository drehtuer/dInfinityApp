## Why

A die an explosion or a reroll adds is thrown into a world of its own: the dice already down have no body there, so they cannot be shoved, and the added die is dropped into the clearest floor so that it is rarely drawn crossing them (decision 54). The residue is that a die that rolls far can still be drawn passing through a settled die. Whether the settled dice should instead be immovable bodies the new die collides with is an open question, and it needs a static body kind the bridge does not have.

## What Changes

- Put the question to the owner with its costs (see design.md): keep decision 54 as it is, or add static bodies for the dice already down.
- If kept: close the question, and record in `openspec/specs/roll-physics/design.adoc`, "The dice an explosion or a reroll adds", that it was asked and why the answer stands.
- If adopted: a follow-up change adds a static body kind to the bridge and amends the roll-physics requirements "Added dice are throws of their own" (a world that contains only the added dice) and "Settled dice are drawn where they lie" (no body in the new world), with a decision superseding part of 54. The same path carries a re-throw among a chain's dice and a throw by hand (`die-rethrow`), so the answer applies to all three.
- Measure first how often the picture is actually wrong today: how often an added die's drawn path crosses a settled die, from the harness or a device test, so the owner decides on a number.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None in this change. If the owner adopts static bodies, the follow-up modifies `roll-physics` ("Added dice are throws of their own", "Settled dice are drawn where they lie") and possibly `die-rethrow` ("A throw by hand is an ordinary simulated throw").

## Impact

- This change: a measurement (a device test or a harness mode counting drawn crossings of settled dice by added dice) and a decision; no physics change. If the counter lives in `simulation/jolt`'s device tests or in `simulation/harness`, it is outside the physics fingerprint; a counter in `simulation/api/src/main` or `simulation/jolt/src/main` would make `fairness/record.txt` stale.
- If adopted later: native code in the bridge (a second body kind, untestable on the JVM), every golden case with explosions or rerolls moves, `FairnessTest` and `tools/fairness.sh` re-run.
- Coverage: any plain-Kotlin counter gets JVM tests for its branches.

Source: docs/TODO.adoc, Open questions, Rendering and physics, "Should a die an explosion adds collide with the dice already down, as immovable bodies?"
