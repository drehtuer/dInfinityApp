## Context

Decision 109 (owner, 2026-10-23) replaced the tetrahedron with a long die: a square prism lying on one of four long faces, with a short pyramid on each end, read from the face on top. Proportions in units of the bounding radius: 0.8 wide, a 1.4 prism and two 0.3 ends, 2.5 to 1, the points on the bounding sphere. The capacity rule counts it by its bounding sphere, so it takes a disc as wide as it is long.

What it fixed (Pixel 10a, 2026-10-23, 200 throws each): all twenty-four `100d4` seeds in `JoltBridgeTest` settle in under two seconds, where five gave up with the tetrahedron, and no harness roll gave up.

What it cost:

| | tetrahedron | long d4 |
| --- | --- | --- |
| `20d4` dice re-thrown | 2.35 % | 3.68 % |
| `100d4` dice re-thrown | 3.07 % | 5.28 % |
| `20d4` median settle | 0.76 s | 1.01 s |

At 1.5 % rounding the long d4 re-throws 3.88 % and settles in 1.30 s; at the default 3 %, 3.68 % and 1.01 s (`openspec/specs/dice-fairness/design.adoc`, "How round a die may be").

Why, from the harness's breakdown (2026-10-24, `20d4`, 3.675 % in all; `UnreadReason`, `openspec/specs/roll-physics/design.adoc`, "Why a die was thrown again"):

| reason | `20d4` | `20d6` |
| --- | --- | --- |
| came to rest on another die | 1.500 % | 0.125 % |
| cocked against a die | 1.225 % | 0.125 % |
| cocked against a wall | 0.950 % | 0.225 % |
| cocked on the floor alone | 0 % | 0 % |

None cocked on the floor alone, so a long d4 never rests on an end: the ends work. Stacking is the largest share, so the order of work is to prevent long dice from coming to rest on each other while they move, then the leaning.

## Goals / Non-Goals

**Goals:**

- `20d4` and `100d4` re-throw shares measurably down, "on another die" first.
- No shape's fairness, settle time or turns after landing made worse.

**Non-Goals:**

- Any mechanism that acts on a die at rest (`.claude/CLAUDE.md`, "Nothing touches a die").
- Bringing back a tetrahedron or a special reading for the d4.

## Decisions

- **Measure each lever alone before combining.** Each is a physics change with a fairness cost; one at a time says which one earned it.
- **Judge on the breakdown, not the total.** A lever that trades "on another die" for "cocked against a wall" has not fixed stacking.

## Risks / Trade-offs

- [Lower dice-on-dice friction for every shape lets heaps slide but may reduce the tumble] → watch turns after landing (bar: at least 1.00) on `20d20` as a control.
- [Spreading long dice wider needs floor the capacity rule already counts] → the capacity rule counts the bounding sphere, so a spawn grid spaced by that disc keeps within it.
- [Changing the proportions moves every d4 landing, artwork cells and the designer's long-rectangle outline] → only if the cheaper levers fail; amends decision 109.

## Open Questions

**Which lever, once measured?** The owner chooses among what the runs show:

- **Spawn spread and orientation for long dice** (spaced by their bounding disc, long axes not parallel). Cheapest in physics terms: only the throw's start moves; goldens with d4s move.
- **Lower dice-on-dice friction** (globally, or for elongated shapes). Every roll's contacts change; every golden case moves.
- **More throw energy for long dice.** Lands harder; may raise overlap (see `die-overlap`).
- **Different proportions** (shorter prism or longer ends, keeping "cannot rest on an end"). Amends decision 109; artwork and designer outline follow.
