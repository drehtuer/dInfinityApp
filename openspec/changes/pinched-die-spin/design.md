## Context

Two `60d20` rolls in 10,000 gave up because a die leaned on the round post that stood in each tray corner. The corners are fillets now (decision 81), and over 50,000 rolls a count (seeds 1–5, Pixel 10a) give-ups went from 9 to 2 at `60d20` and from 1 to 2 at `20d20`.

Every one left, and most from before, is the same picture: one die with its centre still to a hundredth of a millimetre, turning at 1–31 rad/s about the line through two single contacts (two neighbours, or a neighbour and a wall), while the rest have stopped. Where its contacts were logged (`60d20`, seed 2, roll 4518) it was held at two points by two neighbours and its spin fell at exactly the bodies' angular damping and nothing more. Contact points on the axis do not slip, so friction has nothing to work on; Jolt models no rolling or drilling friction; a damping of 0.02 a second would take minutes. A real die cannot do this: its contacts are patches and its corners knock. Calling it at rest is not an answer: it is visibly turning (`openspec/specs/roll-physics/design.adoc`, "Why a die could rock for ever").

Replays that give up today:

| count | seed | roll |
| --- | --- | --- |
| `20d20` | 1 | 9996 |
| `20d20` | 2 | 5193 |
| `60d20` | 2 | 4518 |
| `60d20` | 4 | 8361 |

The hard sideways shake: sixteen seeds of twenty dice under a 1.8 g lateral drive, measured while the roll still threw unread dice by itself. Fifteen resolve in 243–709 steps (two to six seconds) with nought to five re-throws; the sixteenth (seed 9) runs out the cap with no re-throws at all, so its dice never came to rest. `JoltBridgeTest` bounds it at one (`SHAKE_UNRESOLVED_ALLOWED`). Whether it is a pinched die or a heap that never stops is not yet traced.

## Goals / Non-Goals

**Goals:**

- No give-up from a pinched spin in 50,000 rolls a count.
- The tumble the owner approved (60–120 rad/s, restitution 0.55) unchanged to the eye and in turns after landing.

**Non-Goals:**

- Loosening the settle rule or calling a turning die at rest.
- Any action on a die at rest.

## Decisions

- **Both options are measured before either is chosen**, on the same replays and the same runs, because both change every roll.
- **The four replays join `StuckRollTest`** once a fix settles them, as the three corner-post rolls did.

## Risks / Trade-offs

- [Drilling friction in the contact listener is native code with no JVM tier] → device tests and the harness carry it; the gap is reported, not excluded silently.
- [More damping shortens every tumble] → turns after landing is the guard; the owner judges the look.
- [The sideways-shake give-up may be a different mechanism] → traced first; if it is not a pinched spin it stays bounded and gets its own entry in STATUS.

## Open Questions

**Drilling friction or more angular damping?**

- **Per-contact spin resistance in the contact listener.** Opposes spin about the contact normal at each contact, as a patch would. Targets the mechanism; acts only where dice touch, so the free tumble in the air is untouched. Costs native code in the contact listener, a new constant to tune, and the full physics re-validation.
- **More angular damping on every die.** One number. Acts everywhere, the airborne tumble included, so it shortens every roll's turns and needs the most watching. Costs the same re-validation.
