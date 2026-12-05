## Context

Decision 54: a die an explosion or a reroll adds is thrown into a world of its own, into the clear floor the settled dice leave, and drawn among them. Three rules meet there:

- The result must be the physics, so the added die is really simulated.
- Nothing may touch a die at rest, so the settled dice cannot be dynamic bodies in that throw: a die dropped onto them would shove them, and a face the player has already read would change.
- The player has to see it happen.

Putting the settled dice in as immovable furniture was considered and not taken: it needs the native side to grow a second kind of body, untestable on the JVM and unverifiable without a phone, while leaving them out makes the rule true by construction. What is left is the picture: `ClearSpace` picks the point furthest from every die down (nearest the middle among ties, on a fixed grid), and the die is dropped low and gently with spin rather than thrown. The residue: a die that rolls a long way could still be drawn crossing a settled one. The same path carries a chain's unread dice thrown again (`ThrowSpec.among`) and a die the player picks up and throws by hand (`die-rethrow`).

## Goals / Non-Goals

**Goals:**

- A number for how often the picture is wrong today.
- The owner's decision, recorded.

**Non-Goals:**

- Building the static body kind in this change.

## Decisions

- **Measure before deciding.** Count, over many added throws, the frames in which an added die's drawn hull overlaps a settled die's. If it is vanishingly rare, decision 54's residue is acceptable as written.

## Risks / Trade-offs

- [The counter needs a die's hull in the frame, which the bridge already reports for drawing] → computed above the bridge from the reported poses, so it is plain Kotlin and JVM-testable.

## Open Questions

**Should an added die collide with the dice already down, as immovable bodies?**

- **No: keep decision 54.** Nothing changes; the residue stays a rare picture, judged acceptable if the measured rate is low. Costs nothing.
- **Yes: static bodies for the dice still on the table.** The added die bounces off them as off a wall, so it can never be drawn through one, and they still cannot move. Costs a static body kind in the native bridge (tested only on devices), the requirements "Added dice are throws of their own" and "Settled dice are drawn where they lie" rewritten, every golden case with an added die re-recorded, `FairnessTest` and `tools/fairness.sh` re-run. New behaviour to watch: an added die can now land on a settled one and be left unread ("on another die"), which costs the player a shake the empty world never asked for.
- **Yes, but only as a blocker the drop avoids** (static bodies only for dice within reach of the drop point). Fewer bodies, same native cost, harder to explain.
